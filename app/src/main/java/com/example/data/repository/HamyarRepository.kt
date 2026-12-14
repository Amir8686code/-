package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.local.AppConfigEntity
import com.example.data.local.ApprovalStatus
import com.example.data.local.ChatMessageEntity
import com.example.data.local.DoctorEntity
import com.example.data.local.DoctorSlotEntity
import com.example.data.local.DriverEntity
import com.example.data.local.HamyarDao
import com.example.data.local.ListingEntity
import com.example.data.local.TransportRequestEntity
import com.example.data.local.TransportStatus
import com.example.data.local.UserEntity
import com.example.data.preferences.SessionPreferences
import com.example.data.preferences.SessionState
import com.example.data.remote.AuthRequestDto
import com.example.data.remote.BookSlotDto
import com.example.data.remote.CreateListingDto
import com.example.data.remote.CreateTransportRequestDto
import com.example.data.remote.HamyarApiFactory
import com.example.data.remote.RegisterDoctorDto
import com.example.data.remote.RegisterDriverDto
import com.example.data.security.PasswordHasher
import com.example.data.util.ImageUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class HamyarRepository(
    private val appContext: Context,
    private val dao: HamyarDao,
    private val prefs: SessionPreferences
) {
    val sessionFlow: Flow<SessionState> = prefs.sessionFlow
    val configFlow: Flow<AppConfigEntity> = dao.observeConfig().map { it ?: AppConfigEntity() }
    val listingsFlow: Flow<List<ListingEntity>> = dao.observeAllListings()
    val driversFlow: Flow<List<DriverEntity>> = dao.observeAllDrivers()
    val transportRequestsFlow: Flow<List<TransportRequestEntity>> = dao.observeTransportRequests()
    val doctorsFlow: Flow<List<DoctorEntity>> = dao.observeAllDoctors()
    val doctorSlotsFlow: Flow<List<DoctorSlotEntity>> = dao.observeAllDoctorSlots()

    fun observeUser(userId: Long): Flow<UserEntity?> = dao.observeUserById(userId)
    fun observeListing(listingId: Long): Flow<ListingEntity?> = dao.observeListingById(listingId)
    fun observeDriverForUser(userId: Long): Flow<DriverEntity?> = dao.observeDriverForUser(userId)
    fun observeDoctorForUser(userId: Long): Flow<DoctorEntity?> = dao.observeDoctorForUser(userId)
    fun observeMessagesForUser(userId: Long): Flow<List<ChatMessageEntity>> = dao.observeMessagesForUser(userId)
    fun observeThread(threadKey: String): Flow<List<ChatMessageEntity>> = dao.observeThreadMessages(threadKey)

    suspend fun setLargeTextMode(enabled: Boolean) {
        prefs.setLargeTextMode(enabled)
    }

    suspend fun saveAndSyncServerUrl(url: String): Result<String> {
        val trimmed = url.trim().trimEnd('/')
        if (trimmed.isEmpty()) {
            prefs.setServerHttpsUrl("")
            return Result.success("اتصال سرور پاک شد (حالت محلی فعال است).")
        }
        if (!PasswordHasher.isValidHttpsUrl(trimmed)) {
            return Result.failure(IllegalArgumentException("فقط آدرس امن با https:// و دامنه معتبر مجاز است."))
        }
        return try {
            val api = HamyarApiFactory.create(trimmed)
            val remoteConfig = api.getConfig()
            prefs.setServerHttpsUrl(trimmed)
            dao.upsertConfig(
                AppConfigEntity(
                    id = 1,
                    appName = remoteConfig.app_name.ifBlank { "همیار روستا" },
                    welcomeSubtitle = remoteConfig.welcome_subtitle,
                    primaryHex = remoteConfig.primary_color.ifBlank { "#B84A27" },
                    villagesCsv = remoteConfig.villages.joinToString(",").ifBlank {
                        "روستای بالا,روستای پایین,چشمه‌سار,باغستان,گندم‌زار"
                    },
                    categoriesCsv = remoteConfig.categories.joinToString(",").ifBlank {
                        "کشاورزی و دامداری,گوشت و خوراکی,مغازه‌ها,تعمیرات و ساختمان,پزشک و سلامت,حمل‌ونقل"
                    }
                )
            )
            syncPublicDataFromHost(trimmed)
            Result.success("اتصال امن HTTPS به سرور برقرار شد و اطلاعات به‌روزرسانی شد.")
        } catch (e: Exception) {
            Result.failure(Exception("امکان اتصال به سرور نبود: ${e.localizedMessage ?: "خطای شبکه"}"))
        }
    }

    suspend fun syncPublicDataFromHost(explicitUrl: String? = null): Result<Unit> {
        val session = prefs.sessionFlow.first()
        val baseUrl = explicitUrl ?: session.serverHttpsUrl
        if (baseUrl.isBlank()) return Result.success(Unit)
        return try {
            val api = HamyarApiFactory.create(baseUrl)
            val remoteListings = api.getListings()
            if (remoteListings.isNotEmpty()) {
                dao.upsertListings(
                    remoteListings.map {
                        ListingEntity(
                            id = it.id,
                            remoteId = it.id,
                            userId = it.user_id,
                            sellerName = it.seller_name,
                            sellerPhone = it.seller_phone,
                            title = it.title,
                            description = it.description,
                            priceToman = it.price_toman,
                            village = it.village,
                            categoryName = it.category_name,
                            photoUri = it.photo_url,
                            status = it.status
                        )
                    }
                )
            }
            val remoteDrivers = api.getApprovedDrivers()
            if (remoteDrivers.isNotEmpty()) {
                dao.upsertDrivers(
                    remoteDrivers.map {
                        DriverEntity(
                            id = it.id,
                            remoteId = it.id,
                            userId = it.user_id,
                            fullName = it.full_name,
                            phone = it.phone,
                            vehicleType = it.vehicle_type,
                            villagesCsv = it.villages,
                            facePhotoUri = it.face_photo_url,
                            licenseSubmitted = true,
                            status = it.status
                        )
                    }
                )
            }
            val remoteDoctors = api.getDoctors()
            if (remoteDoctors.isNotEmpty()) {
                dao.upsertDoctors(
                    remoteDoctors.map {
                        DoctorEntity(
                            id = it.id,
                            remoteId = it.id,
                            userId = it.user_id,
                            fullName = it.full_name,
                            specialty = it.specialty,
                            village = it.village,
                            clinicAddress = it.clinic_address,
                            phone = it.phone,
                            medicalCode = it.medical_code,
                            workingDays = it.working_days,
                            status = it.status
                        )
                    }
                )
                val allSlots = remoteDoctors.flatMap { doc ->
                    doc.slots.map { slot ->
                        DoctorSlotEntity(
                            id = slot.id,
                            remoteId = slot.id,
                            doctorId = doc.id,
                            dayLabel = slot.day_label,
                            timeLabel = slot.time_label,
                            booked = slot.booked
                        )
                    }
                }
                if (allSlots.isNotEmpty()) dao.upsertSlots(allSlots)
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Authentication (Name + Iranian Mobile + Hashed Password) ---
    suspend fun register(fullName: String, rawPhone: String, password: String): Result<UserEntity> {
        val cleanName = fullName.trim()
        val phone = PasswordHasher.normalizePersianDigits(rawPhone)
        if (cleanName.length < 2) return Result.failure(IllegalArgumentException("نام باید حداقل ۲ حرف باشد."))
        if (!PasswordHasher.isValidIranianMobile(phone)) {
            return Result.failure(IllegalArgumentException("شماره موبایل معتبر وارد کنید (مثلاً 09123456789)."))
        }
        if (password.length < 6) return Result.failure(IllegalArgumentException("رمز عبور باید حداقل ۶ کاراکتر باشد."))

        val existing = dao.findUserByPhone(phone)
        if (existing != null) {
            return Result.failure(IllegalArgumentException("این شماره موبایل قبلاً ثبت‌نام شده است. لطفاً وارد شوید."))
        }

        val session = prefs.sessionFlow.first()
        var remoteToken: String? = null
        var remoteUserId: Long? = null
        if (session.serverHttpsUrl.isNotBlank()) {
            try {
                val api = HamyarApiFactory.create(session.serverHttpsUrl)
                val resp = api.register(AuthRequestDto(cleanName, phone, password))
                if (!resp.ok) {
                    return Result.failure(Exception(resp.message ?: "ثبت‌نام روی سرور ناموفق بود."))
                }
                remoteToken = resp.token
                remoteUserId = resp.user_id
            } catch (e: Exception) {
                return Result.failure(Exception("خطا در ارتباط امن با سرور: ${e.localizedMessage}"))
            }
        }

        val passwordHash = PasswordHasher.hashPassword(password)
        val user = UserEntity(
            remoteId = remoteUserId,
            fullName = cleanName,
            phone = phone,
            passwordHash = passwordHash
        )
        val localId = dao.insertUser(user)
        prefs.setLoggedInUser(localId, remoteToken)
        return Result.success(user.copy(id = localId))
    }

    suspend fun login(rawPhone: String, password: String): Result<UserEntity> {
        val phone = PasswordHasher.normalizePersianDigits(rawPhone)
        if (!PasswordHasher.isValidIranianMobile(phone)) {
            return Result.failure(IllegalArgumentException("شماره موبایل معتبر نیست."))
        }
        if (password.isEmpty()) {
            return Result.failure(IllegalArgumentException("رمز عبور را وارد کنید."))
        }

        val session = prefs.sessionFlow.first()
        if (session.serverHttpsUrl.isNotBlank()) {
            try {
                val api = HamyarApiFactory.create(session.serverHttpsUrl)
                val resp = api.login(AuthRequestDto(phone = phone, password = password))
                if (!resp.ok || resp.token.isNullOrBlank()) {
                    return Result.failure(IllegalArgumentException(resp.message ?: "شماره موبایل یا رمز عبور اشتباه است."))
                }
                val localExisting = dao.findUserByPhone(phone)
                val uid = if (localExisting != null) {
                    localExisting.id
                } else {
                    dao.insertUser(
                        UserEntity(
                            remoteId = resp.user_id,
                            fullName = resp.full_name ?: "کاربر",
                            phone = phone,
                            passwordHash = PasswordHasher.hashPassword(password)
                        )
                    )
                }
                prefs.setLoggedInUser(uid, resp.token)
                return Result.success(dao.getUserById(uid)!!)
            } catch (e: Exception) {
                return Result.failure(Exception("خطا در ارتباط امن با سرور: ${e.localizedMessage}"))
            }
        }

        val localUser = dao.findUserByPhone(phone)
            ?: return Result.failure(IllegalArgumentException("حسابی با این شماره موبایل پیدا نشد."))
        if (!PasswordHasher.verifyPassword(password, localUser.passwordHash)) {
            return Result.failure(IllegalArgumentException("رمز عبور اشتباه است."))
        }
        prefs.setLoggedInUser(localUser.id)
        return Result.success(localUser)
    }

    suspend fun logout() {
        prefs.clearSession()
    }

    suspend fun deleteAccount(): Result<Unit> {
        val session = prefs.sessionFlow.first()
        val uid = session.userId ?: return Result.failure(IllegalStateException("ابتدا وارد حساب شوید."))
        if (session.serverHttpsUrl.isNotBlank() && !session.bearerToken.isNullOrBlank()) {
            try {
                HamyarApiFactory.create(session.serverHttpsUrl)
                    .deleteAccount("Bearer ${session.bearerToken}")
            } catch (_: Exception) {
                // Proceed with local data purge if unreachable
            }
        }
        dao.deleteUserAccountAndData(uid)
        prefs.clearSession()
        return Result.success(Unit)
    }

    // --- Classifieds ---
    suspend fun createListing(
        title: String,
        description: String,
        priceText: String,
        village: String,
        categoryName: String,
        photoUri: Uri?
    ): Result<ListingEntity> {
        val session = prefs.sessionFlow.first()
        val uid = session.userId ?: return Result.failure(IllegalStateException("برای ثبت آگهی ابتدا وارد شوید."))
        val user = dao.getUserById(uid) ?: return Result.failure(IllegalStateException("حساب کاربری یافت نشد."))

        val cleanTitle = title.trim()
        val cleanDesc = description.trim()
        if (cleanTitle.length < 3) return Result.failure(IllegalArgumentException("عنوان آگهی حداقل ۳ حرف باشد."))
        if (cleanDesc.length < 5) return Result.failure(IllegalArgumentException("توضیحات آگهی را کامل‌تر بنویسید."))

        val normalizedPrice = PasswordHasher.normalizePersianDigits(priceText).replace(",", "").trim()
        val priceToman = if (normalizedPrice.isEmpty()) null else normalizedPrice.toLongOrNull()
        if (normalizedPrice.isNotEmpty() && (priceToman == null || priceToman < 0)) {
            return Result.failure(IllegalArgumentException("قیمت را به صورت عدد معتبر وارد کنید یا خالی بگذارید (توافقی)."))
        }

        val savedPhotoPath = if (photoUri != null) {
            ImageUtils.compressAndSavePublicImage(appContext, photoUri)
        } else null

        var status = ApprovalStatus.APPROVED
        var remoteId: Long? = null
        if (session.serverHttpsUrl.isNotBlank() && !session.bearerToken.isNullOrBlank()) {
            status = ApprovalStatus.PENDING
            try {
                val api = HamyarApiFactory.create(session.serverHttpsUrl)
                val resp = api.createListing(
                    "Bearer ${session.bearerToken}",
                    CreateListingDto(
                        title = cleanTitle,
                        description = cleanDesc,
                        price_toman = priceToman,
                        village = village,
                        category_name = categoryName,
                        photo_base64 = ImageUtils.fileToBase64(savedPhotoPath)
                    )
                )
                if (!resp.ok) return Result.failure(Exception(resp.message ?: "خطا در ثبت آگهی در سرور"))
                remoteId = resp.id
            } catch (e: Exception) {
                return Result.failure(Exception("ارسال آگهی به سرور ناموفق بود: ${e.localizedMessage}"))
            }
        }

        val entity = ListingEntity(
            remoteId = remoteId,
            userId = user.id,
            sellerName = user.fullName,
            sellerPhone = user.phone,
            title = cleanTitle,
            description = cleanDesc,
            priceToman = priceToman,
            village = village,
            categoryName = categoryName,
            photoUri = savedPhotoPath,
            status = status
        )
        val id = dao.insertListing(entity)
        return Result.success(entity.copy(id = id))
    }

    suspend fun deleteListing(listingId: Long): Result<Unit> {
        val uid = prefs.sessionFlow.first().userId
            ?: return Result.failure(IllegalStateException("ابتدا وارد شوید."))
        dao.deleteListing(listingId, uid)
        return Result.success(Unit)
    }

    // --- Transport & Drivers ---
    suspend fun registerDriver(
        vehicleType: String,
        selectedVillages: List<String>,
        facePhotoUri: Uri?,
        licensePhotoUri: Uri?
    ): Result<DriverEntity> {
        val session = prefs.sessionFlow.first()
        val uid = session.userId ?: return Result.failure(IllegalStateException("برای ثبت‌نام راننده ابتدا وارد شوید."))
        val user = dao.getUserById(uid) ?: return Result.failure(IllegalStateException("کاربر یافت نشد."))

        if (selectedVillages.isEmpty()) {
            return Result.failure(IllegalArgumentException("حداقل یک روستا برای محدوده کار انتخاب کنید."))
        }
        if (facePhotoUri == null) {
            return Result.failure(IllegalArgumentException("انتخاب عکس چهره برای اعتماد مسافران الزامی است."))
        }
        if (licensePhotoUri == null) {
            return Result.failure(IllegalArgumentException("ارسال عکس گواهینامه برای بررسی مدیر الزامی است."))
        }

        val savedFacePath = ImageUtils.compressAndSavePublicImage(appContext, facePhotoUri)
        // License is encoded in memory ONLY for encrypted HTTPS upload, never saved in public folder
        val licenseBase64 = ImageUtils.compressPrivateDocumentToBase64(appContext, licensePhotoUri)
            ?: return Result.failure(IllegalArgumentException("خواندن تصویر گواهینامه ناموفق بود."))

        val villagesCsv = selectedVillages.joinToString("، ")
        var status = ApprovalStatus.PENDING
        var remoteId: Long? = null

        if (session.serverHttpsUrl.isNotBlank() && !session.bearerToken.isNullOrBlank()) {
            try {
                val api = HamyarApiFactory.create(session.serverHttpsUrl)
                val resp = api.registerDriver(
                    "Bearer ${session.bearerToken}",
                    RegisterDriverDto(
                        vehicle_type = vehicleType,
                        villages = villagesCsv,
                        face_photo_base64 = ImageUtils.fileToBase64(savedFacePath),
                        license_photo_base64 = licenseBase64
                    )
                )
                if (!resp.ok) return Result.failure(Exception(resp.message ?: "خطا در ثبت‌نام راننده"))
                remoteId = resp.id
            } catch (e: Exception) {
                return Result.failure(Exception("ارسال مدارک به سرور ناموفق بود: ${e.localizedMessage}"))
            }
        } else {
            // Standalone local mode: remains PENDING until connected/approved unless user tests flow
            status = ApprovalStatus.PENDING
        }

        val existing = dao.getDriverForUser(uid)
        val driver = DriverEntity(
            id = existing?.id ?: 0,
            remoteId = remoteId,
            userId = user.id,
            fullName = user.fullName,
            phone = user.phone,
            vehicleType = vehicleType,
            villagesCsv = villagesCsv,
            facePhotoUri = savedFacePath,
            licenseSubmitted = true,
            status = status
        )
        val id = dao.insertDriver(driver)
        return Result.success(driver.copy(id = id))
    }

    suspend fun createTransportRequest(
        origin: String,
        destination: String,
        cargoType: String,
        vehicleType: String,
        scheduledTime: String,
        notes: String
    ): Result<TransportRequestEntity> {
        val session = prefs.sessionFlow.first()
        val uid = session.userId ?: return Result.failure(IllegalStateException("برای ثبت درخواست ابتدا وارد شوید."))
        val user = dao.getUserById(uid) ?: return Result.failure(IllegalStateException("کاربر یافت نشد."))

        if (origin.isBlank() || destination.isBlank()) {
            return Result.failure(IllegalArgumentException("مبدأ و مقصد را وارد کنید."))
        }
        if (cargoType.isBlank() || scheduledTime.isBlank()) {
            return Result.failure(IllegalArgumentException("نوع بار/سفر و زمان حرکت را بنویسید."))
        }

        var remoteId: Long? = null
        if (session.serverHttpsUrl.isNotBlank() && !session.bearerToken.isNullOrBlank()) {
            try {
                val resp = HamyarApiFactory.create(session.serverHttpsUrl).createTransportRequest(
                    "Bearer ${session.bearerToken}",
                    CreateTransportRequestDto(
                        origin = origin.trim(),
                        destination = destination.trim(),
                        cargo_type = cargoType.trim(),
                        vehicle_type = vehicleType,
                        scheduled_time = scheduledTime.trim(),
                        notes = notes.trim()
                    )
                )
                if (!resp.ok) return Result.failure(Exception(resp.message ?: "خطا در ثبت درخواست"))
                remoteId = resp.id
            } catch (e: Exception) {
                return Result.failure(Exception("ارسال به سرور ناموفق بود: ${e.localizedMessage}"))
            }
        }

        val req = TransportRequestEntity(
            remoteId = remoteId,
            requesterId = user.id,
            requesterName = user.fullName,
            requesterPhone = user.phone,
            origin = origin.trim(),
            destination = destination.trim(),
            cargoType = cargoType.trim(),
            vehicleType = vehicleType,
            scheduledTime = scheduledTime.trim(),
            notes = notes.trim(),
            status = TransportStatus.OPEN
        )
        val id = dao.insertTransportRequest(req)
        return Result.success(req.copy(id = id))
    }

    suspend fun acceptTransportRequest(requestId: Long): Result<Unit> {
        val session = prefs.sessionFlow.first()
        val uid = session.userId ?: return Result.failure(IllegalStateException("ابتدا وارد شوید."))
        val user = dao.getUserById(uid) ?: return Result.failure(IllegalStateException("کاربر یافت نشد."))
        val driver = dao.getDriverForUser(uid)
            ?: return Result.failure(IllegalStateException("ابتدا به عنوان راننده ثبت‌نام کنید."))
        if (session.serverHttpsUrl.isNotBlank() && driver.status != ApprovalStatus.APPROVED) {
            return Result.failure(IllegalStateException("حساب رانندگی شما هنوز توسط مدیر تأیید نشده است."))
        }

        val updated = dao.acceptTransportRequest(
            requestId = requestId,
            driverUserId = user.id,
            driverName = user.fullName,
            driverPhone = user.phone
        )
        if (updated == 0) return Result.failure(IllegalStateException("این درخواست قبلاً توسط راننده دیگری قبول شده است."))
        return Result.success(Unit)
    }

    // --- Doctors & Appointments ---
    suspend fun registerDoctor(
        specialty: String,
        village: String,
        clinicAddress: String,
        medicalCode: String,
        workingDays: String
    ): Result<DoctorEntity> {
        val session = prefs.sessionFlow.first()
        val uid = session.userId ?: return Result.failure(IllegalStateException("برای ثبت‌نام پزشک ابتدا وارد شوید."))
        val user = dao.getUserById(uid) ?: return Result.failure(IllegalStateException("کاربر یافت نشد."))

        if (specialty.isBlank() || clinicAddress.isBlank() || medicalCode.isBlank()) {
            return Result.failure(IllegalArgumentException("تخصص، نشانی مطب و شماره نظام پزشکی الزامی است."))
        }

        val status = if (session.serverHttpsUrl.isNotBlank()) ApprovalStatus.PENDING else ApprovalStatus.APPROVED
        var remoteId: Long? = null
        if (session.serverHttpsUrl.isNotBlank() && !session.bearerToken.isNullOrBlank()) {
            try {
                val resp = HamyarApiFactory.create(session.serverHttpsUrl).registerDoctor(
                    "Bearer ${session.bearerToken}",
                    RegisterDoctorDto(
                        specialty = specialty.trim(),
                        village = village,
                        clinic_address = clinicAddress.trim(),
                        medical_code = PasswordHasher.normalizePersianDigits(medicalCode),
                        working_days = workingDays.trim()
                    )
                )
                if (!resp.ok) return Result.failure(Exception(resp.message ?: "خطا در ثبت‌نام پزشک"))
                remoteId = resp.id
            } catch (e: Exception) {
                return Result.failure(Exception("ارسال به سرور ناموفق بود: ${e.localizedMessage}"))
            }
        }

        val doc = DoctorEntity(
            remoteId = remoteId,
            userId = user.id,
            fullName = user.fullName,
            specialty = specialty.trim(),
            village = village,
            clinicAddress = clinicAddress.trim(),
            phone = user.phone,
            medicalCode = PasswordHasher.normalizePersianDigits(medicalCode),
            workingDays = workingDays.trim().ifBlank { "شنبه تا چهارشنبه" },
            status = status
        )
        val id = dao.insertDoctor(doc)
        return Result.success(doc.copy(id = id))
    }

    suspend fun addDoctorSlot(doctorId: Long, dayLabel: String, timeLabel: String): Result<Unit> {
        if (dayLabel.isBlank() || timeLabel.isBlank()) {
            return Result.failure(IllegalArgumentException("روز و ساعت نوبت را وارد کنید."))
        }
        dao.insertSlot(
            DoctorSlotEntity(
                doctorId = doctorId,
                dayLabel = dayLabel.trim(),
                timeLabel = timeLabel.trim()
            )
        )
        return Result.success(Unit)
    }

    suspend fun bookDoctorSlot(slotId: Long, patientNote: String): Result<Unit> {
        val session = prefs.sessionFlow.first()
        val uid = session.userId ?: return Result.failure(IllegalStateException("برای رزرو نوبت ابتدا وارد شوید."))
        val user = dao.getUserById(uid) ?: return Result.failure(IllegalStateException("کاربر یافت نشد."))

        if (session.serverHttpsUrl.isNotBlank() && !session.bearerToken.isNullOrBlank()) {
            try {
                val resp = HamyarApiFactory.create(session.serverHttpsUrl).bookAppointment(
                    "Bearer ${session.bearerToken}",
                    BookSlotDto(slot_id = slotId, patient_note = patientNote.trim())
                )
                if (!resp.ok) return Result.failure(Exception(resp.message ?: "رزرو نوبت ناموفق بود."))
            } catch (e: Exception) {
                return Result.failure(Exception("خطا در ارتباط با سرور: ${e.localizedMessage}"))
            }
        }

        val count = dao.bookDoctorSlot(
            slotId = slotId,
            userId = user.id,
            userName = user.fullName,
            userPhone = user.phone,
            note = patientNote.trim()
        )
        if (count == 0) return Result.failure(IllegalStateException("این ساعت قبلاً رزرو شده است."))
        return Result.success(Unit)
    }

    // --- In-App Buyer-Seller Chat ---
    suspend fun sendChatMessage(
        listing: ListingEntity,
        body: String
    ): Result<Unit> {
        val uid = prefs.sessionFlow.first().userId
            ?: return Result.failure(IllegalStateException("برای ارسال پیام ابتدا وارد شوید."))
        val user = dao.getUserById(uid) ?: return Result.failure(IllegalStateException("کاربر یافت نشد."))
        val cleanBody = body.trim()
        if (cleanBody.isEmpty()) return Result.failure(IllegalArgumentException("متن پیام خالی است."))

        val buyerId = if (user.id == listing.userId) 0L else user.id
        val threadKey = "listing_${listing.id}_buyer_${if (buyerId == 0L) user.id else buyerId}"
        dao.insertChatMessage(
            ChatMessageEntity(
                threadKey = threadKey,
                listingId = listing.id,
                listingTitle = listing.title,
                sellerUserId = listing.userId,
                sellerName = listing.sellerName,
                sellerPhone = listing.sellerPhone,
                buyerUserId = if (buyerId == 0L) user.id else buyerId,
                buyerName = if (user.id == listing.userId) "خریدار" else user.fullName,
                senderUserId = user.id,
                senderName = user.fullName,
                body = cleanBody
            )
        )
        return Result.success(Unit)
    }

    suspend fun replyInThread(existingMessage: ChatMessageEntity, body: String): Result<Unit> {
        val uid = prefs.sessionFlow.first().userId
            ?: return Result.failure(IllegalStateException("ابتدا وارد شوید."))
        val user = dao.getUserById(uid) ?: return Result.failure(IllegalStateException("کاربر یافت نشد."))
        val cleanBody = body.trim()
        if (cleanBody.isEmpty()) return Result.failure(IllegalArgumentException("متن پیام خالی است."))

        dao.insertChatMessage(
            ChatMessageEntity(
                threadKey = existingMessage.threadKey,
                listingId = existingMessage.listingId,
                listingTitle = existingMessage.listingTitle,
                sellerUserId = existingMessage.sellerUserId,
                sellerName = existingMessage.sellerName,
                sellerPhone = existingMessage.sellerPhone,
                buyerUserId = existingMessage.buyerUserId,
                buyerName = existingMessage.buyerName,
                senderUserId = user.id,
                senderName = user.fullName,
                body = cleanBody
            )
        )
        return Result.success(Unit)
    }
}

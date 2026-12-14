package com.example.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppConfigEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.DoctorEntity
import com.example.data.local.DoctorSlotEntity
import com.example.data.local.DriverEntity
import com.example.data.local.ListingEntity
import com.example.data.local.TransportRequestEntity
import com.example.data.local.UserEntity
import com.example.data.preferences.SessionState
import com.example.data.repository.HamyarRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HamyarUiState(
    val config: AppConfigEntity = AppConfigEntity(),
    val session: SessionState = SessionState(),
    val currentUser: UserEntity? = null,
    val myDriverProfile: DriverEntity? = null,
    val myDoctorProfile: DoctorEntity? = null,
    val searchQuery: String = "",
    val selectedVillage: String? = null,
    val selectedCategory: String? = null,
    val allListings: List<ListingEntity> = emptyList(),
    val filteredListings: List<ListingEntity> = emptyList(),
    val drivers: List<DriverEntity> = emptyList(),
    val transportRequests: List<TransportRequestEntity> = emptyList(),
    val doctors: List<DoctorEntity> = emptyList(),
    val doctorSlots: List<DoctorSlotEntity> = emptyList(),
    val userMessages: List<ChatMessageEntity> = emptyList(),
    val snackbarMessage: String? = null,
    val isBusy: Boolean = false
) {
    val villages: List<String>
        get() = config.villagesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }

    val categories: List<String>
        get() = config.categoriesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
}

@OptIn(ExperimentalCoroutinesApi::class)
class HamyarViewModel(
    private val repository: HamyarRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedVillage = MutableStateFlow<String?>(null)
    private val selectedCategory = MutableStateFlow<String?>(null)
    private val snackbarMessage = MutableStateFlow<String?>(null)
    private val isBusy = MutableStateFlow(false)

    private val currentUserFlow = repository.sessionFlow.flatMapLatest { session ->
        val uid = session.userId
        if (uid == null) flowOf(null) else repository.observeUser(uid)
    }

    private val myDriverFlow = repository.sessionFlow.flatMapLatest { session ->
        val uid = session.userId
        if (uid == null) flowOf(null) else repository.observeDriverForUser(uid)
    }

    private val myDoctorFlow = repository.sessionFlow.flatMapLatest { session ->
        val uid = session.userId
        if (uid == null) flowOf(null) else repository.observeDoctorForUser(uid)
    }

    private val userMessagesFlow = repository.sessionFlow.flatMapLatest { session ->
        val uid = session.userId
        if (uid == null) flowOf(emptyList()) else repository.observeMessagesForUser(uid)
    }

    private val filtersFlow = combine(
        searchQuery,
        selectedVillage,
        selectedCategory,
        snackbarMessage,
        isBusy
    ) { q, v, c, snack, busy ->
        FilterBundle(q, v, c, snack, busy)
    }

    private val userBundleFlow = combine(
        repository.configFlow,
        repository.sessionFlow,
        currentUserFlow,
        myDriverFlow,
        myDoctorFlow
    ) { cfg, sess, user, drv, doc ->
        UserBundle(cfg, sess, user, drv, doc)
    }

    private val dataBundleFlow = combine(
        repository.listingsFlow,
        repository.driversFlow,
        repository.transportRequestsFlow,
        repository.doctorsFlow,
        repository.doctorSlotsFlow
    ) { listings, drivers, requests, doctors, slots ->
        DataBundle(listings, drivers, requests, doctors, slots)
    }

    val uiState: StateFlow<HamyarUiState> = combine(
        userBundleFlow,
        dataBundleFlow,
        userMessagesFlow,
        filtersFlow
    ) { u, d, msgs, f ->
        val filtered = d.listings.filter { item ->
            val matchesQuery = f.query.isBlank() ||
                item.title.contains(f.query, ignoreCase = true) ||
                item.description.contains(f.query, ignoreCase = true)
            val matchesVillage = f.village == null || item.village == f.village
            val matchesCategory = f.category == null || item.categoryName == f.category
            matchesQuery && matchesVillage && matchesCategory
        }
        HamyarUiState(
            config = u.config,
            session = u.session,
            currentUser = u.user,
            myDriverProfile = u.driver,
            myDoctorProfile = u.doctor,
            searchQuery = f.query,
            selectedVillage = f.village,
            selectedCategory = f.category,
            allListings = d.listings,
            filteredListings = filtered,
            drivers = d.drivers,
            transportRequests = d.requests,
            doctors = d.doctors,
            doctorSlots = d.slots,
            userMessages = msgs,
            snackbarMessage = f.snack,
            isBusy = f.busy
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = HamyarUiState()
    )

    fun updateSearch(query: String) { searchQuery.value = query }
    fun selectVillage(village: String?) { selectedVillage.value = village }
    fun selectCategory(category: String?) { selectedCategory.value = category }
    fun clearSnackbar() { snackbarMessage.value = null }

    fun setLargeTextMode(enabled: Boolean) {
        viewModelScope.launch { repository.setLargeTextMode(enabled) }
    }

    fun saveServerUrl(url: String) {
        runAction {
            val res = repository.saveAndSyncServerUrl(url)
            snackbarMessage.value = res.fold(
                onSuccess = { it },
                onFailure = { it.message ?: "خطا در ذخیره آدرس سرور" }
            )
        }
    }

    fun register(fullName: String, phone: String, password: String, onSuccess: () -> Unit) {
        runAction {
            val res = repository.register(fullName, phone, password)
            res.fold(
                onSuccess = {
                    snackbarMessage.value = "خوش آمدید ${it.fullName}!"
                    onSuccess()
                },
                onFailure = { snackbarMessage.value = it.message ?: "خطا در ثبت‌نام" }
            )
        }
    }

    fun login(phone: String, password: String, onSuccess: () -> Unit) {
        runAction {
            val res = repository.login(phone, password)
            res.fold(
                onSuccess = {
                    snackbarMessage.value = "ورود موفقیت‌آمیز بود."
                    onSuccess()
                },
                onFailure = { snackbarMessage.value = it.message ?: "خطا در ورود" }
            )
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            snackbarMessage.value = "از حساب خود خارج شدید."
        }
    }

    fun deleteAccount(onDone: () -> Unit) {
        runAction {
            val res = repository.deleteAccount()
            res.fold(
                onSuccess = {
                    snackbarMessage.value = "حساب کاربری و تمام داده‌های شما برای همیشه حذف شد."
                    onDone()
                },
                onFailure = { snackbarMessage.value = it.message ?: "خطا در حذف حساب" }
            )
        }
    }

    fun createListing(
        title: String,
        description: String,
        priceText: String,
        village: String,
        categoryName: String,
        photoUri: Uri?,
        onSuccess: () -> Unit
    ) {
        runAction {
            val res = repository.createListing(title, description, priceText, village, categoryName, photoUri)
            res.fold(
                onSuccess = {
                    snackbarMessage.value = if (uiState.value.session.serverHttpsUrl.isNotBlank()) {
                        "آگهی ثبت شد و پس از تأیید مدیر نمایش داده می‌شود."
                    } else {
                        "آگهی شما با موفقیت ثبت شد."
                    }
                    onSuccess()
                },
                onFailure = { snackbarMessage.value = it.message ?: "خطا در ثبت آگهی" }
            )
        }
    }

    fun deleteListing(listingId: Long, onSuccess: () -> Unit = {}) {
        runAction {
            val res = repository.deleteListing(listingId)
            res.fold(
                onSuccess = {
                    snackbarMessage.value = "آگهی حذف شد."
                    onSuccess()
                },
                onFailure = { snackbarMessage.value = it.message ?: "خطا در حذف آگهی" }
            )
        }
    }

    fun registerDriver(
        vehicleType: String,
        villages: List<String>,
        facePhotoUri: Uri?,
        licensePhotoUri: Uri?,
        onSuccess: () -> Unit
    ) {
        runAction {
            val res = repository.registerDriver(vehicleType, villages, facePhotoUri, licensePhotoUri)
            res.fold(
                onSuccess = {
                    snackbarMessage.value = "درخواست رانندگی و گواهینامه محرمانه ثبت شد و در انتظار تأیید مدیر است."
                    onSuccess()
                },
                onFailure = { snackbarMessage.value = it.message ?: "خطا در ثبت‌نام راننده" }
            )
        }
    }

    fun createTransportRequest(
        origin: String,
        destination: String,
        cargoType: String,
        vehicleType: String,
        scheduledTime: String,
        notes: String,
        onSuccess: () -> Unit
    ) {
        runAction {
            val res = repository.createTransportRequest(origin, destination, cargoType, vehicleType, scheduledTime, notes)
            res.fold(
                onSuccess = {
                    snackbarMessage.value = "درخواست حمل‌ونقل ثبت شد و برای راننده‌ها ارسال گردید."
                    onSuccess()
                },
                onFailure = { snackbarMessage.value = it.message ?: "خطا در ثبت درخواست" }
            )
        }
    }

    fun acceptTransportRequest(requestId: Long) {
        runAction {
            val res = repository.acceptTransportRequest(requestId)
            res.fold(
                onSuccess = { snackbarMessage.value = "درخواست قبول شد! اکنون می‌توانید با متقاضی تماس بگیرید." },
                onFailure = { snackbarMessage.value = it.message ?: "امکان قبول درخواست نبود" }
            )
        }
    }

    fun registerDoctor(
        specialty: String,
        village: String,
        clinicAddress: String,
        medicalCode: String,
        workingDays: String,
        onSuccess: () -> Unit
    ) {
        runAction {
            val res = repository.registerDoctor(specialty, village, clinicAddress, medicalCode, workingDays)
            res.fold(
                onSuccess = {
                    snackbarMessage.value = if (uiState.value.session.serverHttpsUrl.isNotBlank()) {
                        "اطلاعات پزشک ثبت شد و پس از تأیید مدیر فعال می‌شود."
                    } else {
                        "پروفایل پزشک ثبت شد. اکنون می‌توانید ساعت‌های نوبت را اضافه کنید."
                    }
                    onSuccess()
                },
                onFailure = { snackbarMessage.value = it.message ?: "خطا در ثبت‌نام پزشک" }
            )
        }
    }

    fun addDoctorSlot(doctorId: Long, dayLabel: String, timeLabel: String) {
        runAction {
            val res = repository.addDoctorSlot(doctorId, dayLabel, timeLabel)
            res.fold(
                onSuccess = { snackbarMessage.value = "ساعت نوبت اضافه شد." },
                onFailure = { snackbarMessage.value = it.message ?: "خطا در افزودن ساعت" }
            )
        }
    }

    fun bookDoctorSlot(slotId: Long, patientNote: String, onSuccess: () -> Unit) {
        runAction {
            val res = repository.bookDoctorSlot(slotId, patientNote)
            res.fold(
                onSuccess = {
                    snackbarMessage.value = "نوبت شما با موفقیت رزرو شد."
                    onSuccess()
                },
                onFailure = { snackbarMessage.value = it.message ?: "خطا در رزرو نوبت" }
            )
        }
    }

    fun sendChatMessage(listing: ListingEntity, body: String, onSuccess: () -> Unit = {}) {
        runAction {
            val res = repository.sendChatMessage(listing, body)
            res.fold(
                onSuccess = { onSuccess() },
                onFailure = { snackbarMessage.value = it.message ?: "خطا در ارسال پیام" }
            )
        }
    }

    fun replyInThread(sampleMessage: ChatMessageEntity, body: String, onSuccess: () -> Unit = {}) {
        runAction {
            val res = repository.replyInThread(sampleMessage, body)
            res.fold(
                onSuccess = { onSuccess() },
                onFailure = { snackbarMessage.value = it.message ?: "خطا در ارسال پیام" }
            )
        }
    }

    private fun runAction(block: suspend () -> Unit) {
        viewModelScope.launch {
            isBusy.value = true
            try {
                block()
            } finally {
                isBusy.value = false
            }
        }
    }

    private data class FilterBundle(
        val query: String,
        val village: String?,
        val category: String?,
        val snack: String?,
        val busy: Boolean
    )

    private data class UserBundle(
        val config: AppConfigEntity,
        val session: SessionState,
        val user: UserEntity?,
        val driver: DriverEntity?,
        val doctor: DoctorEntity?
    )

    private data class DataBundle(
        val listings: List<ListingEntity>,
        val drivers: List<DriverEntity>,
        val requests: List<TransportRequestEntity>,
        val doctors: List<DoctorEntity>,
        val slots: List<DoctorSlotEntity>
    )

    class Factory(private val repository: HamyarRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HamyarViewModel(repository) as T
        }
    }
}

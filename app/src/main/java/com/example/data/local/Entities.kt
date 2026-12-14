package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

object ApprovalStatus {
    const val PENDING = "PENDING"
    const val APPROVED = "APPROVED"
    const val REJECTED = "REJECTED"
}

object VehicleType {
    const val MOTOR = "MOTOR"
    const val CAR = "CAR"
    const val PICKUP = "PICKUP"

    fun labelFa(type: String): String = when (type) {
        MOTOR -> "موتورسیکلت"
        CAR -> "خودرو سواری"
        PICKUP -> "وانت / باربری"
        else -> "وسیله نقلیه"
    }
}

object TransportStatus {
    const val OPEN = "OPEN"
    const val ACCEPTED = "ACCEPTED"
    const val COMPLETED = "COMPLETED"
}

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val remoteId: Long? = null,
    val fullName: String,
    val phone: String,
    val passwordHash: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "listings")
data class ListingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val remoteId: Long? = null,
    val userId: Long,
    val sellerName: String,
    val sellerPhone: String,
    val title: String,
    val description: String,
    val priceToman: Long?, // null means توافقی
    val village: String,
    val categoryName: String,
    val photoUri: String? = null,
    val status: String = ApprovalStatus.PENDING,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "drivers")
data class DriverEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val remoteId: Long? = null,
    val userId: Long,
    val fullName: String,
    val phone: String,
    val vehicleType: String,
    val villagesCsv: String,
    val facePhotoUri: String? = null,
    /** Private document reference only sent over HTTPS to admin; NEVER displayed in public UI. */
    val licenseSubmitted: Boolean = false,
    val status: String = ApprovalStatus.PENDING,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "transport_requests")
data class TransportRequestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val remoteId: Long? = null,
    val requesterId: Long,
    val requesterName: String,
    val requesterPhone: String,
    val origin: String,
    val destination: String,
    val cargoType: String,
    val vehicleType: String,
    val scheduledTime: String,
    val notes: String = "",
    val status: String = TransportStatus.OPEN,
    val acceptedDriverUserId: Long? = null,
    val acceptedDriverName: String? = null,
    val acceptedDriverPhone: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "doctors")
data class DoctorEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val remoteId: Long? = null,
    val userId: Long,
    val fullName: String,
    val specialty: String,
    val village: String,
    val clinicAddress: String,
    val phone: String,
    val medicalCode: String,
    val workingDays: String,
    val status: String = ApprovalStatus.PENDING,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "doctor_slots")
data class DoctorSlotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val remoteId: Long? = null,
    val doctorId: Long,
    val dayLabel: String,
    val timeLabel: String,
    val booked: Boolean = false,
    val bookedByUserId: Long? = null,
    val bookedByName: String? = null,
    val bookedByPhone: String? = null,
    val patientNote: String? = null
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val remoteId: Long? = null,
    val threadKey: String,
    val listingId: Long,
    val listingTitle: String,
    val sellerUserId: Long,
    val sellerName: String,
    val sellerPhone: String,
    val buyerUserId: Long,
    val buyerName: String,
    val senderUserId: Long,
    val senderName: String,
    val body: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_config")
data class AppConfigEntity(
    @PrimaryKey val id: Int = 1,
    val appName: String = "همیار روستا",
    val welcomeSubtitle: String = "نیازمندی‌ها، حمل‌ونقل و نوبت پزشک روستاهای همجوار",
    val primaryHex: String = "#B84A27",
    val villagesCsv: String = "روستای بالا,روستای پایین,چشمه‌سار,باغستان,گندم‌زار",
    val categoriesCsv: String = "کشاورزی و دامداری,گوشت و خوراکی,مغازه‌ها,تعمیرات و ساختمان,پزشک و سلامت,حمل‌ونقل"
)

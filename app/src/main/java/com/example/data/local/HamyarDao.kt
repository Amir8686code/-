package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface HamyarDao {
    // --- App Config ---
    @Query("SELECT * FROM app_config WHERE id = 1")
    fun observeConfig(): Flow<AppConfigEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConfig(config: AppConfigEntity)

    // --- Users ---
    @Query("SELECT * FROM users WHERE phone = :phone LIMIT 1")
    suspend fun findUserByPhone(phone: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    fun observeUserById(id: Long): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: Long): UserEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity): Long

    @Query("DELETE FROM users WHERE id = :userId")
    suspend fun deleteUserById(userId: Long)

    // --- Listings ---
    @Query("SELECT * FROM listings ORDER BY createdAt DESC")
    fun observeAllListings(): Flow<List<ListingEntity>>

    @Query("SELECT * FROM listings WHERE id = :id LIMIT 1")
    fun observeListingById(id: Long): Flow<ListingEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertListing(listing: ListingEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertListings(listings: List<ListingEntity>)

    @Query("DELETE FROM listings WHERE id = :id AND userId = :userId")
    suspend fun deleteListing(id: Long, userId: Long)

    @Query("DELETE FROM listings WHERE userId = :userId")
    suspend fun deleteListingsByUser(userId: Long)

    // --- Drivers ---
    @Query("SELECT * FROM drivers ORDER BY createdAt DESC")
    fun observeAllDrivers(): Flow<List<DriverEntity>>

    @Query("SELECT * FROM drivers WHERE userId = :userId LIMIT 1")
    fun observeDriverForUser(userId: Long): Flow<DriverEntity?>

    @Query("SELECT * FROM drivers WHERE userId = :userId LIMIT 1")
    suspend fun getDriverForUser(userId: Long): DriverEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDriver(driver: DriverEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDrivers(drivers: List<DriverEntity>)

    @Query("DELETE FROM drivers WHERE userId = :userId")
    suspend fun deleteDriversByUser(userId: Long)

    // --- Transport Requests ---
    @Query("SELECT * FROM transport_requests ORDER BY createdAt DESC")
    fun observeTransportRequests(): Flow<List<TransportRequestEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransportRequest(request: TransportRequestEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransportRequests(requests: List<TransportRequestEntity>)

    @Query(
        """
        UPDATE transport_requests
        SET status = :status,
            acceptedDriverUserId = :driverUserId,
            acceptedDriverName = :driverName,
            acceptedDriverPhone = :driverPhone
        WHERE id = :requestId AND status = 'OPEN'
        """
    )
    suspend fun acceptTransportRequest(
        requestId: Long,
        status: String = TransportStatus.ACCEPTED,
        driverUserId: Long,
        driverName: String,
        driverPhone: String
    ): Int

    @Query("UPDATE transport_requests SET status = 'COMPLETED' WHERE id = :requestId")
    suspend fun completeTransportRequest(requestId: Long)

    @Query("DELETE FROM transport_requests WHERE requesterId = :userId")
    suspend fun deleteTransportRequestsByUser(userId: Long)

    // --- Doctors & Slots ---
    @Query("SELECT * FROM doctors ORDER BY createdAt DESC")
    fun observeAllDoctors(): Flow<List<DoctorEntity>>

    @Query("SELECT * FROM doctors WHERE userId = :userId LIMIT 1")
    fun observeDoctorForUser(userId: Long): Flow<DoctorEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDoctor(doctor: DoctorEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDoctors(doctors: List<DoctorEntity>)

    @Query("DELETE FROM doctors WHERE userId = :userId")
    suspend fun deleteDoctorsByUser(userId: Long)

    @Query("SELECT * FROM doctor_slots ORDER BY id ASC")
    fun observeAllDoctorSlots(): Flow<List<DoctorSlotEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSlot(slot: DoctorSlotEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSlots(slots: List<DoctorSlotEntity>)

    @Query(
        """
        UPDATE doctor_slots
        SET booked = 1,
            bookedByUserId = :userId,
            bookedByName = :userName,
            bookedByPhone = :userPhone,
            patientNote = :note
        WHERE id = :slotId AND booked = 0
        """
    )
    suspend fun bookDoctorSlot(
        slotId: Long,
        userId: Long,
        userName: String,
        userPhone: String,
        note: String
    ): Int

    @Query("DELETE FROM doctor_slots WHERE id = :slotId AND booked = 0")
    suspend fun deleteUnbookedSlot(slotId: Long)

    // --- Chat Messages ---
    @Query("SELECT * FROM chat_messages WHERE sellerUserId = :userId OR buyerUserId = :userId ORDER BY createdAt ASC")
    fun observeMessagesForUser(userId: Long): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE threadKey = :threadKey ORDER BY createdAt ASC")
    fun observeThreadMessages(threadKey: String): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessage(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages WHERE sellerUserId = :userId OR buyerUserId = :userId")
    suspend fun deleteMessagesForUser(userId: Long)

    // --- Full Account Deletion (Privacy & Market Compliance) ---
    @Transaction
    suspend fun deleteUserAccountAndData(userId: Long) {
        deleteListingsByUser(userId)
        deleteDriversByUser(userId)
        deleteTransportRequestsByUser(userId)
        deleteDoctorsByUser(userId)
        deleteMessagesForUser(userId)
        deleteUserById(userId)
    }
}

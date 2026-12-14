package com.example.data.remote

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.ConnectionSpec
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class RemoteConfigDto(
    val app_name: String = "همیار روستا",
    val welcome_subtitle: String = "نیازمندی‌ها، حمل‌ونقل و نوبت پزشک روستاهای همجوار",
    val primary_color: String = "#B84A27",
    val villages: List<String> = emptyList(),
    val categories: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AuthRequestDto(
    val full_name: String? = null,
    val phone: String,
    val password: String
)

@JsonClass(generateAdapter = true)
data class AuthResponseDto(
    val ok: Boolean = false,
    val token: String? = null,
    val user_id: Long? = null,
    val full_name: String? = null,
    val phone: String? = null,
    val message: String? = null
)

@JsonClass(generateAdapter = true)
data class RemoteListingDto(
    val id: Long = 0,
    val user_id: Long = 0,
    val seller_name: String = "",
    val seller_phone: String = "",
    val title: String = "",
    val description: String = "",
    val price_toman: Long? = null,
    val village: String = "",
    val category_name: String = "",
    val photo_url: String? = null,
    val status: String = "PENDING"
)

@JsonClass(generateAdapter = true)
data class CreateListingDto(
    val title: String,
    val description: String,
    val price_toman: Long?,
    val village: String,
    val category_name: String,
    val photo_base64: String? = null
)

@JsonClass(generateAdapter = true)
data class RemoteDriverDto(
    val id: Long = 0,
    val user_id: Long = 0,
    val full_name: String = "",
    val phone: String = "",
    val vehicle_type: String = "CAR",
    val villages: String = "",
    val face_photo_url: String? = null,
    val status: String = "APPROVED"
)

@JsonClass(generateAdapter = true)
data class RegisterDriverDto(
    val vehicle_type: String,
    val villages: String,
    val face_photo_base64: String?,
    val license_photo_base64: String?
)

@JsonClass(generateAdapter = true)
data class RemoteTransportRequestDto(
    val id: Long = 0,
    val requester_id: Long = 0,
    val requester_name: String = "",
    val requester_phone: String = "",
    val origin: String = "",
    val destination: String = "",
    val cargo_type: String = "",
    val vehicle_type: String = "CAR",
    val scheduled_time: String = "",
    val notes: String = "",
    val status: String = "OPEN",
    val accepted_driver_user_id: Long? = null,
    val accepted_driver_name: String? = null,
    val accepted_driver_phone: String? = null
)

@JsonClass(generateAdapter = true)
data class CreateTransportRequestDto(
    val origin: String,
    val destination: String,
    val cargo_type: String,
    val vehicle_type: String,
    val scheduled_time: String,
    val notes: String
)

@JsonClass(generateAdapter = true)
data class RemoteDoctorSlotDto(
    val id: Long = 0,
    val doctor_id: Long = 0,
    val day_label: String = "",
    val time_label: String = "",
    val booked: Boolean = false
)

@JsonClass(generateAdapter = true)
data class RemoteDoctorDto(
    val id: Long = 0,
    val user_id: Long = 0,
    val full_name: String = "",
    val specialty: String = "",
    val village: String = "",
    val clinic_address: String = "",
    val phone: String = "",
    val medical_code: String = "",
    val working_days: String = "",
    val status: String = "APPROVED",
    val slots: List<RemoteDoctorSlotDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class RegisterDoctorDto(
    val specialty: String,
    val village: String,
    val clinic_address: String,
    val medical_code: String,
    val working_days: String
)

@JsonClass(generateAdapter = true)
data class BookSlotDto(
    val slot_id: Long,
    val patient_note: String
)

@JsonClass(generateAdapter = true)
data class GenericOkDto(
    val ok: Boolean = false,
    val id: Long? = null,
    val message: String? = null
)

/**
 * HTTPS-only Retrofit client matching /backend_host/api/index.php on the user's PHP/MySQL host.
 */
interface HamyarApiService {
    @GET("api/index.php")
    suspend fun getConfig(@Query("route") route: String = "config"): RemoteConfigDto

    @POST("api/index.php?route=auth/register")
    suspend fun register(@Body body: AuthRequestDto): AuthResponseDto

    @POST("api/index.php?route=auth/login")
    suspend fun login(@Body body: AuthRequestDto): AuthResponseDto

    @DELETE("api/index.php?route=auth/account")
    suspend fun deleteAccount(@Header("Authorization") bearer: String): GenericOkDto

    @GET("api/index.php?route=listings")
    suspend fun getListings(): List<RemoteListingDto>

    @POST("api/index.php?route=listings")
    suspend fun createListing(
        @Header("Authorization") bearer: String,
        @Body body: CreateListingDto
    ): GenericOkDto

    @GET("api/index.php?route=drivers")
    suspend fun getApprovedDrivers(): List<RemoteDriverDto>

    @POST("api/index.php?route=drivers/register")
    suspend fun registerDriver(
        @Header("Authorization") bearer: String,
        @Body body: RegisterDriverDto
    ): GenericOkDto

    @GET("api/index.php?route=transport/requests")
    suspend fun getTransportRequests(@Header("Authorization") bearer: String): List<RemoteTransportRequestDto>

    @POST("api/index.php?route=transport/requests")
    suspend fun createTransportRequest(
        @Header("Authorization") bearer: String,
        @Body body: CreateTransportRequestDto
    ): GenericOkDto

    @POST("api/index.php?route=transport/accept")
    suspend fun acceptTransportRequest(
        @Header("Authorization") bearer: String,
        @Query("id") requestId: Long
    ): GenericOkDto

    @GET("api/index.php?route=doctors")
    suspend fun getDoctors(): List<RemoteDoctorDto>

    @POST("api/index.php?route=doctors/register")
    suspend fun registerDoctor(
        @Header("Authorization") bearer: String,
        @Body body: RegisterDoctorDto
    ): GenericOkDto

    @POST("api/index.php?route=appointments")
    suspend fun bookAppointment(
        @Header("Authorization") bearer: String,
        @Body body: BookSlotDto
    ): GenericOkDto
}

object HamyarApiFactory {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    fun create(httpsBaseUrl: String): HamyarApiService {
        val normalized = httpsBaseUrl.trim().trimEnd('/') + "/"
        require(normalized.startsWith("https://", ignoreCase = true)) {
            "فقط آدرس امن HTTPS مجاز است."
        }
        val client = OkHttpClient.Builder()
            .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS, ConnectionSpec.COMPATIBLE_TLS))
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()

        return Retrofit.Builder()
            .baseUrl(normalized)
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(HamyarApiService::class.java)
    }
}

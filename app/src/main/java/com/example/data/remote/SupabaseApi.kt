package com.example.data.remote

import com.example.BuildConfig
import com.example.data.model.Announcement
import com.example.data.model.AudioFile
import com.example.data.model.ChoirEvent
import com.example.data.model.Invitation
import com.example.data.model.LiturgicalCalendarEntry
import com.example.data.model.LiturgicalReading
import com.example.data.model.Partition
import com.example.data.model.Profile
import com.example.data.model.RoleRecord
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class SupabaseSignInRequest(
    val email: String,
    val password: String
)

@JsonClass(generateAdapter = true)
data class SupabaseSignUpRequest(
    val email: String,
    val password: String,
    val data: Map<String, String> = emptyMap()
)

@JsonClass(generateAdapter = true)
data class SupabaseRecoverRequest(
    val email: String
)

@JsonClass(generateAdapter = true)
data class SupabaseAuthUser(
    val id: String = "",
    val email: String? = null
)

@JsonClass(generateAdapter = true)
data class SupabaseAuthResponse(
    @Json(name = "access_token") val accessToken: String? = null,
    @Json(name = "refresh_token") val refreshToken: String? = null,
    val user: SupabaseAuthUser? = null
)

@JsonClass(generateAdapter = true)
data class VerifyInvitationRequest(
    @Json(name = "p_email") val email: String,
    @Json(name = "p_code") val code: String
)

@JsonClass(generateAdapter = true)
data class VerifyInvitationResult(
    val id: String = "",
    @Json(name = "role_code") val roleCode: String = "choriste",
    @Json(name = "voice_part") val voicePart: String = "Soprano"
)

@JsonClass(generateAdapter = true)
data class SignedUrlRequest(
    val expiresIn: Int = 3600
)

@JsonClass(generateAdapter = true)
data class SignedUrlResponse(
    val signedURL: String = ""
)

@JsonClass(generateAdapter = true)
data class ProfilePatchRequest(
    @Json(name = "role_code") val roleCode: String? = null,
    @Json(name = "is_suspended") val isSuspended: Boolean? = null
)

@JsonClass(generateAdapter = true)
data class AnnouncementPatchRequest(
    val title: String,
    val content: String,
    val category: String,
    @Json(name = "is_pinned") val isPinned: Boolean
)

@JsonClass(generateAdapter = true)
data class CreateInvitationBody(
    val email: String,
    @Json(name = "invite_code") val inviteCode: String,
    @Json(name = "role_code") val roleCode: String,
    @Json(name = "voice_part") val voicePart: String,
    @Json(name = "invited_by") val invitedBy: String?,
    val note: String
)

@JsonClass(generateAdapter = true)
data class CreatePartitionBody(
    val title: String,
    val composer: String,
    @Json(name = "liturgical_season") val liturgicalSeason: String,
    @Json(name = "liturgical_usage") val liturgicalUsage: String,
    @Json(name = "voice_parts") val voiceParts: String,
    @Json(name = "key_signature") val keySignature: String,
    @Json(name = "lyrics_excerpt") val lyricsExcerpt: String,
    @Json(name = "pdf_storage_path") val pdfStoragePath: String?,
    @Json(name = "pdf_file_name") val pdfFileName: String?,
    @Json(name = "created_by") val createdBy: String?
)

@JsonClass(generateAdapter = true)
data class CreateAudioBody(
    @Json(name = "partition_id") val partitionId: String,
    val title: String,
    @Json(name = "voice_part") val voicePart: String,
    @Json(name = "duration_seconds") val durationSeconds: Int,
    @Json(name = "storage_path") val storagePath: String,
    @Json(name = "uploaded_by") val uploadedBy: String?
)

@JsonClass(generateAdapter = true)
data class CreateCalendarBody(
    @Json(name = "celebration_date") val celebrationDate: String,
    @Json(name = "liturgical_season") val liturgicalSeason: String,
    @Json(name = "liturgical_color") val liturgicalColor: String,
    @Json(name = "celebration_title") val celebrationTitle: String,
    @Json(name = "sunday_cycle") val sundayCycle: String,
    val notes: String
)

@JsonClass(generateAdapter = true)
data class CreateReadingBody(
    @Json(name = "calendar_id") val calendarId: String?,
    @Json(name = "celebration_date") val celebrationDate: String,
    @Json(name = "celebration_title") val celebrationTitle: String,
    @Json(name = "first_reading_ref") val firstReadingRef: String,
    @Json(name = "first_reading_text") val firstReadingText: String,
    @Json(name = "psalm_ref") val psalmRef: String,
    @Json(name = "psalm_refrain") val psalmRefrain: String,
    @Json(name = "psalm_text") val psalmText: String,
    @Json(name = "second_reading_ref") val secondReadingRef: String,
    @Json(name = "second_reading_text") val secondReadingText: String,
    @Json(name = "gospel_ref") val gospelRef: String,
    @Json(name = "gospel_text") val gospelText: String,
    @Json(name = "document_storage_path") val documentStoragePath: String?,
    @Json(name = "published_by") val publishedBy: String?
)

@JsonClass(generateAdapter = true)
data class CreateEventBody(
    val title: String,
    @Json(name = "event_type") val eventType: String,
    @Json(name = "event_datetime") val eventDatetime: String,
    val location: String,
    @Json(name = "dress_code") val dressCode: String,
    val description: String,
    @Json(name = "created_by") val createdBy: String?
)

@JsonClass(generateAdapter = true)
data class CreateAnnouncementBody(
    val title: String,
    val content: String,
    val category: String,
    @Json(name = "is_pinned") val isPinned: Boolean,
    @Json(name = "image_storage_path") val imageStoragePath: String?,
    @Json(name = "author_id") val authorId: String?
)

interface SupabaseService {

    // --- AUTH ---
    @POST("auth/v1/token?grant_type=password")
    suspend fun signInWithPassword(@Body request: SupabaseSignInRequest): Response<SupabaseAuthResponse>

    @POST("auth/v1/signup")
    suspend fun signUp(@Body request: SupabaseSignUpRequest): Response<SupabaseAuthResponse>

    @POST("auth/v1/recover")
    suspend fun recoverPassword(@Body request: SupabaseRecoverRequest): Response<Unit>

    @POST("auth/v1/logout")
    suspend fun signOut(@Header("Authorization") bearer: String): Response<Unit>

    // --- RPC ---
    @POST("rest/v1/rpc/verify_invitation")
    suspend fun verifyInvitation(@Body body: VerifyInvitationRequest): Response<List<VerifyInvitationResult>>

    // --- TABLES ---
    @GET("rest/v1/roles?select=*&order=code.asc")
    suspend fun getRoles(@Header("Authorization") bearer: String): Response<List<RoleRecord>>

    @GET("rest/v1/profiles?select=*&order=joined_at.asc")
    suspend fun getProfiles(@Header("Authorization") bearer: String): Response<List<Profile>>

    @PATCH("rest/v1/profiles")
    @Headers("Prefer: return=representation")
    suspend fun updateProfile(
        @Header("Authorization") bearer: String,
        @Query("id") idFilter: String,
        @Body patch: ProfilePatchRequest
    ): Response<List<Profile>>

    @GET("rest/v1/invitations?select=*&order=created_at.desc")
    suspend fun getInvitations(@Header("Authorization") bearer: String): Response<List<Invitation>>

    @POST("rest/v1/invitations")
    @Headers("Prefer: return=representation")
    suspend fun createInvitation(
        @Header("Authorization") bearer: String,
        @Body body: CreateInvitationBody
    ): Response<List<Invitation>>

    @GET("rest/v1/partitions?select=*&order=created_at.desc")
    suspend fun getPartitions(@Header("Authorization") bearer: String): Response<List<Partition>>

    @POST("rest/v1/partitions")
    @Headers("Prefer: return=representation")
    suspend fun createPartition(
        @Header("Authorization") bearer: String,
        @Body body: CreatePartitionBody
    ): Response<List<Partition>>

    @GET("rest/v1/audio_files?select=*&order=created_at.asc")
    suspend fun getAudioFiles(@Header("Authorization") bearer: String): Response<List<AudioFile>>

    @POST("rest/v1/audio_files")
    @Headers("Prefer: return=representation")
    suspend fun createAudioFile(
        @Header("Authorization") bearer: String,
        @Body body: CreateAudioBody
    ): Response<List<AudioFile>>

    @GET("rest/v1/liturgical_calendar?select=*&order=celebration_date.asc")
    suspend fun getCalendar(@Header("Authorization") bearer: String): Response<List<LiturgicalCalendarEntry>>

    @POST("rest/v1/liturgical_calendar")
    @Headers("Prefer: return=representation,resolution=merge-duplicates")
    suspend fun upsertCalendar(
        @Header("Authorization") bearer: String,
        @Body body: CreateCalendarBody
    ): Response<List<LiturgicalCalendarEntry>>

    @GET("rest/v1/liturgical_readings?select=*&order=celebration_date.asc")
    suspend fun getReadings(@Header("Authorization") bearer: String): Response<List<LiturgicalReading>>

    @POST("rest/v1/liturgical_readings")
    @Headers("Prefer: return=representation")
    suspend fun createReading(
        @Header("Authorization") bearer: String,
        @Body body: CreateReadingBody
    ): Response<List<LiturgicalReading>>

    @GET("rest/v1/choir_events?select=*&order=event_datetime.asc")
    suspend fun getEvents(@Header("Authorization") bearer: String): Response<List<ChoirEvent>>

    @POST("rest/v1/choir_events")
    @Headers("Prefer: return=representation")
    suspend fun createEvent(
        @Header("Authorization") bearer: String,
        @Body body: CreateEventBody
    ): Response<List<ChoirEvent>>

    @GET("rest/v1/announcements?select=*&order=is_pinned.desc,created_at.desc")
    suspend fun getAnnouncements(@Header("Authorization") bearer: String): Response<List<Announcement>>

    @POST("rest/v1/announcements")
    @Headers("Prefer: return=representation")
    suspend fun createAnnouncement(
        @Header("Authorization") bearer: String,
        @Body body: CreateAnnouncementBody
    ): Response<List<Announcement>>

    @PATCH("rest/v1/announcements")
    @Headers("Prefer: return=representation")
    suspend fun updateAnnouncement(
        @Header("Authorization") bearer: String,
        @Query("id") idFilter: String,
        @Body body: AnnouncementPatchRequest
    ): Response<List<Announcement>>

    @DELETE("rest/v1/announcements")
    suspend fun deleteAnnouncement(
        @Header("Authorization") bearer: String,
        @Query("id") idFilter: String
    ): Response<Unit>

    // --- STORAGE ---
    @POST("storage/v1/object/{bucket}/{path}")
    suspend fun uploadObject(
        @Header("Authorization") bearer: String,
        @Header("Content-Type") contentType: String,
        @Header("x-upsert") upsert: String = "true",
        @Path("bucket") bucket: String,
        @Path(value = "path", encoded = true) path: String,
        @Body body: RequestBody
    ): Response<Unit>

    @POST("storage/v1/object/sign/{bucket}/{path}")
    suspend fun createSignedUrl(
        @Header("Authorization") bearer: String,
        @Path("bucket") bucket: String,
        @Path(value = "path", encoded = true) path: String,
        @Body request: SignedUrlRequest = SignedUrlRequest(3600)
    ): Response<SignedUrlResponse>
}

object SupabaseClientFactory {
    val baseUrl: String
        get() = BuildConfig.SUPABASE_URL.trim().trimEnd('/')

    val anonKey: String
        get() = BuildConfig.SUPABASE_ANON_KEY.trim()

    val isConfigured: Boolean
        get() = baseUrl.startsWith("https://") &&
            !baseUrl.contains("MY_SUPABASE_URL") &&
            anonKey.length > 20 &&
            !anonKey.contains("MY_SUPABASE_ANON_KEY")

    fun createService(): SupabaseService? {
        if (!isConfigured) return null

        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC
            else HttpLoggingInterceptor.Level.NONE
        }

        val client = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(45, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val original = chain.request()
                val reqBuilder = original.newBuilder()
                    .header("apikey", anonKey)
                if (original.header("Authorization") == null) {
                    reqBuilder.header("Authorization", "Bearer $anonKey")
                }
                chain.proceed(reqBuilder.build())
            }
            .addInterceptor(logging)
            .build()

        return Retrofit.Builder()
            .baseUrl("$baseUrl/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(SupabaseService::class.java)
    }
}

package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

enum class DataSourceMode {
    SUPABASE,
    DEMO
}

enum class AppRoleCode(val code: String, val displayLabel: String) {
    ADMIN("admin", "Administrateur"),
    CHEF_CHOEUR("chef_choeur", "Chef de chœur"),
    LITURGISTE("liturgiste", "Liturgiste"),
    CHORISTE("choriste", "Choriste");

    val canAccessAdminDashboard: Boolean
        get() = this == ADMIN || this == CHEF_CHOEUR || this == LITURGISTE

    val canManageMembers: Boolean
        get() = this == ADMIN

    val canManagePartitionsAndAudio: Boolean
        get() = this == ADMIN || this == CHEF_CHOEUR

    val canManageLiturgy: Boolean
        get() = this == ADMIN || this == LITURGISTE

    val canManageEventsAndAnnouncements: Boolean
        get() = this == ADMIN || this == CHEF_CHOEUR || this == LITURGISTE

    companion object {
        fun fromCode(code: String?): AppRoleCode =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: CHORISTE
    }
}

@JsonClass(generateAdapter = true)
data class RoleRecord(
    val id: String = "",
    val code: String = "choriste",
    val label: String = "Choriste",
    val description: String = ""
)

@JsonClass(generateAdapter = true)
data class Profile(
    val id: String = "",
    val email: String = "",
    @Json(name = "full_name") val fullName: String = "",
    @Json(name = "voice_part") val voicePart: String = "Soprano",
    @Json(name = "role_code") val roleCode: String = "choriste",
    @Json(name = "is_suspended") val isSuspended: Boolean = false,
    val phone: String? = null,
    @Json(name = "joined_at") val joinedAt: String = ""
) {
    val role: AppRoleCode get() = AppRoleCode.fromCode(roleCode)
}

@JsonClass(generateAdapter = true)
data class Invitation(
    val id: String = "",
    val email: String = "",
    @Json(name = "invite_code") val inviteCode: String = "",
    @Json(name = "role_code") val roleCode: String = "choriste",
    @Json(name = "voice_part") val voicePart: String = "Soprano",
    @Json(name = "invited_by") val invitedBy: String? = null,
    val status: String = "pending",
    val note: String = "",
    @Json(name = "expires_at") val expiresAt: String = "",
    @Json(name = "created_at") val createdAt: String = ""
)

@JsonClass(generateAdapter = true)
data class Partition(
    val id: String = "",
    val title: String = "",
    val composer: String = "",
    @Json(name = "liturgical_season") val liturgicalSeason: String = "Temps Ordinaire",
    @Json(name = "liturgical_usage") val liturgicalUsage: String = "Entrée",
    @Json(name = "voice_parts") val voiceParts: String = "SATB",
    @Json(name = "key_signature") val keySignature: String = "",
    @Json(name = "lyrics_excerpt") val lyricsExcerpt: String = "",
    @Json(name = "pdf_storage_path") val pdfStoragePath: String? = null,
    @Json(name = "pdf_file_name") val pdfFileName: String? = null,
    @Json(name = "created_at") val createdAt: String = ""
)

@JsonClass(generateAdapter = true)
data class AudioFile(
    val id: String = "",
    @Json(name = "partition_id") val partitionId: String = "",
    val title: String = "",
    @Json(name = "voice_part") val voicePart: String = "Tutti",
    @Json(name = "duration_seconds") val durationSeconds: Int = 0,
    @Json(name = "storage_path") val storagePath: String = "",
    @Json(name = "created_at") val createdAt: String = ""
)

@JsonClass(generateAdapter = true)
data class LiturgicalCalendarEntry(
    val id: String = "",
    @Json(name = "celebration_date") val celebrationDate: String = "",
    @Json(name = "liturgical_season") val liturgicalSeason: String = "",
    @Json(name = "liturgical_color") val liturgicalColor: String = "Vert",
    @Json(name = "celebration_title") val celebrationTitle: String = "",
    @Json(name = "sunday_cycle") val sundayCycle: String = "Année C",
    val notes: String = ""
)

@JsonClass(generateAdapter = true)
data class LiturgicalReading(
    val id: String = "",
    @Json(name = "calendar_id") val calendarId: String? = null,
    @Json(name = "celebration_date") val celebrationDate: String = "",
    @Json(name = "celebration_title") val celebrationTitle: String = "",
    @Json(name = "first_reading_ref") val firstReadingRef: String = "",
    @Json(name = "first_reading_text") val firstReadingText: String = "",
    @Json(name = "psalm_ref") val psalmRef: String = "",
    @Json(name = "psalm_refrain") val psalmRefrain: String = "",
    @Json(name = "psalm_text") val psalmText: String = "",
    @Json(name = "second_reading_ref") val secondReadingRef: String = "",
    @Json(name = "second_reading_text") val secondReadingText: String = "",
    @Json(name = "gospel_ref") val gospelRef: String = "",
    @Json(name = "gospel_text") val gospelText: String = "",
    @Json(name = "document_storage_path") val documentStoragePath: String? = null
)

@JsonClass(generateAdapter = true)
data class ChoirEvent(
    val id: String = "",
    val title: String = "",
    @Json(name = "event_type") val eventType: String = "Répétition",
    @Json(name = "event_datetime") val eventDatetime: String = "",
    val location: String = "",
    @Json(name = "dress_code") val dressCode: String = "",
    val description: String = ""
)

@JsonClass(generateAdapter = true)
data class Announcement(
    val id: String = "",
    val title: String = "",
    val content: String = "",
    val category: String = "Vie du chœur",
    @Json(name = "is_pinned") val isPinned: Boolean = false,
    @Json(name = "image_storage_path") val imageStoragePath: String? = null,
    @Json(name = "created_at") val createdAt: String = ""
)

data class AuthSession(
    val accessToken: String = "",
    val refreshToken: String = "",
    val userId: String = "",
    val email: String = ""
)

data class ChoirDataset(
    val roles: List<RoleRecord> = emptyList(),
    val profiles: List<Profile> = emptyList(),
    val invitations: List<Invitation> = emptyList(),
    val partitions: List<Partition> = emptyList(),
    val audioFiles: List<AudioFile> = emptyList(),
    val calendarEntries: List<LiturgicalCalendarEntry> = emptyList(),
    val readings: List<LiturgicalReading> = emptyList(),
    val events: List<ChoirEvent> = emptyList(),
    val announcements: List<Announcement> = emptyList()
)

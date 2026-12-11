package com.example.data.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.demo.DemoSeedData
import com.example.data.local.SessionStore
import com.example.data.model.Announcement
import com.example.data.model.AudioFile
import com.example.data.model.AuthSession
import com.example.data.model.ChoirDataset
import com.example.data.model.ChoirEvent
import com.example.data.model.DataSourceMode
import com.example.data.model.Invitation
import com.example.data.model.LiturgicalCalendarEntry
import com.example.data.model.LiturgicalReading
import com.example.data.model.Partition
import com.example.data.model.Profile
import com.example.data.remote.AnnouncementPatchRequest
import com.example.data.remote.CreateAnnouncementBody
import com.example.data.remote.CreateAudioBody
import com.example.data.remote.CreateCalendarBody
import com.example.data.remote.CreateEventBody
import com.example.data.remote.CreateInvitationBody
import com.example.data.remote.CreatePartitionBody
import com.example.data.remote.CreateReadingBody
import com.example.data.remote.ProfilePatchRequest
import com.example.data.remote.SupabaseClientFactory
import com.example.data.remote.SupabaseRecoverRequest
import com.example.data.remote.SupabaseService
import com.example.data.remote.SupabaseSignInRequest
import com.example.data.remote.SupabaseSignUpRequest
import com.example.data.remote.VerifyInvitationRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.UUID

class ChoirRepository(private val context: Context) {

    private val sessionStore = SessionStore(context)
    private val service: SupabaseService? = SupabaseClientFactory.createService()

    val mode: DataSourceMode
        get() = if (service != null) DataSourceMode.SUPABASE else DataSourceMode.DEMO

    private var demoDataset: ChoirDataset = DemoSeedData.createInitialDataset()
    private var currentSession: AuthSession? = null

    suspend fun restoreSession(): Result<Pair<AuthSession, Profile>?> = withContext(Dispatchers.IO) {
        runCatching {
            val saved = sessionStore.loadSession() ?: return@runCatching null
            currentSession = saved
            if (mode == DataSourceMode.DEMO) {
                val profile = demoDataset.profiles.firstOrNull {
                    it.email.equals(saved.email, ignoreCase = true)
                } ?: return@runCatching null
                saved to profile
            } else {
                val api = service!!
                val bearer = "Bearer ${saved.accessToken}"
                val profilesResp = api.getProfiles(bearer)
                if (!profilesResp.isSuccessful) {
                    sessionStore.clearSession()
                    currentSession = null
                    return@runCatching null
                }
                val profile = profilesResp.body().orEmpty().firstOrNull {
                    it.id == saved.userId || it.email.equals(saved.email, ignoreCase = true)
                } ?: return@runCatching null
                saved to profile
            }
        }
    }

    suspend fun signIn(email: String, password: String): Result<Pair<AuthSession, Profile>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cleanEmail = email.trim().lowercase()
                require(cleanEmail.isNotBlank() && "@" in cleanEmail) {
                    "Veuillez saisir une adresse e-mail valide."
                }
                require(password.length >= 4) {
                    "Veuillez saisir votre mot de passe."
                }

                if (mode == DataSourceMode.DEMO) {
                    val profile = demoDataset.profiles.firstOrNull {
                        it.email.equals(cleanEmail, ignoreCase = true)
                    } ?: error("Aucun compte trouvé pour $cleanEmail. Utilisez un compte de démonstration ou activez une invitation.")
                    val session = AuthSession(
                        accessToken = "demo-token-${profile.id}",
                        refreshToken = "demo-refresh",
                        userId = profile.id,
                        email = profile.email
                    )
                    currentSession = session
                    sessionStore.saveSession(session)
                    session to profile
                } else {
                    val api = service!!
                    val authResp = api.signInWithPassword(SupabaseSignInRequest(cleanEmail, password))
                    if (!authResp.isSuccessful) {
                        error("Identifiants incorrects ou compte non confirmé (${authResp.code()}).")
                    }
                    val body = authResp.body() ?: error("Réponse d'authentification vide.")
                    val token = body.accessToken ?: error("Jeton d'accès absent.")
                    val uid = body.user?.id ?: ""
                    val session = AuthSession(
                        accessToken = token,
                        refreshToken = body.refreshToken.orEmpty(),
                        userId = uid,
                        email = cleanEmail
                    )
                    val profilesResp = api.getProfiles("Bearer $token")
                    if (!profilesResp.isSuccessful) {
                        error("Impossible de charger le profil membre (${profilesResp.code()}).")
                    }
                    val profile = profilesResp.body().orEmpty().firstOrNull {
                        it.id == uid || it.email.equals(cleanEmail, ignoreCase = true)
                    } ?: error("Profil membre introuvable dans la table profiles.")

                    currentSession = session
                    sessionStore.saveSession(session)
                    session to profile
                }
            }
        }

    suspend fun registerWithInvitation(
        email: String,
        inviteCode: String,
        fullName: String,
        voicePart: String,
        password: String
    ): Result<Pair<AuthSession, Profile>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanEmail = email.trim().lowercase()
            val cleanCode = inviteCode.trim().uppercase()
            val cleanName = fullName.trim()
            require(cleanEmail.isNotBlank() && "@" in cleanEmail) { "Adresse e-mail invalide." }
            require(cleanCode.isNotBlank()) { "Le code d'invitation est obligatoire." }
            require(cleanName.length >= 2) { "Veuillez indiquer votre nom complet." }
            require(password.length >= 6) { "Le mot de passe doit contenir au moins 6 caractères." }

            if (mode == DataSourceMode.DEMO) {
                val invite = demoDataset.invitations.firstOrNull {
                    it.email.equals(cleanEmail, ignoreCase = true) &&
                        it.inviteCode.equals(cleanCode, ignoreCase = true) &&
                        it.status == "pending"
                } ?: error("Invitation invalide, expirée ou déjà utilisée. Les comptes sont créés uniquement sur invitation.")

                val newProfile = Profile(
                    id = "demo-user-${UUID.randomUUID().toString().take(8)}",
                    email = cleanEmail,
                    fullName = "$cleanName (Démo)",
                    voicePart = voicePart.ifBlank { invite.voicePart },
                    roleCode = invite.roleCode,
                    isSuspended = false,
                    joinedAt = "2026-12-10"
                )
                demoDataset = demoDataset.copy(
                    profiles = demoDataset.profiles + newProfile,
                    invitations = demoDataset.invitations.map {
                        if (it.id == invite.id) it.copy(status = "accepted") else it
                    }
                )
                val session = AuthSession(
                    accessToken = "demo-token-${newProfile.id}",
                    refreshToken = "demo-refresh",
                    userId = newProfile.id,
                    email = newProfile.email
                )
                currentSession = session
                sessionStore.saveSession(session)
                session to newProfile
            } else {
                val api = service!!
                val verifyResp = api.verifyInvitation(VerifyInvitationRequest(cleanEmail, cleanCode))
                val verified = verifyResp.body().orEmpty().firstOrNull()
                    ?: error("Invitation invalide ou expirée. L'inscription est strictement réservée aux membres invités.")

                val signUpResp = api.signUp(
                    SupabaseSignUpRequest(
                        email = cleanEmail,
                        password = password,
                        data = mapOf(
                            "full_name" to cleanName,
                            "voice_part" to voicePart.ifBlank { verified.voicePart }
                        )
                    )
                )
                if (!signUpResp.isSuccessful) {
                    error("Échec de création du compte (${signUpResp.code()}).")
                }
                val authBody = signUpResp.body()
                val token = authBody?.accessToken
                    ?: error("Compte créé ! Vérifiez votre boîte e-mail pour confirmer votre adresse avant de vous connecter.")
                val uid = authBody.user?.id.orEmpty()
                val session = AuthSession(
                    accessToken = token,
                    refreshToken = authBody.refreshToken.orEmpty(),
                    userId = uid,
                    email = cleanEmail
                )
                val profilesResp = api.getProfiles("Bearer $token")
                val profile = profilesResp.body().orEmpty().firstOrNull {
                    it.id == uid || it.email.equals(cleanEmail, ignoreCase = true)
                } ?: Profile(
                    id = uid,
                    email = cleanEmail,
                    fullName = cleanName,
                    voicePart = verified.voicePart,
                    roleCode = verified.roleCode
                )
                currentSession = session
                sessionStore.saveSession(session)
                session to profile
            }
        }
    }

    suspend fun sendPasswordReset(email: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanEmail = email.trim().lowercase()
            require(cleanEmail.isNotBlank() && "@" in cleanEmail) {
                "Veuillez saisir une adresse e-mail valide."
            }
            if (mode == DataSourceMode.DEMO) {
                "Mode Démonstration : Un lien de réinitialisation simulé a été préparé pour $cleanEmail."
            } else {
                val api = service!!
                val resp = api.recoverPassword(SupabaseRecoverRequest(cleanEmail))
                if (!resp.isSuccessful) {
                    error("Impossible d'envoyer l'e-mail de réinitialisation (${resp.code()}).")
                }
                "Un e-mail de réinitialisation vient d'être envoyé à $cleanEmail."
            }
        }
    }

    suspend fun signOut() = withContext(Dispatchers.IO) {
        val token = currentSession?.accessToken
        if (mode == DataSourceMode.SUPABASE && !token.isNullOrBlank()) {
            runCatching { service?.signOut("Bearer $token") }
        }
        currentSession = null
        sessionStore.clearSession()
    }

    suspend fun fetchAllData(): Result<ChoirDataset> = withContext(Dispatchers.IO) {
        runCatching {
            if (mode == DataSourceMode.DEMO) {
                demoDataset
            } else {
                val api = service!!
                val token = currentSession?.accessToken ?: error("Session expirée.")
                val bearer = "Bearer $token"

                val roles = api.getRoles(bearer).body().orEmpty()
                val profiles = api.getProfiles(bearer).body().orEmpty()
                val invitations = api.getInvitations(bearer).let {
                    if (it.isSuccessful) it.body().orEmpty() else emptyList()
                }
                val partitions = api.getPartitions(bearer).body().orEmpty()
                val audioFiles = api.getAudioFiles(bearer).body().orEmpty()
                val calendar = api.getCalendar(bearer).body().orEmpty()
                val readings = api.getReadings(bearer).body().orEmpty()
                val events = api.getEvents(bearer).body().orEmpty()
                val announcements = api.getAnnouncements(bearer).body().orEmpty()

                ChoirDataset(
                    roles = roles,
                    profiles = profiles,
                    invitations = invitations,
                    partitions = partitions,
                    audioFiles = audioFiles,
                    calendarEntries = calendar,
                    readings = readings,
                    events = events,
                    announcements = announcements
                )
            }
        }
    }

    suspend fun createInvitation(
        email: String,
        roleCode: String,
        voicePart: String,
        note: String
    ): Result<Invitation> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanEmail = email.trim().lowercase()
            require(cleanEmail.isNotBlank() && "@" in cleanEmail) { "E-mail invalide." }
            val code = "NICOLAS-${UUID.randomUUID().toString().take(6).uppercase()}"

            if (mode == DataSourceMode.DEMO) {
                val inv = Invitation(
                    id = "inv-${UUID.randomUUID().toString().take(8)}",
                    email = cleanEmail,
                    inviteCode = code,
                    roleCode = roleCode,
                    voicePart = voicePart,
                    invitedBy = currentSession?.userId,
                    status = "pending",
                    note = note.trim(),
                    expiresAt = "2026-12-31",
                    createdAt = "2026-12-10"
                )
                demoDataset = demoDataset.copy(invitations = listOf(inv) + demoDataset.invitations)
                inv
            } else {
                val api = service!!
                val bearer = "Bearer ${currentSession?.accessToken.orEmpty()}"
                val resp = api.createInvitation(
                    bearer,
                    CreateInvitationBody(
                        email = cleanEmail,
                        inviteCode = code,
                        roleCode = roleCode,
                        voicePart = voicePart,
                        invitedBy = currentSession?.userId,
                        note = note.trim()
                    )
                )
                if (!resp.isSuccessful) error("Erreur création invitation (${resp.code()}).")
                resp.body()?.firstOrNull() ?: error("Invitation non retournée.")
            }
        }
    }

    suspend fun updateMemberRole(profileId: String, newRoleCode: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (mode == DataSourceMode.DEMO) {
                    demoDataset = demoDataset.copy(
                        profiles = demoDataset.profiles.map {
                            if (it.id == profileId) it.copy(roleCode = newRoleCode) else it
                        }
                    )
                } else {
                    val api = service!!
                    val bearer = "Bearer ${currentSession?.accessToken.orEmpty()}"
                    val resp = api.updateProfile(
                        bearer,
                        "eq.$profileId",
                        ProfilePatchRequest(roleCode = newRoleCode)
                    )
                    if (!resp.isSuccessful) error("Impossible de modifier le rôle (${resp.code()}).")
                }
            }
        }

    suspend fun setMemberSuspended(profileId: String, suspended: Boolean): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (mode == DataSourceMode.DEMO) {
                    demoDataset = demoDataset.copy(
                        profiles = demoDataset.profiles.map {
                            if (it.id == profileId) it.copy(isSuspended = suspended) else it
                        }
                    )
                } else {
                    val api = service!!
                    val bearer = "Bearer ${currentSession?.accessToken.orEmpty()}"
                    val resp = api.updateProfile(
                        bearer,
                        "eq.$profileId",
                        ProfilePatchRequest(isSuspended = suspended)
                    )
                    if (!resp.isSuccessful) error("Impossible de modifier le statut (${resp.code()}).")
                }
            }
        }

    suspend fun addPartition(
        title: String,
        composer: String,
        season: String,
        usage: String,
        voiceParts: String,
        keySignature: String,
        lyricsExcerpt: String,
        pdfUri: Uri?
    ): Result<Partition> = withContext(Dispatchers.IO) {
        runCatching {
            require(title.isNotBlank()) { "Le titre de la partition est requis." }
            require(composer.isNotBlank()) { "Le compositeur est requis." }

            val fileName = pdfUri?.let { resolveDisplayName(it) }
                ?: "${title.trim().replace(" ", "_")}.pdf"

            var storagePath: String? = null
            if (pdfUri != null) {
                if (mode == DataSourceMode.SUPABASE) {
                    val objectKey = "partitions/${UUID.randomUUID()}_$fileName"
                    uploadUriToBucket("partitions_pdf", objectKey, pdfUri, "application/pdf")
                    storagePath = objectKey
                } else {
                    storagePath = pdfUri.toString()
                }
            } else if (mode == DataSourceMode.DEMO) {
                storagePath = "demo://generated/${UUID.randomUUID()}.pdf"
            }

            if (mode == DataSourceMode.DEMO) {
                val created = Partition(
                    id = "part-${UUID.randomUUID().toString().take(8)}",
                    title = title.trim(),
                    composer = composer.trim(),
                    liturgicalSeason = season,
                    liturgicalUsage = usage.ifBlank { "Liturgie" },
                    voiceParts = voiceParts.ifBlank { "SATB" },
                    keySignature = keySignature.trim(),
                    lyricsExcerpt = lyricsExcerpt.trim(),
                    pdfStoragePath = storagePath,
                    pdfFileName = fileName,
                    createdAt = "2026-12-10"
                )
                demoDataset = demoDataset.copy(partitions = listOf(created) + demoDataset.partitions)
                created
            } else {
                val api = service!!
                val bearer = "Bearer ${currentSession?.accessToken.orEmpty()}"
                val resp = api.createPartition(
                    bearer,
                    CreatePartitionBody(
                        title = title.trim(),
                        composer = composer.trim(),
                        liturgicalSeason = season,
                        liturgicalUsage = usage.ifBlank { "Liturgie" },
                        voiceParts = voiceParts.ifBlank { "SATB" },
                        keySignature = keySignature.trim(),
                        lyricsExcerpt = lyricsExcerpt.trim(),
                        pdfStoragePath = storagePath,
                        pdfFileName = fileName,
                        createdBy = currentSession?.userId
                    )
                )
                if (!resp.isSuccessful) error("Erreur ajout partition (${resp.code()}).")
                resp.body()?.firstOrNull() ?: error("Partition non retournée.")
            }
        }
    }

    suspend fun addAudioToPartition(
        partitionId: String,
        title: String,
        voicePart: String,
        audioUri: Uri?
    ): Result<AudioFile> = withContext(Dispatchers.IO) {
        runCatching {
            require(partitionId.isNotBlank()) { "Sélectionnez une partition." }
            require(title.isNotBlank()) { "Le titre de la piste audio est requis." }

            val storagePath = if (audioUri != null) {
                if (mode == DataSourceMode.SUPABASE) {
                    val fileName = resolveDisplayName(audioUri) ?: "track_${UUID.randomUUID()}.mp3"
                    val key = "audio/$partitionId/${UUID.randomUUID()}_$fileName"
                    uploadUriToBucket("audio_mp3", key, audioUri, "audio/mpeg")
                    key
                } else {
                    audioUri.toString()
                }
            } else {
                if (mode == DataSourceMode.SUPABASE) {
                    error("Veuillez sélectionner un fichier audio MP3 à importer.")
                }
                "demo://synth/$partitionId/${voicePart.lowercase()}"
            }

            if (mode == DataSourceMode.DEMO) {
                val created = AudioFile(
                    id = "aud-${UUID.randomUUID().toString().take(8)}",
                    partitionId = partitionId,
                    title = title.trim(),
                    voicePart = voicePart,
                    durationSeconds = 44,
                    storagePath = storagePath,
                    createdAt = "2026-12-10"
                )
                demoDataset = demoDataset.copy(audioFiles = demoDataset.audioFiles + created)
                created
            } else {
                val api = service!!
                val bearer = "Bearer ${currentSession?.accessToken.orEmpty()}"
                val resp = api.createAudioFile(
                    bearer,
                    CreateAudioBody(
                        partitionId = partitionId,
                        title = title.trim(),
                        voicePart = voicePart,
                        durationSeconds = 0,
                        storagePath = storagePath,
                        uploadedBy = currentSession?.userId
                    )
                )
                if (!resp.isSuccessful) error("Erreur association audio (${resp.code()}).")
                resp.body()?.firstOrNull() ?: error("Fichier audio non retourné.")
            }
        }
    }

    suspend fun publishReadingAndCalendar(
        celebrationDate: String,
        liturgicalSeason: String,
        liturgicalColor: String,
        celebrationTitle: String,
        firstRef: String,
        firstText: String,
        psalmRef: String,
        psalmRefrain: String,
        psalmText: String,
        secondRef: String,
        secondText: String,
        gospelRef: String,
        gospelText: String,
        docUri: Uri?
    ): Result<LiturgicalReading> = withContext(Dispatchers.IO) {
        runCatching {
            require(celebrationDate.isNotBlank() && celebrationTitle.isNotBlank()) {
                "Date et intitulé liturgique requis."
            }
            require(firstRef.isNotBlank() && gospelRef.isNotBlank()) {
                "La première lecture et l'Évangile sont requis."
            }

            var docPath: String? = null
            if (docUri != null) {
                if (mode == DataSourceMode.SUPABASE) {
                    val fileName = resolveDisplayName(docUri) ?: "liturgie_${celebrationDate}.pdf"
                    val key = "docs/${UUID.randomUUID()}_$fileName"
                    uploadUriToBucket("liturgical_docs", key, docUri, "application/pdf")
                    docPath = key
                } else {
                    docPath = docUri.toString()
                }
            } else if (mode == DataSourceMode.DEMO) {
                docPath = "demo://liturgy_$celebrationDate.pdf"
            }

            if (mode == DataSourceMode.DEMO) {
                val calId = "cal-${UUID.randomUUID().toString().take(8)}"
                val calEntry = LiturgicalCalendarEntry(
                    id = calId,
                    celebrationDate = celebrationDate.trim(),
                    liturgicalSeason = liturgicalSeason,
                    liturgicalColor = liturgicalColor,
                    celebrationTitle = celebrationTitle.trim(),
                    sundayCycle = "Année B"
                )
                val reading = LiturgicalReading(
                    id = "read-${UUID.randomUUID().toString().take(8)}",
                    calendarId = calId,
                    celebrationDate = celebrationDate.trim(),
                    celebrationTitle = celebrationTitle.trim(),
                    firstReadingRef = firstRef.trim(),
                    firstReadingText = firstText.trim(),
                    psalmRef = psalmRef.trim(),
                    psalmRefrain = psalmRefrain.trim(),
                    psalmText = psalmText.trim(),
                    secondReadingRef = secondRef.trim(),
                    secondReadingText = secondText.trim(),
                    gospelRef = gospelRef.trim(),
                    gospelText = gospelText.trim(),
                    documentStoragePath = docPath
                )
                demoDataset = demoDataset.copy(
                    calendarEntries = (demoDataset.calendarEntries.filterNot {
                        it.celebrationDate == calEntry.celebrationDate
                    } + calEntry).sortedBy { it.celebrationDate },
                    readings = (listOf(reading) + demoDataset.readings).sortedBy { it.celebrationDate }
                )
                reading
            } else {
                val api = service!!
                val bearer = "Bearer ${currentSession?.accessToken.orEmpty()}"
                val calResp = api.upsertCalendar(
                    bearer,
                    CreateCalendarBody(
                        celebrationDate = celebrationDate.trim(),
                        liturgicalSeason = liturgicalSeason,
                        liturgicalColor = liturgicalColor,
                        celebrationTitle = celebrationTitle.trim(),
                        sundayCycle = "Année B",
                        notes = ""
                    )
                )
                val calId = calResp.body()?.firstOrNull()?.id
                val readResp = api.createReading(
                    bearer,
                    CreateReadingBody(
                        calendarId = calId,
                        celebrationDate = celebrationDate.trim(),
                        celebrationTitle = celebrationTitle.trim(),
                        firstReadingRef = firstRef.trim(),
                        firstReadingText = firstText.trim(),
                        psalmRef = psalmRef.trim(),
                        psalmRefrain = psalmRefrain.trim(),
                        psalmText = psalmText.trim(),
                        secondReadingRef = secondRef.trim(),
                        secondReadingText = secondText.trim(),
                        gospelRef = gospelRef.trim(),
                        gospelText = gospelText.trim(),
                        documentStoragePath = docPath,
                        publishedBy = currentSession?.userId
                    )
                )
                if (!readResp.isSuccessful) error("Erreur publication lectures (${readResp.code()}).")
                readResp.body()?.firstOrNull() ?: error("Lectures non retournées.")
            }
        }
    }

    suspend fun createChoirEvent(
        title: String,
        eventType: String,
        datetime: String,
        location: String,
        dressCode: String,
        description: String
    ): Result<ChoirEvent> = withContext(Dispatchers.IO) {
        runCatching {
            require(title.isNotBlank() && datetime.isNotBlank() && location.isNotBlank()) {
                "Titre, date/heure et lieu sont obligatoires."
            }
            if (mode == DataSourceMode.DEMO) {
                val evt = ChoirEvent(
                    id = "evt-${UUID.randomUUID().toString().take(8)}",
                    title = title.trim(),
                    eventType = eventType,
                    eventDatetime = datetime.trim(),
                    location = location.trim(),
                    dressCode = dressCode.trim(),
                    description = description.trim()
                )
                demoDataset = demoDataset.copy(events = (demoDataset.events + evt).sortedBy { it.eventDatetime })
                evt
            } else {
                val api = service!!
                val bearer = "Bearer ${currentSession?.accessToken.orEmpty()}"
                val resp = api.createEvent(
                    bearer,
                    CreateEventBody(
                        title = title.trim(),
                        eventType = eventType,
                        eventDatetime = datetime.trim(),
                        location = location.trim(),
                        dressCode = dressCode.trim(),
                        description = description.trim(),
                        createdBy = currentSession?.userId
                    )
                )
                if (!resp.isSuccessful) error("Erreur programmation événement (${resp.code()}).")
                resp.body()?.firstOrNull() ?: error("Événement non retourné.")
            }
        }
    }

    suspend fun saveAnnouncement(
        existingId: String?,
        title: String,
        content: String,
        category: String,
        isPinned: Boolean,
        imageUri: Uri?
    ): Result<Announcement> = withContext(Dispatchers.IO) {
        runCatching {
            require(title.isNotBlank() && content.isNotBlank()) {
                "Titre et contenu de l'annonce sont requis."
            }
            var imagePath: String? = null
            if (imageUri != null) {
                if (mode == DataSourceMode.SUPABASE) {
                    val key = "images/${UUID.randomUUID()}.jpg"
                    uploadUriToBucket("announcements_media", key, imageUri, "image/jpeg")
                    imagePath = key
                } else {
                    imagePath = imageUri.toString()
                }
            }

            if (mode == DataSourceMode.DEMO) {
                if (existingId != null) {
                    var updatedItem: Announcement? = null
                    demoDataset = demoDataset.copy(
                        announcements = demoDataset.announcements.map { item ->
                            if (item.id == existingId) {
                                item.copy(
                                    title = title.trim(),
                                    content = content.trim(),
                                    category = category,
                                    isPinned = isPinned,
                                    imageStoragePath = imagePath ?: item.imageStoragePath
                                ).also { updatedItem = it }
                            } else item
                        }.sortedByDescending { it.isPinned }
                    )
                    updatedItem ?: error("Annonce introuvable.")
                } else {
                    val created = Announcement(
                        id = "ann-${UUID.randomUUID().toString().take(8)}",
                        title = title.trim(),
                        content = content.trim(),
                        category = category,
                        isPinned = isPinned,
                        imageStoragePath = imagePath,
                        createdAt = "2026-12-10"
                    )
                    demoDataset = demoDataset.copy(
                        announcements = (listOf(created) + demoDataset.announcements)
                            .sortedByDescending { it.isPinned }
                    )
                    created
                }
            } else {
                val api = service!!
                val bearer = "Bearer ${currentSession?.accessToken.orEmpty()}"
                if (existingId != null) {
                    val resp = api.updateAnnouncement(
                        bearer,
                        "eq.$existingId",
                        AnnouncementPatchRequest(
                            title = title.trim(),
                            content = content.trim(),
                            category = category,
                            isPinned = isPinned
                        )
                    )
                    if (!resp.isSuccessful) error("Erreur modification annonce (${resp.code()}).")
                    resp.body()?.firstOrNull() ?: error("Annonce non retournée.")
                } else {
                    val resp = api.createAnnouncement(
                        bearer,
                        CreateAnnouncementBody(
                            title = title.trim(),
                            content = content.trim(),
                            category = category,
                            isPinned = isPinned,
                            imageStoragePath = imagePath,
                            authorId = currentSession?.userId
                        )
                    )
                    if (!resp.isSuccessful) error("Erreur publication annonce (${resp.code()}).")
                    resp.body()?.firstOrNull() ?: error("Annonce non retournée.")
                }
            }
        }
    }

    suspend fun deleteAnnouncement(id: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (mode == DataSourceMode.DEMO) {
                demoDataset = demoDataset.copy(
                    announcements = demoDataset.announcements.filterNot { it.id == id }
                )
            } else {
                val api = service!!
                val bearer = "Bearer ${currentSession?.accessToken.orEmpty()}"
                val resp = api.deleteAnnouncement(bearer, "eq.$id")
                if (!resp.isSuccessful) error("Erreur suppression annonce (${resp.code()}).")
            }
        }
    }

    suspend fun resolvePrivateStorageUrl(bucket: String, path: String?): String? =
        withContext(Dispatchers.IO) {
            if (path.isNullOrBlank()) return@withContext null
            if (path.startsWith("demo://") || path.startsWith("content://") || path.startsWith("file://")) {
                return@withContext path
            }
            if (mode == DataSourceMode.SUPABASE) {
                val api = service ?: return@withContext null
                val bearer = "Bearer ${currentSession?.accessToken.orEmpty()}"
                val resp = api.createSignedUrl(bearer, bucket, path)
                if (resp.isSuccessful) {
                    val relative = resp.body()?.signedURL.orEmpty()
                    if (relative.startsWith("http")) return@withContext relative
                    return@withContext "${SupabaseClientFactory.baseUrl}/storage/v1$relative"
                }
            }
            null
        }

    private suspend fun uploadUriToBucket(
        bucket: String,
        objectPath: String,
        uri: Uri,
        mimeType: String
    ) {
        val api = service ?: error("Supabase non configuré.")
        val bearer = "Bearer ${currentSession?.accessToken.orEmpty()}"
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Impossible de lire le fichier sélectionné.")
        val reqBody = bytes.toRequestBody(mimeType.toMediaTypeOrNull())
        val resp = api.uploadObject(
            bearer = bearer,
            contentType = mimeType,
            bucket = bucket,
            path = objectPath,
            body = reqBody
        )
        if (!resp.isSuccessful) {
            error("Échec de l'envoi vers le stockage privé ($bucket: ${resp.code()}).")
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
        }
    }
}

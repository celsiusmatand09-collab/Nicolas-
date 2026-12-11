package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Announcement
import com.example.data.model.AudioFile
import com.example.data.model.ChoirDataset
import com.example.data.model.DataSourceMode
import com.example.data.model.LiturgicalReading
import com.example.data.model.Partition
import com.example.data.model.Profile
import com.example.data.repository.ChoirRepository
import com.example.media.AudioPlayerState
import com.example.media.ChoirAudioPlayer
import com.example.media.LiturgicalPdfHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

sealed interface AppAuthState {
    data object Splash : AppAuthState
    data object Unauthenticated : AppAuthState
    data class Suspended(val profile: Profile) : AppAuthState
    data class Authenticated(val profile: Profile, val dataset: ChoirDataset) : AppAuthState
}

data class PdfPreviewState(
    val title: String,
    val file: File,
    val pages: List<Bitmap>,
    val isLoading: Boolean = false
)

class ChoirViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ChoirRepository(application.applicationContext)
    private val audioPlayer = ChoirAudioPlayer(application.applicationContext, viewModelScope)

    val dataSourceMode: DataSourceMode = repository.mode
    val audioState: StateFlow<AudioPlayerState> = audioPlayer.state

    private val _authState = MutableStateFlow<AppAuthState>(AppAuthState.Splash)
    val authState: StateFlow<AppAuthState> = _authState.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _pdfPreview = MutableStateFlow<PdfPreviewState?>(null)
    val pdfPreview: StateFlow<PdfPreviewState?> = _pdfPreview.asStateFlow()

    init {
        viewModelScope.launch {
            delay(1100)
            restoreSession()
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun showFeedback(msg: String) {
        _feedbackMessage.value = msg
    }

    private suspend fun restoreSession() {
        val result = repository.restoreSession()
        val pair = result.getOrNull()
        if (pair == null) {
            _authState.value = AppAuthState.Unauthenticated
            return
        }
        val (_, profile) = pair
        if (profile.isSuspended) {
            _authState.value = AppAuthState.Suspended(profile)
            return
        }
        val dataRes = repository.fetchAllData()
        dataRes.onSuccess { ds ->
            _authState.value = AppAuthState.Authenticated(profile, ds)
        }.onFailure {
            _authState.value = AppAuthState.Unauthenticated
        }
    }

    fun signIn(email: String, password: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.signIn(email, password)
                .onSuccess { (_, profile) ->
                    if (profile.isSuspended) {
                        _authState.value = AppAuthState.Suspended(profile)
                    } else {
                        loadDashboardFor(profile)
                    }
                }
                .onFailure { e ->
                    _feedbackMessage.value = e.message ?: "Échec de connexion."
                }
            _isBusy.value = false
        }
    }

    fun registerWithInvitation(
        email: String,
        inviteCode: String,
        fullName: String,
        voicePart: String,
        password: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.registerWithInvitation(email, inviteCode, fullName, voicePart, password)
                .onSuccess { (_, profile) ->
                    _feedbackMessage.value = "Bienvenue dans la Chorale Saint Nicolas, ${profile.fullName} !"
                    loadDashboardFor(profile)
                }
                .onFailure { e ->
                    _feedbackMessage.value = e.message ?: "Impossible d'activer l'invitation."
                }
            _isBusy.value = false
        }
    }

    fun sendPasswordReset(email: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.sendPasswordReset(email)
                .onSuccess { msg -> _feedbackMessage.value = msg }
                .onFailure { e -> _feedbackMessage.value = e.message ?: "Erreur lors de la demande." }
            _isBusy.value = false
        }
    }

    fun signOut() {
        viewModelScope.launch {
            audioPlayer.stop()
            repository.signOut()
            _authState.value = AppAuthState.Unauthenticated
        }
    }

    fun refreshData() {
        val current = _authState.value as? AppAuthState.Authenticated ?: return
        viewModelScope.launch {
            _isBusy.value = true
            loadDashboardFor(current.profile)
            _isBusy.value = false
        }
    }

    private suspend fun loadDashboardFor(profile: Profile) {
        repository.fetchAllData()
            .onSuccess { ds ->
                val freshProfile = ds.profiles.firstOrNull {
                    it.id == profile.id || it.email.equals(profile.email, ignoreCase = true)
                } ?: profile
                if (freshProfile.isSuspended) {
                    audioPlayer.stop()
                    _authState.value = AppAuthState.Suspended(freshProfile)
                } else {
                    _authState.value = AppAuthState.Authenticated(freshProfile, ds)
                }
            }
            .onFailure { e ->
                _feedbackMessage.value = e.message ?: "Impossible de synchroniser les données."
            }
    }

    // --- AUDIO PLAYER ---
    fun playAudioTrack(audio: AudioFile, partitionTitle: String) {
        viewModelScope.launch {
            val resolved = repository.resolvePrivateStorageUrl("audio_mp3", audio.storagePath)
            audioPlayer.playTrack(audio, partitionTitle, resolved)
        }
    }

    fun toggleAudioPlayPause() = audioPlayer.togglePlayPause()
    fun seekAudioTo(ms: Int) = audioPlayer.seekTo(ms)
    fun cycleAudioSpeed() = audioPlayer.cycleSpeed()
    fun stopAudio() = audioPlayer.stop()

    // --- PDF VIEWER & DOWNLOAD ---
    fun openPartitionPdf(partition: Partition) {
        viewModelScope.launch {
            _isBusy.value = true
            val resolved = repository.resolvePrivateStorageUrl("partitions_pdf", partition.pdfStoragePath)
            LiturgicalPdfHelper.preparePartitionPdfFile(
                getApplication(),
                partition,
                resolved
            ).onSuccess { file ->
                val bitmaps = LiturgicalPdfHelper.renderPdfPages(file)
                _pdfPreview.value = PdfPreviewState(
                    title = partition.title,
                    file = file,
                    pages = bitmaps
                )
            }.onFailure { e ->
                _feedbackMessage.value = e.message ?: "Impossible d'ouvrir le PDF."
            }
            _isBusy.value = false
        }
    }

    fun openReadingPdf(reading: LiturgicalReading) {
        viewModelScope.launch {
            _isBusy.value = true
            val resolved = repository.resolvePrivateStorageUrl("liturgical_docs", reading.documentStoragePath)
            LiturgicalPdfHelper.prepareReadingPdfFile(
                getApplication(),
                reading,
                resolved
            ).onSuccess { file ->
                val bitmaps = LiturgicalPdfHelper.renderPdfPages(file)
                _pdfPreview.value = PdfPreviewState(
                    title = reading.celebrationTitle,
                    file = file,
                    pages = bitmaps
                )
            }.onFailure { e ->
                _feedbackMessage.value = e.message ?: "Impossible d'ouvrir le document."
            }
            _isBusy.value = false
        }
    }

    fun downloadCurrentPdf() {
        val current = _pdfPreview.value ?: return
        LiturgicalPdfHelper.savePdfToDownloads(getApplication(), current.file)
            .onSuccess { msg -> _feedbackMessage.value = msg }
            .onFailure { e -> _feedbackMessage.value = e.message ?: "Erreur d'enregistrement." }
    }

    fun downloadPartitionPdfDirectly(partition: Partition) {
        viewModelScope.launch {
            _isBusy.value = true
            val resolved = repository.resolvePrivateStorageUrl("partitions_pdf", partition.pdfStoragePath)
            LiturgicalPdfHelper.preparePartitionPdfFile(getApplication(), partition, resolved)
                .onSuccess { file ->
                    LiturgicalPdfHelper.savePdfToDownloads(getApplication(), file)
                        .onSuccess { msg -> _feedbackMessage.value = msg }
                        .onFailure { e -> _feedbackMessage.value = e.message ?: "Erreur d'enregistrement." }
                }
                .onFailure { e -> _feedbackMessage.value = e.message ?: "Téléchargement impossible." }
            _isBusy.value = false
        }
    }

    fun shareCurrentPdf() {
        val current = _pdfPreview.value ?: return
        runCatching {
            LiturgicalPdfHelper.sharePdfFile(getApplication(), current.file)
        }.onFailure {
            _feedbackMessage.value = "Aucune application de partage disponible."
        }
    }

    fun closePdfPreview() {
        _pdfPreview.value = null
    }

    // --- ADMIN ACTIONS ---
    fun inviteMember(email: String, roleCode: String, voicePart: String, note: String) {
        val current = _authState.value as? AppAuthState.Authenticated ?: return
        viewModelScope.launch {
            _isBusy.value = true
            repository.createInvitation(email, roleCode, voicePart, note)
                .onSuccess { inv ->
                    _feedbackMessage.value = "Invitation créée ! Code : ${inv.inviteCode}"
                    loadDashboardFor(current.profile)
                }
                .onFailure { e -> _feedbackMessage.value = e.message }
            _isBusy.value = false
        }
    }

    fun updateMemberRole(profileId: String, roleCode: String) {
        val current = _authState.value as? AppAuthState.Authenticated ?: return
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateMemberRole(profileId, roleCode)
                .onSuccess {
                    _feedbackMessage.value = "Rôle mis à jour."
                    loadDashboardFor(current.profile)
                }
                .onFailure { e -> _feedbackMessage.value = e.message }
            _isBusy.value = false
        }
    }

    fun setMemberSuspended(profileId: String, suspended: Boolean) {
        val current = _authState.value as? AppAuthState.Authenticated ?: return
        viewModelScope.launch {
            _isBusy.value = true
            repository.setMemberSuspended(profileId, suspended)
                .onSuccess {
                    _feedbackMessage.value = if (suspended) "Compte suspendu." else "Compte réactivé."
                    loadDashboardFor(current.profile)
                }
                .onFailure { e -> _feedbackMessage.value = e.message }
            _isBusy.value = false
        }
    }

    fun addPartition(
        title: String,
        composer: String,
        season: String,
        usage: String,
        voiceParts: String,
        keySignature: String,
        lyricsExcerpt: String,
        pdfUri: Uri?
    ) {
        val current = _authState.value as? AppAuthState.Authenticated ?: return
        viewModelScope.launch {
            _isBusy.value = true
            repository.addPartition(title, composer, season, usage, voiceParts, keySignature, lyricsExcerpt, pdfUri)
                .onSuccess {
                    _feedbackMessage.value = "Partition « $title » ajoutée."
                    loadDashboardFor(current.profile)
                }
                .onFailure { e -> _feedbackMessage.value = e.message }
            _isBusy.value = false
        }
    }

    fun addAudioToPartition(
        partitionId: String,
        title: String,
        voicePart: String,
        audioUri: Uri?
    ) {
        val current = _authState.value as? AppAuthState.Authenticated ?: return
        viewModelScope.launch {
            _isBusy.value = true
            repository.addAudioToPartition(partitionId, title, voicePart, audioUri)
                .onSuccess {
                    _feedbackMessage.value = "Piste audio associée avec succès."
                    loadDashboardFor(current.profile)
                }
                .onFailure { e -> _feedbackMessage.value = e.message }
            _isBusy.value = false
        }
    }

    fun publishReading(
        date: String,
        season: String,
        color: String,
        title: String,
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
    ) {
        val current = _authState.value as? AppAuthState.Authenticated ?: return
        viewModelScope.launch {
            _isBusy.value = true
            repository.publishReadingAndCalendar(
                date, season, color, title, firstRef, firstText,
                psalmRef, psalmRefrain, psalmText, secondRef, secondText,
                gospelRef, gospelText, docUri
            ).onSuccess {
                _feedbackMessage.value = "Lectures publiées pour le $date."
                loadDashboardFor(current.profile)
            }.onFailure { e -> _feedbackMessage.value = e.message }
            _isBusy.value = false
        }
    }

    fun scheduleEvent(
        title: String,
        eventType: String,
        datetime: String,
        location: String,
        dressCode: String,
        description: String
    ) {
        val current = _authState.value as? AppAuthState.Authenticated ?: return
        viewModelScope.launch {
            _isBusy.value = true
            repository.createChoirEvent(title, eventType, datetime, location, dressCode, description)
                .onSuccess {
                    _feedbackMessage.value = "Événement « $title » programmé."
                    loadDashboardFor(current.profile)
                }
                .onFailure { e -> _feedbackMessage.value = e.message }
            _isBusy.value = false
        }
    }

    fun saveAnnouncement(
        existing: Announcement?,
        title: String,
        content: String,
        category: String,
        isPinned: Boolean,
        imageUri: Uri?
    ) {
        val current = _authState.value as? AppAuthState.Authenticated ?: return
        viewModelScope.launch {
            _isBusy.value = true
            repository.saveAnnouncement(existing?.id, title, content, category, isPinned, imageUri)
                .onSuccess {
                    _feedbackMessage.value = if (existing == null) "Annonce publiée." else "Annonce modifiée."
                    loadDashboardFor(current.profile)
                }
                .onFailure { e -> _feedbackMessage.value = e.message }
            _isBusy.value = false
        }
    }

    fun deleteAnnouncement(id: String) {
        val current = _authState.value as? AppAuthState.Authenticated ?: return
        viewModelScope.launch {
            _isBusy.value = true
            repository.deleteAnnouncement(id)
                .onSuccess {
                    _feedbackMessage.value = "Annonce supprimée."
                    loadDashboardFor(current.profile)
                }
                .onFailure { e -> _feedbackMessage.value = e.message }
            _isBusy.value = false
        }
    }

    suspend fun resolveAnnouncementImageUrl(path: String?): String? =
        repository.resolvePrivateStorageUrl("announcements_media", path)

    override fun onCleared() {
        super.onCleared()
        audioPlayer.releasePlayer()
    }
}

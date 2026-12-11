package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.example.data.model.Announcement
import com.example.data.model.ChoirDataset
import com.example.data.model.Profile

@Composable
fun AdminScreen(
    currentProfile: Profile,
    dataset: ChoirDataset,
    isBusy: Boolean,
    onInviteMember: (email: String, roleCode: String, voicePart: String, note: String) -> Unit,
    onUpdateRole: (profileId: String, roleCode: String) -> Unit,
    onSetSuspended: (profileId: String, suspended: Boolean) -> Unit,
    onAddPartition: (
        title: String,
        composer: String,
        season: String,
        usage: String,
        voiceParts: String,
        keySignature: String,
        lyricsExcerpt: String,
        pdfUri: Uri?
    ) -> Unit,
    onAddAudio: (partitionId: String, title: String, voicePart: String, audioUri: Uri?) -> Unit,
    onPublishReading: (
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
    ) -> Unit,
    onScheduleEvent: (
        title: String,
        eventType: String,
        datetime: String,
        location: String,
        dressCode: String,
        description: String
    ) -> Unit,
    onSaveAnnouncement: (
        existing: Announcement?,
        title: String,
        content: String,
        category: String,
        isPinned: Boolean,
        imageUri: Uri?
    ) -> Unit,
    onDeleteAnnouncement: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    var selectedSection by remember { mutableIntStateOf(0) }
    val sections = listOf(
        "Membres" to Icons.Filled.Group,
        "Partitions & Audio" to Icons.Filled.LibraryMusic,
        "Liturgie & Agenda" to Icons.AutoMirrored.Filled.EventNote,
        "Annonces" to Icons.Filled.Campaign,
        "SQL Supabase" to Icons.Filled.Storage
    )

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.AdminPanelSettings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Tableau de bord Administrateur",
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    sections.forEachIndexed { idx, (label, icon) ->
                        FilterChip(
                            selected = selectedSection == idx,
                            onClick = { selectedSection = idx },
                            leadingIcon = {
                                Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text(label) },
                            modifier = Modifier.testTag("admin_tab_$idx")
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    when (selectedSection) {
                        0 -> AdminMembersSection(
                            currentProfile = currentProfile,
                            dataset = dataset,
                            isBusy = isBusy,
                            onInviteMember = onInviteMember,
                            onUpdateRole = onUpdateRole,
                            onSetSuspended = onSetSuspended,
                            onShowMessage = onShowMessage
                        )
                        1 -> AdminPartitionsAudioSection(
                            currentProfile = currentProfile,
                            dataset = dataset,
                            isBusy = isBusy,
                            onAddPartition = onAddPartition,
                            onAddAudio = onAddAudio
                        )
                        2 -> AdminLiturgyEventsSection(
                            currentProfile = currentProfile,
                            isBusy = isBusy,
                            onPublishReading = onPublishReading,
                            onScheduleEvent = onScheduleEvent
                        )
                        3 -> AdminAnnouncementsSection(
                            dataset = dataset,
                            isBusy = isBusy,
                            onSaveAnnouncement = onSaveAnnouncement,
                            onDeleteAnnouncement = onDeleteAnnouncement
                        )
                        4 -> SupabaseSqlReferenceCard(onShowMessage = onShowMessage)
                    }
                }
                item { Spacer(Modifier.height(76.dp)) }
            }
        }
    }
}

@Composable
private fun SupabaseSqlReferenceCard(onShowMessage: (String) -> Unit) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val sqlText = remember {
        runCatching {
            context.assets.open("supabase_schema.sql").bufferedReader().use { it.readText() }
        }.getOrElse { "-- Fichier supabase_schema.sql introuvable dans assets." }
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Schéma SQL Supabase, RLS & Buckets privés",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "Ce script crée les 9 tables (profiles, invitations, roles, partitions, audio_files, liturgical_readings, liturgical_calendar, choir_events, announcements), le trigger d'inscription sur invitation uniquement, les politiques RLS et les 4 buckets privés.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = {
                    clipboard.setText(AnnotatedString(sqlText))
                    onShowMessage("Script SQL Supabase copié dans le presse-papiers !")
                },
                modifier = Modifier.fillMaxWidth().testTag("copy_supabase_sql_button")
            ) {
                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Copier le script SQL complet")
            }
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = sqlText.take(2400) + if (sqlText.length > 2400) "\n\n... (copiez pour le script complet)" else "",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }
}

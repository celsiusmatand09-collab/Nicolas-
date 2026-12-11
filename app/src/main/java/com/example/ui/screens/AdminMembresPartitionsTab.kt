package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppRoleCode
import com.example.data.model.ChoirDataset
import com.example.data.model.Profile
import com.example.ui.components.RoleChip

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminMembersSection(
    currentProfile: Profile,
    dataset: ChoirDataset,
    isBusy: Boolean,
    onInviteMember: (email: String, roleCode: String, voicePart: String, note: String) -> Unit,
    onUpdateRole: (profileId: String, roleCode: String) -> Unit,
    onSetSuspended: (profileId: String, suspended: Boolean) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var inviteEmail by remember { mutableStateOf("") }
    var inviteRole by remember { mutableStateOf("choriste") }
    var inviteVoice by remember { mutableStateOf("Soprano") }
    var inviteNote by remember { mutableStateOf("") }
    var roleExpanded by remember { mutableStateOf(false) }
    var voiceExpanded by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (!currentProfile.role.canManageMembers) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Seul un Administrateur peut inviter de nouveaux membres, attribuer des rôles ou suspendre des comptes.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            // 1. Inviter un membre
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.PersonAdd, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Inviter un nouveau membre", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = inviteEmail,
                        onValueChange = { inviteEmail = it },
                        label = { Text("E-mail du choriste") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_invite_email")
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExposedDropdownMenuBox(
                            expanded = roleExpanded,
                            onExpandedChange = { roleExpanded = !roleExpanded },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = AppRoleCode.fromCode(inviteRole).displayLabel,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Rôle") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(roleExpanded) },
                                modifier = Modifier.menuAnchor().fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = roleExpanded,
                                onDismissRequest = { roleExpanded = false }
                            ) {
                                AppRoleCode.entries.forEach { role ->
                                    DropdownMenuItem(
                                        text = { Text(role.displayLabel) },
                                        onClick = {
                                            inviteRole = role.code
                                            roleExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                        ExposedDropdownMenuBox(
                            expanded = voiceExpanded,
                            onExpandedChange = { voiceExpanded = !voiceExpanded },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = inviteVoice,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Pupitre") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(voiceExpanded) },
                                modifier = Modifier.menuAnchor().fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = voiceExpanded,
                                onDismissRequest = { voiceExpanded = false }
                            ) {
                                listOf("Soprano", "Alto", "Ténor", "Basse", "Direction").forEach { v ->
                                    DropdownMenuItem(
                                        text = { Text(v) },
                                        onClick = {
                                            inviteVoice = v
                                            voiceExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = inviteNote,
                        onValueChange = { inviteNote = it },
                        label = { Text("Message d'accueil (optionnel)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            onInviteMember(inviteEmail, inviteRole, inviteVoice, inviteNote)
                            inviteEmail = ""
                            inviteNote = ""
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_send_invite_button")
                    ) {
                        Text("Générer l'invitation sécurisée")
                    }
                }
            }

            // 2. Invitations actives
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Invitations (${dataset.invitations.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(8.dp))
                    dataset.invitations.forEach { inv ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(inv.email, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "Code : ${inv.inviteCode} • ${AppRoleCode.fromCode(inv.roleCode).displayLabel} (${inv.voicePart})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            RoleChip(
                                label = if (inv.status == "accepted") "Activée" else "En attente",
                                isHighlighted = inv.status == "pending"
                            )
                            if (inv.status == "pending") {
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(inv.inviteCode))
                                        val mailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                            data = Uri.parse("mailto:${inv.email}")
                                            putExtra(Intent.EXTRA_SUBJECT, "Invitation — Chorale Saint Nicolas")
                                            putExtra(
                                                Intent.EXTRA_TEXT,
                                                "Bonjour,\n\nVous êtes invité(e) à rejoindre l'espace Chorale Saint Nicolas (${inv.voicePart}).\nCode d'activation : ${inv.inviteCode}\n\n${inv.note}"
                                            )
                                        }
                                        runCatching { context.startActivity(mailIntent) }
                                            .onFailure {
                                                onShowMessage("Code ${inv.inviteCode} copié dans le presse-papiers.")
                                            }
                                    }
                                ) {
                                    Icon(Icons.Filled.Email, contentDescription = "Envoyer par e-mail")
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }

        // 3. Liste des membres : attribuer un rôle & suspendre un compte
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Membres & Rôles (${dataset.profiles.size})",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(8.dp))
                dataset.profiles.forEach { member ->
                    var memberRoleExpanded by remember(member.id) { mutableStateOf(false) }
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(member.fullName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${member.email} • ${member.voicePart}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (currentProfile.role.canManageMembers && member.id != currentProfile.id) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (member.isSuspended) "Suspendu" else "Actif",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (member.isSuspended) MaterialTheme.colorScheme.error
                                        else MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Switch(
                                        checked = !member.isSuspended,
                                        onCheckedChange = { active ->
                                            onSetSuspended(member.id, !active)
                                        },
                                        modifier = Modifier.testTag("suspend_switch_${member.id}")
                                    )
                                }
                            } else {
                                RoleChip(
                                    label = if (member.isSuspended) "Suspendu" else "Actif",
                                    isHighlighted = !member.isSuspended
                                )
                            }
                        }
                        if (currentProfile.role.canManageMembers && member.id != currentProfile.id) {
                            Spacer(Modifier.height(6.dp))
                            ExposedDropdownMenuBox(
                                expanded = memberRoleExpanded,
                                onExpandedChange = { memberRoleExpanded = !memberRoleExpanded }
                            ) {
                                OutlinedTextField(
                                    value = member.role.displayLabel,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Rôle attribué") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(memberRoleExpanded) },
                                    modifier = Modifier
                                        .menuAnchor()
                                        .fillMaxWidth()
                                )
                                ExposedDropdownMenu(
                                    expanded = memberRoleExpanded,
                                    onDismissRequest = { memberRoleExpanded = false }
                                ) {
                                    AppRoleCode.entries.forEach { role ->
                                        DropdownMenuItem(
                                            text = { Text(role.displayLabel) },
                                            onClick = {
                                                onUpdateRole(member.id, role.code)
                                                memberRoleExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPartitionsAudioSection(
    currentProfile: Profile,
    dataset: ChoirDataset,
    isBusy: Boolean,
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
    onAddAudio: (partitionId: String, title: String, voicePart: String, audioUri: Uri?) -> Unit
) {
    if (!currentProfile.role.canManagePartitionsAndAudio) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Seuls l'Administrateur et le Chef de chœur peuvent ajouter des partitions ou associer des fichiers audio.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(16.dp)
            )
        }
        return
    }

    var partTitle by remember { mutableStateOf("") }
    var partComposer by remember { mutableStateOf("") }
    var partSeason by remember { mutableStateOf("Avent") }
    var partUsage by remember { mutableStateOf("Entrée") }
    var partVoices by remember { mutableStateOf("SATB") }
    var partKey by remember { mutableStateOf("") }
    var partLyrics by remember { mutableStateOf("") }
    var selectedPdfUri by remember { mutableStateOf<Uri?>(null) }
    var seasonExpanded by remember { mutableStateOf(false) }

    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri -> selectedPdfUri = uri }
    )

    var selectedPartitionId by remember(dataset.partitions) {
        mutableStateOf(dataset.partitions.firstOrNull()?.id.orEmpty())
    }
    var partDropdownExpanded by remember { mutableStateOf(false) }
    var audioTitle by remember { mutableStateOf("") }
    var audioVoice by remember { mutableStateOf("Tutti") }
    var audioVoiceExpanded by remember { mutableStateOf(false) }
    var selectedAudioUri by remember { mutableStateOf<Uri?>(null) }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri -> selectedAudioUri = uri }
    )

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Ajouter une partition
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Ajouter une partition (PDF)", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = partTitle,
                    onValueChange = { partTitle = it },
                    label = { Text("Titre de l'œuvre") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_part_title")
                )
                OutlinedTextField(
                    value = partComposer,
                    onValueChange = { partComposer = it },
                    label = { Text("Compositeur / Harmonisation") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_part_composer")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExposedDropdownMenuBox(
                        expanded = seasonExpanded,
                        onExpandedChange = { seasonExpanded = !seasonExpanded },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = partSeason,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Temps liturgique") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(seasonExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = seasonExpanded,
                            onDismissRequest = { seasonExpanded = false }
                        ) {
                            listOf("Avent", "Noël", "Carême", "Pâques", "Temps Ordinaire").forEach { s ->
                                DropdownMenuItem(
                                    text = { Text(s) },
                                    onClick = {
                                        partSeason = s
                                        seasonExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = partUsage,
                        onValueChange = { partUsage = it },
                        label = { Text("Moment (Entrée, Communion...)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = partVoices,
                        onValueChange = { partVoices = it },
                        label = { Text("Pupitres (SATB)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = partKey,
                        onValueChange = { partKey = it },
                        label = { Text("Tonalité") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = partLyrics,
                    onValueChange = { partLyrics = it },
                    label = { Text("Incipit / Paroles") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (selectedPdfUri != null) "Fichier PDF sélectionné"
                        else "Importer un fichier PDF (optionnel en démo)"
                    )
                }
                Button(
                    onClick = {
                        onAddPartition(
                            partTitle, partComposer, partSeason, partUsage,
                            partVoices, partKey, partLyrics, selectedPdfUri
                        )
                        partTitle = ""
                        partComposer = ""
                        partKey = ""
                        partLyrics = ""
                        selectedPdfUri = null
                    },
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth().testTag("admin_add_partition_button")
                ) {
                    Text("Publier la partition")
                }
            }
        }

        // Associer un audio MP3 à une partition
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.AudioFile, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Associer un audio MP3 à une partition", style = MaterialTheme.typography.titleMedium)
                }
                val selectedPartitionTitle = dataset.partitions
                    .firstOrNull { it.id == selectedPartitionId }?.title ?: "Choisir une partition"

                ExposedDropdownMenuBox(
                    expanded = partDropdownExpanded,
                    onExpandedChange = { partDropdownExpanded = !partDropdownExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedPartitionTitle,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Partition associée") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(partDropdownExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = partDropdownExpanded,
                        onDismissRequest = { partDropdownExpanded = false }
                    ) {
                        dataset.partitions.forEach { p ->
                            DropdownMenuItem(
                                text = { Text(p.title) },
                                onClick = {
                                    selectedPartitionId = p.id
                                    partDropdownExpanded = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = audioTitle,
                    onValueChange = { audioTitle = it },
                    label = { Text("Titre de la piste (ex: Voix Soprano lente)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_audio_title")
                )
                ExposedDropdownMenuBox(
                    expanded = audioVoiceExpanded,
                    onExpandedChange = { audioVoiceExpanded = !audioVoiceExpanded }
                ) {
                    OutlinedTextField(
                        value = audioVoice,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Pupitre ciblé") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(audioVoiceExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = audioVoiceExpanded,
                        onDismissRequest = { audioVoiceExpanded = false }
                    ) {
                        listOf("Tutti", "Soprano", "Alto", "Ténor", "Basse").forEach { v ->
                            DropdownMenuItem(
                                text = { Text(v) },
                                onClick = {
                                    audioVoice = v
                                    audioVoiceExpanded = false
                                }
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = { audioPicker.launch(arrayOf("audio/*")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (selectedAudioUri != null) "Fichier MP3/Audio sélectionné"
                        else "Choisir un fichier MP3 (ou synthèse démo)"
                    )
                }
                Button(
                    onClick = {
                        onAddAudio(selectedPartitionId, audioTitle, audioVoice, selectedAudioUri)
                        audioTitle = ""
                        selectedAudioUri = null
                    },
                    enabled = !isBusy && selectedPartitionId.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().testTag("admin_add_audio_button")
                ) {
                    Text("Associer la piste audio")
                }
            }
        }
    }
}

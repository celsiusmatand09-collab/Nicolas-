package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Announcement
import com.example.data.model.ChoirDataset
import com.example.data.model.Profile

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminLiturgyEventsSection(
    currentProfile: Profile,
    isBusy: Boolean,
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
    ) -> Unit
) {
    var date by remember { mutableStateOf("2026-12-27") }
    var season by remember { mutableStateOf("Noël") }
    var color by remember { mutableStateOf("Blanc") }
    var colorExpanded by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var firstRef by remember { mutableStateOf("") }
    var firstText by remember { mutableStateOf("") }
    var psalmRef by remember { mutableStateOf("") }
    var psalmRefrain by remember { mutableStateOf("") }
    var psalmText by remember { mutableStateOf("") }
    var secondRef by remember { mutableStateOf("") }
    var secondText by remember { mutableStateOf("") }
    var gospelRef by remember { mutableStateOf("") }
    var gospelText by remember { mutableStateOf("") }
    var docUri by remember { mutableStateOf<Uri?>(null) }

    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri -> docUri = uri }
    )

    var evtTitle by remember { mutableStateOf("") }
    var evtType by remember { mutableStateOf("Répétition") }
    var evtTypeExpanded by remember { mutableStateOf(false) }
    var evtDatetime by remember { mutableStateOf("2026-12-18 20:00") }
    var evtLocation by remember { mutableStateOf("Église Saint Nicolas") }
    var evtDress by remember { mutableStateOf("Tenue de chœur") }
    var evtDesc by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (currentProfile.role.canManageLiturgy) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Publier les lectures & calendrier liturgique", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = date,
                            onValueChange = { date = it },
                            label = { Text("Date (AAAA-MM-JJ)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        ExposedDropdownMenuBox(
                            expanded = colorExpanded,
                            onExpandedChange = { colorExpanded = !colorExpanded },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = color,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Couleur") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(colorExpanded) },
                                modifier = Modifier.menuAnchor().fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = colorExpanded,
                                onDismissRequest = { colorExpanded = false }
                            ) {
                                listOf("Violet", "Blanc", "Vert", "Rouge", "Rose").forEach { c ->
                                    DropdownMenuItem(
                                        text = { Text(c) },
                                        onClick = { color = c; colorExpanded = false }
                                    )
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = season,
                            onValueChange = { season = it },
                            label = { Text("Temps liturgique") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Fête / Dimanche") },
                            singleLine = true,
                            modifier = Modifier.weight(1.4f).testTag("admin_reading_title")
                        )
                    }
                    OutlinedTextField(
                        value = firstRef,
                        onValueChange = { firstRef = it },
                        label = { Text("Référence 1ère lecture") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = firstText,
                        onValueChange = { firstText = it },
                        label = { Text("Texte 1ère lecture") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = psalmRef,
                        onValueChange = { psalmRef = it },
                        label = { Text("Référence Psaume") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = psalmRefrain,
                        onValueChange = { psalmRefrain = it },
                        label = { Text("Refrain du Psaume") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = psalmText,
                        onValueChange = { psalmText = it },
                        label = { Text("Versets du Psaume (optionnel)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = secondRef,
                        onValueChange = { secondRef = it },
                        label = { Text("Référence 2ème lecture (optionnel)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = secondText,
                        onValueChange = { secondText = it },
                        label = { Text("Texte 2ème lecture (optionnel)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = gospelRef,
                        onValueChange = { gospelRef = it },
                        label = { Text("Référence Évangile") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = gospelText,
                        onValueChange = { gospelText = it },
                        label = { Text("Texte de l'Évangile") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = { docPicker.launch(arrayOf("application/pdf")) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (docUri != null) "Feuille PDF sélectionnée" else "Joindre un document liturgique PDF")
                    }
                    Button(
                        onClick = {
                            onPublishReading(
                                date, season, color, title, firstRef, firstText,
                                psalmRef, psalmRefrain, psalmText, secondRef, secondText,
                                gospelRef, gospelText, docUri
                            )
                            title = ""; firstRef = ""; firstText = ""; psalmRef = ""
                            psalmRefrain = ""; psalmText = ""; secondRef = ""; secondText = ""
                            gospelRef = ""; gospelText = ""; docUri = null
                        },
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth().testTag("admin_publish_reading_button")
                    ) {
                        Text("Publier les lectures")
                    }
                }
            }
        }

        if (currentProfile.role.canManageEventsAndAnnouncements) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Programmer un événement", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = evtTitle,
                        onValueChange = { evtTitle = it },
                        label = { Text("Titre de l'événement") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_event_title")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExposedDropdownMenuBox(
                            expanded = evtTypeExpanded,
                            onExpandedChange = { evtTypeExpanded = !evtTypeExpanded },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = evtType,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Type") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(evtTypeExpanded) },
                                modifier = Modifier.menuAnchor().fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = evtTypeExpanded,
                                onDismissRequest = { evtTypeExpanded = false }
                            ) {
                                listOf("Répétition", "Messe", "Concert", "Veillée").forEach { t ->
                                    DropdownMenuItem(
                                        text = { Text(t) },
                                        onClick = { evtType = t; evtTypeExpanded = false }
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = evtDatetime,
                            onValueChange = { evtDatetime = it },
                            label = { Text("Date & heure") },
                            singleLine = true,
                            modifier = Modifier.weight(1.2f)
                        )
                    }
                    OutlinedTextField(
                        value = evtLocation,
                        onValueChange = { evtLocation = it },
                        label = { Text("Lieu") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = evtDress,
                        onValueChange = { evtDress = it },
                        label = { Text("Tenue / Consignes") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = evtDesc,
                        onValueChange = { evtDesc = it },
                        label = { Text("Programme / Description") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onScheduleEvent(evtTitle, evtType, evtDatetime, evtLocation, evtDress, evtDesc)
                            evtTitle = ""; evtDesc = ""
                        },
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth().testTag("admin_schedule_event_button")
                    ) {
                        Text("Ajouter à l'agenda")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminAnnouncementsSection(
    dataset: ChoirDataset,
    isBusy: Boolean,
    onSaveAnnouncement: (
        existing: Announcement?,
        title: String,
        content: String,
        category: String,
        isPinned: Boolean,
        imageUri: Uri?
    ) -> Unit,
    onDeleteAnnouncement: (String) -> Unit
) {
    var editing by remember { mutableStateOf<Announcement?>(null) }
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Vie du chœur") }
    var categoryExpanded by remember { mutableStateOf(false) }
    var isPinned by remember { mutableStateOf(false) }
    var imageUri by remember { mutableStateOf<Uri?>(null) }

    // Google Play compliant zero-permission Photo Picker
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> imageUri = uri }
    )

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (editing == null) "Publier une annonce" else "Modifier l'annonce",
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (editing != null) {
                        TextButton(onClick = {
                            editing = null; title = ""; content = ""; isPinned = false; imageUri = null
                        }) {
                            Text("Annuler")
                        }
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Titre de l'annonce") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_announcement_title")
                )
                ExposedDropdownMenuBox(
                    expanded = categoryExpanded,
                    onExpandedChange = { categoryExpanded = !categoryExpanded }
                ) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Catégorie") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(categoryExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = categoryExpanded,
                        onDismissRequest = { categoryExpanded = false }
                    ) {
                        listOf("Vie du chœur", "Répétition", "Partitions & Audio", "Liturgie", "Urgent").forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat) },
                                onClick = { category = cat; categoryExpanded = false }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Message pour les choristes") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("admin_announcement_content")
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Épingler en haut de l'accueil", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isPinned, onCheckedChange = { isPinned = it })
                }
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (imageUri != null) "Image sélectionnée" else "Ajouter une image (Photo Picker)")
                }
                Button(
                    onClick = {
                        onSaveAnnouncement(editing, title, content, category, isPinned, imageUri)
                        editing = null; title = ""; content = ""; isPinned = false; imageUri = null
                    },
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth().testTag("admin_save_announcement_button")
                ) {
                    Text(if (editing == null) "Publier l'annonce" else "Enregistrer les modifications")
                }
            }
        }

        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Annonces existantes (${dataset.announcements.size})", style = MaterialTheme.typography.titleMedium)
                dataset.announcements.forEach { ann ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ann.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "${ann.category} • ${if (ann.isPinned) "Épinglée" else "Standard"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = {
                            editing = ann
                            title = ann.title
                            content = ann.content
                            category = ann.category
                            isPinned = ann.isPinned
                        }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Modifier ${ann.title}")
                        }
                        IconButton(onClick = { onDeleteAnnouncement(ann.id) }) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = "Supprimer ${ann.title}",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}

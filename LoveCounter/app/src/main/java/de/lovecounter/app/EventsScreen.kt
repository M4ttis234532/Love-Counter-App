package de.lovecounter.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import java.time.LocalDate

@Composable
fun EventsScreen(store: LoveStore, onOpen: (String) -> Unit) {
    var showCreate by remember { mutableStateOf(false) }
    val sorted = store.events.sortedByDescending { it.startDate }
    val exportAlbums = rememberAlbumExporter(store)

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            GradientHeader("Events", "Urlaube, Ausflüge & besondere Tage")

            Column(
                Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (sorted.isEmpty()) {
                    LoveCard(Modifier.fillMaxWidth()) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Filled.Flight,
                                null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Noch keine Events",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Legt euren gemeinsamen Urlaub an und füllt ihn mit euren schönsten Fotos.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                if (sorted.any { it.photos.isNotEmpty() }) {
                    PickerButton(
                        icon = Icons.Filled.Archive,
                        text = "Alle Alben als ZIP exportieren",
                        onClick = {
                            exportAlbums(sorted.filter { it.photos.isNotEmpty() }, "LoveCounter_Alben.zip")
                        }
                    )
                }
                sorted.forEach { ev -> EventCard(store, ev, onClick = { onOpen(ev.id) }) }
                Spacer(Modifier.height(72.dp))
            }
        }

        FloatingActionButton(
            onClick = { showCreate = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) { Icon(Icons.Filled.Add, contentDescription = "Event hinzufügen") }
    }

    if (showCreate) {
        EventDialog(
            initial = null,
            onDismiss = { showCreate = false },
            onSave = {
                store.upsertEvent(it)
                showCreate = false
                onOpen(it.id)
            }
        )
    }
}

@Composable
private fun EventCard(store: LoveStore, ev: LoveEvent, onClick: () -> Unit) {
    val context = LocalContext.current
    LoveCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(170.dp)
                .background(LoveGradient)
        ) {
            val cover = ev.photos.firstOrNull()
            if (cover != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context).data(store.photoFile(cover)).crossfade(true).build(),
                    contentDescription = ev.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    Icons.Filled.Flight,
                    null,
                    tint = Color.White.copy(alpha = 0.6f),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(56.dp)
                )
            }
            if (ev.photos.isNotEmpty()) {
                Row(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.45f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.PhotoLibrary, null, tint = Color.White, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(ev.photos.size.toString(), color = Color.White, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        Column(Modifier.padding(16.dp)) {
            Text(
                ev.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                ev.rangeText(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
            if (ev.description.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    ev.description,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Dialog zum Anlegen und Bearbeiten eines Events. */
@Composable
fun EventDialog(initial: LoveEvent?, onDismiss: () -> Unit, onSave: (LoveEvent) -> Unit) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var start by remember { mutableStateOf(initial?.startDate ?: LocalDate.now()) }
    var end by remember { mutableStateOf(initial?.endDate) }
    var showStart by remember { mutableStateOf(false) }
    var showEnd by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Neues Event" else "Event bearbeiten") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Titel, z. B. Urlaub in Italien") },
                    singleLine = true,
                    keyboardOptions = SentenceKeyboard,
                    modifier = Modifier.fillMaxWidth()
                )
                PickerButton(
                    icon = Icons.Filled.CalendarMonth,
                    text = "Von: " + start.format(longDate),
                    onClick = { showStart = true }
                )
                PickerButton(
                    icon = Icons.Filled.CalendarMonth,
                    text = end?.let { "Bis: " + it.format(longDate) } ?: "Bis: (eintägig)",
                    onClick = { showEnd = true }
                )
                if (end != null) {
                    TextButton(onClick = { end = null }) { Text("Enddatum entfernen") }
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Beschreibung (optional)") },
                    minLines = 3,
                    keyboardOptions = SentenceKeyboard,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank(),
                onClick = {
                    val e = end?.takeIf { !it.isBefore(start) }
                    onSave(
                        (initial ?: LoveEvent(title = "", startDate = start))
                            .copy(title = title.trim(), startDate = start, endDate = e, description = description.trim())
                    )
                }
            ) { Text("Speichern") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Abbrechen") } }
    )

    if (showStart) {
        LoveDatePickerDialog(
            initial = start,
            onDismiss = { showStart = false },
            onPick = {
                start = it
                if (end != null && end!!.isBefore(it)) end = it
                showStart = false
            }
        )
    }
    if (showEnd) {
        LoveDatePickerDialog(
            initial = end ?: start,
            onDismiss = { showEnd = false },
            onPick = {
                end = if (it.isBefore(start)) start else it
                showEnd = false
            }
        )
    }
}

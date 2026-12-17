package de.lovecounter.app

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.launch

@Composable
fun EventDetailScreen(store: LoveStore, event: LoveEvent, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showEdit by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var showAddMenu by remember { mutableStateOf(false) }
    var importing by remember { mutableStateOf(false) }
    var viewerIndex by remember { mutableStateOf<Int?>(null) }
    val exportAlbums = rememberAlbumExporter(store)

    fun importPhotos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        scope.launch {
            importing = true
            store.addPhotos(event.id, uris)
            importing = false
        }
    }

    // Kein eigenes Limit mehr: Die Galerie-Auswahl erlaubt so viele Fotos auf einmal,
    // wie das Handy zulässt (meist 100). Man kann beliebig oft nachladen.
    val galleryPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris -> importPhotos(uris) }
    // Dateiauswahl: wirklich unbegrenzt viele Fotos auf einmal.
    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris -> importPhotos(uris) }
    val pickRequest = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)

    // Fotos in Dreierzeilen; LazyColumn lädt nur, was gerade sichtbar ist (wichtig bei vielen Fotos).
    val rows = remember(event.photos) { event.photos.withIndex().toList().chunked(3) }

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            // ---------- Kopf mit Titelbild ----------
            item(key = "header") {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                        .background(LoveGradient)
                ) {
                    val cover = event.photos.firstOrNull()
                    if (cover != null) {
                        AsyncImage(
                            model = ImageRequest.Builder(context).data(store.photoFile(cover)).crossfade(true).build(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        // Abdunklung unten für bessere Lesbarkeit
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(
                                    androidx.compose.ui.graphics.Brush.verticalGradient(
                                        listOf(Color.Black.copy(alpha = 0.25f), Color.Transparent, Color.Black.copy(alpha = 0.6f))
                                    )
                                )
                        )
                    }
                    Column(
                        Modifier
                            .align(Alignment.BottomStart)
                            .padding(24.dp)
                    ) {
                        Text(
                            event.title,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(event.rangeText(), color = Color.White.copy(alpha = 0.9f))
                    }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RoundIconButton(onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zurück", tint = Color.White)
                        }
                        Spacer(Modifier.weight(1f))
                        RoundIconButton({
                            if (event.photos.isEmpty()) {
                                Toast.makeText(context, "In diesem Album sind noch keine Fotos.", Toast.LENGTH_SHORT).show()
                            } else {
                                exportAlbums(listOf(event), safeFileName(event.title) + ".zip")
                            }
                        }) {
                            Icon(Icons.Filled.Archive, contentDescription = "Als ZIP exportieren", tint = Color.White)
                        }
                        Spacer(Modifier.width(8.dp))
                        RoundIconButton({ showEdit = true }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Bearbeiten", tint = Color.White)
                        }
                        Spacer(Modifier.width(8.dp))
                        RoundIconButton({ showDelete = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Löschen", tint = Color.White)
                        }
                    }
                }
            }

            if (event.description.isNotBlank()) {
                item(key = "description") {
                    LoveCard(
                        Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 16.dp)
                    ) {
                        Text(event.description, modifier = Modifier.padding(20.dp))
                    }
                }
            }

            item(key = "gallery_title") {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Galerie (${event.photos.size})",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Box {
                        Button(onClick = { showAddMenu = true }) {
                            Icon(Icons.Filled.AddPhotoAlternate, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Fotos")
                        }
                        DropdownMenu(
                            expanded = showAddMenu,
                            onDismissRequest = { showAddMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Aus der Galerie (viele auf einmal)") },
                                onClick = {
                                    showAddMenu = false
                                    galleryPicker.launch(pickRequest)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Aus Dateien (unbegrenzt)") },
                                onClick = {
                                    showAddMenu = false
                                    filePicker.launch(arrayOf("image/*"))
                                }
                            )
                        }
                    }
                }
            }

            if (event.photos.isEmpty()) {
                item(key = "empty") {
                    LoveCard(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clickable { galleryPicker.launch(pickRequest) }
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Filled.AddPhotoAlternate,
                                null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text("Füge eure schönsten Fotos hinzu", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            } else {
                // Raster mit 3 Spalten
                items(rows, key = { it.first().value }) { rowItems ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rowItems.forEach { (index, name) ->
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(store.photoFile(name))
                                    .size(400)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { viewerIndex = index }
                            )
                        }
                        repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }

    // ---------- Vollbild-Betrachter ----------
    viewerIndex?.let { start ->
        if (start < event.photos.size) {
            PhotoViewer(
                store = store,
                eventId = event.id,
                photos = event.photos,
                startIndex = start,
                onClose = { viewerIndex = null }
            )
        } else {
            viewerIndex = null
        }
    }

    if (importing) {
        BusyDialog("Fotos werden hinzugefügt …", "Das kann bei vielen Fotos einen Moment dauern.")
    }

    if (showEdit) {
        EventDialog(
            initial = event,
            onDismiss = { showEdit = false },
            onSave = {
                store.upsertEvent(it)
                showEdit = false
            }
        )
    }
    if (showDelete) {
        ConfirmDialog(
            title = "Event löschen?",
            text = "\"${event.title}\" und alle Fotos darin werden endgültig gelöscht.",
            confirmLabel = "Löschen",
            onConfirm = {
                showDelete = false
                onBack()
                store.deleteEvent(event.id)
            },
            onDismiss = { showDelete = false }
        )
    }
}

@Composable
private fun RoundIconButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.35f))
    ) { content() }
}

@Composable
private fun PhotoViewer(
    store: LoveStore,
    eventId: String,
    photos: List<String>,
    startIndex: Int,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val pagerState = rememberPagerState(initialPage = startIndex) { photos.size }
    var confirmDelete by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                AsyncImage(
                    model = ImageRequest.Builder(context).data(store.photoFile(photos[page])).build(),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Filled.Close, contentDescription = "Schließen", tint = Color.White)
                }
                Text(
                    "${pagerState.currentPage + 1} / ${photos.size}",
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { confirmDelete = true }) {
                    Icon(Icons.Filled.Delete, contentDescription = "Foto löschen", tint = Color.White)
                }
            }
        }
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = "Foto löschen?",
            text = "Dieses Foto wird aus der Galerie entfernt.",
            confirmLabel = "Löschen",
            onConfirm = {
                confirmDelete = false
                val name = photos.getOrNull(pagerState.currentPage)
                if (photos.size <= 1) onClose()
                if (name != null) store.removePhoto(eventId, name)
            },
            onDismiss = { confirmDelete = false }
        )
    }
}

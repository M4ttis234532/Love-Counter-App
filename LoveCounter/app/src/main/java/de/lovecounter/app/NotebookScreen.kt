package de.lovecounter.app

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.util.Locale

/** Text, in dem die Suche nachschaut: Titel, Notiz und Kategorie. */
private fun Note.searchText(): String =
    (title + " " + text + " " + category.label).lowercase(Locale.GERMAN)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotebookScreen(store: LoveStore) {
    val cs = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current

    var query by rememberSaveable { mutableStateOf("") }
    var filterName by rememberSaveable { mutableStateOf<String?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var dialogNote by remember { mutableStateOf<Note?>(null) }

    val selected = NoteCategory.entries.firstOrNull { it.name == filterName }
    val words = query.trim().lowercase(Locale.GERMAN).split(Regex("\\s+")).filter { it.isNotEmpty() }
    val visible = store.notes.filter { n ->
        (selected == null || n.category == selected) && words.all { w -> n.searchText().contains(w) }
    }
    // Ohne Suche und Filter: nach Kategorien gruppiert. Sonst: eine Trefferliste.
    val grouped = selected == null && words.isEmpty()

    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 96.dp)) {
            item(key = "header") {
                GradientHeader("Notizbuch", "Alles, was du dir merken willst")
            }

            item(key = "search") {
                Column(Modifier.padding(top = 16.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Suchen, z. B. Allergie, Pizza, Schule …") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Suche leeren")
                                }
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selected == null,
                            onClick = { filterName = null },
                            label = { Text("Alle (${store.notes.size})") }
                        )
                        NoteCategory.entries.forEach { c ->
                            FilterChip(
                                selected = selected == c,
                                onClick = { filterName = if (selected == c) null else c.name },
                                label = { Text(c.emoji + " " + c.label) }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }

            if (store.notes.isEmpty()) {
                item(key = "empty") {
                    LoveCard(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Filled.Book,
                                null,
                                tint = cs.primary,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Noch keine Notizen",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Schreib auf, was sie oder er mag, was nicht, wogegen sie oder er allergisch ist und was dir erzählt wurde. Mit dem + legst du los.",
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                }
            } else if (visible.isEmpty()) {
                item(key = "none") {
                    Text(
                        "Nichts gefunden.",
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            } else if (grouped) {
                NoteCategory.entries.forEach { cat ->
                    val list = visible.filter { it.category == cat }.sortedByDescending { it.updated }
                    if (list.isNotEmpty()) {
                        item(key = "h_" + cat.name) {
                            Text(
                                cat.emoji + " " + cat.label + " (" + list.size + ")",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (cat == NoteCategory.ALLERGIES) cs.error else cs.primary,
                                modifier = Modifier.padding(start = 20.dp, top = 12.dp, bottom = 4.dp)
                            )
                        }
                        items(list, key = { it.id }) { note ->
                            NoteCard(note, showCategory = false) {
                                dialogNote = note
                                showDialog = true
                            }
                        }
                    }
                }
            } else {
                item(key = "count") {
                    Text(
                        if (visible.size == 1) "1 Treffer" else "${visible.size} Treffer",
                        style = MaterialTheme.typography.labelLarge,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(start = 20.dp, top = 8.dp, bottom = 4.dp)
                    )
                }
                items(visible.sortedByDescending { it.updated }, key = { it.id }) { note ->
                    NoteCard(note, showCategory = true) {
                        dialogNote = note
                        showDialog = true
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                dialogNote = null
                showDialog = true
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp),
            containerColor = cs.primary,
            contentColor = cs.onPrimary
        ) { Icon(Icons.Filled.Add, contentDescription = "Notiz hinzufügen") }
    }

    if (showDialog) {
        val current = dialogNote
        NoteDialog(
            initial = current,
            defaultCategory = selected ?: NoteCategory.OTHER,
            onDismiss = { showDialog = false },
            onSave = {
                store.upsertNote(it)
                showDialog = false
            },
            onDelete = if (current != null) ({
                store.deleteNote(current.id)
                showDialog = false
            }) else null
        )
    }
}

@Composable
private fun NoteCard(note: Note, showCategory: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val isAllergy = note.category == NoteCategory.ALLERGIES
    LoveCard(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp),
        onClick = onClick
    ) {
        Column(Modifier.padding(16.dp)) {
            if (showCategory) {
                Text(
                    note.category.emoji + " " + note.category.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isAllergy) cs.error else cs.primary
                )
            }
            if (note.title.isNotBlank()) {
                Text(
                    note.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            if (note.text.isNotBlank()) {
                Text(
                    note.text,
                    maxLines = 6,
                    overflow = TextOverflow.Ellipsis,
                    color = cs.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "Zuletzt geändert: " + note.updated.format(longDate),
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant.copy(alpha = 0.8f)
            )
        }
    }
}

/** Dialog zum Anlegen und Bearbeiten einer Notiz. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NoteDialog(
    initial: Note?,
    defaultCategory: NoteCategory,
    onDismiss: () -> Unit,
    onSave: (Note) -> Unit,
    onDelete: (() -> Unit)?
) {
    var category by remember { mutableStateOf(initial?.category ?: defaultCategory) }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var text by remember { mutableStateOf(initial?.text ?: "") }
    var confirmDelete by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Neue Notiz" else "Notiz bearbeiten") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Kategorie", style = MaterialTheme.typography.labelLarge)
                NoteCategory.entries.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { c ->
                            FilterChip(
                                selected = category == c,
                                onClick = { category = c },
                                label = {
                                    Text(c.emoji + " " + c.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size < 2) Spacer(Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(2.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Titel, z. B. Mag keine Oliven") },
                    singleLine = true,
                    keyboardOptions = SentenceKeyboard,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Details (optional)") },
                    minLines = 4,
                    keyboardOptions = SentenceKeyboard,
                    modifier = Modifier.fillMaxWidth()
                )
                if (onDelete != null) {
                    TextButton(onClick = { confirmDelete = true }) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Notiz löschen", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank() || text.isNotBlank(),
                onClick = {
                    onSave(
                        (initial ?: Note(category = category, title = "", text = ""))
                            .copy(
                                category = category,
                                title = title.trim(),
                                text = text.trim(),
                                updated = LocalDate.now()
                            )
                    )
                }
            ) { Text("Speichern") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Abbrechen") } }
    )

    if (confirmDelete && onDelete != null) {
        ConfirmDialog(
            title = "Notiz löschen?",
            text = "Diese Notiz wird endgültig gelöscht.",
            confirmLabel = "Löschen",
            onConfirm = {
                confirmDelete = false
                onDelete()
            },
            onDismiss = { confirmDelete = false }
        )
    }
}

package de.lovecounter.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val monthTitle: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.GERMAN)

@Composable
fun CalendarScreen(store: LoveStore, onOpenEvent: (String) -> Unit) {
    var monthText by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    var selectedText by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    val month = YearMonth.parse(monthText)
    val selected = LocalDate.parse(selectedText)

    var editing by remember { mutableStateOf<Memory?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Memory?>(null) }

    val memoriesOnDay = store.memories.filter { it.date == selected }.sortedBy { it.title }
    val eventsOnDay = store.events.filter {
        val end = it.endDate ?: it.startDate
        !selected.isBefore(it.startDate) && !selected.isAfter(end)
    }
    val start = store.couple.start?.toLocalDate()

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            GradientHeader("Kalender", "Eure schönsten Momente")

            Column(
                Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                LoveCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        // Monatsnavigation
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { monthText = month.minusMonths(1).toString() }) {
                                Icon(Icons.Filled.ChevronLeft, contentDescription = "Vorheriger Monat")
                            }
                            Text(
                                month.format(monthTitle),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        monthText = YearMonth.now().toString()
                                        selectedText = LocalDate.now().toString()
                                    },
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = { monthText = month.plusMonths(1).toString() }) {
                                Icon(Icons.Filled.ChevronRight, contentDescription = "Nächster Monat")
                            }
                        }

                        // Wochentage
                        Row(Modifier.fillMaxWidth()) {
                            for (i in 0 until 7) {
                                val dow = DayOfWeek.MONDAY.plus(i.toLong())
                                Text(
                                    dow.getDisplayName(TextStyle.SHORT, Locale.GERMAN).take(2),
                                    modifier = Modifier.weight(1f),
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))

                        // Tage
                        val firstOffset = month.atDay(1).dayOfWeek.value - 1
                        val rows = (firstOffset + month.lengthOfMonth() + 6) / 7
                        for (r in 0 until rows) {
                            Row(Modifier.fillMaxWidth()) {
                                for (c in 0 until 7) {
                                    val dayNum = r * 7 + c - firstOffset + 1
                                    if (dayNum < 1 || dayNum > month.lengthOfMonth()) {
                                        Spacer(Modifier.weight(1f))
                                    } else {
                                        val date = month.atDay(dayNum)
                                        DayCell(
                                            date = date,
                                            isSelected = date == selected,
                                            isToday = date == LocalDate.now(),
                                            hasMemory = store.memories.any { it.date == date },
                                            hasEvent = store.events.any {
                                                val end = it.endDate ?: it.startDate
                                                !date.isBefore(it.startDate) && !date.isAfter(end)
                                            },
                                            isAnniversary = start != null && date.isAfter(start) &&
                                                date.dayOfMonth == start.dayOfMonth && date.monthValue == start.monthValue,
                                            modifier = Modifier.weight(1f),
                                            onClick = { selectedText = date.toString() }
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally)
                        ) {
                            LegendDot(MaterialTheme.colorScheme.primary, "Erinnerung")
                            LegendDot(MaterialTheme.colorScheme.secondary, "Event")
                        }
                    }
                }

                // Ausgewählter Tag
                Text(
                    selected.format(weekdayDate),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (start != null && selected.isAfter(start) &&
                    selected.dayOfMonth == start.dayOfMonth && selected.monthValue == start.monthValue
                ) {
                    val years = selected.year - start.year
                    LoveCard(Modifier.fillMaxWidth()) {
                        Row(
                            Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Favorite, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(12.dp))
                            Text("$years. Jahrestag 🎉", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                eventsOnDay.forEach { ev ->
                    LoveCard(Modifier.fillMaxWidth(), onClick = { onOpenEvent(ev.id) }) {
                        Row(
                            Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Flight, null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(ev.title, fontWeight = FontWeight.Bold)
                                Text(
                                    ev.rangeText(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(Icons.Filled.ChevronRight, null)
                        }
                    }
                }

                memoriesOnDay.forEach { m ->
                    LoveCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Favorite, null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    m.title,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(onClick = {
                                    editing = m
                                    showEditor = true
                                }) { Icon(Icons.Filled.Edit, contentDescription = "Bearbeiten") }
                                IconButton(onClick = { deleting = m }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Löschen")
                                }
                            }
                            if (m.text.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(m.text)
                            }
                        }
                    }
                }

                if (memoriesOnDay.isEmpty() && eventsOnDay.isEmpty()) {
                    Text(
                        "Für diesen Tag gibt es noch nichts. Tippe auf + und halte euren Moment fest.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(72.dp))
            }
        }

        FloatingActionButton(
            onClick = {
                editing = null
                showEditor = true
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) { Icon(Icons.Filled.Add, contentDescription = "Erinnerung hinzufügen") }
    }

    if (showEditor) {
        MemoryDialog(
            initial = editing,
            defaultDate = selected,
            onDismiss = { showEditor = false },
            onSave = {
                store.upsertMemory(it)
                selectedText = it.date.toString()
                monthText = YearMonth.from(it.date).toString()
                showEditor = false
            }
        )
    }
    deleting?.let { m ->
        ConfirmDialog(
            title = "Eintrag löschen?",
            text = "\"${m.title}\" wird endgültig gelöscht.",
            confirmLabel = "Löschen",
            onConfirm = {
                store.deleteMemory(m.id)
                deleting = null
            },
            onDismiss = { deleting = null }
        )
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    isSelected: Boolean,
    isToday: Boolean,
    hasMemory: Boolean,
    hasEvent: Boolean,
    isAnniversary: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Box(
        modifier
            .padding(2.dp)
            .aspectRatio(1f)
            .clip(CircleShape)
            .background(
                when {
                    isSelected -> cs.primary
                    isAnniversary -> cs.primaryContainer
                    else -> Color.Transparent
                }
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                date.dayOfMonth.toString(),
                color = if (isSelected) cs.onPrimary else cs.onSurface,
                fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
                style = MaterialTheme.typography.bodyMedium
            )
            Row(
                Modifier.height(6.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (hasMemory) Dot(if (isSelected) cs.onPrimary else cs.primary)
                if (hasEvent) Dot(if (isSelected) cs.onPrimary else cs.secondary)
                if (isToday && !hasMemory && !hasEvent) Dot(if (isSelected) cs.onPrimary else cs.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun Dot(color: Color) {
    Box(
        Modifier
            .size(5.dp)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Dot(color)
        Spacer(Modifier.width(6.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MemoryDialog(
    initial: Memory?,
    defaultDate: LocalDate,
    onDismiss: () -> Unit,
    onSave: (Memory) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var text by remember { mutableStateOf(initial?.text ?: "") }
    var date by remember { mutableStateOf(initial?.date ?: defaultDate) }
    var showDate by remember { mutableStateOf(false) }

    val suggestions = listOf("Erster Kuss", "Erstes Date", "Kennenlernen", "Erstes „Ich liebe dich“")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Neue Erinnerung" else "Erinnerung bearbeiten") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PickerButton(
                    icon = Icons.Filled.CalendarMonth,
                    text = date.format(longDate),
                    onClick = { showDate = true }
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Titel, z. B. Erster Kuss") },
                    singleLine = true,
                    keyboardOptions = SentenceKeyboard,
                    modifier = Modifier.fillMaxWidth()
                )
                if (title.isBlank()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        suggestions.chunked(2).forEach { rowItems ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                rowItems.forEach { s ->
                                    Box(
                                        Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(MaterialTheme.colorScheme.primaryContainer)
                                            .clickable { title = s }
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            s,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Eure Geschichte dazu") },
                    minLines = 4,
                    keyboardOptions = SentenceKeyboard,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank(),
                onClick = {
                    onSave(
                        (initial ?: Memory(date = date, title = "", text = ""))
                            .copy(date = date, title = title.trim(), text = text.trim())
                    )
                }
            ) { Text("Speichern") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Abbrechen") } }
    )

    if (showDate) {
        LoveDatePickerDialog(
            initial = date,
            onDismiss = { showDate = false },
            onPick = {
                date = it
                showDate = false
            }
        )
    }
}

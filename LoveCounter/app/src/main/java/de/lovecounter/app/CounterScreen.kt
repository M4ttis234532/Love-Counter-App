package de.lovecounter.app

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit

private data class Elapsed(
    val years: Long,
    val months: Long,
    val days: Long,
    val hours: Long,
    val minutes: Long,
    val seconds: Long,
    val totalDays: Long,
    val totalHours: Long,
    val totalMinutes: Long,
    val totalSeconds: Long
)

/** Zerlegt die Zeitspanne in Jahre, Monate, Tage, Stunden, Minuten, Sekunden. */
private fun elapsed(from: LocalDateTime, to: LocalDateTime): Elapsed {
    val years = ChronoUnit.YEARS.between(from, to)
    val a = from.plusYears(years)
    val months = ChronoUnit.MONTHS.between(a, to)
    val b = a.plusMonths(months)
    val days = ChronoUnit.DAYS.between(b, to)
    val c = b.plusDays(days)
    val hours = ChronoUnit.HOURS.between(c, to)
    val d = c.plusHours(hours)
    val minutes = ChronoUnit.MINUTES.between(d, to)
    val e = d.plusMinutes(minutes)
    val seconds = ChronoUnit.SECONDS.between(e, to)
    return Elapsed(
        years, months, days, hours, minutes, seconds,
        totalDays = ChronoUnit.DAYS.between(from, to),
        totalHours = ChronoUnit.HOURS.between(from, to),
        totalMinutes = ChronoUnit.MINUTES.between(from, to),
        totalSeconds = ChronoUnit.SECONDS.between(from, to)
    )
}

private data class Upcoming(val number: Long, val date: LocalDate, val daysUntil: Long)

private fun nextRecurring(start: LocalDate, today: LocalDate, months: Boolean): Upcoming {
    fun plus(n: Long): LocalDate = if (months) start.plusMonths(n) else start.plusYears(n)
    var n = if (months) ChronoUnit.MONTHS.between(start, today) else ChronoUnit.YEARS.between(start, today)
    if (n < 1) n = 1
    var date = plus(n)
    if (date.isBefore(today)) {
        n += 1
        date = plus(n)
    }
    return Upcoming(n, date, ChronoUnit.DAYS.between(today, date))
}

private fun whenText(daysUntil: Long): String = when (daysUntil) {
    0L -> "Heute 🎉"
    1L -> "Morgen"
    else -> "in $daysUntil Tagen"
}

private fun plural(n: Long, one: String, many: String) = "$n ${if (n == 1L) one else many}"

private val milestones = listOf(
    100L, 200L, 300L, 365L, 500L, 750L, 1000L, 1500L, 2000L, 2500L, 3000L, 3650L, 5000L, 7500L, 10000L
)

@Composable
fun CounterScreen(store: LoveStore) {
    val couple = store.couple
    val start = couple.start

    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay(1000)
        }
    }
    var showEdit by remember { mutableStateOf(false) }

    val future = start != null && start.isAfter(now)
    val e = if (start == null) null else if (future) elapsed(now, start) else elapsed(start, now)

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        // ---------- Kopfbereich ----------
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
                .background(LoveGradient)
                .statusBarsPadding()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BeatingHeart()
            Spacer(Modifier.height(12.dp))
            val names = listOf(couple.name1, couple.name2).filter { it.isNotBlank() }.joinToString("  ❤  ")
            Text(
                if (names.isBlank()) "Unsere Liebe" else names,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            if (start != null && e != null) {
                Spacer(Modifier.height(18.dp))
                Text(
                    if (future) "Es dauert noch" else "Wir sind zusammen seit",
                    color = Color.White.copy(alpha = 0.85f)
                )
                Text(
                    e.totalDays.de(),
                    fontSize = 68.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Text(
                    if (e.totalDays == 1L) "Tag" else "Tagen",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    listOf(
                        plural(e.years, "Jahr", "Jahre"),
                        plural(e.months, "Monat", "Monate"),
                        plural(e.days, "Tag", "Tage")
                    ).joinToString(" · "),
                    color = Color.White.copy(alpha = 0.9f)
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    (if (future) "bis zum " else "seit dem ") +
                        start.toLocalDate().format(longDate) + ", " + start.toLocalTime().format(timeFormat) + " Uhr",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center
                )
            }
        }

        // ---------- Inhalt ----------
        Column(
            Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (start == null || e == null) {
                LoveCard(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "Seit wann seid ihr ein Paar?",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Trag euer Datum ein und sieh, wie viele Tage, Stunden und Minuten ihr schon zusammen seid.",
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = { showEdit = true }) {
                            Icon(Icons.Filled.Favorite, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Datum eintragen")
                        }
                    }
                }
            } else {
                Text(
                    "Genau gezählt",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile(e.years, "Jahre", Modifier.weight(1f))
                        StatTile(e.months, "Monate", Modifier.weight(1f))
                        StatTile(e.days, "Tage", Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile(e.hours, "Stunden", Modifier.weight(1f))
                        StatTile(e.minutes, "Minuten", Modifier.weight(1f))
                        StatTile(e.seconds, "Sekunden", Modifier.weight(1f))
                    }
                }

                LoveCard(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "Insgesamt",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        TotalRow("Wochen", e.totalDays / 7)
                        TotalRow("Tage", e.totalDays)
                        TotalRow("Stunden", e.totalHours)
                        TotalRow("Minuten", e.totalMinutes)
                        TotalRow("Sekunden", e.totalSeconds)
                    }
                }

                if (!future) {
                    val today = now.toLocalDate()
                    val monthly = nextRecurring(start.toLocalDate(), today, months = true)
                    val yearly = nextRecurring(start.toLocalDate(), today, months = false)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        UpcomingCard(
                            "Nächster Monatstag",
                            whenText(monthly.daysUntil),
                            "${monthly.number}. Monat · ${monthly.date.format(shortDate)}",
                            Modifier.weight(1f)
                        )
                        UpcomingCard(
                            "Nächster Jahrestag",
                            whenText(yearly.daysUntil),
                            "${yearly.number}. Jahrestag · ${yearly.date.format(longDate)}",
                            Modifier.weight(1f)
                        )
                    }

                    val next = milestones.firstOrNull { it > e.totalDays }
                    if (next != null) {
                        val prev = milestones.lastOrNull { it <= e.totalDays } ?: 0L
                        val progress = (e.totalDays - prev).toFloat() / (next - prev).toFloat()
                        LoveCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(20.dp)) {
                                Text(
                                    "Nächster Meilenstein: ${next.de()} Tage",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "Noch ${(next - e.totalDays).de()} Tage",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(12.dp))
                                LinearProgressIndicator(
                                    progress = { progress.coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            }
                        }
                    }
                }

                OutlinedButton(onClick = { showEdit = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Datum & Namen ändern")
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    if (showEdit) {
        EditCoupleDialog(
            initial = couple,
            onDismiss = { showEdit = false },
            onSave = {
                store.updateCouple(it)
                showEdit = false
            }
        )
    }
}

@Composable
private fun BeatingHeart() {
    val transition = rememberInfiniteTransition(label = "heartbeat")
    val scale by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )
    Icon(
        Icons.Filled.Favorite,
        contentDescription = null,
        tint = Color.White,
        modifier = Modifier
            .size(56.dp)
            .scale(scale)
    )
}

@Composable
private fun StatTile(value: Long, label: String, modifier: Modifier = Modifier) {
    LoveCard(modifier) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                value.toString(),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TotalRow(label: String, value: Long) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value.de(),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun UpcomingCard(label: String, big: String, sub: String, modifier: Modifier = Modifier) {
    LoveCard(modifier) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Text(
                big,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(2.dp))
            Text(sub, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun EditCoupleDialog(initial: Couple, onDismiss: () -> Unit, onSave: (Couple) -> Unit) {
    var name1 by remember { mutableStateOf(initial.name1) }
    var name2 by remember { mutableStateOf(initial.name2) }
    var date by remember { mutableStateOf(initial.start?.toLocalDate()) }
    var time by remember { mutableStateOf(initial.start?.toLocalTime() ?: LocalTime.of(0, 0)) }
    var showDate by remember { mutableStateOf(false) }
    var showTime by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Unsere Geschichte") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name1,
                    onValueChange = { name1 = it },
                    label = { Text("Dein Name") },
                    singleLine = true,
                    keyboardOptions = WordsKeyboard,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = name2,
                    onValueChange = { name2 = it },
                    label = { Text("Name deines Schatzes") },
                    singleLine = true,
                    keyboardOptions = WordsKeyboard,
                    modifier = Modifier.fillMaxWidth()
                )
                PickerButton(
                    icon = Icons.Filled.CalendarMonth,
                    text = date?.format(longDate) ?: "Datum wählen",
                    onClick = { showDate = true }
                )
                PickerButton(
                    icon = Icons.Filled.AccessTime,
                    text = "Uhrzeit: " + time.format(timeFormat),
                    onClick = { showTime = true }
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = date != null,
                onClick = {
                    val d = date
                    if (d != null) {
                        onSave(Couple(name1.trim(), name2.trim(), LocalDateTime.of(d, time)))
                    }
                }
            ) { Text("Speichern") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Abbrechen") } }
    )

    if (showDate) {
        LoveDatePickerDialog(
            initial = date ?: LocalDate.now(),
            onDismiss = { showDate = false },
            onPick = {
                date = it
                showDate = false
            }
        )
    }
    if (showTime) {
        LoveTimePickerDialog(
            initial = time,
            onDismiss = { showTime = false },
            onPick = {
                time = it
                showTime = false
            }
        )
    }
}

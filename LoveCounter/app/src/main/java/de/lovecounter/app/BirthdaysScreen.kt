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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.time.format.TextStyle
import java.util.Locale

private val relationSuggestions = listOf(
    "Mama", "Papa", "Schwester", "Bruder", "Oma", "Opa", "Tante", "Onkel", "Freund", "Freundin"
)

private fun Birthday.dayMonthText(): String =
    day.toString() + ". " + Month.of(month).getDisplayName(TextStyle.FULL, Locale.GERMAN)

@Composable
fun BirthdaysScreen(store: LoveStore) {
    val cs = MaterialTheme.colorScheme
    val today = LocalDate.now()
    var showDialog by remember { mutableStateOf(false) }
    var dialogItem by remember { mutableStateOf<Birthday?>(null) }

    // Der nächste Geburtstag steht ganz oben.
    val sorted = store.birthdays.sortedBy { it.nextDate(today) }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 96.dp)) {
            item(key = "header") {
                GradientHeader("Geburtstage", "Familie und Freunde nie mehr vergessen")
            }

            if (sorted.isEmpty()) {
                item(key = "empty") {
                    LoveCard(
                        Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Filled.Cake,
                                null,
                                tint = cs.primary,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Noch keine Geburtstage",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Trag den Geburtstag von Mama, Papa, Geschwistern, Großeltern und allen anderen ein. Mit dem + legst du los.",
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                item(key = "space") { Spacer(Modifier.height(8.dp)) }
                items(sorted, key = { it.id }) { b ->
                    BirthdayCard(b, today) {
                        dialogItem = b
                        showDialog = true
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                dialogItem = null
                showDialog = true
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp),
            containerColor = cs.primary,
            contentColor = cs.onPrimary
        ) { Icon(Icons.Filled.Add, contentDescription = "Geburtstag hinzufügen") }
    }

    if (showDialog) {
        val current = dialogItem
        BirthdayDialog(
            initial = current,
            onDismiss = { showDialog = false },
            onSave = {
                store.upsertBirthday(it)
                showDialog = false
            },
            onDelete = if (current != null) ({
                store.deleteBirthday(current.id)
                showDialog = false
            }) else null
        )
    }
}

@Composable
private fun BirthdayCard(b: Birthday, today: LocalDate, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val days = ChronoUnit.DAYS.between(today, b.nextDate(today))
    val whenText = when (days) {
        0L -> "Heute 🎉"
        1L -> "Morgen"
        else -> "in $days Tagen"
    }
    val age = b.turningAge(today)
    LoveCard(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp),
        onClick = onClick
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    b.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (b.relation.isNotBlank()) {
                    Text(b.relation, color = cs.onSurfaceVariant)
                }
                Text(
                    b.dayMonthText() + (if (b.year != null) " " + b.year else ""),
                    style = MaterialTheme.typography.labelMedium,
                    color = cs.onSurfaceVariant
                )
                if (age != null && age > 0) {
                    Text(
                        if (days == 0L) "wird heute $age" else "wird $age",
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.primary
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Text(
                whenText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (days <= 7) cs.primary else cs.onSurfaceVariant
            )
        }
    }
}

/** Dialog zum Anlegen und Bearbeiten eines Geburtstags. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BirthdayDialog(
    initial: Birthday?,
    onDismiss: () -> Unit,
    onSave: (Birthday) -> Unit,
    onDelete: (() -> Unit)?
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var relation by remember { mutableStateOf(initial?.relation ?: "") }
    var day by remember { mutableStateOf(initial?.day?.toString() ?: "") }
    var month by remember { mutableStateOf(initial?.month?.toString() ?: "") }
    var year by remember { mutableStateOf(initial?.year?.toString() ?: "") }
    var confirmDelete by remember { mutableStateOf(false) }

    val dayInt = day.toIntOrNull()
    val monthInt = month.toIntOrNull()
    val yearInt = year.toIntOrNull()
    val dateOk = monthInt != null && monthInt in 1..12 &&
        dayInt != null && dayInt >= 1 && dayInt <= YearMonth.of(2024, monthInt).lengthOfMonth()
    val yearOk = year.isEmpty() ||
        (year.length == 4 && yearInt != null && yearInt in 1900..LocalDate.now().year)
    val canSave = name.isNotBlank() && dateOk && yearOk

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Neuer Geburtstag" else "Geburtstag bearbeiten") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
                    keyboardOptions = SentenceKeyboard,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = relation,
                    onValueChange = { relation = it },
                    label = { Text("Wer ist das? (z. B. Mama)") },
                    singleLine = true,
                    keyboardOptions = SentenceKeyboard,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    relationSuggestions.forEach { s ->
                        FilterChip(
                            selected = relation == s,
                            onClick = { relation = s },
                            label = { Text(s) }
                        )
                    }
                }
                Text("Geburtstag", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = day,
                        onValueChange = { v -> if (v.length <= 2 && v.all { it.isDigit() }) day = v },
                        label = { Text("Tag") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = month,
                        onValueChange = { v -> if (v.length <= 2 && v.all { it.isDigit() }) month = v },
                        label = { Text("Monat") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = year,
                        onValueChange = { v -> if (v.length <= 4 && v.all { it.isDigit() }) year = v },
                        label = { Text("Jahr") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1.4f)
                    )
                }
                Text(
                    if (year.isNotEmpty() && !yearOk) "Bitte ein gültiges Geburtsjahr (4 Ziffern) eingeben."
                    else "Das Geburtsjahr ist optional. Mit Jahr zeigt die App auch das neue Alter an.",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (year.isNotEmpty() && !yearOk) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant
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
                        Text("Geburtstag löschen", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = canSave,
                onClick = {
                    onSave(
                        (initial ?: Birthday(name = "", relation = "", month = 1, day = 1)).copy(
                            name = name.trim(),
                            relation = relation.trim(),
                            month = monthInt ?: 1,
                            day = dayInt ?: 1,
                            year = if (year.isEmpty()) null else yearInt
                        )
                    )
                }
            ) { Text("Speichern") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Abbrechen") } }
    )

    if (confirmDelete && onDelete != null) {
        ConfirmDialog(
            title = "Geburtstag löschen?",
            text = "\"${name.ifBlank { "Dieser Eintrag" }}\" wird endgültig gelöscht.",
            confirmLabel = "Löschen",
            onConfirm = {
                confirmDelete = false
                onDelete()
            },
            onDismiss = { confirmDelete = false }
        )
    }
}

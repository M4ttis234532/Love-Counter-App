package de.lovecounter.app

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedOutputStream
import java.io.File
import java.time.DateTimeException
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.Locale
import java.util.UUID
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Eintrag im Kalender, z. B. "Erster Kuss". */
data class Memory(
    val id: String = UUID.randomUUID().toString(),
    val date: LocalDate,
    val title: String,
    val text: String
)

/** Größeres Ereignis, z. B. gemeinsamer Urlaub, mit Foto-Galerie. */
data class LoveEvent(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val startDate: LocalDate,
    val endDate: LocalDate? = null,
    val description: String = "",
    /** Dateinamen der Fotos im App-Speicher (Ordner "photos"). */
    val photos: List<String> = emptyList()
)

data class Couple(
    val name1: String = "",
    val name2: String = "",
    val start: LocalDateTime? = null
)

/** Kategorien im Notizbuch. Allergien stehen bewusst ganz oben. */
enum class NoteCategory(val label: String, val emoji: String) {
    ALLERGIES("Allergien", "⚠️"),
    LIKES("Mag", "💗"),
    DISLIKES("Mag nicht", "🚫"),
    FOOD("Essen & Trinken", "🍽️"),
    IMPORTANT("Wichtig", "⭐"),
    PAST("Vergangenheit", "📖"),
    SCHOOL("Schulzeit", "🎒"),
    PEOPLE("Familie & Freunde", "👪"),
    OTHER("Sonstiges", "📝")
}

/** Notiz über die andere Person, z. B. "Mag keine Oliven" oder "Allergisch gegen Nüsse". */
data class Note(
    val id: String = UUID.randomUUID().toString(),
    val category: NoteCategory,
    val title: String,
    val text: String,
    val created: LocalDate = LocalDate.now(),
    val updated: LocalDate = LocalDate.now()
)

/** Geburtstag einer Person, z. B. "Mama" am 12. März. Das Geburtsjahr ist optional. */
data class Birthday(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val relation: String,
    val month: Int,
    val day: Int,
    val year: Int? = null
)

/** Der Geburtstag in einem bestimmten Jahr (29.2. wird in Nicht-Schaltjahren zum 28.2.). */
fun Birthday.dateIn(year: Int): LocalDate =
    try {
        LocalDate.of(year, month, day)
    } catch (e: DateTimeException) {
        LocalDate.of(year, 2, 28)
    }

/** Der nächste Geburtstag ab heute (heute selbst zählt mit). */
fun Birthday.nextDate(today: LocalDate = LocalDate.now()): LocalDate {
    val thisYear = dateIn(today.year)
    return if (thisYear.isBefore(today)) dateIn(today.year + 1) else thisYear
}

/** Alter, das die Person am nächsten Geburtstag erreicht (null ohne Geburtsjahr). */
fun Birthday.turningAge(today: LocalDate = LocalDate.now()): Int? =
    year?.let { nextDate(today).year - it }

/** Macht aus einem Titel einen gültigen Datei-/Ordnernamen. */
fun safeFileName(raw: String, fallback: String = "Album"): String {
    val cleaned = raw
        .replace(Regex("[\\\\/:*?\"<>|\\r\\n\\t]"), "_")
        .trim()
        .trim('.')
        .take(60)
        .trim()
    return cleaned.ifBlank { fallback }
}

/**
 * Hält alle Daten im Speicher (Compose-State) und sichert sie als JSON
 * in den SharedPreferences. Fotos werden in den App-Speicher kopiert.
 */
class LoveStore(private val context: Context) {

    private val prefs = context.getSharedPreferences("love_counter", Context.MODE_PRIVATE)

    var couple by mutableStateOf(Couple())
        private set
    val memories = mutableStateListOf<Memory>()
    val events = mutableStateListOf<LoveEvent>()
    val notes = mutableStateListOf<Note>()
    val birthdays = mutableStateListOf<Birthday>()

    init {
        load()
    }

    // ---------- Paar ----------

    fun updateCouple(value: Couple) {
        couple = value
        save()
    }

    // ---------- Kalender-Einträge ----------

    fun upsertMemory(memory: Memory) {
        val i = memories.indexOfFirst { it.id == memory.id }
        if (i >= 0) memories[i] = memory else memories.add(memory)
        save()
    }

    fun deleteMemory(id: String) {
        memories.removeAll { it.id == id }
        save()
    }

    // ---------- Geburtstage ----------

    fun upsertBirthday(birthday: Birthday) {
        val i = birthdays.indexOfFirst { it.id == birthday.id }
        if (i >= 0) birthdays[i] = birthday else birthdays.add(birthday)
        save()
    }

    fun deleteBirthday(id: String) {
        birthdays.removeAll { it.id == id }
        save()
    }

    // ---------- Notizbuch ----------

    fun upsertNote(note: Note) {
        val i = notes.indexOfFirst { it.id == note.id }
        if (i >= 0) notes[i] = note else notes.add(note)
        save()
    }

    fun deleteNote(id: String) {
        notes.removeAll { it.id == id }
        save()
    }

    // ---------- Events ----------

    fun upsertEvent(event: LoveEvent) {
        val i = events.indexOfFirst { it.id == event.id }
        if (i >= 0) events[i] = event else events.add(event)
        save()
    }

    fun deleteEvent(id: String) {
        events.firstOrNull { it.id == id }?.photos?.forEach { photoFile(it).delete() }
        events.removeAll { it.id == id }
        save()
    }

    fun photoFile(name: String): File = File(File(context.filesDir, "photos"), name)

    /** Kopiert die gewählten Bilder in den App-Speicher und hängt sie an das Event an. */
    suspend fun addPhotos(eventId: String, uris: List<Uri>) {
        val names = withContext(Dispatchers.IO) {
            val dir = File(context.filesDir, "photos").apply { mkdirs() }
            uris.mapNotNull { uri ->
                try {
                    val name = UUID.randomUUID().toString() + ".jpg"
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        File(dir, name).outputStream().use { out -> input.copyTo(out) }
                    }
                    name
                } catch (e: Exception) {
                    null
                }
            }
        }
        val i = events.indexOfFirst { it.id == eventId }
        if (i >= 0 && names.isNotEmpty()) {
            events[i] = events[i].copy(photos = events[i].photos + names)
            save()
        }
    }

    fun removePhoto(eventId: String, name: String) {
        photoFile(name).delete()
        val i = events.indexOfFirst { it.id == eventId }
        if (i >= 0) {
            events[i] = events[i].copy(photos = events[i].photos.filter { it != name })
            save()
        }
    }

    // ---------- Export ----------

    /**
     * Packt die Fotos der Alben (Events) in eine ZIP-Datei: pro Album ein Ordner mit
     * durchnummerierten Fotos in Originalqualität und einer Info.txt.
     */
    suspend fun exportEventsZip(target: Uri, list: List<LoveEvent>): Boolean = withContext(Dispatchers.IO) {
        try {
            val output = context.contentResolver.openOutputStream(target) ?: return@withContext false
            ZipOutputStream(BufferedOutputStream(output)).use { zip ->
                // Fotos sind schon komprimiert, deshalb ohne Kompression: schnell und gleich groß.
                zip.setLevel(Deflater.NO_COMPRESSION)
                val usedFolders = HashSet<String>()
                list.forEach { ev ->
                    var folder = safeFileName(ev.title)
                    var counter = 2
                    while (!usedFolders.add(folder.lowercase(Locale.ROOT))) {
                        folder = safeFileName(ev.title) + " (" + counter + ")"
                        counter++
                    }

                    val info = buildString {
                        appendLine(ev.title)
                        appendLine(ev.rangeText())
                        if (ev.description.isNotBlank()) {
                            appendLine()
                            appendLine(ev.description)
                        }
                        appendLine()
                        appendLine("Fotos: " + ev.photos.size)
                    }
                    zip.putNextEntry(ZipEntry("$folder/Info.txt"))
                    zip.write(info.toByteArray(Charsets.UTF_8))
                    zip.closeEntry()

                    ev.photos.forEachIndexed { index, name ->
                        val file = photoFile(name)
                        if (file.exists()) {
                            val number = String.format(Locale.US, "%03d", index + 1)
                            zip.putNextEntry(ZipEntry("$folder/$number.jpg"))
                            file.inputStream().use { it.copyTo(zip) }
                            zip.closeEntry()
                        }
                    }
                }
            }
            true
        } catch (e: Exception) {
            false
        }
    }

    // ---------- Speichern / Laden ----------

    private fun save() {
        val root = JSONObject()
        root.put("name1", couple.name1)
        root.put("name2", couple.name2)
        couple.start?.let { root.put("start", it.toString()) }

        val memArray = JSONArray()
        memories.forEach { m ->
            memArray.put(
                JSONObject()
                    .put("id", m.id)
                    .put("date", m.date.toString())
                    .put("title", m.title)
                    .put("text", m.text)
            )
        }
        root.put("memories", memArray)

        val evArray = JSONArray()
        events.forEach { e ->
            val o = JSONObject()
                .put("id", e.id)
                .put("title", e.title)
                .put("start", e.startDate.toString())
                .put("description", e.description)
            e.endDate?.let { o.put("end", it.toString()) }
            o.put("photos", JSONArray(e.photos))
            evArray.put(o)
        }
        root.put("events", evArray)

        val noteArray = JSONArray()
        notes.forEach { n ->
            noteArray.put(
                JSONObject()
                    .put("id", n.id)
                    .put("category", n.category.name)
                    .put("title", n.title)
                    .put("text", n.text)
                    .put("created", n.created.toString())
                    .put("updated", n.updated.toString())
            )
        }
        root.put("notes", noteArray)

        val birthdayArray = JSONArray()
        birthdays.forEach { b ->
            val o = JSONObject()
                .put("id", b.id)
                .put("name", b.name)
                .put("relation", b.relation)
                .put("month", b.month)
                .put("day", b.day)
            if (b.year != null) o.put("year", b.year)
            birthdayArray.put(o)
        }
        root.put("birthdays", birthdayArray)

        prefs.edit().putString("data", root.toString()).apply()
    }

    private fun load() {
        val raw = prefs.getString("data", null) ?: return
        try {
            val root = JSONObject(raw)
            val startText = root.optString("start")
            couple = Couple(
                name1 = root.optString("name1"),
                name2 = root.optString("name2"),
                start = if (startText.isNotBlank()) LocalDateTime.parse(startText) else null
            )

            val memArray = root.optJSONArray("memories") ?: JSONArray()
            for (i in 0 until memArray.length()) {
                val o = memArray.getJSONObject(i)
                memories.add(
                    Memory(
                        id = o.getString("id"),
                        date = LocalDate.parse(o.getString("date")),
                        title = o.optString("title"),
                        text = o.optString("text")
                    )
                )
            }

            val evArray = root.optJSONArray("events") ?: JSONArray()
            for (i in 0 until evArray.length()) {
                val o = evArray.getJSONObject(i)
                val photoArray = o.optJSONArray("photos") ?: JSONArray()
                val photos = ArrayList<String>()
                for (j in 0 until photoArray.length()) photos.add(photoArray.getString(j))
                val endText = o.optString("end")
                events.add(
                    LoveEvent(
                        id = o.getString("id"),
                        title = o.optString("title"),
                        startDate = LocalDate.parse(o.getString("start")),
                        endDate = if (endText.isNotBlank()) LocalDate.parse(endText) else null,
                        description = o.optString("description"),
                        photos = photos
                    )
                )
            }

            val noteArray = root.optJSONArray("notes") ?: JSONArray()
            for (i in 0 until noteArray.length()) {
                val o = noteArray.getJSONObject(i)
                val created = runCatching { LocalDate.parse(o.optString("created")) }.getOrDefault(LocalDate.now())
                val updated = runCatching { LocalDate.parse(o.optString("updated")) }.getOrDefault(created)
                notes.add(
                    Note(
                        id = o.getString("id"),
                        category = NoteCategory.entries.firstOrNull { it.name == o.optString("category") }
                            ?: NoteCategory.OTHER,
                        title = o.optString("title"),
                        text = o.optString("text"),
                        created = created,
                        updated = updated
                    )
                )
            }

            val birthdayArray = root.optJSONArray("birthdays") ?: JSONArray()
            for (i in 0 until birthdayArray.length()) {
                val o = birthdayArray.getJSONObject(i)
                birthdays.add(
                    Birthday(
                        id = o.getString("id"),
                        name = o.optString("name"),
                        relation = o.optString("relation"),
                        month = o.getInt("month"),
                        day = o.getInt("day"),
                        year = if (o.has("year")) o.getInt("year") else null
                    )
                )
            }
        } catch (e: Exception) {
            // Beschädigte Daten ignorieren, App startet dann leer.
        }
    }
}

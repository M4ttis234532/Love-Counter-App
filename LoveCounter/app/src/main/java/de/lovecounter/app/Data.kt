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
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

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
        } catch (e: Exception) {
            // Beschädigte Daten ignorieren, App startet dann leer.
        }
    }
}

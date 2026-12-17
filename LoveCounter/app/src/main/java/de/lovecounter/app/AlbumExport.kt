package de.lovecounter.app

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/** Kleiner "Bitte warten"-Dialog, der sich nicht wegklicken lässt. */
@Composable
fun BusyDialog(title: String, text: String) {
    AlertDialog(
        onDismissRequest = {},
        title = { Text(title) },
        text = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
                Spacer(Modifier.width(16.dp))
                Text(text)
            }
        },
        confirmButton = {}
    )
}

/**
 * Liefert eine Funktion, die Alben als ZIP exportiert: Der Nutzer wählt den Speicherort,
 * danach werden die Fotos gepackt (mit "Bitte warten"-Dialog) und am Ende kommt eine Meldung.
 */
@Composable
fun rememberAlbumExporter(store: LoveStore): (List<LoveEvent>, String) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pending by remember { mutableStateOf<List<LoveEvent>>(emptyList()) }
    var exporting by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            val list = pending
            scope.launch {
                exporting = true
                val ok = store.exportEventsZip(uri, list)
                exporting = false
                Toast.makeText(
                    context,
                    if (ok) "Export fertig" else "Export fehlgeschlagen",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    if (exporting) {
        BusyDialog("Exportiere …", "Die Fotos werden in eine ZIP-Datei gepackt.")
    }

    return { events, fileName ->
        pending = events
        launcher.launch(fileName)
    }
}

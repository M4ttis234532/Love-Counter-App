package de.lovecounter.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val store = LoveStore(applicationContext)
        setContent {
            LoveTheme {
                LoveApp(store)
            }
        }
    }
}

@Composable
fun LoveApp(store: LoveStore) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var openEventId by rememberSaveable { mutableStateOf<String?>(null) }

    val openEvent = store.events.firstOrNull { it.id == openEventId }
    BackHandler(enabled = openEvent != null) { openEventId = null }

    if (openEvent != null) {
        EventDetailScreen(store = store, event = openEvent, onBack = { openEventId = null })
        return
    }

    val cs = MaterialTheme.colorScheme
    Scaffold(
        containerColor = cs.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            NavigationBar(containerColor = cs.surface) {
                val colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = cs.primary,
                    selectedTextColor = cs.primary,
                    indicatorColor = cs.primaryContainer
                )
                NavigationBarItem(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    icon = { Icon(Icons.Filled.Favorite, contentDescription = null) },
                    label = { Text("Zähler") },
                    colors = colors
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    icon = { Icon(Icons.Filled.CalendarMonth, contentDescription = null) },
                    label = { Text("Kalender") },
                    colors = colors
                )
                NavigationBarItem(
                    selected = tab == 2,
                    onClick = { tab = 2 },
                    icon = { Icon(Icons.Filled.Flight, contentDescription = null) },
                    label = { Text("Events") },
                    colors = colors
                )
                NavigationBarItem(
                    selected = tab == 3,
                    onClick = { tab = 3 },
                    icon = { Icon(Icons.Filled.Book, contentDescription = null) },
                    label = { Text("Notizbuch") },
                    colors = colors
                )
                NavigationBarItem(
                    selected = tab == 4,
                    onClick = { tab = 4 },
                    icon = { Icon(Icons.Filled.Cake, contentDescription = null) },
                    label = { Text("Geburtstage", maxLines = 1, fontSize = 11.sp) },
                    colors = colors
                )
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when (tab) {
                0 -> CounterScreen(store)
                1 -> CalendarScreen(store, onOpenEvent = { openEventId = it })
                2 -> EventsScreen(store, onOpen = { openEventId = it })
                3 -> NotebookScreen(store)
                else -> BirthdaysScreen(store)
            }
        }
    }
}

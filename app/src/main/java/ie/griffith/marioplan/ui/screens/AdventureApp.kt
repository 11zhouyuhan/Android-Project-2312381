package ie.griffith.marioplan.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ie.griffith.marioplan.LevelMapActivity
import ie.griffith.marioplan.R
import ie.griffith.marioplan.data.TaskDatabase
import ie.griffith.marioplan.data.dateKey
import ie.griffith.marioplan.model.Quest
import ie.griffith.marioplan.model.Screen
import ie.griffith.marioplan.model.currentDay
import ie.griffith.marioplan.ui.components.AddQuestDialog
import kotlinx.coroutines.delay

// Root composable: holds the app state and switches between the three screens (Home, Map, Progress).
@Composable
fun AdventureApp() {
    val context = LocalContext.current
    // SQLite database: every change to a task is also saved here.
    val db = remember { TaskDatabase(context) }
    // State: which screen is shown. When it changes, Compose redraws the screen.
    var screen by rememberSaveable { mutableStateOf(Screen.Home) }
    var today by remember { mutableStateOf(currentDay()) }
    var selected by rememberSaveable { mutableStateOf(today) }
    var showAdd by rememberSaveable { mutableStateOf(false) }
    // Keep "today" in step with the phone / emulator clock.
    // If the date changes (e.g. after midnight) the calendar moves on by itself.
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            val now = currentDay()
            if (now != today) {
                if (selected == today) selected = now
                today = now
            }
        }
    }
    // The list of tasks, loaded from the database when the app starts.
    // mutableStateListOf makes the UI update when a task changes.
    val quests = remember {
        mutableStateListOf<Quest>().apply { addAll(db.getAll()) }
    }
    // Only the tasks of the day chosen in the calendar are shown.
    val selectedKey = selected.dateKey()
    val dayQuests = quests.filter { it.date == selectedKey }
    // Values for the progress bar, calculated from the selected day's tasks.
    val completed = dayQuests.count { it.done }
    val progress = if (dayQuests.isEmpty()) 0f else completed.toFloat() / dayQuests.size
    // Flips a task between done and not done (used by tapping a task or a monster).
    val toggle: (Int) -> Unit = { id ->
        val index = quests.indexOfFirst { it.id == id }
        if (index >= 0) {
            val updated = quests[index].copy(done = !quests[index].done)
            quests[index] = updated
            db.updateDone(updated.id, updated.done)
        }
    }
    val mapLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data = result.data
        if (data != null) {
            val doneIds = data.getIntArrayExtra("doneIds")?.toSet() ?: emptySet()
            for (i in quests.indices) {
                // The map only knows the selected day, so leave other days untouched.
                if (quests[i].date != selectedKey) continue
                val nowDone = quests[i].id in doneIds
                // Only touch the database when a quest actually changed.
                if (quests[i].done != nowDone) {
                    quests[i] = quests[i].copy(done = nowDone)
                    db.updateDone(quests[i].id, nowDone)
                }
            }
            if (data.getBooleanExtra("goProgress", false)) {
                screen = Screen.Progress
            }
        }
    }
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 16.dp)
        ) {
            // System back button: Map and Progress go back to Home; Home closes the app.
            BackHandler(enabled = screen != Screen.Home) {
                screen = Screen.Home
            }
            when (screen) {
                Screen.Home -> HomeScreen(
                    quests = dayQuests,
                    today = today,
                    selected = selected,
                    onDay = { selected = it },
                    progress = progress,
                    completed = completed,
                    onToggle = toggle,
                    onAdd = { showAdd = true },
                    // Explicit intent: open LevelMapActivity and send it the tasks as extras.
                    onMap = {
                        val intent = Intent(context, LevelMapActivity::class.java).apply {
                            putExtra("ids", dayQuests.map { it.id }.toIntArray())
                            putExtra("titles", dayQuests.map { it.title }.toTypedArray())
                            putExtra("times", dayQuests.map { it.time }.toTypedArray())
                            putExtra("monsters", dayQuests.map { it.monster }.toTypedArray())
                            putExtra("afternoon", dayQuests.map { it.afternoon }.toBooleanArray())
                            putExtra("done", dayQuests.map { it.done }.toBooleanArray())
                            putExtra("images", dayQuests.map { it.image }.toIntArray())
                            putExtra("year", selected.year)
                            putExtra("month", selected.month)
                            putExtra("day", selected.day)
                        }
                        mapLauncher.launch(intent)
                    }
                )

                Screen.Map -> MapScreen(
                    quests = dayQuests,
                    selected = selected,
                    progress = progress,
                    completed = completed,
                    onToggle = toggle,
                    onProgress = { screen = Screen.Progress },
                    onBack = { screen = Screen.Home }
                )

                Screen.Progress -> ProgressScreen(
                    total = dayQuests.size,
                    completed = completed,
                    progress = progress,
                    selected = selected,
                    allQuests = quests,
                    onHome = { screen = Screen.Home }
                )
            }
        }
    }
    // Dialog for adding a new task; the new task gets a default time and monster.
    if (showAdd) {
        AddQuestDialog(
            onDismiss = { showAdd = false },
            onAdd = { title, afternoon ->
                val quest = Quest(
                    id = (quests.maxOfOrNull { it.id } ?: 0) + 1,
                    title = title,
                    time = if (afternoon) "15:00" else "10:00",
                    monster = "Forest sprite",
                    afternoon = afternoon,
                    done = false,
                    image = R.drawable.monster_sprite,
                    date = selectedKey
                )
                quests.add(quest)
                db.insert(quest)
                showAdd = false
            }
        )
    }
}
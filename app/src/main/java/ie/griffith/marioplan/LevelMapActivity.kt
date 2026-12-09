package ie.griffith.marioplan

import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ie.griffith.marioplan.data.TaskDatabase
import ie.griffith.marioplan.data.dateKey
import ie.griffith.marioplan.model.DayKey
import ie.griffith.marioplan.model.Quest
import ie.griffith.marioplan.sensor.ShakeDetector
import ie.griffith.marioplan.ui.screens.MapScreen
import ie.griffith.marioplan.ui.theme.AdventureTheme
import kotlin.math.max

//Opened with an explicit intent from the Calendar Home screen.
class LevelMapActivity : ComponentActivity() {

    private val quests = mutableStateListOf<Quest>()

    // Strength of the current movement (0..1) for the power bar.
    private val shakePower = mutableFloatStateOf(0f)
    private lateinit var sensorManager: SensorManager
    private lateinit var shakeDetector: ShakeDetector
    // Database that stores the tasks, so a defeated monster is saved at once.
    private lateinit var db: TaskDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        db = TaskDatabase(this)
        // The day chosen on the Home screen arrives as intent extras.
        val selected = DayKey(
            intent.getIntExtra("year", 2026),
            intent.getIntExtra("month", 0),
            intent.getIntExtra("day", 1)
        )
        // The tasks come from the database (not from the intent), so they are
        // always up to date, even after the screen has been rotated.
        val dayKey = selected.dateKey()
        db.loadAll { all -> quests.addAll(all.filter { it.date == dayKey }) }
        // Sensor setup: get the system sensor service and create the shake detector.
        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        shakeDetector = ShakeDetector(
            onShake = { hitMonster() },
            onForce = { force ->
                // The power bar rises at once and falls slowly.
                val level = (force / MAX_FORCE).coerceIn(0f, 1f)
                shakePower.floatValue = max(level, shakePower.floatValue * 0.85f)
            }
        )
        setContent {
            AdventureTheme {
                val completed = quests.count { it.done }
                val progress = if (quests.isEmpty()) 0f else completed.toFloat() / quests.size
                // Hits already taken by the monster that will be hit next.
                val currentHits = quests.firstOrNull { !it.done }?.hits ?: 0
                BackHandler { sendResultAndFinish(quests, false) }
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
                        MapScreen(
                            quests = quests,
                            selected = selected,
                            progress = progress,
                            completed = completed,
                            onToggle = { id ->
                                val index = quests.indexOfFirst { it.id == id }
                                if (index >= 0) {
                                    // Flip the task, reset its hits and save both in the database.
                                    val updated = quests[index].copy(
                                        done = !quests[index].done,
                                        hits = 0
                                    )
                                    quests[index] = updated
                                    db.updateDone(updated.id, updated.done)
                                    db.updateHits(updated.id, 0)
                                }
                            },
                            onProgress = { sendResultAndFinish(quests, true) },
                            onBack = { sendResultAndFinish(quests, false) },
                            shakePower = shakePower.floatValue,
                            hits = currentHits,
                            hitsNeeded = HITS_NEEDED
                        )
                    }
                }
            }
        }
    }
    // Start listening when the screen is visible
    override fun onResume() {
        super.onResume()
        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (accelerometer != null) {
            sensorManager.registerListener(
                shakeDetector, accelerometer, SensorManager.SENSOR_DELAY_UI
            )
        } else {
            Toast.makeText(this, "No accelerometer on this device", Toast.LENGTH_SHORT).show()
        }
    }

    // and stop when it is not, to save battery.
    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(shakeDetector)
    }
    // Each shake hits the first monster that is not defeated yet.
    // The hits are saved in the database; after HITS_NEEDED hits the monster
    // is defeated and its task is done.
    private fun hitMonster() {
        val index = quests.indexOfFirst { !it.done }
        if (index < 0) {
            val message = if (quests.isEmpty()) {
                "No quests on this day"
            } else {
                "All monsters are already defeated"
            }
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
            return
        }
        val quest = quests[index]
        val newHits = quest.hits + 1
        if (newHits >= HITS_NEEDED) {
            // Defeated: mark the task as done and clear its hits.
            quests[index] = quest.copy(done = true, hits = 0)
            db.updateDone(quest.id, true)
            db.updateHits(quest.id, 0)
            Toast.makeText(this, "You defeated ${quest.monster}!", Toast.LENGTH_SHORT).show()
        } else {
            // Not defeated yet: keep the new hit count so the health bar is remembered.
            quests[index] = quest.copy(hits = newHits)
            db.updateHits(quest.id, newHits)
        }
    }

    // Sends the finished tasks back to MainActivity, then closes this screen.
    private fun sendResultAndFinish(quests: List<Quest>, goProgress: Boolean) {
        val data = Intent().apply {
            putExtra("doneIds", quests.filter { it.done }.map { it.id }.toIntArray())
            putExtra("goProgress", goProgress)
        }
        setResult(RESULT_OK, data)
        finish()
    }

    companion object {
        // Number of shakes needed to defeat one monster.
        private const val HITS_NEEDED = 3

        // Force that fills the power bar completely.
        private const val MAX_FORCE = 10f
    }
}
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ie.griffith.marioplan.model.DayKey
import ie.griffith.marioplan.model.Quest
import ie.griffith.marioplan.sensor.ShakeDetector
import ie.griffith.marioplan.ui.screens.MapScreen
import ie.griffith.marioplan.ui.theme.AdventureTheme


//opened with an explicit intent from the Calendar Home screen.
class LevelMapActivity : ComponentActivity() {

    private val quests = mutableStateListOf<Quest>()
    private lateinit var sensorManager: SensorManager
    private lateinit var shakeDetector: ShakeDetector

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ids = intent.getIntArrayExtra("ids") ?: intArrayOf()
        val titles = intent.getStringArrayExtra("titles") ?: emptyArray()
        val times = intent.getStringArrayExtra("times") ?: emptyArray()
        val monsters = intent.getStringArrayExtra("monsters") ?: emptyArray()
        val afternoon = intent.getBooleanArrayExtra("afternoon") ?: booleanArrayOf()
        val done = intent.getBooleanArrayExtra("done") ?: booleanArrayOf()
        val images = intent.getIntArrayExtra("images") ?: intArrayOf()
        val selected = DayKey(
            intent.getIntExtra("year", 2026),
            intent.getIntExtra("month", 0),
            intent.getIntExtra("day", 1)
        )
        val startQuests = ids.indices.map { i ->
            Quest(ids[i], titles[i], times[i], monsters[i], afternoon[i], done[i], images[i])
        }
        quests.addAll(startQuests)
        // Sensor setup: get the system sensor service and create the shake detector.
        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        shakeDetector = ShakeDetector { defeatNextMonster() }
        setContent {
            AdventureTheme {
                val completed = quests.count { it.done }
                val progress = if (quests.isEmpty()) 0f else completed.toFloat() / quests.size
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
                                    quests[index] = quests[index].copy(done = !quests[index].done)
                                }
                            },
                            onProgress = { sendResultAndFinish(quests, true) },
                            onBack = { sendResultAndFinish(quests, false) }
                        )
                    }
                }
            }
        }
    }
    // Start listening when the screen is visible ...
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

    // ... and stop when it is not, to save battery.
    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(shakeDetector)
    }

    // A shake defeats the first monster that is not defeated yet.
    private fun defeatNextMonster() {
        val index = quests.indexOfFirst { !it.done }
        if (index >= 0) {
            quests[index] = quests[index].copy(done = true)
            Toast.makeText(this, "You defeated ${quests[index].monster}!", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "All monsters are already defeated", Toast.LENGTH_SHORT).show()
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
}
package ie.griffith.marioplan

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import ie.griffith.marioplan.ui.screens.AdventureApp
import ie.griffith.marioplan.ui.theme.AdventureTheme

// The only entry point of the app: it shows the Calendar Home / Progress screens.
// The Level Map is a separate activity (LevelMapActivity) opened with an intent.
class MainActivity : ComponentActivity() {
    // Called when the activity is created.
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // setContent replaces the old XML layout: the whole UI is written in Compose.
        setContent {
            // The theme gives every screen the same colors.
            AdventureTheme {
                AdventureApp()
            }
        }
    }
}


package ie.griffith.marioplan.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ie.griffith.marioplan.R
import ie.griffith.marioplan.model.DayKey
import ie.griffith.marioplan.model.Quest
import ie.griffith.marioplan.ui.components.Header
import ie.griffith.marioplan.ui.components.MainButton
import ie.griffith.marioplan.ui.components.PaperCard
import ie.griffith.marioplan.ui.components.ProgressSummary

// Level Map screen: shows each task as a monster on a platform; a shake hits the next monster.
@Composable
fun MapScreen(
    quests: List<Quest>,
    selected: DayKey,
    progress: Float,
    completed: Int,
    onToggle: (Int) -> Unit,
    onProgress: () -> Unit,
    onBack: () -> Unit,
    // shakePower: 0..1 value from the accelerometer for the power bar.
    shakePower: Float = 0f,
    // hits: how many times the current monster has been hit; hitsNeeded: hits to defeat it.
    hits: Int = 0,
    hitsNeeded: Int = 3
) {
    // The monster that the next shake will hit.
    val targetId = quests.firstOrNull { !it.done }?.id
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Header(
            "${selected.weekdayName()}, ${selected.monthName()} ${selected.day}",
            "LEVEL MAP",
            R.drawable.flag_green
        )
        ProgressSummary(completed, quests.size, progress)
        Row(Modifier.fillMaxWidth()) {
            Text(
                "Meadow trail",
                Modifier.weight(1f),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                "LEVEL 01",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp
            )
        }
        // The map takes all the space that is left on the screen.
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(colorResource(R.color.sky))
        ) {
            // Background drawn with Canvas: pixel clouds and two small hills.
            Canvas(Modifier.matchParentSize()) {
                val u = size.width / 40f            // size of one pixel block
                val cloud = Color.White.copy(alpha = 0.6f)
                val clouds = listOf(
                    Offset(size.width * 0.10f, size.height * 0.08f),
                    Offset(size.width * 0.58f, size.height * 0.30f),
                    Offset(size.width * 0.05f, size.height * 0.55f)
                )
                for (c in clouds) {
                    drawRect(cloud, Offset(c.x, c.y + 2 * u), Size(7 * u, u))
                    drawRect(cloud, Offset(c.x + u, c.y + u), Size(5 * u, u))
                    drawRect(cloud, Offset(c.x + 2 * u, c.y), Size(3 * u, u))
                }
                val hill = Color(0xFF8FBF6A).copy(alpha = 0.45f)
                val ground = 20.dp.toPx()           // height of the ground at the bottom
                drawRect(hill, Offset(0f, size.height - ground - 3 * u), Size(9 * u, 3 * u))
                drawRect(hill, Offset(2 * u, size.height - ground - 5 * u), Size(5 * u, 2 * u))
                drawRect(
                    hill,
                    Offset(size.width - 8 * u, size.height - ground - 3 * u),
                    Size(8 * u, 3 * u)
                )
                drawRect(
                    hill,
                    Offset(size.width - 6 * u, size.height - ground - 4 * u),
                    Size(4 * u, u)
                )
            }
            Column(Modifier.fillMaxSize()) {
                Column(
                    Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(top = 12.dp)
                ) {
                    // Goal flag at the end of the trail (top right).
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(end = 40.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Image(
                            painter = painterResource(R.drawable.flag_green),
                            contentDescription = "Goal flag",
                            modifier = Modifier.size(40.dp)
                        )
                    }
                    // Draw the quests from top to bottom; platforms alternate between left and right.
                    quests.reversed().forEachIndexed { index, quest ->
                        val onLeft = index % 2 == 0
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp),
                            horizontalAlignment = if (onLeft) Alignment.Start else Alignment.End
                        ) {
                            // One platform with a monster standing on it.
                            Column(
                                Modifier
                                    .fillMaxWidth(0.5f)
                                    .clickable { onToggle(quest.id) }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                ) {
                                    // A defeated monster is shown in gray and a bit see-through.
                                    Image(
                                        painter = painterResource(quest.image),
                                        contentDescription = quest.monster,
                                        modifier = Modifier.size(44.dp),
                                        alpha = if (quest.done) 0.5f else 1f,
                                        colorFilter = if (quest.done) {
                                            ColorFilter.colorMatrix(
                                                ColorMatrix().apply { setToSaturation(0f) }
                                            )
                                        } else null
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            quest.title,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(Modifier.height(3.dp))
                                        Text(
                                            if (quest.done) "✓ DEFEATED" else "✖ PENDING",
                                            modifier = Modifier
                                                .background(
                                                    if (quest.done) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.surface,
                                                    RoundedCornerShape(3.dp)
                                                )
                                                .padding(horizontal = 5.dp, vertical = 2.dp),
                                            color = if (quest.done) MaterialTheme.colorScheme.onPrimary
                                            else colorResource(R.color.brown),
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        // Health bar, only for the monster that will be hit next.
                                        if (quest.id == targetId) {
                                            Spacer(Modifier.height(3.dp))
                                            LinearProgressIndicator(
                                                // Health left = (hits needed - hits taken) / hits needed.
                                                progress = { (hitsNeeded - hits).toFloat() / hitsNeeded },
                                                modifier = Modifier
                                                    .fillMaxWidth(0.9f)
                                                    .height(10.dp)
                                                    .clip(RoundedCornerShape(5.dp)),
                                                color = Color(0xFFE53935),
                                                trackColor = Color(0xFF5D4037)
                                            )
                                        }
                                    }
                                }
                                // The platform: a grass layer on top of a thick dirt block.
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .background(colorResource(R.color.grass))
                                )
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(16.dp)
                                        .background(colorResource(R.color.brown))
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                    }
                }
                // The player stands near the right side, on the ground.
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(end = 60.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(Modifier.weight(1f))
                    Image(
                        painter = painterResource(R.drawable.hero_blue),
                        contentDescription = "You",
                        modifier = Modifier.size(40.dp)
                    )
                    Text(
                        "YOU",
                        modifier = Modifier
                            .padding(start = 4.dp)
                            .background(Color.White.copy(alpha = 0.7f), RoundedCornerShape(3.dp))
                            .padding(horizontal = 4.dp, vertical = 1.dp),
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                // Ground at the bottom of the map: grass on top of dirt.
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .background(colorResource(R.color.grass))
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .background(colorResource(R.color.brown))
                )
            }
        }
        // Instruction card with the live shake-power bar.
        PaperCard {
            Text(
                "Shake your phone to attack!",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                "$hitsNeeded hits defeat a monster. Or tap a monster to update its task.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp
            )
            Spacer(Modifier.height(6.dp))
            // Live shake power, drawn from the accelerometer readings.
            LinearProgressIndicator(
                progress = { shakePower },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
            )
        }
        // Navigation buttons: back to the calendar or on to the progress screen.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MainButton(
                "Calendar", R.drawable.ic_back,
                modifier = Modifier.weight(1f),
                secondary = true,
                onClick = onBack
            )
            MainButton(
                "Progress", R.drawable.ic_chart,
                modifier = Modifier.weight(1f),
                onClick = onProgress
            )
        }
    }
}
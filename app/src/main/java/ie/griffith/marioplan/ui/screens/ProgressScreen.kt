package ie.griffith.marioplan.ui.screens

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ie.griffith.marioplan.R
import ie.griffith.marioplan.data.dateKey
import ie.griffith.marioplan.model.DayKey
import ie.griffith.marioplan.model.Quest
import ie.griffith.marioplan.ui.components.Header
import ie.griffith.marioplan.ui.components.MainButton
import ie.griffith.marioplan.ui.components.PaperCard
import ie.griffith.marioplan.ui.components.ProgressTrack
import ie.griffith.marioplan.ui.components.RewardCard
import ie.griffith.marioplan.ui.components.StatCard
import java.util.Calendar

// Progress screen: completion percentage, statistics, a week bar chart and rewards.
@Composable
fun ProgressScreen(
    total: Int,
    completed: Int,
    progress: Float,
    selected: DayKey,
    allQuests: List<Quest>,
    onHome: () -> Unit
) {
    val context = LocalContext.current
    // Completion in percent; the last bar of the chart uses this live value.
    val percent = (progress * 100).toInt()
    // The chart height depends on the screen height so everything fits on small phones.
    val screenHeight = LocalConfiguration.current.screenHeightDp
    val chartHeight = (screenHeight * 0.14f).dp.coerceIn(72.dp, 130.dp)
    // The 7 real days that end on the selected day.
    val week = (0..6).map { index ->
        val cal = Calendar.getInstance().apply {
            clear()
            set(selected.year, selected.month, selected.day)
            add(Calendar.DAY_OF_MONTH, index - 6)
        }
        DayKey(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))
    }
    val weekDays = week.map { it.day }
    // Completion percent of each of those days, read from the saved tasks (0 if a day has no tasks).
    val weekPercents = week.map { day ->
        val dayTasks = allQuests.filter { it.date == day.dateKey() }
        if (dayTasks.isEmpty()) 0 else dayTasks.count { it.done } * 100 / dayTasks.size
    }
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // The content scrolls if the screen is too small, the buttons below stay in place.
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Header(
                "${selected.weekdayName()}, ${selected.monthName()} ${selected.day}",
                "MY PROGRESS",
                R.drawable.star
            )
            PaperCard(color = MaterialTheme.colorScheme.surfaceVariant) {
                Text(
                    "TODAY'S ADVENTURE",
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 11.sp
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "$percent%",
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        " complete",
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.weight(1f))
                    Image(
                        painter = painterResource(R.drawable.hero_blue),
                        contentDescription = null,
                        modifier = Modifier.size(52.dp)
                    )
                }
                ProgressTrack(progress)
                Spacer(Modifier.height(4.dp))
                Text(
                    "$completed monsters down. Keep your adventure going!",
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 12.sp
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard(
                    "$completed",
                    "Completed tasks",
                    "monsters defeated",
                    Modifier.weight(1f)
                )
                StatCard(
                    "$total",
                    "Total tasks",
                    "${total - completed} still on the trail",
                    Modifier.weight(1f)
                )
            }
            PaperCard {
                Text(
                    "Your week in quests",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    "Illustrative history · latest bar is live",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 10.sp
                )
                Spacer(Modifier.height(6.dp))
                // The first six bars are example history; the last bar is today's real progress.
                WeekChart(
                    values = weekPercents,
                    days = weekDays,
                    chartHeight = chartHeight
                )
            }
            Text(
                "Little wins, big adventure",
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            // Rewards unlock when enough tasks are completed.
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RewardCard("First victory", R.drawable.star, completed >= 1, Modifier.weight(1f))
                RewardCard("Triple clear", R.drawable.gem, completed >= 3, Modifier.weight(1f))
                RewardCard(
                    "Perfect day",
                    R.drawable.flag_blue,
                    total > 0 && completed == total,
                    Modifier.weight(1f)
                )
            }
        }
        // Bottom buttons with the same height; Home goes back, Share opens the share sheet.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MainButton(
                "Home", R.drawable.ic_home,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                secondary = true,
                onClick = onHome
            )
            // Implicit intent: Android opens the share sheet
            MainButton(
                "Share Progress", R.drawable.ic_share,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(
                        Intent.EXTRA_TEXT,
                        "My Adventure: $completed/$total tasks completed " +
                                "today — $percent%! ★"
                    )
                }
                context.startActivity(Intent.createChooser(share, "Share Progress"))
            }
        }
    }
}
// Bar chart of the week. All bars stand on one baseline and grow upwards;
// the day numbers are in their own row below the bars.
@Composable
private fun WeekChart(values: List<Int>, days: List<Int>, chartHeight: Dp) {
    // dp per percent; 24dp are kept free for the percentage text above a bar.
    val barScale = (chartHeight.value - 24f) / 100f
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .height(chartHeight),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            values.forEachIndexed { index, value ->
                Column(
                    Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "$value%",
                        fontSize = 9.sp,
                        color = if (index == 6) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(3.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height((value * barScale).coerceAtLeast(2f).dp)
                            .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                            .background(
                                if (index == 6) MaterialTheme.colorScheme.primary
                                else colorResource(R.color.bar_past)
                            )
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            values.indices.forEach { index ->
                Text(
                    "${days[index]}",
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
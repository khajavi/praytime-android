package ir.intime.praytime.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.intime.praytime.model.PrayerCategory
import ir.intime.praytime.model.PrayerRow
import ir.intime.praytime.ui.components.CalendarHeader
import ir.intime.praytime.ui.components.HeroCountdownCard
import ir.intime.praytime.ui.components.PrayerRowCard
import ir.intime.praytime.ui.theme.PrayerDawnAccent
import ir.intime.praytime.ui.theme.PrayerDuskAccent
import ir.intime.praytime.ui.theme.PrayerNightAccent
import ir.intime.praytime.ui.theme.PrayerNoonAccent

/**
 * Main Companion UI Screen containing TopAppBar, Calendar Header, Day Navigation Controls,
 * Hero Countdown Timer, and categorized 18-row expandable prayer cards.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: MainViewModel,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "اوقات شرعی این‌تایم",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    IconButton(onClick = onNavigateToSettings) {
                        Text(
                            text = "⚙️",
                            fontSize = 20.sp
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Triple Calendar Header
            item {
                CalendarHeader(
                    date = uiState.selectedDate,
                    location = uiState.location,
                    onLocationClick = onNavigateToSettings
                )
            }

            // 2. Day Navigation Controls (RTL-ordered)
            item {
                DayNavigationBar(
                    isToday = uiState.isToday,
                    onPrevDay = { viewModel.previousDay() },
                    onToday = { viewModel.today() },
                    onNextDay = { viewModel.nextDay() }
                )
            }

            // 3. Hero Countdown Card (when viewing today)
            if (uiState.isToday && uiState.nextPrayerInfo != null) {
                item {
                    HeroCountdownCard(nextPrayerInfo = uiState.nextPrayerInfo)
                }
            }

            // 4. Categorized 18-Row Prayer Cards
            val categories = listOf(
                PrayerCategory.DAWN to "سحر و بامداد",
                PrayerCategory.NOON to "نیمروز و عصر",
                PrayerCategory.DUSK to "شامگاه و اوایل شب",
                PrayerCategory.NIGHT to "شب و سحرگاه"
            )

            categories.forEach { (cat, title) ->
                val categoryRows = uiState.prayerRows.filter { it.category == cat }
                if (categoryRows.isNotEmpty()) {
                    item {
                        ExpandableCategoryCard(
                            title = title,
                            category = cat,
                            rows = categoryRows
                        )
                    }
                }
            }
        }
    }
}

/**
 * RTL-oriented Day Navigation Bar.
 * In RTL layout: Right is Previous Day, Center is Today, Left is Next Day.
 */
@Composable
private fun DayNavigationBar(
    isToday: Boolean,
    onPrevDay: () -> Unit,
    onToday: () -> Unit,
    onNextDay: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Previous Day (Right in RTL)
            FilledTonalButton(
                onClick = onPrevDay,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(text = "روز قبل ➡️", style = MaterialTheme.typography.labelMedium)
            }

            // Today Button
            if (isToday) {
                Button(
                    onClick = onToday,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(text = "امروز", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            } else {
                OutlinedButton(
                    onClick = onToday,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(text = "امروز", style = MaterialTheme.typography.labelMedium)
                }
            }

            // Next Day (Left in RTL)
            FilledTonalButton(
                onClick = onNextDay,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(text = "⬅️ روز بعد", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

/**
 * Expandable Card grouping prayer rows by jurisprudential category.
 */
@Composable
private fun ExpandableCategoryCard(
    title: String,
    category: PrayerCategory,
    rows: List<PrayerRow>,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(true) }

    val accentColor = when (category) {
        PrayerCategory.DAWN -> PrayerDawnAccent
        PrayerCategory.NOON -> PrayerNoonAccent
        PrayerCategory.DUSK -> PrayerDuskAccent
        PrayerCategory.NIGHT -> PrayerNightAccent
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // Category Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = if (expanded) "▲" else "▼",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rows.forEach { row ->
                        PrayerRowCard(prayerRow = row)
                    }
                }
            }
        }
    }
}

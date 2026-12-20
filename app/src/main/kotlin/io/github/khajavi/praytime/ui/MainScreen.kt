package io.github.khajavi.praytime.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.khajavi.praytime.data.calendar.PersianCalendarHelper
import io.github.khajavi.praytime.data.calendar.PersianDigits
import io.github.khajavi.praytime.model.PrayerCategory
import io.github.khajavi.praytime.model.PrayerRow
import io.github.khajavi.praytime.ui.components.CalendarHeader
import io.github.khajavi.praytime.ui.components.HeroCountdownCard
import io.github.khajavi.praytime.ui.components.PrayerRowCard
import io.github.khajavi.praytime.ui.theme.PrayerDawnAccent
import io.github.khajavi.praytime.ui.theme.PrayerDuskAccent
import io.github.khajavi.praytime.ui.theme.PrayerNightAccent
import io.github.khajavi.praytime.ui.theme.PrayerNoonAccent
import java.time.LocalDate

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
                        text = "اوقات شرعی",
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
                    selectedDate = uiState.selectedDate,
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
 * Compact segmented RTL Day Navigation Bar.
 * In RTL layout: Right segment (›) is Previous Day, Center jumps to Today, Left segment (‹) is Next Day.
 */
@Composable
private fun DayNavigationBar(
    selectedDate: LocalDate,
    isToday: Boolean,
    onPrevDay: () -> Unit,
    onToday: () -> Unit,
    onNextDay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val persianDate = PersianCalendarHelper.fromGregorian(selectedDate)
    val shortDateLabel = "${PersianDigits.toPersian(persianDate.dayOfMonth)} ${PersianCalendarHelper.getPersianMonthName(persianDate.month)}"
    val centerLabel = if (isToday) "امروز · $shortDateLabel" else "$shortDateLabel · بازگشت به امروز"

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Previous Day — Right edge in RTL, pointing right (outward)
            Box(
                modifier = Modifier
                    .width(56.dp)
                    .fillMaxHeight()
                    .clickable(role = Role.Button, onClick = onPrevDay)
                    .semantics { contentDescription = "روز قبل" },
                contentAlignment = Alignment.Center
            ) {
                ChevronIcon(
                    pointsRight = true,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Center label / return to Today
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(
                        if (isToday) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        else Color.Transparent
                    )
                    .clickable(role = Role.Button, onClick = onToday),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = centerLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                    color = if (isToday) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
            }

            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Next Day — Left edge in RTL, pointing left (outward)
            Box(
                modifier = Modifier
                    .width(56.dp)
                    .fillMaxHeight()
                    .clickable(role = Role.Button, onClick = onNextDay)
                    .semantics { contentDescription = "روز بعد" },
                contentAlignment = Alignment.Center
            ) {
                ChevronIcon(
                    pointsRight = false,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

/**
 * Vector chevron immune to Unicode BiDi mirroring so arrows always point outward.
 */
@Composable
private fun ChevronIcon(
    pointsRight: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(16.dp)) {
        val w = size.width
        val h = size.height
        val path = if (pointsRight) {
            Path().apply {
                moveTo(w * 0.35f, h * 0.2f)
                lineTo(w * 0.65f, h * 0.5f)
                lineTo(w * 0.35f, h * 0.8f)
            }
        } else {
            Path().apply {
                moveTo(w * 0.65f, h * 0.2f)
                lineTo(w * 0.35f, h * 0.5f)
                lineTo(w * 0.65f, h * 0.8f)
            }
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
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

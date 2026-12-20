package io.github.khajavi.praytime.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.khajavi.praytime.model.PrayerCategory
import io.github.khajavi.praytime.model.PrayerRow
import io.github.khajavi.praytime.ui.theme.PrayerDawnAccent
import io.github.khajavi.praytime.ui.theme.PrayerDuskAccent
import io.github.khajavi.praytime.ui.theme.PrayerNightAccent
import io.github.khajavi.praytime.ui.theme.PrayerNoonAccent

/**
 * Reusable card composable for displaying an astronomical prayer row.
 * Adheres strictly to RTL layout with Persian typography, parameter badge, and active state highlight.
 */
@Composable
fun PrayerRowCard(
    prayerRow: PrayerRow,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val isActive = prayerRow.isActive
    val isPassed = prayerRow.isPassed

    val containerColor = when {
        isActive -> MaterialTheme.colorScheme.primaryContainer
        isPassed -> MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
        else -> MaterialTheme.colorScheme.surface
    }

    val contentColor = when {
        isActive -> MaterialTheme.colorScheme.onPrimaryContainer
        isPassed -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.onSurface
    }

    val border = if (isActive) {
        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        border = border,
        elevation = CardDefaults.cardElevation(defaultElevation = if (isActive) 3.dp else 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Right Side (RTL): Category indicator + Prayer label + Parameter tag
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // Category or Active Dot
                CategoryIndicatorDot(
                    category = prayerRow.category,
                    isActive = isActive
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = prayerRow.label,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = if (isActive || prayerRow.isPrimary) FontWeight.Bold else FontWeight.Medium,
                            color = contentColor
                        )

                        if (prayerRow.isPrimary) {
                            Spacer(modifier = Modifier.width(6.dp))
                            PrimaryBadge(isActive = isActive)
                        }
                    }

                    prayerRow.paramDisplay?.let { param ->
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = param,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isActive) {
                                MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            } else {
                                MaterialTheme.colorScheme.tertiary
                            }
                        )
                    }
                }
            }

            // Left Side (RTL): Wall-clock formatted time
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isActive) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f)
                },
                modifier = Modifier.padding(start = 8.dp)
            ) {
                Text(
                    text = prayerRow.timeFormatted,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (isActive || prayerRow.isPrimary) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (isActive) MaterialTheme.colorScheme.primary else contentColor
                )
            }
        }
    }
}

@Composable
private fun CategoryIndicatorDot(
    category: PrayerCategory,
    isActive: Boolean
) {
    val color = when (category) {
        PrayerCategory.DAWN -> PrayerDawnAccent
        PrayerCategory.NOON -> PrayerNoonAccent
        PrayerCategory.DUSK -> PrayerDuskAccent
        PrayerCategory.NIGHT -> PrayerNightAccent
    }

    Box(
        modifier = Modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(if (isActive) MaterialTheme.colorScheme.primary else color)
    )
}

@Composable
private fun PrimaryBadge(isActive: Boolean) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = if (isActive) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        }
    ) {
        Text(
            text = "اصلی",
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = if (isActive) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSecondaryContainer
            }
        )
    }
}

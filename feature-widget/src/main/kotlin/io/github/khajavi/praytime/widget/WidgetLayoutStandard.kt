package io.github.khajavi.praytime.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import io.github.khajavi.praytime.model.GeoLocation
import io.github.khajavi.praytime.model.NextPrayerInfo
import io.github.khajavi.praytime.model.PrayerRow

/**
 * 4x2 Standard Card Glance Layout:
 * Adapts column count and font sizes dynamically to the number of rows the user selected
 * for the widget, keeping text large and legible instead of squeezing 6+ columns into one row.
 */
@Composable
fun WidgetLayoutStandard(
    context: Context,
    location: GeoLocation,
    nextInfo: NextPrayerInfo,
    rows: List<PrayerRow>,
    customLabels: Map<String, String> = emptyMap(),
    availableHeightDp: Float = 140f,
    modifier: GlanceModifier = GlanceModifier
) {
    val nextPrayer = nextInfo.nextPrayer
    val nextShortName = WidgetFormatting.shortLabel(nextPrayer.key, nextPrayer.label, customLabels)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ColorProvider(Color(0xFF0E1513)))
            .cornerRadius(18.dp)
            .clickable(openMainActivityAction(context))
            .padding(12.dp)
    ) {
        Column(modifier = GlanceModifier.fillMaxSize()) {
            // Compact RTL Hero Header (left: refresh & city, right: next prayer & time)
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = GlanceModifier
                        .background(ColorProvider(Color(0xFF1A2220)))
                        .cornerRadius(8.dp)
                        .clickable(actionRunCallback<WidgetUpdateAction>())
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "↻",
                        style = TextStyle(
                            color = ColorProvider(Color(0xFF899390)),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }

                Spacer(modifier = GlanceModifier.width(8.dp))

                Text(
                    text = location.cityName,
                    style = TextStyle(
                        color = ColorProvider(Color(0xFF899390)),
                        fontSize = 12.sp
                    )
                )

                Text(
                    text = "${nextPrayer.timeFormatted}  ${WidgetFormatting.rtlLabel(nextShortName)}",
                    style = TextStyle(
                        color = ColorProvider(Color(0xFF53DBC9)),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End
                    ),
                    modifier = GlanceModifier.defaultWeight()
                )
            }

            Spacer(modifier = GlanceModifier.height(6.dp))

            LinearProgressIndicator(
                progress = nextInfo.progressRatio.coerceIn(0f, 1f),
                modifier = GlanceModifier.fillMaxWidth().height(3.dp),
                color = ColorProvider(Color(0xFF53DBC9)),
                backgroundColor = ColorProvider(Color(0xFF1A2220))
            )

            Spacer(modifier = GlanceModifier.height(8.dp))

            when {
                rows.size <= 3 -> {
                    Row(
                        modifier = GlanceModifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        rows.reversed().forEach { prayer ->
                            PrayerTile(
                                prayer = prayer,
                                isNext = prayer.key == nextPrayer.key,
                                labelSp = 14,
                                timeSp = 19,
                                customLabels = customLabels,
                                modifier = GlanceModifier.defaultWeight()
                            )
                        }
                    }
                }
                rows.size == 4 -> {
                    Row(
                        modifier = GlanceModifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        rows.reversed().forEach { prayer ->
                            PrayerTile(
                                prayer = prayer,
                                isNext = prayer.key == nextPrayer.key,
                                labelSp = 13,
                                timeSp = 16,
                                customLabels = customLabels,
                                modifier = GlanceModifier.defaultWeight()
                            )
                        }
                    }
                }
                rows.size <= 8 -> {
                    val cols = if (rows.size <= 6) 3 else 4
                    val labelSp = if (cols == 3) 13 else 11
                    val timeSp = if (cols == 3) 16 else 14
                    val chunks = rows.chunked(cols)

                    Column(modifier = GlanceModifier.fillMaxSize()) {
                        chunks.forEachIndexed { idx, rowItems ->
                            if (idx > 0) {
                                Spacer(modifier = GlanceModifier.height(4.dp))
                            }
                            Row(
                                modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                repeat(cols - rowItems.size) {
                                    Spacer(modifier = GlanceModifier.defaultWeight())
                                }
                                rowItems.reversed().forEach { prayer ->
                                    PrayerTile(
                                        prayer = prayer,
                                        isNext = prayer.key == nextPrayer.key,
                                        labelSp = labelSp,
                                        timeSp = timeSp,
                                        customLabels = customLabels,
                                        modifier = GlanceModifier.defaultWeight()
                                    )
                                }
                            }
                        }
                    }
                }
                else -> {
                    val pairs = rows.chunked(2)
                    val maxVisiblePairs = WidgetFormatting.estimateStandardPairRows(availableHeightDp)
                    val visiblePairs = WidgetFormatting.visiblePairsStartingAtUpcoming(
                        pairs = pairs,
                        nextPrayerKey = nextPrayer.key,
                        maxVisiblePairs = maxVisiblePairs
                    )
                    LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
                        items(visiblePairs) { pair ->
                            Row(
                                modifier = GlanceModifier.fillMaxWidth().padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (pair.size == 1) {
                                    Spacer(modifier = GlanceModifier.defaultWeight())
                                }
                                pair.reversed().forEach { prayer ->
                                    CompactInlineItem(
                                        prayer = prayer,
                                        isNext = prayer.key == nextPrayer.key,
                                        customLabels = customLabels,
                                        modifier = GlanceModifier.defaultWeight().padding(horizontal = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrayerTile(
    prayer: PrayerRow,
    isNext: Boolean,
    labelSp: Int,
    timeSp: Int,
    customLabels: Map<String, String> = emptyMap(),
    modifier: GlanceModifier = GlanceModifier
) {
    val isActive = prayer.isActive
    val label = WidgetFormatting.shortLabel(prayer.key, prayer.label, customLabels)

    Box(
        modifier = modifier
            .cornerRadius(10.dp)
            .background(
                ColorProvider(
                    when {
                        isActive -> Color(0xFF005048)
                        isNext -> Color(0xFF1F2B28)
                        else -> Color(0x00000000)
                    }
                )
            )
            .padding(vertical = 4.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = WidgetFormatting.rtlLabel(label, isNext = isNext),
                style = TextStyle(
                    color = ColorProvider(
                        when {
                            isActive -> Color(0xFF73F8E5)
                            isNext -> Color(0xFFFFBA38)
                            prayer.isPassed -> Color(0xFF5A6663)
                            else -> Color(0xFF9AA5A2)
                        }
                    ),
                    fontSize = labelSp.sp,
                    fontWeight = if (isActive || isNext) FontWeight.Bold else FontWeight.Normal
                )
            )
            Spacer(modifier = GlanceModifier.height(2.dp))
            Text(
                text = prayer.timeFormatted,
                style = TextStyle(
                    color = ColorProvider(
                        when {
                            isActive || isNext -> Color(0xFFFFFFFF)
                            prayer.isPassed -> Color(0xFF66736F)
                            else -> Color(0xFFDEE4E1)
                        }
                    ),
                    fontSize = timeSp.sp,
                    fontWeight = if (isActive || isNext) FontWeight.Bold else FontWeight.Medium
                )
            )
        }
    }
}

@Composable
private fun CompactInlineItem(
    prayer: PrayerRow,
    isNext: Boolean,
    customLabels: Map<String, String> = emptyMap(),
    modifier: GlanceModifier = GlanceModifier
) {
    val isActive = prayer.isActive
    Box(
        modifier = modifier
            .cornerRadius(8.dp)
            .background(
                ColorProvider(
                    when {
                        isActive -> Color(0xFF005048)
                        isNext -> Color(0xFF1F2B28)
                        else -> Color(0xFF161E1C)
                    }
                )
            )
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = prayer.timeFormatted,
                style = TextStyle(
                    color = ColorProvider(
                        if (isActive || isNext) Color(0xFFFFFFFF) else Color(0xFFDEE4E1)
                    ),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = GlanceModifier.width(6.dp))
            Text(
                text = WidgetFormatting.rtlLabel(
                    WidgetFormatting.shortLabel(prayer.key, prayer.label, customLabels)
                ),
                style = TextStyle(
                    color = ColorProvider(
                        when {
                            isActive -> Color(0xFF73F8E5)
                            isNext -> Color(0xFFFFBA38)
                            prayer.isPassed -> Color(0xFF5A6663)
                            else -> Color(0xFFDEE4E1)
                        }
                    ),
                    fontSize = 12.sp,
                    fontWeight = if (isActive || isNext) FontWeight.Bold else FontWeight.Normal,
                    textAlign = TextAlign.End
                ),
                modifier = GlanceModifier.defaultWeight()
            )
        }
    }
}

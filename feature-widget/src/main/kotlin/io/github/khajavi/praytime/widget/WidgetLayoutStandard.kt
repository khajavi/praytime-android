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
 * Compact 4x2 Glance Layout (120dp <= height < 170dp):
 * Renders a crisp hero header, progress indicator, and a single unclipped horizontal row of up to
 * 4 prayer tiles centered around the upcoming prayer.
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
    val displayRows = WidgetFormatting.compactRowWindow(
        rows = rows,
        nextPrayerKey = nextPrayer.key,
        maxItems = 4
    )
    val labelSp = if (displayRows.size <= 3) 12 else 11
    val timeSp = if (displayRows.size <= 3) 15 else 13

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ColorProvider(Color(0xFF0E1513)))
            .cornerRadius(18.dp)
            .clickable(openMainActivityAction(context))
            .padding(horizontal = 12.dp, vertical = 8.dp)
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
                        maxLines = 1,
                        style = TextStyle(
                            color = ColorProvider(Color(0xFF899390)),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }

                Spacer(modifier = GlanceModifier.width(8.dp))

                Text(
                    text = "\u200F${location.cityName}\u200F",
                    maxLines = 1,
                    style = TextStyle(
                        color = ColorProvider(Color(0xFF899390)),
                        fontSize = 11.sp
                    )
                )

                Text(
                    text = "\u200F${nextPrayer.timeFormatted}  $nextShortName\u200F",
                    maxLines = 1,
                    style = TextStyle(
                        color = ColorProvider(Color(0xFF53DBC9)),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End
                    ),
                    modifier = GlanceModifier.defaultWeight()
                )
            }

            Spacer(modifier = GlanceModifier.height(5.dp))

            LinearProgressIndicator(
                progress = nextInfo.progressRatio.coerceIn(0f, 1f),
                modifier = GlanceModifier.fillMaxWidth().height(3.dp),
                color = ColorProvider(Color(0xFF53DBC9)),
                backgroundColor = ColorProvider(Color(0xFF1A2220))
            )

            Spacer(modifier = GlanceModifier.height(6.dp))

            // Single horizontal row centered on the upcoming prayer so tiles never clip vertically
            Row(
                modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                displayRows.reversed().forEachIndexed { idx, prayer ->
                    if (idx > 0) {
                        Spacer(modifier = GlanceModifier.width(4.dp))
                    }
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
            .padding(vertical = 4.dp, horizontal = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = WidgetFormatting.rtlLabel(label, isNext = isNext),
                maxLines = 1,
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
                    fontWeight = if (isActive || isNext) FontWeight.Bold else FontWeight.Normal,
                    textAlign = TextAlign.Center
                )
            )
            Spacer(modifier = GlanceModifier.height(1.dp))
            Text(
                text = prayer.timeFormatted,
                maxLines = 1,
                style = TextStyle(
                    color = ColorProvider(
                        when {
                            isActive || isNext -> Color(0xFFFFFFFF)
                            prayer.isPassed -> Color(0xFF66736F)
                            else -> Color(0xFFDEE4E1)
                        }
                    ),
                    fontSize = timeSp.sp,
                    fontWeight = if (isActive || isNext) FontWeight.Bold else FontWeight.Medium,
                    textAlign = TextAlign.Center
                )
            )
        }
    }
}

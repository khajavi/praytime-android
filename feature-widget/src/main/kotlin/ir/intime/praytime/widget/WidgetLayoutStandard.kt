package ir.intime.praytime.widget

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
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import ir.intime.praytime.model.NextPrayerInfo
import ir.intime.praytime.model.PrayerRow

/**
 * 4x2 Standard Card Glance Layout:
 * Displays next prayer hero card + linear progress bar + 6 primary canonical milestones
 * (Fajr, Sunrise, Zohr, Sunset, Maghrib, Midnight) in a clean horizontal grid.
 */
@Composable
fun WidgetLayoutStandard(
    context: Context,
    nextInfo: NextPrayerInfo,
    primaryPrayers: List<PrayerRow>,
    modifier: GlanceModifier = GlanceModifier
) {
    val nextPrayer = nextInfo.nextPrayer

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ColorProvider(Color(0xFF0E1513)))
            .cornerRadius(18.dp)
            .clickable(openMainActivityAction(context))
            .padding(12.dp)
    ) {
        Column(
            modifier = GlanceModifier.fillMaxSize()
        ) {
            // Top Hero Header
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Next Prayer Title & Time
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "🕌 ${nextPrayer.label}",
                            style = TextStyle(
                                color = ColorProvider(Color(0xFF53DBC9)),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Spacer(modifier = GlanceModifier.width(6.dp))
                        Text(
                            text = nextPrayer.timeFormatted,
                            style = TextStyle(
                                color = ColorProvider(Color(0xFFDEE4E1)),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }

                    Spacer(modifier = GlanceModifier.height(2.dp))

                    Text(
                        text = "${nextInfo.formattedCountdown} مانده",
                        style = TextStyle(
                            color = ColorProvider(Color(0xFFFFBA38)),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }

                // Refresh Button
                Box(
                    modifier = GlanceModifier
                        .background(ColorProvider(Color(0xFF1A2220)))
                        .cornerRadius(8.dp)
                        .clickable(actionRunCallback<WidgetUpdateAction>())
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "🔄",
                        style = TextStyle(fontSize = 12.sp)
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(8.dp))

            // Smooth linear progress indicator
            LinearProgressIndicator(
                progress = nextInfo.progressRatio.coerceIn(0f, 1f),
                modifier = GlanceModifier.fillMaxWidth().height(4.dp),
                color = ColorProvider(Color(0xFF53DBC9)),
                backgroundColor = ColorProvider(Color(0xFF1A2220))
            )

            Spacer(modifier = GlanceModifier.height(8.dp))

            // Horizontal Grid of 6 Canonical Prayers
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                primaryPrayers.take(6).forEach { prayer ->
                    val isNext = prayer.key == nextPrayer.key
                    val isActive = prayer.isActive

                    Box(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .cornerRadius(8.dp)
                            .background(
                                ColorProvider(
                                    when {
                                        isActive -> Color(0xFF005048)
                                        isNext -> Color(0xFF1F2B28)
                                        else -> Color(0x00000000)
                                    }
                                )
                            )
                            .padding(vertical = 4.dp, horizontal = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = prayer.label.replace("اذان ", "").replace("آفتاب", ""),
                                style = TextStyle(
                                    color = ColorProvider(
                                        when {
                                            isActive -> Color(0xFF73F8E5)
                                            isNext -> Color(0xFFFFBA38)
                                            prayer.isPassed -> Color(0xFF5A6663)
                                            else -> Color(0xFF899390)
                                        }
                                    ),
                                    fontSize = 10.sp,
                                    fontWeight = if (isActive || isNext) FontWeight.Bold else FontWeight.Normal
                                )
                            )

                            Spacer(modifier = GlanceModifier.height(2.dp))

                            Text(
                                text = prayer.timeFormatted,
                                style = TextStyle(
                                    color = ColorProvider(
                                        when {
                                            isActive -> Color(0xFFFFFFFF)
                                            isNext -> Color(0xFFFFFFFF)
                                            prayer.isPassed -> Color(0xFF5A6663)
                                            else -> Color(0xFFDEE4E1)
                                        }
                                    ),
                                    fontSize = 11.sp,
                                    fontWeight = if (isActive || isNext) FontWeight.Bold else FontWeight.Medium
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

package ir.intime.praytime.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import ir.intime.praytime.data.calendar.PersianDigits
import ir.intime.praytime.model.NextPrayerInfo
import java.util.Locale

/**
 * 4x1 Minimal Banner Glance Layout:
 * Compact, single-row banner displaying active/next prayer badge, remaining countdown,
 * formatted time, and manual refresh button.
 */
@Composable
fun WidgetLayoutMinimal(
    context: Context,
    nextInfo: NextPrayerInfo,
    modifier: GlanceModifier = GlanceModifier
) {
    val nextPrayer = nextInfo.nextPrayer

    val totalSeconds = (nextInfo.remainingMillis / 1000).coerceAtLeast(0)
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    val timerStr = PersianDigits.toPersian(
        if (h > 0) {
            String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
        } else {
            String.format(Locale.US, "%02d:%02d", m, s)
        }
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ColorProvider(Color(0xFF0E1513)))
            .cornerRadius(16.dp)
            .clickable(openMainActivityAction(context))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = GlanceModifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Next Prayer Badge
            Box(
                modifier = GlanceModifier
                    .background(ColorProvider(Color(0xFF005048)))
                    .cornerRadius(8.dp)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "🕌 ${nextPrayer.label}",
                    style = TextStyle(
                        color = ColorProvider(Color(0xFF73F8E5)),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            Spacer(modifier = GlanceModifier.width(8.dp))

            // Countdown Timer
            Column(
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "مانده: $timerStr",
                    style = TextStyle(
                        color = ColorProvider(Color(0xFFFFBA38)),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            Spacer(modifier = GlanceModifier.width(8.dp))

            // Event Time
            Text(
                text = nextPrayer.timeFormatted,
                style = TextStyle(
                    color = ColorProvider(Color(0xFFDEE4E1)),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            )

            Spacer(modifier = GlanceModifier.width(8.dp))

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
                    style = TextStyle(
                        fontSize = 13.sp
                    )
                )
            }
        }
    }
}

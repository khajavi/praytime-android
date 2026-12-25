package io.github.khajavi.praytime.widget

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
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import io.github.khajavi.praytime.model.GeoLocation
import io.github.khajavi.praytime.model.NextPrayerInfo

/**
 * 4x1 Minimal Banner Glance Layout:
 * Shows only the upcoming prayer label, location/coarse remaining time, and large bold time.
 */
@Composable
fun WidgetLayoutMinimal(
    context: Context,
    location: GeoLocation,
    nextInfo: NextPrayerInfo,
    customLabels: Map<String, String> = emptyMap(),
    modifier: GlanceModifier = GlanceModifier
) {
    val nextPrayer = nextInfo.nextPrayer
    val shortName = WidgetFormatting.shortLabel(nextPrayer.key, nextPrayer.label, customLabels)
    val remaining = WidgetFormatting.formatCoarseRemaining(nextInfo.remainingMillis)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ColorProvider(Color(0xFF0E1513)))
            .cornerRadius(16.dp)
            .clickable(openMainActivityAction(context))
            .padding(horizontal = 12.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = GlanceModifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = GlanceModifier
                    .background(ColorProvider(Color(0xFF1A2220)))
                    .cornerRadius(8.dp)
                    .clickable(actionRunCallback<WidgetUpdateAction>())
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "↻",
                    maxLines = 1,
                    style = TextStyle(
                        color = ColorProvider(Color(0xFF899390)),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            Spacer(modifier = GlanceModifier.width(10.dp))

            Text(
                text = nextPrayer.timeFormatted,
                maxLines = 1,
                style = TextStyle(
                    color = ColorProvider(Color(0xFFFFFFFF)),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            )

            Spacer(modifier = GlanceModifier.width(10.dp))

            Column(
                modifier = GlanceModifier.defaultWeight(),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = "\u200F$shortName · ${location.cityName}\u200F",
                    maxLines = 1,
                    style = TextStyle(
                        color = ColorProvider(Color(0xFF73F8E5)),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End
                    )
                )
                Text(
                    text = "\u200F$remaining مانده\u200F",
                    maxLines = 1,
                    style = TextStyle(
                        color = ColorProvider(Color(0xFFFFBA38)),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.End
                    )
                )
            }
        }
    }
}

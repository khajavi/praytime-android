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
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import ir.intime.praytime.data.calendar.PersianCalendarHelper
import ir.intime.praytime.model.GeoLocation
import ir.intime.praytime.model.NextPrayerInfo
import ir.intime.praytime.model.PrayerRow
import java.time.LocalDate

/**
 * 4x4 Comprehensive Table Glance Layout:
 * Full-size widget displaying Persian date header, city name, countdown banner,
 * and complete 18-row categorized table with active row highlighting.
 */
@Composable
fun WidgetLayoutFull(
    context: Context,
    date: LocalDate,
    location: GeoLocation,
    nextInfo: NextPrayerInfo,
    allRows: List<PrayerRow>,
    modifier: GlanceModifier = GlanceModifier
) {
    val dateHeader = PersianCalendarHelper.formatFullDate(date)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ColorProvider(Color(0xFF0E1513)))
            .cornerRadius(20.dp)
            .clickable(openMainActivityAction(context))
            .padding(14.dp)
    ) {
        Column(modifier = GlanceModifier.fillMaxSize()) {
            // Header: Date, Location, and Refresh
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = "🗓 $dateHeader",
                        style = TextStyle(
                            color = ColorProvider(Color(0xFF53DBC9)),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(modifier = GlanceModifier.height(2.dp))
                    Text(
                        text = "📍 ${location.cityName}",
                        style = TextStyle(
                            color = ColorProvider(Color(0xFF899390)),
                            fontSize = 11.sp
                        )
                    )
                }

                Box(
                    modifier = GlanceModifier
                        .background(ColorProvider(Color(0xFF1A2220)))
                        .cornerRadius(8.dp)
                        .clickable(actionRunCallback<WidgetUpdateAction>())
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "🔄",
                        style = TextStyle(fontSize = 13.sp)
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(8.dp))

            // Sub-banner: Next Prayer & Countdown
            Box(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .background(ColorProvider(Color(0xFF005048)))
                    .cornerRadius(10.dp)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🕌 بعدی: ${nextInfo.nextPrayer.label} (${nextInfo.nextPrayer.timeFormatted})",
                        style = TextStyle(
                            color = ColorProvider(Color(0xFF73F8E5)),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = GlanceModifier.defaultWeight()
                    )

                    Text(
                        text = nextInfo.formattedCountdown,
                        style = TextStyle(
                            color = ColorProvider(Color(0xFFFFBA38)),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(8.dp))

            // Scrollable List of Prayer Rows
            LazyColumn(
                modifier = GlanceModifier.fillMaxSize()
            ) {
                items(allRows) { row ->
                    val isActive = row.isActive
                    val isNext = row.key == nextInfo.nextPrayer.key

                    Box(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .cornerRadius(8.dp)
                            .background(
                                ColorProvider(
                                    when {
                                        isActive -> Color(0xFF005048)
                                        isNext -> Color(0xFF162421)
                                        else -> Color(0x00000000)
                                    }
                                )
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Row(
                            modifier = GlanceModifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Row Title + Parameter
                            Row(
                                modifier = GlanceModifier.defaultWeight(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isActive) "▶ " + row.label else row.label,
                                    style = TextStyle(
                                        color = ColorProvider(
                                            when {
                                                isActive -> Color(0xFF73F8E5)
                                                isNext -> Color(0xFFFFBA38)
                                                row.isPassed -> Color(0xFF5A6663)
                                                else -> Color(0xFFDEE4E1)
                                            }
                                        ),
                                        fontSize = 12.sp,
                                        fontWeight = if (isActive || row.isPrimary) FontWeight.Bold else FontWeight.Normal
                                    )
                                )

                                row.paramDisplay?.let { param ->
                                    Spacer(modifier = GlanceModifier.width(6.dp))
                                    Text(
                                        text = param,
                                        style = TextStyle(
                                            color = ColorProvider(Color(0xFFFFBA38).copy(alpha = 0.7f)),
                                            fontSize = 10.sp
                                        )
                                    )
                                }
                            }

                            // Formatted Time
                            Text(
                                text = row.timeFormatted,
                                style = TextStyle(
                                    color = ColorProvider(
                                        when {
                                            isActive -> Color(0xFFFFFFFF)
                                            isNext -> Color(0xFFFFFFFF)
                                            row.isPassed -> Color(0xFF5A6663)
                                            else -> Color(0xFFDEE4E1)
                                        }
                                    ),
                                    fontSize = 12.sp,
                                    fontWeight = if (isActive || row.isPrimary) FontWeight.Bold else FontWeight.Medium
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

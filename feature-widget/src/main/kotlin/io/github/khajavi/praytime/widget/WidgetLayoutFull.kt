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
import io.github.khajavi.praytime.data.calendar.PersianCalendarHelper
import io.github.khajavi.praytime.model.GeoLocation
import io.github.khajavi.praytime.model.NextPrayerInfo
import io.github.khajavi.praytime.model.PrayerRow
import java.time.LocalDate

/**
 * 4x4 Full Glance Layout:
 * Displays a single clean header and the user's selected widget rows, scaling label
 * and time typography dynamically up to 16sp/18sp when fewer rows are selected.
 */
@Composable
fun WidgetLayoutFull(
    context: Context,
    date: LocalDate,
    location: GeoLocation,
    nextInfo: NextPrayerInfo,
    rows: List<PrayerRow>,
    customLabels: Map<String, String> = emptyMap(),
    availableHeightDp: Float = 400f,
    modifier: GlanceModifier = GlanceModifier
) {
    val dateHeader = PersianCalendarHelper.formatFullDate(date)
    val maxVisibleRows = WidgetFormatting.estimateFullVisibleRows(availableHeightDp, rows.size)
    val visibleRows = WidgetFormatting.visibleRowsStartingAtUpcoming(
        rows = rows,
        nextPrayerKey = nextInfo.nextPrayer.key,
        maxVisibleRows = maxVisibleRows
    )
    val labelSp = when {
        rows.size <= 6 -> 16
        rows.size <= 10 -> 14
        else -> 13
    }
    val timeSp = when {
        rows.size <= 6 -> 18
        rows.size <= 10 -> 16
        else -> 14
    }
    val rowVerticalPadding = when {
        rows.size <= 6 -> 9.dp
        rows.size <= 10 -> 6.dp
        else -> 4.dp
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ColorProvider(Color(0xFF0E1513)))
            .cornerRadius(20.dp)
            .clickable(openMainActivityAction(context))
            .padding(14.dp)
    ) {
        Column(modifier = GlanceModifier.fillMaxSize()) {
            // Single clean RTL header line (left: refresh, right: date & city)
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = GlanceModifier
                        .background(ColorProvider(Color(0xFF1A2220)))
                        .cornerRadius(8.dp)
                        .clickable(actionRunCallback<WidgetUpdateAction>())
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "↻",
                        style = TextStyle(
                            color = ColorProvider(Color(0xFF899390)),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }

                Spacer(modifier = GlanceModifier.width(8.dp))

                Text(
                    text = "$dateHeader · ${location.cityName}",
                    style = TextStyle(
                        color = ColorProvider(Color(0xFF53DBC9)),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End
                    ),
                    modifier = GlanceModifier.defaultWeight()
                )
            }

            Spacer(modifier = GlanceModifier.height(10.dp))

            // Start at active/next prayer when the widget height cannot fit every row at once.
            LazyColumn(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
                items(visibleRows) { row ->
                    val isActive = row.isActive
                    val isNext = row.key == nextInfo.nextPrayer.key
                    val label = WidgetFormatting.fullWidgetLabel(row, customLabels)

                    Box(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                    ) {
                        Box(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .cornerRadius(10.dp)
                                .background(
                                    ColorProvider(
                                        when {
                                            isActive -> Color(0xFF005048)
                                            isNext -> Color(0xFF1D2A27)
                                            else -> Color(0x00000000)
                                        }
                                    )
                                )
                                .padding(horizontal = 10.dp, vertical = rowVerticalPadding)
                        ) {
                            Row(
                                modifier = GlanceModifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = row.timeFormatted,
                                    style = TextStyle(
                                        color = ColorProvider(
                                            when {
                                                isActive || isNext -> Color(0xFFFFFFFF)
                                                row.isPassed -> Color(0xFF66736F)
                                                else -> Color(0xFFDEE4E1)
                                            }
                                        ),
                                        fontSize = timeSp.sp,
                                        fontWeight = if (isActive || isNext) FontWeight.Bold else FontWeight.Medium
                                    )
                                )

                                Spacer(modifier = GlanceModifier.width(10.dp))

                                Text(
                                    text = WidgetFormatting.rtlLabel(label, isNext = isNext),
                                    style = TextStyle(
                                        color = ColorProvider(
                                            when {
                                                isActive -> Color(0xFF73F8E5)
                                                isNext -> Color(0xFFFFBA38)
                                                row.isPassed -> Color(0xFF66736F)
                                                else -> Color(0xFFDEE4E1)
                                            }
                                        ),
                                        fontSize = labelSp.sp,
                                        fontWeight = if (isActive || isNext) FontWeight.Bold else FontWeight.Medium,
                                        textAlign = TextAlign.End
                                    ),
                                    modifier = GlanceModifier.defaultWeight()
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = GlanceModifier.height(6.dp))

            // Footer hint pointing to full 18-row view in app
            Box(
                modifier = GlanceModifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "مشاهده همه اوقات در برنامه ←",
                    style = TextStyle(
                        color = ColorProvider(Color(0xFF899390)),
                        fontSize = 11.sp
                    )
                )
            }
        }
    }
}

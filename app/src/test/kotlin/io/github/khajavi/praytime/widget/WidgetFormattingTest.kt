package io.github.khajavi.praytime.widget

import com.google.common.truth.Truth.assertThat
import io.github.khajavi.praytime.model.PrayerRow
import org.junit.Test

class WidgetFormattingTest {

    private fun row(key: String, isActive: Boolean = false, isPassed: Boolean = false) = PrayerRow(
        key = key,
        label = key,
        timestamp = 0L,
        timeFormatted = "00:00",
        category = PrayerRow.categoryForKey(key),
        isPassed = isPassed,
        isActive = isActive
    )

    @Test
    fun `returns zero scroll index when viewport fits entire list`() {
        val rows = listOf(row("sobh"), row("zohr"), row("maghreb"))
        assertThat(
            WidgetFormatting.upcomingScrollIndex(
                rows = rows,
                nextPrayerKey = "maghreb",
                maxVisibleRows = 5
            )
        ).isEqualTo(0)
    }

    @Test
    fun `scrolls to active prayer when active and next both fit`() {
        val rows = listOf(
            row("sobh", isPassed = true),
            row("pfsbh", isPassed = true),
            row("zohr", isPassed = true, isActive = true),
            row("asr27"),
            row("sunset"),
            row("maghreb"),
            row("esha")
        )
        assertThat(
            WidgetFormatting.upcomingScrollIndex(
                rows = rows,
                nextPrayerKey = "asr27",
                maxVisibleRows = 2
            )
        ).isEqualTo(2)
    }

    @Test
    fun `scrolls directly to next prayer when only one row fits`() {
        val rows = listOf(
            row("sobh", isPassed = true),
            row("zohr", isPassed = true, isActive = true),
            row("maghreb"),
            row("esha")
        )
        assertThat(
            WidgetFormatting.upcomingScrollIndex(
                rows = rows,
                nextPrayerKey = "maghreb",
                maxVisibleRows = 1
            )
        ).isEqualTo(2)
    }

    @Test
    fun `clamps scroll index near end of day to keep viewport filled`() {
        val rows = listOf(
            row("sobh", isPassed = true),
            row("zohr", isPassed = true),
            row("sunset", isPassed = true),
            row("maghreb", isPassed = true, isActive = true),
            row("esha")
        )
        assertThat(
            WidgetFormatting.upcomingScrollIndex(
                rows = rows,
                nextPrayerKey = "esha",
                maxVisibleRows = 3
            )
        ).isEqualTo(2)
    }

    @Test
    fun `estimateFullVisibleRows scales conservatively with height`() {
        assertThat(WidgetFormatting.estimateFullVisibleRows(availableHeightDp = 200f, totalRows = 7)).isEqualTo(2)
        assertThat(WidgetFormatting.estimateFullVisibleRows(availableHeightDp = 420f, totalRows = 7)).isAtLeast(7)
        assertThat(WidgetFormatting.estimateFullVisibleRows(availableHeightDp = 120f, totalRows = 18)).isEqualTo(1)
    }
}

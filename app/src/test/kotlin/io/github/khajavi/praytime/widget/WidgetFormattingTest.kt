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
    fun `centers next prayer in three-row viewport by targeting row below it`() {
        val rows = listOf(
            row("sobh", isPassed = true),
            row("pfsbh", isPassed = true),
            row("zohr", isPassed = true),
            row("asr27", isPassed = true, isActive = true),
            row("sunset"),
            row("maghreb"),
            row("esha")
        )
        // maxVisibleRows=3 -> bottomOffset=1 -> target bottom=4+1=5 -> viewport shows [3, 4(center), 5]
        assertThat(
            WidgetFormatting.upcomingScrollIndex(
                rows = rows,
                nextPrayerKey = "sunset",
                maxVisibleRows = 3
            )
        ).isEqualTo(5)
        // maxVisibleRows=4 -> bottomOffset=(4-1)/2=1 -> never overshoots into clipping the row above
        assertThat(
            WidgetFormatting.upcomingScrollIndex(
                rows = rows,
                nextPrayerKey = "sunset",
                maxVisibleRows = 4
            )
        ).isEqualTo(5)
    }

    @Test
    fun `targets next prayer directly when only one row fits`() {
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
    fun `clamps scroll target to last row near end of day`() {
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
        ).isEqualTo(4)
    }

    @Test
    fun `returns zero when centered window already fits in initial viewport`() {
        val rows = listOf(
            row("sobh", isActive = true),
            row("pfsbh"),
            row("zohr"),
            row("asr27"),
            row("sunset")
        )
        // nextIndex=1, maxVisibleRows=3 -> targetBottom=2 < 3 -> no scroll needed
        assertThat(
            WidgetFormatting.upcomingScrollIndex(
                rows = rows,
                nextPrayerKey = "pfsbh",
                maxVisibleRows = 3
            )
        ).isEqualTo(0)
    }

    @Test
    fun `accounts for leading prev-day row when computing centered scroll target`() {
        val rows = listOf(
            row("sobh", isPassed = true),
            row("pfsbh", isPassed = true),
            row("zohr", isPassed = true),
            row("asr27", isPassed = true, isActive = true),
            row("sunset"),
            row("maghreb"),
            row("esha")
        )
        // leadingItems=1 puts sunset at list index 5; maxVisibleRows=3 -> bottomOffset=1 -> target=6
        assertThat(
            WidgetFormatting.upcomingScrollIndex(
                rows = rows,
                nextPrayerKey = "sunset",
                maxVisibleRows = 3,
                leadingItems = 1,
                trailingItems = 1
            )
        ).isEqualTo(6)
    }

    @Test
    fun `estimateFullVisibleRows scales with height`() {
        assertThat(WidgetFormatting.estimateFullVisibleRows(availableHeightDp = 200f, totalRows = 7)).isEqualTo(3)
        assertThat(WidgetFormatting.estimateFullVisibleRows(availableHeightDp = 360f, totalRows = 7)).isAtLeast(7)
        assertThat(WidgetFormatting.estimateFullVisibleRows(availableHeightDp = 120f, totalRows = 18)).isEqualTo(1)
    }
}

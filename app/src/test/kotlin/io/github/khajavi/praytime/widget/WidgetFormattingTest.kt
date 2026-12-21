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
    fun `returns all rows when viewport fits entire list`() {
        val rows = listOf(row("sobh"), row("zohr"), row("maghreb"))
        val visible = WidgetFormatting.visibleRowsStartingAtUpcoming(
            rows = rows,
            nextPrayerKey = "maghreb",
            maxVisibleRows = 5
        )
        assertThat(visible.map { it.key }).containsExactly("sobh", "zohr", "maghreb").inOrder()
    }

    @Test
    fun `starts at active prayer when active and next both fit`() {
        val rows = listOf(
            row("sobh", isPassed = true),
            row("pfsbh", isPassed = true),
            row("zohr", isPassed = true, isActive = true),
            row("asr27"),
            row("sunset"),
            row("maghreb"),
            row("esha")
        )
        val visible = WidgetFormatting.visibleRowsStartingAtUpcoming(
            rows = rows,
            nextPrayerKey = "asr27",
            maxVisibleRows = 2
        )
        assertThat(visible.map { it.key }).containsExactly("zohr", "asr27", "sunset", "maghreb", "esha").inOrder()
    }

    @Test
    fun `jumps directly to next prayer when only one row fits`() {
        val rows = listOf(
            row("sobh", isPassed = true),
            row("zohr", isPassed = true, isActive = true),
            row("maghreb"),
            row("esha")
        )
        val visible = WidgetFormatting.visibleRowsStartingAtUpcoming(
            rows = rows,
            nextPrayerKey = "maghreb",
            maxVisibleRows = 1
        )
        assertThat(visible.map { it.key }).containsExactly("maghreb", "esha").inOrder()
    }

    @Test
    fun `clamps start index near end of day to keep viewport filled`() {
        val rows = listOf(
            row("sobh", isPassed = true),
            row("zohr", isPassed = true),
            row("sunset", isPassed = true),
            row("maghreb", isPassed = true, isActive = true),
            row("esha")
        )
        val visible = WidgetFormatting.visibleRowsStartingAtUpcoming(
            rows = rows,
            nextPrayerKey = "esha",
            maxVisibleRows = 3
        )
        assertThat(visible.map { it.key }).containsExactly("sunset", "maghreb", "esha").inOrder()
    }

    @Test
    fun `visiblePairsStartingAtUpcoming starts at pair containing active or next prayer`() {
        val pairs = listOf(
            listOf(row("k1", isPassed = true), row("k2", isPassed = true)),
            listOf(row("k3", isPassed = true), row("k4", isPassed = true)),
            listOf(row("k5", isPassed = true, isActive = true), row("k6")),
            listOf(row("k7"), row("k8"))
        )
        val visible = WidgetFormatting.visiblePairsStartingAtUpcoming(
            pairs = pairs,
            nextPrayerKey = "k6",
            maxVisiblePairs = 2
        )
        assertThat(visible).hasSize(2)
        assertThat(visible.first().map { it.key }).containsExactly("k5", "k6").inOrder()
    }

    @Test
    fun `estimateFullVisibleRows scales conservatively with height`() {
        assertThat(WidgetFormatting.estimateFullVisibleRows(availableHeightDp = 200f, totalRows = 7)).isEqualTo(2)
        assertThat(WidgetFormatting.estimateFullVisibleRows(availableHeightDp = 420f, totalRows = 7)).isAtLeast(7)
        assertThat(WidgetFormatting.estimateFullVisibleRows(availableHeightDp = 120f, totalRows = 18)).isEqualTo(1)
    }
}

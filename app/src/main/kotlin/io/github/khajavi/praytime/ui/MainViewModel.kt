package io.github.khajavi.praytime.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.khajavi.praytime.PrayTimeApplication
import io.github.khajavi.praytime.data.DataStoreSettingsRepository
import io.github.khajavi.praytime.data.repository.PrayerTimesRepository
import io.github.khajavi.praytime.data.repository.PrayerTimesRepositoryImpl
import io.github.khajavi.praytime.model.CalculationSettings
import io.github.khajavi.praytime.model.GeoLocation
import io.github.khajavi.praytime.model.NextPrayerInfo
import io.github.khajavi.praytime.model.PrayerRow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

/**
 * UI State for the companion app's MainScreen.
 */
data class MainUiState(
    val selectedDate: LocalDate,
    val isToday: Boolean,
    val location: GeoLocation,
    val prayerRows: List<PrayerRow>,
    val nextPrayerInfo: NextPrayerInfo?
)

/**
 * ViewModel managing main screen state, multi-day calendar navigation,
 * and real-time live countdown timer.
 */
class MainViewModel(
    application: Application,
    private val repository: PrayerTimesRepository,
    private val settingsRepository: DataStoreSettingsRepository
) : AndroidViewModel(application) {

    constructor(application: Application) : this(
        application,
        (application as? PrayTimeApplication)?.container?.prayerTimesRepository ?: PrayerTimesRepositoryImpl(),
        (application as? PrayTimeApplication)?.container?.settingsRepository ?: DataStoreSettingsRepository(application)
    )

    private var currentZoneId: ZoneId = ZoneId.of(GeoLocation.TEHRAN.timeZoneId)
    private val _selectedDate = MutableStateFlow(LocalDate.now(currentZoneId))
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    private val _currentMillis = MutableStateFlow(System.currentTimeMillis())

    init {
        // Ticker to tick every second for smooth live countdown
        viewModelScope.launch {
            while (isActive) {
                _currentMillis.value = System.currentTimeMillis()
                delay(1000)
            }
        }
    }

    val uiState: StateFlow<MainUiState> = combine(
        _selectedDate,
        settingsRepository.locationFlow,
        settingsRepository.settingsFlow,
        _currentMillis
    ) { date, location, settings, nowMillis ->
        val zoneId = runCatching { ZoneId.of(location.timeZoneId) }.getOrDefault(ZoneId.systemDefault())
        currentZoneId = zoneId
        val today = LocalDate.now(zoneId)
        val rows = repository.getPrayerTimesForDate(date, location, settings, nowMillis)
        val nextInfo = if (date == today) {
            repository.getNextPrayerInfo(location, settings, nowMillis)
        } else {
            null
        }

        MainUiState(
            selectedDate = date,
            isToday = (date == today),
            location = location,
            prayerRows = rows,
            nextPrayerInfo = nextInfo
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState(
            selectedDate = LocalDate.now(currentZoneId),
            isToday = true,
            location = GeoLocation.TEHRAN,
            prayerRows = emptyList(),
            nextPrayerInfo = null
        )
    )

    fun previousDay() {
        _selectedDate.value = _selectedDate.value.minusDays(1)
    }

    fun today() {
        _selectedDate.value = LocalDate.now(currentZoneId)
    }

    fun nextDay() {
        _selectedDate.value = _selectedDate.value.plusDays(1)
    }
}

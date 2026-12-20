package io.github.khajavi.praytime.ui

import android.annotation.SuppressLint
import android.app.Application
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import io.github.khajavi.praytime.background.DailyMidnightWorker
import io.github.khajavi.praytime.background.ExactAlarmScheduler
import io.github.khajavi.praytime.data.DataStoreSettingsRepository
import io.github.khajavi.praytime.data.PlaceNameLookup
import io.github.khajavi.praytime.data.calendar.PersianDigits
import io.github.khajavi.praytime.data.location.OnlineTimeZoneLookup
import io.github.khajavi.praytime.data.repository.PrayerTimesRepositoryImpl
import io.github.khajavi.praytime.model.CalculationSettings
import io.github.khajavi.praytime.model.GeoLocation
import io.github.khajavi.praytime.model.IranianCity
import io.github.khajavi.praytime.widget.PrayTimeWidget
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.ZoneId

/**
 * UI State for the SettingsScreen.
 */
data class SettingsUiState(
    val location: GeoLocation,
    val isAutoLocation: Boolean,
    val settings: CalculationSettings,
    val isLocating: Boolean = false,
    val statusMessage: String? = null
)

/**
 * ViewModel managing user preferences, city presets, GPS auto-detection,
 * and astronomical angle calibration.
 */
class SettingsViewModel(
    application: Application,
    private val settingsRepository: DataStoreSettingsRepository
) : AndroidViewModel(application) {

    constructor(application: Application) : this(
        application,
        DataStoreSettingsRepository(application)
    )

    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(application)
    private val _isLocating = MutableStateFlow(false)
    private val _statusMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.locationFlow,
        settingsRepository.isAutoLocationFlow,
        settingsRepository.settingsFlow,
        _isLocating,
        _statusMessage
    ) { location, isAutoLocation, settings, isLocating, statusMessage ->
        SettingsUiState(
            location = location,
            isAutoLocation = isAutoLocation,
            settings = settings,
            isLocating = isLocating,
            statusMessage = statusMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsUiState(
            location = GeoLocation.TEHRAN,
            isAutoLocation = false,
            settings = CalculationSettings()
        )
    )

    fun selectCity(city: IranianCity) {
        viewModelScope.launch {
            settingsRepository.updateLocation(city.toGeoLocation())
            settingsRepository.setAutoLocation(false)
            notifyWidgetAndScheduler(rescheduleMidnight = true)
            _statusMessage.value = "شهر تغییر یافت به: ${city.persianName}"
        }
    }

    fun setManualCoordinates(
        cityName: String,
        latText: String,
        lonText: String,
        timeZoneId: String = ZoneId.systemDefault().id
    ) {
        viewModelScope.launch {
            try {
                val cleanLat = PersianDigits.toAscii(latText).trim().toDouble()
                val cleanLon = PersianDigits.toAscii(lonText).trim().toDouble()
                val resolvedZoneId = ZoneId.of(timeZoneId.trim().ifBlank { ZoneId.systemDefault().id }).id

                val newLocation = GeoLocation(
                    latitude = cleanLat,
                    longitude = cleanLon,
                    cityName = cityName.ifBlank { "موقعیت سفارشی" },
                    timeZoneId = resolvedZoneId
                )
                settingsRepository.updateLocation(newLocation)
                settingsRepository.setAutoLocation(false)
                notifyWidgetAndScheduler(rescheduleMidnight = true)
                _statusMessage.value = formatSavedLocationMessage(
                    newLocation.cityName, cleanLat, cleanLon, resolvedZoneId
                )
            } catch (e: java.time.DateTimeException) {
                _statusMessage.value = "خطا در منطقه زمانی: شناسه معتبر وارد کنید (مثلاً Asia/Baghdad یا Asia/Tehran)."
            } catch (e: Exception) {
                _statusMessage.value = "خطا در قالب مختصات: لطفاً اعداد معتبر وارد کنید."
            }
        }
    }

    fun setLocationFromMap(latitude: Double, longitude: Double) {
        viewModelScope.launch {
            _statusMessage.value = "در حال دریافت نام شهر و منطقه زمانی..."
            val app = getApplication<Application>()
            val resolvedZoneId = OnlineTimeZoneLookup.resolve(latitude, longitude)
            val resolvedCity = PlaceNameLookup.resolveCityName(app, latitude, longitude)
            val displayName = resolvedCity ?: "موقعیت روی نقشه"
            val newLocation = GeoLocation(
                latitude = latitude,
                longitude = longitude,
                cityName = displayName,
                timeZoneId = resolvedZoneId
            )
            settingsRepository.updateLocation(newLocation)
            settingsRepository.setAutoLocation(false)
            notifyWidgetAndScheduler(rescheduleMidnight = true)
            _statusMessage.value = formatSavedLocationMessage(resolvedCity, latitude, longitude, resolvedZoneId)
        }
    }

    private fun formatSavedLocationMessage(
        resolvedCity: String?,
        latitude: Double,
        longitude: Double,
        timeZoneId: String
    ): String {
        val label = if (!resolvedCity.isNullOrBlank()) {
            "موقعیت «$resolvedCity» با موفقیت ثبت شد"
        } else {
            val latStr = PersianDigits.toPersian(String.format(java.util.Locale.US, "%.2f", latitude))
            val lonStr = PersianDigits.toPersian(String.format(java.util.Locale.US, "%.2f", longitude))
            "موقعیت ($latStr، $lonStr) با موفقیت ثبت شد"
        }
        val offset = runCatching {
            val off = java.time.ZonedDateTime.now(ZoneId.of(timeZoneId)).offset.id
            if (off == "Z") "UTC" else "UTC$off"
        }.getOrNull()
        val tzLine = if (offset != null) {
            "منطقه زمانی: $timeZoneId ($offset)"
        } else {
            "منطقه زمانی: $timeZoneId"
        }
        return "$label\n$tzLine"
    }

    @SuppressLint("MissingPermission")
    fun fetchCurrentGpsCoordinates(
        onSuccess: (Double, Double) -> Unit,
        onFailure: (String) -> Unit
    ) {
        try {
            fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener { loc ->
                    if (loc != null) {
                        onSuccess(loc.latitude, loc.longitude)
                    } else {
                        onFailure("موقعیتی از GPS دریافت نشد.")
                    }
                }
                .addOnFailureListener {
                    onFailure("خطا در دریافت موقعیت: ${it.localizedMessage ?: "نامشخص"}")
                }
        } catch (e: Exception) {
            onFailure("خطا در دریافت GPS: ${e.localizedMessage ?: "نامشخص"}")
        }
    }

    @SuppressLint("MissingPermission")
    fun requestGpsLocation() {
        viewModelScope.launch {
            _isLocating.value = true
            _statusMessage.value = "در حال دریافت موقعیت از GPS..."
            try {
                fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                    .addOnSuccessListener { loc ->
                        _isLocating.value = false
                        if (loc != null) {
                            viewModelScope.launch {
                                val app = getApplication<Application>()
                                val resolvedZoneId = OnlineTimeZoneLookup.resolve(loc.latitude, loc.longitude)
                                val resolvedCity = PlaceNameLookup.resolveCityName(app, loc.latitude, loc.longitude)
                                val displayName = resolvedCity ?: "موقعیت فعلی (GPS)"
                                val newLocation = GeoLocation(
                                    latitude = loc.latitude,
                                    longitude = loc.longitude,
                                    altitude = loc.altitude,
                                    cityName = displayName,
                                    timeZoneId = resolvedZoneId
                                )
                                settingsRepository.updateLocation(newLocation)
                                settingsRepository.setAutoLocation(true)
                                notifyWidgetAndScheduler(rescheduleMidnight = true)
                                _statusMessage.value = formatSavedLocationMessage(
                                    resolvedCity, loc.latitude, loc.longitude, resolvedZoneId
                                )
                            }
                        } else {
                            _statusMessage.value = "موقعیتی از GPS دریافت نشد."
                        }
                    }
                    .addOnFailureListener {
                        _isLocating.value = false
                        _statusMessage.value = "خطا در دریافت موقعیت: ${it.localizedMessage}"
                    }
            } catch (e: Exception) {
                _isLocating.value = false
                _statusMessage.value = "خطا در دریافت GPS: ${e.localizedMessage}"
            }
        }
    }

    fun updateAngle(
        imsak: Double? = null,
        fajr: Double? = null,
        sobh: Double? = null,
        pfsbh: Double? = null,
        maghreb: Double? = null,
        esha: Double? = null
    ) {
        viewModelScope.launch {
            val current = settingsRepository.getSettings()
            val updated = current.copy(
                imsakAngle = imsak ?: current.imsakAngle,
                fajrAngle = fajr ?: current.fajrAngle,
                sobhAngle = sobh ?: current.sobhAngle,
                pfsbhAngle = pfsbh ?: current.pfsbhAngle,
                maghrebAngle = maghreb ?: current.maghrebAngle,
                eshaAngle = esha ?: current.eshaAngle
            )
            settingsRepository.updateSettings(updated)
            notifyWidgetAndScheduler(rescheduleMidnight = false)
        }
    }

    fun setAsrShadowRatio(ratio: Double) {
        viewModelScope.launch {
            val current = settingsRepository.getSettings()
            settingsRepository.updateSettings(current.copy(asrShadowRatio = ratio))
            notifyWidgetAndScheduler(rescheduleMidnight = false)
        }
    }

    fun toggleIncludeSeconds(enabled: Boolean) {
        viewModelScope.launch {
            val current = settingsRepository.getSettings()
            settingsRepository.updateSettings(current.copy(includeSeconds = enabled))
            notifyWidgetAndScheduler(rescheduleMidnight = false)
        }
    }

    fun toggleRowVisibility(key: String) {
        viewModelScope.launch {
            val current = settingsRepository.getSettings()
            val updatedKeys = if (key in current.visibleKeys) {
                current.visibleKeys - key
            } else {
                current.visibleKeys + key
            }
            settingsRepository.updateSettings(current.copy(visibleKeys = updatedKeys))
            notifyWidgetAndScheduler(rescheduleMidnight = false)
        }
    }

    fun toggleWidgetRowVisibility(key: String) {
        viewModelScope.launch {
            val current = settingsRepository.getSettings()
            val updatedKeys = if (key in current.widgetVisibleKeys) {
                if (current.widgetVisibleKeys.size <= 1) {
                    _statusMessage.value = "حداقل یک وقت شرعی باید برای نمایش در ویجت انتخاب باشد."
                    return@launch
                }
                current.widgetVisibleKeys - key
            } else {
                current.widgetVisibleKeys + key
            }
            settingsRepository.updateSettings(current.copy(widgetVisibleKeys = updatedKeys))
            notifyWidgetAndScheduler(rescheduleMidnight = false)
        }
    }

    fun setWidgetVisibleRows(keys: Set<String>) {
        if (keys.isEmpty()) return
        viewModelScope.launch {
            val current = settingsRepository.getSettings()
            settingsRepository.updateSettings(current.copy(widgetVisibleKeys = keys))
            notifyWidgetAndScheduler(rescheduleMidnight = false)
        }
    }

    fun updateCustomLabel(key: String, label: String) {
        viewModelScope.launch {
            val current = settingsRepository.getSettings()
            val trimmed = label.trim()
            val defaultShort = CalculationSettings.DEFAULT_SHORT_LABELS[key]
            val updatedLabels = current.customLabels.toMutableMap().apply {
                if (trimmed.isEmpty() || trimmed == defaultShort) {
                    remove(key)
                } else {
                    put(key, trimmed)
                }
            }
            settingsRepository.updateSettings(current.copy(customLabels = updatedLabels))
            notifyWidgetAndScheduler(rescheduleMidnight = false)
        }
    }

    fun updateNightBounds(key: String, startAngle: Double?, endAngle: Double?) {
        viewModelScope.launch {
            val current = settingsRepository.getSettings()
            val updatedStarts = current.nightStartAngles.toMutableMap().apply {
                if (startAngle != null) put(key, startAngle.coerceIn(0.0, 25.0))
            }
            val updatedEnds = current.nightEndAngles.toMutableMap().apply {
                if (endAngle != null) put(key, endAngle.coerceIn(0.0, 25.0))
            }
            settingsRepository.updateSettings(
                current.copy(
                    nightStartAngles = updatedStarts,
                    nightEndAngles = updatedEnds
                )
            )
            notifyWidgetAndScheduler(rescheduleMidnight = false)
        }
    }

    fun resetRowToDefault(key: String) {
        viewModelScope.launch {
            val current = settingsRepository.getSettings()
            val updatedLabels = current.customLabels - key
            val updatedStarts = current.nightStartAngles - key
            val updatedEnds = current.nightEndAngles - key
            val updated = when (key) {
                "imsak" -> current.copy(imsakAngle = 19.5, customLabels = updatedLabels)
                "fajr" -> current.copy(fajrAngle = 17.7, customLabels = updatedLabels)
                "sobh" -> current.copy(sobhAngle = 15.0, customLabels = updatedLabels)
                "pfsbh" -> current.copy(pfsbhAngle = 12.0, customLabels = updatedLabels)
                "maghreb" -> current.copy(maghrebAngle = 4.5, customLabels = updatedLabels)
                "esha" -> current.copy(eshaAngle = 13.0, customLabels = updatedLabels)
                "asr27" -> current.copy(asrShadowRatio = 2.0 / 7.0, customLabels = updatedLabels)
                else -> current.copy(
                    customLabels = updatedLabels,
                    nightStartAngles = updatedStarts,
                    nightEndAngles = updatedEnds
                )
            }
            settingsRepository.updateSettings(updated)
            notifyWidgetAndScheduler(rescheduleMidnight = false)
        }
    }

    fun resetToDefaults() {
        viewModelScope.launch {
            settingsRepository.resetToDefaults()
            notifyWidgetAndScheduler(rescheduleMidnight = true)
            _statusMessage.value = "تنظیمات به حالت پیش‌فرض تهران بازنشانی شد."
        }
    }

    private suspend fun notifyWidgetAndScheduler(rescheduleMidnight: Boolean) {
        val app = getApplication<Application>()
        val location = settingsRepository.getLocation()
        val settings = settingsRepository.getSettings()
        if (rescheduleMidnight) {
            val zoneId = runCatching { ZoneId.of(location.timeZoneId) }.getOrDefault(ZoneId.systemDefault())
            DailyMidnightWorker.enqueuePeriodicMidnightWork(app, zoneId)
        }
        val nextInfo = PrayerTimesRepositoryImpl().getNextPrayerInfo(location, settings)
        ExactAlarmScheduler.scheduleNextPrayerAlarm(
            context = app,
            triggerAtMillis = nextInfo.nextPrayer.timestamp
        )
        PrayTimeWidget().updateAll(app)
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }
}

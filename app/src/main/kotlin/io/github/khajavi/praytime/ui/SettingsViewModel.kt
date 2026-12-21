package io.github.khajavi.praytime.ui

import android.annotation.SuppressLint
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import io.github.khajavi.praytime.PrayTimeApplication
import io.github.khajavi.praytime.data.DataStoreSettingsRepository
import io.github.khajavi.praytime.data.PlaceNameLookup
import io.github.khajavi.praytime.data.PrayerSettingsController
import io.github.khajavi.praytime.data.calendar.PersianDigits
import io.github.khajavi.praytime.data.location.OnlineTimeZoneLookup
import io.github.khajavi.praytime.model.GeoLocation
import io.github.khajavi.praytime.model.IranianCity
import io.github.khajavi.praytime.model.CalculationSettings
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
    private val settingsRepository: DataStoreSettingsRepository,
    private val controller: PrayerSettingsController
) : AndroidViewModel(application) {

    constructor(application: Application) : this(
        application = application,
        settingsRepository = (application as? PrayTimeApplication)?.container?.settingsRepository
            ?: DataStoreSettingsRepository(application),
        controller = (application as? PrayTimeApplication)?.container?.settingsController
            ?: PrayerSettingsController(DataStoreSettingsRepository(application))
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
            controller.selectCity(city)
            settingsRepository.setAutoLocation(false)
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
                val tzArg = timeZoneId.trim().ifBlank { ZoneId.systemDefault().id }
                val newLocation = controller.setCoordinates(
                    cityName = cityName.ifBlank { "موقعیت سفارشی" },
                    latitude = cleanLat,
                    longitude = cleanLon,
                    timeZoneId = tzArg
                )
                settingsRepository.setAutoLocation(false)
                _statusMessage.value = formatSavedLocationMessage(
                    newLocation.cityName, newLocation.latitude, newLocation.longitude, newLocation.timeZoneId
                )
            } catch (e: IllegalArgumentException) {
                val msg = e.message.orEmpty()
                _statusMessage.value = if (msg.contains("timezone", ignoreCase = true)) {
                    "خطا در منطقه زمانی: شناسه معتبر وارد کنید (مثلاً Asia/Baghdad یا Asia/Tehran)."
                } else {
                    "خطا در قالب مختصات: لطفاً اعداد معتبر وارد کنید."
                }
            } catch (_: Exception) {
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
            controller.setCoordinates(
                cityName = displayName,
                latitude = latitude,
                longitude = longitude,
                timeZoneId = resolvedZoneId
            )
            settingsRepository.setAutoLocation(false)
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
                                controller.setCoordinates(
                                    cityName = displayName,
                                    latitude = loc.latitude,
                                    longitude = loc.longitude,
                                    timeZoneId = resolvedZoneId
                                )
                                settingsRepository.setAutoLocation(true)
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
            controller.updateAngle(imsak, fajr, sobh, pfsbh, maghreb, esha)
        }
    }

    fun setAsrShadowRatio(ratio: Double) {
        viewModelScope.launch {
            controller.setAsrShadowRatio(ratio)
        }
    }

    fun toggleIncludeSeconds(enabled: Boolean) {
        viewModelScope.launch {
            controller.setIncludeSeconds(enabled)
        }
    }

    fun toggleRowVisibility(key: String) {
        viewModelScope.launch {
            controller.toggleRowVisibility(key)
        }
    }

    fun toggleWidgetRowVisibility(key: String) {
        viewModelScope.launch {
            try {
                controller.toggleWidgetRowVisibility(key)
            } catch (_: IllegalArgumentException) {
                _statusMessage.value = "حداقل یک وقت شرعی باید برای نمایش در ویجت انتخاب باشد."
            }
        }
    }

    fun setWidgetVisibleRows(keys: Set<String>) {
        if (keys.isEmpty()) return
        viewModelScope.launch {
            controller.setWidgetVisibleRows(keys)
        }
    }

    fun updateCustomLabel(key: String, label: String) {
        viewModelScope.launch {
            controller.updateCustomLabel(key, label)
        }
    }

    fun updateNightBounds(key: String, startAngle: Double?, endAngle: Double?) {
        viewModelScope.launch {
            controller.updateNightBounds(
                key = key,
                startAngle = startAngle?.coerceIn(0.0, 25.0),
                endAngle = endAngle?.coerceIn(0.0, 25.0)
            )
        }
    }

    fun resetRowToDefault(key: String) {
        viewModelScope.launch {
            controller.resetRowToDefault(key)
        }
    }

    fun resetToDefaults() {
        viewModelScope.launch {
            controller.resetAllToDefaults()
            _statusMessage.value = "تنظیمات به حالت پیش‌فرض بازنشانی شد (موقعیت مکانی حفظ شد)."
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }
}

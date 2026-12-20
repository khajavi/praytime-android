package io.github.khajavi.praytime.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import io.github.khajavi.praytime.data.calendar.PersianDigits
import io.github.khajavi.praytime.model.CalculationSettings
import io.github.khajavi.praytime.model.IranianCity
import java.util.Locale

/**
 * Settings Screen for location and calculation configurations:
 * city preset dropdown, GPS auto-detect, manual coordinate entry,
 * astronomical angle sliders, shadow ratio selector, and 18-row visibility checklist.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onNavigateBack: () -> Unit,
    onOpenMapPicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            viewModel.requestGpsLocation()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "تنظیمات و محاسبات",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Text(text = "➡️", fontSize = 18.sp)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Status Banner if present
            uiState.statusMessage?.let { msg ->
                item {
                    val lines = msg.split("\n")
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = lines.first(),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                lines.drop(1).forEach { detail ->
                                    Text(
                                        text = detail,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                            IconButton(onClick = { viewModel.clearStatusMessage() }) {
                                Text(
                                    text = "✕",
                                    fontSize = 16.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }

            // SECTION 1: Location & Coordinates
            item {
                LocationSection(
                    uiState = uiState,
                    onSelectCity = { viewModel.selectCity(it) },
                    onGpsClick = {
                        val hasFine = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.ACCESS_FINE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        val hasCoarse = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.ACCESS_COARSE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED

                        if (hasFine || hasCoarse) {
                            viewModel.requestGpsLocation()
                        } else {
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    },
                    onOpenMapPicker = onOpenMapPicker,
                    onSaveManual = { name, lat, lon, timeZoneId ->
                        viewModel.setManualCoordinates(name, lat, lon, timeZoneId)
                    }
                )
            }

            // SECTION 2: Astronomical Angle Sliders
            item {
                AstronomicalAnglesSection(
                    settings = uiState.settings,
                    onUpdateAngle = { im, fj, sb, pf, mg, es ->
                        viewModel.updateAngle(im, fj, sb, pf, mg, es)
                    },
                    onUpdateShadow = { viewModel.setAsrShadowRatio(it) }
                )
            }

            // SECTION 3: Display Settings
            item {
                DisplaySection(
                    settings = uiState.settings,
                    onToggleSeconds = { viewModel.toggleIncludeSeconds(it) }
                )
            }

            // SECTION 4: Widget Row Visibility Checklist
            item {
                RowVisibilitySection(
                    title = "🧩 ردیف‌های نمایشی در ویجت",
                    subtitle = "انتخاب کنید کدام اوقات در ویجت صفحه اصلی نمایش داده شوند (موارد کمتر = فونت بزرگ‌تر).",
                    visibleKeys = uiState.settings.widgetVisibleKeys,
                    onToggleRow = { viewModel.toggleWidgetRowVisibility(it) },
                    presetActions = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.setWidgetVisibleRows(CalculationSettings.DEFAULT_WIDGET_KEYS) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("اصلی (۶ مورد)", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = {
                                    viewModel.setWidgetVisibleRows(setOf("fajr", "sunrise", "zohr", "maghreb"))
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("خلاصه (۴ مورد)", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = { viewModel.setWidgetVisibleRows(CalculationSettings.ALL_KEYS) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("همه (۱۸)", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                )
            }

            // SECTION 5: App Row Visibility Checklist
            item {
                RowVisibilitySection(
                    title = "📋 مدیریت نمایش ردیف‌ها در برنامه (۱۸ ردیف)",
                    subtitle = null,
                    visibleKeys = uiState.settings.visibleKeys,
                    onToggleRow = { viewModel.toggleRowVisibility(it) }
                )
            }

            // Reset Button
            item {
                Button(
                    onClick = { viewModel.resetToDefaults() },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                ) {
                    Text(
                        text = "بازنشانی به مقادیر پیش‌فرض تهران",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Disclaimer Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "بیانیه رفع مسئولیت",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "اوقات شرعی نمایش‌داده‌شده در این برنامه و ویجت صرفاً بر اساس محاسبات نجومی تقریبی (کتابخانه praytime-kt) و برای اطلاع‌رسانی عمومی ارائه می‌شوند و ممکن است با اوقات رسمی یا نظر مرجع تقلید شما اندکی تفاوت داشته باشند. توسعه‌دهنده هیچ‌گونه مسئولیتی در قبال خطا، تأخیر یا هرگونه پیامد ناشی از استناد به این زمان‌ها بر عهده ندارد؛ لطفاً برای اعمال حساس مانند آغاز و پایان روزه و نماز، جانب احتیاط را رعایت فرمایید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 20.sp
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LocationSection(
    uiState: SettingsUiState,
    onSelectCity: (IranianCity) -> Unit,
    onGpsClick: () -> Unit,
    onOpenMapPicker: () -> Unit,
    onSaveManual: (String, String, String, String) -> Unit
) {
    var cityExpanded by remember { mutableStateOf(false) }
    var manualCityName by remember { mutableStateOf(uiState.location.cityName) }
    var manualLat by remember { mutableStateOf(uiState.location.latitude.toString()) }
    var manualLon by remember { mutableStateOf(uiState.location.longitude.toString()) }
    var manualTimeZone by remember { mutableStateOf(uiState.location.timeZoneId) }

    LaunchedEffect(uiState.location) {
        manualCityName = uiState.location.cityName
        manualLat = String.format(Locale.US, "%.6f", uiState.location.latitude)
        manualLon = String.format(Locale.US, "%.6f", uiState.location.longitude)
        manualTimeZone = uiState.location.timeZoneId
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "📍 موقعیت جغرافیایی و شهر",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            // Interactive Map Picker Button (Leaflet OSM Map)
            Button(
                onClick = onOpenMapPicker,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "🗺 انتخاب مکان روی نقشه (OSM)",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            // GPS Auto-detect Button
            FilledTonalButton(
                onClick = onGpsClick,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = if (uiState.isLocating) "در حال شناسایی موقعیت..." else "📡 دریافت موقعیت مکانی از GPS",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            HorizontalDivider()

            // Iranian City Dropdown
            Text(
                text = "انتخاب از شهرهای ایران:",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )

            ExposedDropdownMenuBox(
                expanded = cityExpanded,
                onExpandedChange = { cityExpanded = it }
            ) {
                OutlinedTextField(
                    value = uiState.location.cityName,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("شهر انتخابی") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = cityExpanded) },
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                ExposedDropdownMenu(
                    expanded = cityExpanded,
                    onDismissRequest = { cityExpanded = false }
                ) {
                    IranianCity.entries.forEach { city ->
                        DropdownMenuItem(
                            text = { Text("${city.persianName} (${city.englishName})") },
                            onClick = {
                                onSelectCity(city)
                                manualCityName = city.persianName
                                manualLat = city.latitude.toString()
                                manualLon = city.longitude.toString()
                                manualTimeZone = "Asia/Tehran"
                                cityExpanded = false
                            }
                        )
                    }
                }
            }

            HorizontalDivider()

            // Manual Coordinate Input
            Text(
                text = "یا ورود دستی مختصات (عرض و طول جغرافیایی):",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = manualCityName,
                onValueChange = { manualCityName = it },
                label = { Text("نام محل / شهر") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = manualLat,
                    onValueChange = { manualLat = it },
                    label = { Text("عرض جغرافیایی (Lat)") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = manualLon,
                    onValueChange = { manualLon = it },
                    label = { Text("طول جغرافیایی (Lon)") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            OutlinedTextField(
                value = manualTimeZone,
                onValueChange = { manualTimeZone = it },
                label = { Text("منطقه زمانی (IANA، مثلاً Asia/Baghdad)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Button(
                onClick = { onSaveManual(manualCityName, manualLat, manualLon, manualTimeZone) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("ذخیره مختصات دستی")
            }
        }
    }
}

@Composable
private fun AstronomicalAnglesSection(
    settings: CalculationSettings,
    onUpdateAngle: (Double?, Double?, Double?, Double?, Double?, Double?) -> Unit,
    onUpdateShadow: (Double) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "🔭 تنظیم زاویه‌ها و محاسبات شرعی",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            // Fajr
            AngleSliderRow(
                label = "اذان صبح (زاویه انحطاط خورشید)",
                angle = settings.fajrAngle,
                range = 10f..25f,
                onAngleChange = { onUpdateAngle(null, it, null, null, null, null) }
            )

            // Imsak
            AngleSliderRow(
                label = "امساک سحر",
                angle = settings.imsakAngle,
                range = 15f..25f,
                onAngleChange = { onUpdateAngle(it, null, null, null, null, null) }
            )

            // Maghreb
            AngleSliderRow(
                label = "اذان مغرب (حمره مشرقیه)",
                angle = settings.maghrebAngle,
                range = 3f..10f,
                onAngleChange = { onUpdateAngle(null, null, null, null, it, null) }
            )

            // Esha
            AngleSliderRow(
                label = "شروع فضیلت عشاء (الشفق)",
                angle = settings.eshaAngle,
                range = 10f..20f,
                onAngleChange = { onUpdateAngle(null, null, null, null, null, it) }
            )

            HorizontalDivider()

            // Asr Shadow Ratio
            Text(
                text = "نسبت سایه شاخص برای نماز عصر:",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )

            val ratios = listOf(
                (2.0 / 7.0) to "۲/۷ (معیار ۲ قدم)",
                (4.0 / 7.0) to "۴/۷ (معیار ۴ قدم)",
                (6.0 / 7.0) to "۶/۷ (معیار ۶ قدم)",
                1.0 to "۱٫۰ (مثل)",
                2.0 to "۲٫۰ (مثلین)"
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ratios.take(3).forEach { (ratio, label) ->
                    val selected = Math.abs(settings.asrShadowRatio - ratio) < 0.01
                    FilterChipButton(
                        text = label,
                        selected = selected,
                        onClick = { onUpdateShadow(ratio) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ratios.drop(3).forEach { (ratio, label) ->
                    val selected = Math.abs(settings.asrShadowRatio - ratio) < 0.01
                    FilterChipButton(
                        text = label,
                        selected = selected,
                        onClick = { onUpdateShadow(ratio) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun AngleSliderRow(
    label: String,
    angle: Double,
    range: ClosedFloatingPointRange<Float>,
    onAngleChange: (Double) -> Unit
) {
    val angleDisplay = PersianDigits.isolateRtlDegree(String.format(Locale.US, "%.1f", angle))

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = angleDisplay,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { onAngleChange((angle - 0.1).coerceIn(range.start.toDouble(), range.endInclusive.toDouble())) }
            ) {
                Text(text = "-", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }

            Slider(
                value = angle.toFloat(),
                onValueChange = { onAngleChange(it.toDouble()) },
                valueRange = range,
                modifier = Modifier.weight(1f)
            )

            IconButton(
                onClick = { onAngleChange((angle + 0.1).coerceIn(range.start.toDouble(), range.endInclusive.toDouble())) }
            ) {
                Text(text = "+", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun FilterChipButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (selected) {
        Button(
            onClick = onClick,
            modifier = modifier,
            shape = RoundedCornerShape(10.dp)
        ) {
            Text(text = text, style = MaterialTheme.typography.labelSmall)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier,
            shape = RoundedCornerShape(10.dp)
        ) {
            Text(text = text, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun DisplaySection(
    settings: CalculationSettings,
    onToggleSeconds: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "⏱ نمایش زمان",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "نمایش ثانیه‌ها در اوقات (HH:MM:SS)",
                    style = MaterialTheme.typography.bodyMedium
                )
                Switch(
                    checked = settings.includeSeconds,
                    onCheckedChange = onToggleSeconds
                )
            }
        }
    }
}

@Composable
private fun RowVisibilitySection(
    title: String,
    subtitle: String?,
    visibleKeys: Set<String>,
    onToggleRow: (String) -> Unit,
    presetActions: (@Composable () -> Unit)? = null
) {
    val allRowLabels = listOf(
        "imsak" to "امساک سحر",
        "fajr" to "اذان صبح",
        "sobh" to "نماز صبح",
        "pfsbh" to "پایان فضیلت صبح",
        "sunrise" to "طلوع آفتاب",
        "zohr" to "ظهر",
        "asr27" to "۲ قدم (عصر ۲/۷)",
        "asr47" to "۴ قدم (عصر ۴/۷)",
        "asr67" to "۶ قدم (عصر ۶/۷)",
        "asr1" to "مثل",
        "asr2" to "مثلین",
        "sunset" to "غروب آفتاب",
        "maghreb" to "مغرب",
        "esha" to "پایان فضیلت مغرب و شروع فضیلت عشاء",
        "pmghrb" to "پایان فضیلت مغرب برای مسافر",
        "pfesha" to "پایان فضیلت عشاء",
        "nimshab" to "نیمه‌شب شرعی",
        "doa" to "یک‌ششم نیمه‌دوم شب (انتهای زمان دعا)"
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${PersianDigits.toPersian(visibleKeys.size.toString())} از ۱۸",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            presetActions?.invoke()

            allRowLabels.forEach { (key, label) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleRow(key) }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Checkbox(
                        checked = key in visibleKeys,
                        onCheckedChange = { onToggleRow(key) }
                    )
                }
            }
        }
    }
}

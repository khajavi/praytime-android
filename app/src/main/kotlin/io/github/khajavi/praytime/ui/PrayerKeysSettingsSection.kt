package io.github.khajavi.praytime.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.khajavi.praytime.data.calendar.PersianDigits
import io.github.khajavi.praytime.model.CalculationSettings
import io.github.khajavi.praytime.model.PrayerCategory
import io.github.khajavi.praytime.ui.theme.PrayerDawnAccent
import io.github.khajavi.praytime.ui.theme.PrayerDuskAccent
import io.github.khajavi.praytime.ui.theme.PrayerNightAccent
import io.github.khajavi.praytime.ui.theme.PrayerNoonAccent
import java.util.Locale
import kotlin.math.abs

private enum class PrayerParamType {
    ANGLE,
    FIXED,
    ASR_EDITABLE,
    ASR_FIXED,
    NIGHT
}

private data class PrayerKeyMeta(
    val key: String,
    val titleFa: String,
    val category: PrayerCategory,
    val paramType: PrayerParamType,
    val defaultAngle: Double? = null,
    val angleRange: ClosedFloatingPointRange<Float> = 0f..25f,
    val shadowInfo: String? = null
)

private val PRAYER_KEY_METAS = listOf(
    PrayerKeyMeta("imsak", "امساک سحر", PrayerCategory.DAWN, PrayerParamType.ANGLE, 19.5, 10f..25f),
    PrayerKeyMeta("fajr", "اذان صبح", PrayerCategory.DAWN, PrayerParamType.ANGLE, 17.7, 10f..25f),
    PrayerKeyMeta("sobh", "نماز صبح", PrayerCategory.DAWN, PrayerParamType.ANGLE, 15.0, 8f..22f),
    PrayerKeyMeta("pfsbh", "پایان فضیلت صبح", PrayerCategory.DAWN, PrayerParamType.ANGLE, 12.0, 5f..20f),
    PrayerKeyMeta("sunrise", "طلوع آفتاب", PrayerCategory.DAWN, PrayerParamType.FIXED),

    PrayerKeyMeta("zohr", "ظهر", PrayerCategory.NOON, PrayerParamType.FIXED),
    PrayerKeyMeta("asr27", "۲ قدم", PrayerCategory.NOON, PrayerParamType.ASR_EDITABLE, shadowInfo = "سایه ۲/۷"),
    PrayerKeyMeta("asr47", "۴ قدم", PrayerCategory.NOON, PrayerParamType.ASR_FIXED, shadowInfo = "سایه ۴/۷"),
    PrayerKeyMeta("asr67", "۶ قدم", PrayerCategory.NOON, PrayerParamType.ASR_FIXED, shadowInfo = "سایه ۶/۷"),
    PrayerKeyMeta("asr1", "مثل", PrayerCategory.NOON, PrayerParamType.ASR_FIXED, shadowInfo = "سایه ۱ مثل"),
    PrayerKeyMeta("asr2", "مثلین", PrayerCategory.NOON, PrayerParamType.ASR_FIXED, shadowInfo = "سایه ۲ مثل"),

    PrayerKeyMeta("sunset", "غروب آفتاب", PrayerCategory.DUSK, PrayerParamType.FIXED),
    PrayerKeyMeta("maghreb", "مغرب", PrayerCategory.DUSK, PrayerParamType.ANGLE, 4.5, 0f..12f),
    PrayerKeyMeta("esha", "پایان فضیلت مغرب و شروع فضیلت عشاء", PrayerCategory.DUSK, PrayerParamType.ANGLE, 13.0, 6f..22f),

    PrayerKeyMeta("pmghrb", "پایان فضیلت مغرب برای مسافر", PrayerCategory.NIGHT, PrayerParamType.NIGHT),
    PrayerKeyMeta("pfesha", "پایان فضیلت عشاء", PrayerCategory.NIGHT, PrayerParamType.NIGHT),
    PrayerKeyMeta("nimshab", "نیمه‌شب", PrayerCategory.NIGHT, PrayerParamType.NIGHT),
    PrayerKeyMeta("doa", "یک‌ششم نیمه‌دوم شب", PrayerCategory.NIGHT, PrayerParamType.NIGHT)
)

/**
 * Adds the unified 18-key prayer customization section directly into a [LazyColumn],
 * grouping keys by category with expandable per-key editors for visibility, short label,
 * depression angles, Asr shadow ratio, and independent night boundaries.
 */
fun LazyListScope.prayerKeysSettingsItems(
    settings: CalculationSettings,
    expandedKey: String?,
    onToggleExpand: (String) -> Unit,
    onToggleAppVisibility: (String) -> Unit,
    onToggleWidgetVisibility: (String) -> Unit,
    onSetWidgetPreset: (Set<String>) -> Unit,
    onUpdateCustomLabel: (String, String) -> Unit,
    onUpdateAngle: (String, Double) -> Unit,
    onUpdateAsrShadowRatio: (Double) -> Unit,
    onUpdateNightBounds: (String, Double?, Double?) -> Unit,
    onResetRow: (String) -> Unit
) {
    item(key = "prayer_keys_header") {
        PrayerKeysHeaderCard(
            appCount = settings.visibleKeys.size,
            widgetCount = settings.widgetVisibleKeys.size,
            onSetWidgetPreset = onSetWidgetPreset
        )
    }

    val grouped = PRAYER_KEY_METAS.groupBy { it.category }
    PrayerCategory.entries.forEach { category ->
        val itemsInCategory = grouped[category].orEmpty()
        if (itemsInCategory.isNotEmpty()) {
            item(key = "cat_header_${category.name}") {
                CategorySectionHeader(category = category)
            }
            items(
                items = itemsInCategory,
                key = { "prayer_key_${it.key}" }
            ) { meta ->
                PrayerKeyConfigCard(
                    meta = meta,
                    settings = settings,
                    expanded = expandedKey == meta.key,
                    onToggleExpand = { onToggleExpand(meta.key) },
                    onToggleAppVisibility = { onToggleAppVisibility(meta.key) },
                    onToggleWidgetVisibility = { onToggleWidgetVisibility(meta.key) },
                    onUpdateCustomLabel = { onUpdateCustomLabel(meta.key, it) },
                    onUpdateAngle = { onUpdateAngle(meta.key, it) },
                    onUpdateAsrShadowRatio = onUpdateAsrShadowRatio,
                    onUpdateNightBounds = { start, end -> onUpdateNightBounds(meta.key, start, end) },
                    onResetRow = { onResetRow(meta.key) }
                )
            }
        }
    }
}

@Composable
private fun PrayerKeysHeaderCard(
    appCount: Int,
    widgetCount: Int,
    onSetWidgetPreset: (Set<String>) -> Unit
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "شخصی‌سازی اوقات شرعی (۱۸ مورد)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Text(
                text = "برای تغییر نام سرستون، زاویه انحطاط یا حدود شب، روی هر ردیف بزنید. نمایش در برنامه و ویجت به‌صورت مستقل قابل تنظیم است.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 19.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CountBadge(
                    label = "نمایش در برنامه",
                    count = appCount,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.weight(1f)
                )
                CountBadge(
                    label = "نمایش در ویجت",
                    count = widgetCount,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.weight(1f)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "چیدمان سریع ویجت:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onSetWidgetPreset(CalculationSettings.DEFAULT_WIDGET_KEYS) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                    ) {
                        Text("اصلی (۷)", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { onSetWidgetPreset(setOf("fajr", "sunrise", "zohr", "maghreb")) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                    ) {
                        Text("خلاصه (۴)", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { onSetWidgetPreset(CalculationSettings.ALL_KEYS) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                    ) {
                        Text("همه (۱۸)", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun CountBadge(
    label: String,
    count: Int,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor
            )
            Text(
                text = "${PersianDigits.toPersian(count)}/۱۸",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = contentColor
            )
        }
    }
}

@Composable
private fun CategorySectionHeader(category: PrayerCategory) {
    val accent = categoryAccentColor(category)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 0.dp, start = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = category.labelFa,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = accent
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = accent.copy(alpha = 0.35f)
        )
    }
}

@Composable
private fun PrayerKeyConfigCard(
    meta: PrayerKeyMeta,
    settings: CalculationSettings,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onToggleAppVisibility: () -> Unit,
    onToggleWidgetVisibility: () -> Unit,
    onUpdateCustomLabel: (String) -> Unit,
    onUpdateAngle: (Double) -> Unit,
    onUpdateAsrShadowRatio: (Double) -> Unit,
    onUpdateNightBounds: (Double?, Double?) -> Unit,
    onResetRow: () -> Unit
) {
    val accent = categoryAccentColor(meta.category)
    val inApp = meta.key in settings.visibleKeys
    val inWidget = meta.key in settings.widgetVisibleKeys
    val shortLabel = settings.shortLabelFor(meta.key, meta.titleFa)
    val isModified = isRowModified(meta, settings)
    val summary = buildRowSummary(meta, settings, shortLabel)
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "chevronRotation"
    )

    val isEnabled = inApp || inWidget
    val baseSurface = if (expanded) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val tintAlpha = when {
        expanded -> 0.20f
        isEnabled -> 0.14f
        else -> 0.05f
    }
    val tintedContainer = accent.copy(alpha = tintAlpha).compositeOver(baseSurface)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = tintedContainer
        ),
        border = if (expanded) {
            BorderStroke(1.dp, accent.copy(alpha = 0.6f))
        } else {
            BorderStroke(0.5.dp, accent.copy(alpha = if (isEnabled) 0.26f else 0.10f))
        }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Collapsed Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = meta.titleFa,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = if (isEnabled) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            },
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isModified) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer
                            ) {
                                Text(
                                    text = "سفارشی",
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }

                    Text(
                        text = summary,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Independent 1-tap visibility pills
                VisibilityTogglePill(
                    label = "برنامه",
                    checked = inApp,
                    activeContainer = MaterialTheme.colorScheme.secondaryContainer,
                    activeContent = MaterialTheme.colorScheme.onSecondaryContainer,
                    onClick = onToggleAppVisibility
                )
                VisibilityTogglePill(
                    label = "ویجت",
                    checked = inWidget,
                    activeContainer = MaterialTheme.colorScheme.primaryContainer,
                    activeContent = MaterialTheme.colorScheme.onPrimaryContainer,
                    onClick = onToggleWidgetVisibility
                )

                DownChevronIcon(
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(18.dp)
                        .graphicsLayer { rotationZ = chevronRotation }
                )
            }

            // Expanded Editor Body
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                    // Custom Short Label Editor
                    CustomLabelEditor(
                        currentLabel = settings.customLabels[meta.key].orEmpty(),
                        defaultLabel = CalculationSettings.DEFAULT_SHORT_LABELS[meta.key] ?: meta.titleFa,
                        onSave = onUpdateCustomLabel
                    )

                    // Type-specific astronomical parameter editor
                    when (meta.paramType) {
                        PrayerParamType.ANGLE -> {
                            val angle = angleValueFor(meta.key, settings)
                            NumericAngleEditor(
                                title = "زاویه انحطاط خورشید (درجه زیر افق)",
                                value = angle,
                                range = meta.angleRange,
                                step = 0.1,
                                showSlider = true,
                                onValueChange = onUpdateAngle
                            )
                        }

                        PrayerParamType.NIGHT -> {
                            val startAngle = settings.nightStartFor(meta.key)
                            val endAngle = settings.nightEndFor(meta.key)
                            Text(
                                text = "محدوده محاسبه شب (۰ = غروب / طلوع آفتاب):",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            NumericAngleEditor(
                                title = "شروع شب (درجه زیر افق)",
                                value = startAngle,
                                range = 0f..25f,
                                step = 0.5,
                                showSlider = false,
                                helperTag = if (abs(startAngle) < 0.001) "غروب" else null,
                                onValueChange = { onUpdateNightBounds(it, null) }
                            )
                            NumericAngleEditor(
                                title = "انتهای شب (درجه زیر افق)",
                                value = endAngle,
                                range = 0f..25f,
                                step = 0.5,
                                showSlider = false,
                                helperTag = if (abs(endAngle) < 0.001) "طلوع" else null,
                                onValueChange = { onUpdateNightBounds(null, it) }
                            )
                        }

                        PrayerParamType.ASR_EDITABLE -> {
                            AsrRatioSelector(
                                currentRatio = settings.asrShadowRatio,
                                onSelectRatio = onUpdateAsrShadowRatio
                            )
                        }

                        PrayerParamType.ASR_FIXED -> {
                            InfoParamBanner(text = "نسبت سایه شاخص: ${meta.shadowInfo.orEmpty()}")
                        }

                        PrayerParamType.FIXED -> {
                            InfoParamBanner(text = "زمان این ردیف بر اساس فرمول استاندارد افق محاسبه می‌شود.")
                        }
                    }

                    // Row Footer
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = onResetRow,
                            enabled = isModified,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "بازنشانی این ردیف",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        TextButton(
                            onClick = onToggleExpand,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "بستن",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VisibilityTogglePill(
    label: String,
    checked: Boolean,
    activeContainer: Color,
    activeContent: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (checked) activeContainer else Color.Transparent,
        border = if (checked) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (checked) FontWeight.Bold else FontWeight.Normal,
            color = if (checked) activeContent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
        )
    }
}

@Composable
private fun CustomLabelEditor(
    currentLabel: String,
    defaultLabel: String,
    onSave: (String) -> Unit
) {
    var draft by remember(currentLabel, defaultLabel) {
        mutableStateOf(currentLabel.ifBlank { defaultLabel })
    }
    val hasPendingChange = draft.trim() != currentLabel.ifBlank { defaultLabel }.trim()

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = draft,
            onValueChange = { draft = it },
            label = { Text("نام سرستون / ویجت") },
            placeholder = { Text(defaultLabel) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onSave(draft) }),
            modifier = Modifier.weight(1f)
        )
        FilledTonalButton(
            onClick = { onSave(draft) },
            enabled = hasPendingChange,
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
        ) {
            Text("ثبت", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun NumericAngleEditor(
    title: String,
    value: Double,
    range: ClosedFloatingPointRange<Float>,
    step: Double,
    showSlider: Boolean,
    helperTag: String? = null,
    onValueChange: (Double) -> Unit
) {
    val minVal = range.start.toDouble()
    val maxVal = range.endInclusive.toDouble()
    var textValue by remember { mutableStateOf(formatEditableDecimal(value)) }

    LaunchedEffect(value) {
        val parsed = parseLocalizedDouble(textValue)
        if (parsed == null || abs(parsed - value) > 0.001) {
            textValue = formatEditableDecimal(value)
        }
    }

    val applyDelta: (Double) -> Unit = { delta ->
        val next = (Math.round((value + delta) * 10.0) / 10.0).coerceIn(minVal, maxVal)
        textValue = formatEditableDecimal(next)
        onValueChange(next)
    }

    val commitText: () -> Unit = {
        val parsed = parseLocalizedDouble(textValue)
        if (parsed != null) {
            val clamped = parsed.coerceIn(minVal, maxVal)
            textValue = formatEditableDecimal(clamped)
            onValueChange(clamped)
        } else {
            textValue = formatEditableDecimal(value)
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            val badgeText = if (helperTag != null) {
                "${PersianDigits.isolateRtlDegree(value)} ($helperTag)"
            } else {
                PersianDigits.isolateRtlDegree(value)
            }
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = { applyDelta(-step) },
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "−${PersianDigits.formatDecimal(step, 1)}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedTextField(
                value = textValue,
                onValueChange = { raw ->
                    textValue = raw
                    parseLocalizedDouble(raw)?.let { parsed ->
                        if (parsed in minVal..maxVal) {
                            onValueChange(parsed)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { commitText() }),
                modifier = Modifier.weight(1f)
            )

            FilledTonalButton(
                onClick = { applyDelta(step) },
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "+${PersianDigits.formatDecimal(step, 1)}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (showSlider) {
            Slider(
                value = value.toFloat().coerceIn(range.start, range.endInclusive),
                onValueChange = { next ->
                    val rounded = Math.round(next * 10.0) / 10.0
                    textValue = formatEditableDecimal(rounded)
                    onValueChange(rounded)
                },
                valueRange = range,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AsrRatioSelector(
    currentRatio: Double,
    onSelectRatio: (Double) -> Unit
) {
    val ratios = listOf(
        (2.0 / 7.0) to "۲/۷ (معیار ۲ قدم)",
        (4.0 / 7.0) to "۴/۷",
        (6.0 / 7.0) to "۶/۷",
        1.0 to "۱ (مثل)",
        2.0 to "۲ (مثلین)"
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "نسبت سایه شاخص برای این ردیف:",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ratios.forEach { (ratio, label) ->
                val selected = abs(currentRatio - ratio) < 0.01
                if (selected) {
                    Button(
                        onClick = { onSelectRatio(ratio) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(label, style = MaterialTheme.typography.labelMedium)
                    }
                } else {
                    OutlinedButton(
                        onClick = { onSelectRatio(ratio) },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(label, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoParamBanner(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DownChevronIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val path = Path().apply {
            moveTo(size.width * 0.22f, size.height * 0.36f)
            lineTo(size.width * 0.50f, size.height * 0.66f)
            lineTo(size.width * 0.78f, size.height * 0.36f)
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(
                width = 2.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

private fun categoryAccentColor(category: PrayerCategory): Color = when (category) {
    PrayerCategory.DAWN -> PrayerDawnAccent
    PrayerCategory.NOON -> PrayerNoonAccent
    PrayerCategory.DUSK -> PrayerDuskAccent
    PrayerCategory.NIGHT -> PrayerNightAccent
}

private fun angleValueFor(key: String, settings: CalculationSettings): Double = when (key) {
    "imsak" -> settings.imsakAngle
    "fajr" -> settings.fajrAngle
    "sobh" -> settings.sobhAngle
    "pfsbh" -> settings.pfsbhAngle
    "maghreb" -> settings.maghrebAngle
    "esha" -> settings.eshaAngle
    else -> 0.0
}

private fun buildRowSummary(
    meta: PrayerKeyMeta,
    settings: CalculationSettings,
    shortLabel: String
): String {
    val paramPart = when (meta.paramType) {
        PrayerParamType.ANGLE -> {
            val angle = angleValueFor(meta.key, settings)
            "${PersianDigits.isolateRtlDegree(angle)} زیر افق"
        }

        PrayerParamType.NIGHT -> {
            val start = settings.nightStartFor(meta.key)
            val end = settings.nightEndFor(meta.key)
            val startText = if (abs(start) < 0.001) "غروب" else PersianDigits.isolateRtlDegree(start)
            val endText = if (abs(end) < 0.001) "طلوع" else PersianDigits.isolateRtlDegree(end)
            "شب: $startText تا $endText"
        }

        PrayerParamType.ASR_EDITABLE -> "سایه ${formatAsrRatioLabel(settings.asrShadowRatio)}"
        PrayerParamType.ASR_FIXED -> meta.shadowInfo.orEmpty()
        PrayerParamType.FIXED -> "محاسبه ثابت افق"
    }
    return "$shortLabel · $paramPart"
}

private fun isRowModified(meta: PrayerKeyMeta, settings: CalculationSettings): Boolean {
    if (!settings.customLabels[meta.key].isNullOrBlank()) return true
    return when (meta.paramType) {
        PrayerParamType.ANGLE -> {
            val defaultVal = meta.defaultAngle ?: return false
            abs(angleValueFor(meta.key, settings) - defaultVal) > 0.001
        }

        PrayerParamType.NIGHT -> {
            abs(settings.nightStartFor(meta.key) - CalculationSettings.DEFAULT_NIGHT_START_ANGLE) > 0.001 ||
                abs(settings.nightEndFor(meta.key) - CalculationSettings.DEFAULT_NIGHT_END_ANGLE) > 0.001
        }

        PrayerParamType.ASR_EDITABLE -> abs(settings.asrShadowRatio - (2.0 / 7.0)) > 0.001
        else -> false
    }
}

private fun formatAsrRatioLabel(ratio: Double): String = when {
    abs(ratio - (2.0 / 7.0)) < 0.01 -> "۲/۷"
    abs(ratio - (4.0 / 7.0)) < 0.01 -> "۴/۷"
    abs(ratio - (6.0 / 7.0)) < 0.01 -> "۶/۷"
    abs(ratio - 1.0) < 0.01 -> "۱ مثل"
    abs(ratio - 2.0) < 0.01 -> "۲ مثل"
    else -> PersianDigits.formatDecimal(ratio, 2)
}

private fun formatEditableDecimal(value: Double): String =
    if (value % 1.0 == 0.0) {
        value.toLong().toString()
    } else {
        String.format(Locale.US, "%.1f", value)
    }

private fun parseLocalizedDouble(raw: String): Double? {
    val ascii = PersianDigits.toAscii(raw)
        .replace(',', '.')
        .replace('،', '.')
        .trim()
    return ascii.toDoubleOrNull()
}

package com.example.ui.converters

import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.CalendarContract
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.ContextualHeader
import com.example.ui.components.NumericKeypadWithTallActions
import com.example.ui.theme.LocalMiCalcExtraColors
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgeCalculatorScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val utc = TimeZone.getTimeZone("UTC")
    var birthMillis by remember {
        mutableLongStateOf(
            Calendar.getInstance(utc).apply {
                set(2010, Calendar.AUGUST, 16, 0, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        )
    }
    var targetMillis by remember { mutableLongStateOf(todayUtcMidnightMillis()) }
    var editingBirth by remember { mutableStateOf<Boolean?>(null) }

    val dateFormatter = remember {
        SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).apply { timeZone = utc }
    }
    val plainIntFmt = remember { NumberFormat.getIntegerInstance(Locale.getDefault()).apply { isGroupingUsed = false } }

    val summary = remember(birthMillis, targetMillis) {
        computeAgeSummary(birthMillis, targetMillis)
    }

    val ageCountdownText = stringResource(
        R.string.age_months_days_format,
        summary.breakdown.months,
        summary.breakdown.days
    )
    val nextBirthdayCountdownText = if (summary.nextBirthdayTotalDays == 0) {
        stringResource(R.string.age_birthday_today_short)
    } else {
        stringResource(
            R.string.age_months_days_format,
            summary.nextBirthdayMonths,
            summary.nextBirthdayDays
        )
    }
    val shareText = stringResource(
        R.string.age_share_template,
        summary.breakdown.years,
        summary.breakdown.months,
        summary.breakdown.days,
        summary.nextBirthdayWeekday,
        nextBirthdayCountdownText,
        plainIntFmt.format(summary.breakdown.totalMonths),
        plainIntFmt.format(summary.totalWeeks),
        plainIntFmt.format(summary.breakdown.totalDays),
        plainIntFmt.format(summary.totalHours),
        plainIntFmt.format(summary.totalMinutes)
    )
    val calendarTitle = stringResource(R.string.age_calendar_event_title)
    val noCalendarMsg = stringResource(R.string.age_no_calendar_app)

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        ContextualHeader(title = stringResource(R.string.converter_age), onBack = onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Date of birth row matching screenshot
            AgeInlineDateRow(
                label = stringResource(R.string.age_birth_date),
                value = dateFormatter.format(Date(birthMillis)),
                valueColor = MaterialTheme.colorScheme.primary,
                testTag = "age_birth_date_row",
                onClick = { editingBirth = true }
            )

            // Today / Target date row matching screenshot
            AgeInlineDateRow(
                label = stringResource(R.string.age_today_label),
                value = dateFormatter.format(Date(targetMillis)),
                valueColor = MaterialTheme.colorScheme.onSurface,
                testTag = "age_target_date_row",
                onClick = { editingBirth = false }
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Main bordered rounded Age & Summary card (green theme)
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                        shape = RoundedCornerShape(24.dp)
                    )
                    .testTag("age_summary_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 22.dp)
                ) {
                    // Upper Split Section: Age | Next birthday
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                    ) {
                        // Left: Age display
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 14.dp, top = 4.dp, bottom = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.converter_age),
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Light,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "${summary.breakdown.years}",
                                    fontSize = 54.sp,
                                    lineHeight = 56.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    modifier = Modifier.testTag("age_years_value")
                                )
                                Text(
                                    text = if (summary.breakdown.years == 1) {
                                        stringResource(R.string.age_year_lower)
                                    } else {
                                        stringResource(R.string.age_years_lower)
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )
                            }
                            Text(
                                text = ageCountdownText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Vertical center divider
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(MaterialTheme.colorScheme.outlineVariant)
                        )

                        // Right: Next birthday with circular green badge + 2-candle cake icon
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 14.dp, top = 4.dp, bottom = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.age_next_birthday),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Medium
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center
                            )
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_conv_age_2candles),
                                    contentDescription = stringResource(R.string.age_milestone_candles),
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            Text(
                                text = summary.nextBirthdayWeekday,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Normal
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = nextBirthdayCountdownText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(22.dp))

                    // Summary heading
                    Text(
                        text = stringResource(R.string.age_summary),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Medium
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    // 2x3 Summary Grid
                    Row(modifier = Modifier.fillMaxWidth()) {
                        AgeSummaryGridCell(
                            label = stringResource(R.string.age_years),
                            value = plainIntFmt.format(summary.breakdown.years),
                            isLarge = true,
                            modifier = Modifier.weight(1f)
                        )
                        AgeSummaryGridCell(
                            label = stringResource(R.string.age_months),
                            value = plainIntFmt.format(summary.breakdown.totalMonths),
                            isLarge = true,
                            modifier = Modifier.weight(1f)
                        )
                        AgeSummaryGridCell(
                            label = stringResource(R.string.age_summary_weeks),
                            value = plainIntFmt.format(summary.totalWeeks),
                            isLarge = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(modifier = Modifier.fillMaxWidth()) {
                        AgeSummaryGridCell(
                            label = stringResource(R.string.age_days),
                            value = plainIntFmt.format(summary.breakdown.totalDays),
                            isLarge = false,
                            modifier = Modifier.weight(1f)
                        )
                        AgeSummaryGridCell(
                            label = stringResource(R.string.age_summary_hours),
                            value = plainIntFmt.format(summary.totalHours),
                            isLarge = false,
                            modifier = Modifier.weight(1f)
                        )
                        AgeSummaryGridCell(
                            label = stringResource(R.string.age_summary_minutes),
                            value = plainIntFmt.format(summary.totalMinutes),
                            isLarge = false,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(26.dp))

                    Text(
                        text = stringResource(R.string.age_powered_by),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        // Bottom split action bar: Add to Calendar | Share (green theme)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                    shape = RoundedCornerShape(14.dp)
                )
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.surface)
                    .clickable {
                        val intent = Intent(Intent.ACTION_INSERT).apply {
                            data = CalendarContract.Events.CONTENT_URI
                            putExtra(CalendarContract.Events.TITLE, calendarTitle)
                            putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, true)
                            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, summary.nextBirthdayMillis)
                            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, summary.nextBirthdayMillis + 86_400_000L)
                        }
                        try {
                            context.startActivity(intent)
                        } catch (_: ActivityNotFoundException) {
                            Toast.makeText(context, noCalendarMsg, Toast.LENGTH_SHORT).show()
                        }
                    }
                    .testTag("btn_age_add_calendar"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.age_add_to_calendar),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.primary)
                    .clickable {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        try {
                            context.startActivity(Intent.createChooser(sendIntent, null))
                        } catch (_: ActivityNotFoundException) {
                            // No share target available on device
                        }
                    }
                    .testTag("btn_age_share"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.age_share),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onPrimary,
                    maxLines = 1
                )
            }
        }
    }

    editingBirth?.let { isBirth ->
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = if (isBirth) birthMillis else targetMillis
        )
        DatePickerDialog(
            onDismissRequest = { editingBirth = null },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { picked ->
                        val normalized = normalizeUtcMidnight(picked)
                        if (isBirth) birthMillis = normalized else targetMillis = normalized
                    }
                    editingBirth = null
                }) {
                    Text(stringResource(R.string.action_done))
                }
            },
            dismissButton = {
                TextButton(onClick = { editingBirth = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun AgeInlineDateRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp)
            .testTag(testTag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Normal),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = valueColor
            )
            Icon(
                imageVector = Icons.Filled.ArrowDropDown,
                contentDescription = stringResource(R.string.cd_calendar_select),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun AgeSummaryGridCell(
    label: String,
    value: String,
    isLarge: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Text(
            text = value,
            fontSize = if (isLarge) 26.sp else 18.sp,
            fontWeight = FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateCalculatorScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val utc = TimeZone.getTimeZone("UTC")
    var fromMillis by remember { mutableLongStateOf(todayUtcMidnightMillis()) }
    var toMillis by remember {
        mutableLongStateOf(todayUtcMidnightMillis() + 30L * 86_400_000L)
    }
    var pickingFrom by remember { mutableStateOf<Boolean?>(null) }

    val dateFormatter = remember {
        SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).apply { timeZone = utc }
    }
    val breakdown = remember(fromMillis, toMillis) {
        computeDateBreakdown(minOf(fromMillis, toMillis), maxOf(fromMillis, toMillis))
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ContextualHeader(
            title = stringResource(R.string.converter_date),
            onBack = onBack,
            trailingAction = {
                IconButton(
                    onClick = {
                        val tmp = fromMillis
                        fromMillis = toMillis
                        toMillis = tmp
                    },
                    modifier = Modifier.testTag("btn_swap_dates")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SwapVert,
                        contentDescription = stringResource(R.string.date_swap),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        )

        DatePickerRow(
            label = stringResource(R.string.date_from),
            value = dateFormatter.format(Date(fromMillis)),
            testTag = "date_from_row",
            onClick = { pickingFrom = true }
        )

        DatePickerRow(
            label = stringResource(R.string.date_to),
            value = dateFormatter.format(Date(toMillis)),
            testTag = "date_to_row",
            onClick = { pickingFrom = false }
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = stringResource(R.string.date_difference),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = "${breakdown.years}y ${breakdown.months}m ${breakdown.days}d",
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("date_diff_text")
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SummaryStat("Total days", "%,d".format(breakdown.totalDays))
                SummaryStat("Total weeks", "%,d".format(breakdown.totalDays / 7))
                SummaryStat("Total months", "${breakdown.totalMonths}")
            }
        }
    }

    pickingFrom?.let { isFrom ->
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = if (isFrom) fromMillis else toMillis
        )
        DatePickerDialog(
            onDismissRequest = { pickingFrom = null },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { picked ->
                        val normalized = normalizeUtcMidnight(picked)
                        if (isFrom) fromMillis = normalized else toMillis = normalized
                    }
                    pickingFrom = null
                }) {
                    Text(stringResource(R.string.action_done))
                }
            },
            dismissButton = {
                TextButton(onClick = { pickingFrom = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
fun BmiCalculatorScreen(
    hapticsEnabled: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeField by remember { mutableIntStateOf(0) } // 0 = weight (kg), 1 = height (cm)
    var weightStr by remember { mutableStateOf("70") }
    var heightStr by remember { mutableStateOf("175") }

    val weightKg = weightStr.toDoubleOrNull() ?: 0.0
    val heightM = (heightStr.toDoubleOrNull() ?: 0.0) / 100.0
    val bmi = if (weightKg > 0 && heightM > 0) weightKg / (heightM * heightM) else 0.0
    val extraColors = LocalMiCalcExtraColors.current

    val (categoryText, categoryColor) = when {
        bmi <= 0.0 -> "" to MaterialTheme.colorScheme.onSurfaceVariant
        bmi < 18.5 -> stringResource(R.string.bmi_underweight) to MaterialTheme.colorScheme.tertiary
        bmi < 25.0 -> stringResource(R.string.bmi_normal) to extraColors.success
        bmi < 30.0 -> stringResource(R.string.bmi_overweight) to extraColors.accent
        else -> stringResource(R.string.bmi_obese) to MaterialTheme.colorScheme.error
    }

    fun updateField(transform: (String) -> String) {
        if (activeField == 0) weightStr = transform(weightStr) else heightStr = transform(heightStr)
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        ContextualHeader(title = stringResource(R.string.converter_bmi), onBack = onBack)

        Column(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { activeField = 0 }
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${stringResource(R.string.bmi_weight)} (kg)", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = weightStr,
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (activeField == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { activeField = 1 }
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${stringResource(R.string.bmi_height)} (cm)", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = heightStr,
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (activeField == 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.bmi_result),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (bmi > 0.0 && bmi.isFinite()) String.format(Locale.US, "%.1f", bmi) else "—",
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (categoryText.isNotEmpty()) {
                    Text(
                        text = categoryText,
                        style = MaterialTheme.typography.titleMedium,
                        color = categoryColor
                    )
                }
            }
        }

        NumericKeypadWithTallActions(
            onDigit = { d ->
                updateField { cur ->
                    when {
                        d == "." -> if (cur.contains('.')) cur else "$cur."
                        cur == "0" -> d
                        else -> "$cur$d"
                    }
                }
            },
            onClear = { updateField { "0" } },
            onBackspace = { updateField { cur -> if (cur.length > 1) cur.dropLast(1) else "0" } },
            hapticsEnabled = hapticsEnabled
        )
    }
}

@Composable
fun DiscountCalculatorScreen(
    hapticsEnabled: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeField by remember { mutableIntStateOf(0) } // 0 = original price, 1 = discount %
    var priceStr by remember { mutableStateOf("100") }
    var discountStr by remember { mutableStateOf("15") }

    val price = priceStr.toDoubleOrNull() ?: 0.0
    val discountPct = (discountStr.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0)
    val saved = price * (discountPct / 100.0)
    val finalPrice = price - saved

    fun updateField(transform: (String) -> String) {
        if (activeField == 0) priceStr = transform(priceStr) else discountStr = transform(discountStr)
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        ContextualHeader(title = stringResource(R.string.converter_discount), onBack = onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { activeField = 0 }
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.discount_original), style = MaterialTheme.typography.titleMedium)
                Text(
                    text = priceStr,
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (activeField == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { activeField = 1 }
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.discount_percent), style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "$discountStr%",
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (activeField == 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.discount_final), style = MaterialTheme.typography.titleMedium)
                Text(
                    text = formatCompactMoney(finalPrice),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text(
                text = "${stringResource(R.string.discount_saved)}: ${formatCompactMoney(saved)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        NumericKeypadWithTallActions(
            onDigit = { d ->
                updateField { cur ->
                    when {
                        d == "." -> if (cur.contains('.')) cur else "$cur."
                        cur == "0" -> d
                        else -> "$cur$d"
                    }
                }
            },
            onClear = { updateField { "0" } },
            onBackspace = { updateField { cur -> if (cur.length > 1) cur.dropLast(1) else "0" } },
            hapticsEnabled = hapticsEnabled
        )
    }
}

private fun formatCompactMoney(value: Double): String {
    if (!value.isFinite()) return "—"
    val rounded = kotlin.math.round(value * 100.0) / 100.0
    if (!rounded.isFinite()) return "—"
    return if (rounded % 1.0 == 0.0 && kotlin.math.abs(rounded) <= Long.MAX_VALUE / 2.0) {
        rounded.toLong().toString()
    } else {
        String.format(Locale.US, "%.2f", rounded)
    }
}

@Composable
private fun DatePickerRow(
    label: String,
    value: String,
    testTag: String,
    onClick: () -> Unit
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onClick)
                .padding(vertical = 12.dp, horizontal = 4.dp)
                .testTag(testTag),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = stringResource(R.string.cd_calendar_select),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun SummaryStat(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

data class DateBreakdown(
    val years: Int,
    val months: Int,
    val days: Int,
    val totalMonths: Int,
    val totalDays: Long
)

data class AgeSummary(
    val breakdown: DateBreakdown,
    val totalWeeks: Long,
    val totalHours: Long,
    val totalMinutes: Long,
    val nextBirthdayMillis: Long,
    val nextBirthdayWeekday: String,
    val nextBirthdayMonths: Int,
    val nextBirthdayDays: Int,
    val nextBirthdayTotalDays: Int
)

fun todayUtcMidnightMillis(): Long {
    val local = Calendar.getInstance()
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

fun normalizeUtcMidnight(millis: Long): Long {
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

fun computeNextBirthdayDays(birthMillis: Long, targetMillis: Long): Int {
    val utc = TimeZone.getTimeZone("UTC")
    val target = Calendar.getInstance(utc).apply {
        timeInMillis = normalizeUtcMidnight(targetMillis)
    }
    val birth = Calendar.getInstance(utc).apply { timeInMillis = birthMillis }
    val next = Calendar.getInstance(utc).apply {
        set(target.get(Calendar.YEAR), birth.get(Calendar.MONTH), birth.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
        set(Calendar.MILLISECOND, 0)
        if (before(target)) add(Calendar.YEAR, 1)
    }
    return ((next.timeInMillis - target.timeInMillis) / 86_400_000L).toInt()
}

fun computeAgeSummary(
    birthMillis: Long,
    targetMillis: Long,
    locale: Locale = Locale.getDefault()
): AgeSummary {
    val utc = TimeZone.getTimeZone("UTC")
    val start = minOf(normalizeUtcMidnight(birthMillis), normalizeUtcMidnight(targetMillis))
    val end = maxOf(normalizeUtcMidnight(birthMillis), normalizeUtcMidnight(targetMillis))
    val breakdown = computeDateBreakdown(start, end)
    val totalWeeks = breakdown.totalDays / 7L
    val totalHours = breakdown.totalDays * 24L
    val totalMinutes = totalHours * 60L

    val targetCal = Calendar.getInstance(utc).apply { timeInMillis = end }
    val birthCal = Calendar.getInstance(utc).apply { timeInMillis = start }
    val nextCal = Calendar.getInstance(utc).apply {
        set(targetCal.get(Calendar.YEAR), birthCal.get(Calendar.MONTH), birthCal.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
        set(Calendar.MILLISECOND, 0)
        if (before(targetCal)) add(Calendar.YEAR, 1)
    }
    val nextBreakdown = computeDateBreakdown(end, nextCal.timeInMillis)
    val weekdayFmt = SimpleDateFormat("EEEE", locale).apply { timeZone = utc }

    return AgeSummary(
        breakdown = breakdown,
        totalWeeks = totalWeeks,
        totalHours = totalHours,
        totalMinutes = totalMinutes,
        nextBirthdayMillis = nextCal.timeInMillis,
        nextBirthdayWeekday = weekdayFmt.format(Date(nextCal.timeInMillis)),
        nextBirthdayMonths = nextBreakdown.months,
        nextBirthdayDays = nextBreakdown.days,
        nextBirthdayTotalDays = nextBreakdown.totalDays.toInt()
    )
}

fun computeDateBreakdown(startMillis: Long, endMillis: Long): DateBreakdown {
    val utc = TimeZone.getTimeZone("UTC")
    val start = Calendar.getInstance(utc).apply {
        timeInMillis = normalizeUtcMidnight(startMillis)
    }
    val end = Calendar.getInstance(utc).apply {
        timeInMillis = normalizeUtcMidnight(endMillis)
    }
    val totalDays = abs((end.timeInMillis - start.timeInMillis) / 86_400_000L)

    var years = end.get(Calendar.YEAR) - start.get(Calendar.YEAR)
    var months = end.get(Calendar.MONTH) - start.get(Calendar.MONTH)
    var days = end.get(Calendar.DAY_OF_MONTH) - start.get(Calendar.DAY_OF_MONTH)

    if (days < 0) {
        months -= 1
        val prevMonth = (end.clone() as Calendar).apply { add(Calendar.MONTH, -1) }
        days += prevMonth.getActualMaximum(Calendar.DAY_OF_MONTH)
    }
    if (months < 0) {
        years -= 1
        months += 12
    }
    val totalMonths = years * 12 + months
    return DateBreakdown(years.coerceAtLeast(0), months.coerceAtLeast(0), days.coerceAtLeast(0), totalMonths.coerceAtLeast(0), totalDays)
}

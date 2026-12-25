package com.example.ui.finance

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.ContextualHeader
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToLong

@Composable
fun LoanCalculatorScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    var principalText by remember { mutableStateOf("") }
    var rateText by remember { mutableStateOf("") }
    var tenureYears by remember { mutableIntStateOf(12) }
    var tenureMonths by remember { mutableIntStateOf(0) }
    var showTenureDialog by remember { mutableStateOf(false) }

    var showResult by remember { mutableStateOf(false) }
    var monthlyEmi by remember { mutableStateOf("0") }
    var totalInterest by remember { mutableStateOf("0") }
    var totalPayment by remember { mutableStateOf("0") }

    fun calculate() {
        focusManager.clearFocus()
        val p = principalText.toDoubleOrNull() ?: 500000.0
        val annualRate = rateText.toDoubleOrNull() ?: 8.5
        if (principalText.isBlank()) principalText = "500000"
        if (rateText.isBlank()) rateText = "8.5"

        val totalMonths = (tenureYears * 12 + tenureMonths).coerceAtLeast(1)
        val r = annualRate / 12.0 / 100.0
        val emi = if (r == 0.0) {
            p / totalMonths
        } else {
            val factor = (1.0 + r).pow(totalMonths)
            if (factor.isInfinite()) {
                p * r
            } else {
                (p * r * factor) / (factor - 1.0)
            }
        }
        val total = emi * totalMonths
        val interest = (total - p).coerceAtLeast(0.0)

        val fmt = NumberFormat.getIntegerInstance(Locale.getDefault())
        val maxSafe = Long.MAX_VALUE / 2.0
        monthlyEmi = if (emi.isFinite() && emi <= maxSafe) fmt.format(emi.roundToLong()) else "Overflow"
        totalInterest = if (interest.isFinite() && interest <= maxSafe) fmt.format(interest.roundToLong()) else "Overflow"
        totalPayment = if (total.isFinite() && total <= maxSafe) fmt.format(total.roundToLong()) else "Overflow"
        showResult = true
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(bottom = 8.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        ContextualHeader(
            title = stringResource(R.string.loan_title),
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            UnderlinedNumberInput(
                label = stringResource(R.string.loan_principal),
                value = principalText,
                placeholder = stringResource(R.string.loan_principal_hint),
                onValueChange = { principalText = filterDecimal(it) },
                testTag = "loan_principal"
            )

            UnderlinedNumberInput(
                label = stringResource(R.string.loan_interest),
                value = rateText,
                placeholder = stringResource(R.string.loan_interest_hint),
                onValueChange = { rateText = filterDecimal(it) },
                testTag = "loan_rate"
            )

            // Loan Tenure Row
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showTenureDialog = true }
                        .padding(vertical = 12.dp)
                        .testTag("loan_tenure_row"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.loan_tenure),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val monthWord = if (tenureMonths <= 1) "month" else "months"
                        val yearWord = if (tenureYears == 1) "year" else "years"
                        Text(
                            text = "$tenureYears $yearWord $tenureMonths $monthWord",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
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

            // Computed EMI Result Card (revealed on Calculate)
            AnimatedVisibility(
                visible = showResult,
                enter = expandVertically() + fadeIn()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(24.dp)
                        .testTag("loan_result_card"),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = stringResource(R.string.loan_monthly_emi),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = monthlyEmi,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.loan_total_interest),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = totalInterest,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.loan_total_payment),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = totalPayment,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = ::calculate,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .testTag("btn_calculate_loan")
        ) {
            Text(
                text = stringResource(R.string.action_calculate),
                style = MaterialTheme.typography.labelLarge
            )
        }
    }

    if (showTenureDialog) {
        var tempYears by remember { mutableIntStateOf(tenureYears) }
        var tempMonths by remember { mutableIntStateOf(tenureMonths) }

        AlertDialog(
            onDismissRequest = { showTenureDialog = false },
            title = { Text(stringResource(R.string.loan_tenure)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    TenureStepperRow(
                        label = stringResource(R.string.loan_years_label),
                        value = tempYears,
                        onDecrement = { if (tempYears > 0) tempYears-- },
                        onIncrement = { if (tempYears < 40) tempYears++ }
                    )
                    TenureStepperRow(
                        label = stringResource(R.string.loan_months_label),
                        value = tempMonths,
                        onDecrement = { if (tempMonths > 0) tempMonths-- },
                        onIncrement = { if (tempMonths < 11) tempMonths++ }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (tempYears == 0 && tempMonths == 0) tempMonths = 1
                    tenureYears = tempYears
                    tenureMonths = tempMonths
                    showTenureDialog = false
                }) {
                    Text(stringResource(R.string.action_done))
                }
            },
            dismissButton = {
                TextButton(onClick = { showTenureDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun TenureStepperRow(
    label: String,
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.titleMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onDecrement) {
                Icon(Icons.Outlined.Remove, contentDescription = "Decrease $label")
            }
            Text(
                text = "$value",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            IconButton(onClick = onIncrement) {
                Icon(Icons.Outlined.Add, contentDescription = "Increase $label")
            }
        }
    }
}

@Composable
fun UnderlinedNumberInput(
    label: String,
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.headlineMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focused = it.isFocused }
                    .testTag(testTag)
            )
        }
        HorizontalDivider(
            color = if (focused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
            thickness = if (focused) 2.dp else 1.dp
        )
    }
}

internal fun filterDecimal(input: String): String {
    var hasDot = false
    return buildString {
        for (ch in input) {
            if (ch.isDigit()) append(ch)
            else if (ch == '.' && !hasDot) {
                hasDot = true
                append(ch)
            }
        }
    }
}

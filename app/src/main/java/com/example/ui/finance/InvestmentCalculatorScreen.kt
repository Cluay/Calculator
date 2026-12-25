package com.example.ui.finance

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.ContextualHeader
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToLong

@Composable
fun InvestmentCalculatorScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    var amountText by remember { mutableStateOf("5000") }
    var rateText by remember { mutableStateOf("12") }
    var yearsText by remember { mutableStateOf("10") }

    var showResult by remember { mutableStateOf(false) }
    var investedStr by remember { mutableStateOf("0") }
    var returnsStr by remember { mutableStateOf("0") }
    var totalStr by remember { mutableStateOf("0") }

    fun calculate() {
        focusManager.clearFocus()
        val amount = amountText.toDoubleOrNull() ?: 0.0
        val annualRate = rateText.toDoubleOrNull() ?: 0.0
        val years = (yearsText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)

        val invested = amount
        val total = amount * (1.0 + annualRate / 100.0).pow(years)
        val estReturns = (total - invested).coerceAtLeast(0.0)

        val fmt = NumberFormat.getIntegerInstance(Locale.getDefault())
        val maxSafe = Long.MAX_VALUE / 2.0
        investedStr = if (invested.isFinite() && invested <= maxSafe) fmt.format(invested.roundToLong()) else "Overflow"
        returnsStr = if (estReturns.isFinite() && estReturns <= maxSafe) fmt.format(estReturns.roundToLong()) else "Overflow"
        totalStr = if (total.isFinite() && total <= maxSafe) fmt.format(total.roundToLong()) else "Overflow"
        showResult = true
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(bottom = 8.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        ContextualHeader(
            title = stringResource(R.string.investment_title),
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            UnderlinedNumberInput(
                label = stringResource(R.string.investment_amount_lumpsum),
                value = amountText,
                placeholder = "5000",
                onValueChange = { amountText = filterDecimal(it) },
                testTag = "inv_amount"
            )

            UnderlinedNumberInput(
                label = stringResource(R.string.investment_rate),
                value = rateText,
                placeholder = "12",
                onValueChange = { rateText = filterDecimal(it) },
                testTag = "inv_rate"
            )

            UnderlinedNumberInput(
                label = stringResource(R.string.investment_duration),
                value = yearsText,
                placeholder = "10",
                onValueChange = { yearsText = filterDecimal(it) },
                testTag = "inv_years"
            )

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
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = stringResource(R.string.investment_total),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = totalStr,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = stringResource(R.string.investment_invested),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(investedStr, style = MaterialTheme.typography.titleMedium)
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = stringResource(R.string.investment_returns),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(returnsStr, style = MaterialTheme.typography.titleMedium)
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
                .testTag("btn_calculate_investment")
        ) {
            Text(stringResource(R.string.action_calculate), style = MaterialTheme.typography.labelLarge)
        }
    }
}

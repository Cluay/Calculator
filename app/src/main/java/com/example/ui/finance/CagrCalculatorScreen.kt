package com.example.ui.finance

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.ui.components.ContextualHeader
import com.example.ui.theme.LocalMiCalcExtraColors

@Composable
fun CagrCalculatorScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    cagrViewModel: CagrCalculatorViewModel = viewModel()
) {
    val uiState by cagrViewModel.uiState.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    val extraColors = LocalMiCalcExtraColors.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(bottom = 8.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        ContextualHeader(
            title = stringResource(R.string.cagr_title),
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally)
                .verticalScroll(rememberScrollState())
                .padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            UnderlinedNumberInput(
                label = stringResource(R.string.cagr_initial_value),
                value = uiState.initialValueText,
                placeholder = stringResource(R.string.cagr_initial_hint),
                onValueChange = cagrViewModel::onInitialValueChange,
                testTag = "cagr_initial_input"
            )

            UnderlinedNumberInput(
                label = stringResource(R.string.cagr_final_value),
                value = uiState.finalValueText,
                placeholder = stringResource(R.string.cagr_final_hint),
                onValueChange = cagrViewModel::onFinalValueChange,
                testTag = "cagr_final_input"
            )

            UnderlinedNumberInput(
                label = stringResource(R.string.cagr_duration),
                value = uiState.durationYearsText,
                placeholder = stringResource(R.string.cagr_duration_hint),
                onValueChange = cagrViewModel::onDurationChange,
                testTag = "cagr_duration_input"
            )

            // Validation Error Banner
            AnimatedVisibility(
                visible = uiState.error != null,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                val errorRes = uiState.error?.messageRes ?: R.string.cagr_error_invalid_number
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cagr_error_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ErrorOutline,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(errorRes),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            // Formula Reference Note

            // Result Summary Card
            AnimatedVisibility(
                visible = uiState.result != null,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                uiState.result?.let { res ->
                    val isNegative = res.cagrPercent < 0.0
                    val highlightColor = if (isNegative) {
                        MaterialTheme.colorScheme.error
                    } else {
                        extraColors.success
                    }
                    val formattedYears = CagrCalculatorViewModel.formatYears(res.durationYears)
                    val durationText = if (res.durationYears == 1.0) {
                        stringResource(R.string.cagr_year_single_format, formattedYears)
                    } else {
                        stringResource(R.string.cagr_years_format, formattedYears)
                    }
                    val absChangePrefix = if (res.absoluteChange > 0.0) "+" else ""

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                                shape = RoundedCornerShape(20.dp)
                            )
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(22.dp)
                            .testTag("cagr_result_card"),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.cagr_result_label),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = CagrCalculatorViewModel.formatPercent(res.cagrPercent),
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = highlightColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("cagr_result_value")
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CagrMetricCell(
                                label = stringResource(R.string.cagr_initial_label),
                                value = CagrCalculatorViewModel.formatAmount(res.initialValue),
                                modifier = Modifier.weight(1f)
                            )
                            CagrMetricCell(
                                label = stringResource(R.string.cagr_final_label),
                                value = CagrCalculatorViewModel.formatAmount(res.finalValue),
                                modifier = Modifier.weight(1f)
                            )
                            CagrMetricCell(
                                label = stringResource(R.string.cagr_duration_label),
                                value = durationText,
                                modifier = Modifier.weight(0.9f)
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CagrMetricCell(
                                label = stringResource(R.string.cagr_absolute_change),
                                value = "$absChangePrefix${CagrCalculatorViewModel.formatAmount(res.absoluteChange)}",
                                valueColor = highlightColor,
                                modifier = Modifier.weight(1f)
                            )
                            CagrMetricCell(
                                label = stringResource(R.string.cagr_total_return),
                                value = CagrCalculatorViewModel.formatPercent(res.totalReturnPercent),
                                valueColor = highlightColor,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = {
                    focusManager.clearFocus()
                    cagrViewModel.onReset()
                },
                shape = CircleShape,
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .height(56.dp)
                    .weight(0.45f)
                    .testTag("btn_reset_cagr")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(
                    text = stringResource(R.string.action_reset),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Button(
                onClick = {
                    focusManager.clearFocus()
                    cagrViewModel.onCalculate()
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .height(56.dp)
                    .weight(0.55f)
                    .testTag("btn_calculate_cagr")
            ) {
                Text(
                    text = stringResource(R.string.action_calculate),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun CagrMetricCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

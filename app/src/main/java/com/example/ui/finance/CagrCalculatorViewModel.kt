package com.example.ui.finance

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow

data class CagrResult(
    val cagrPercent: Double,
    val initialValue: Double,
    val finalValue: Double,
    val durationYears: Double,
    val absoluteChange: Double,
    val totalReturnPercent: Double
)

sealed interface CagrError {
    @get:StringRes val messageRes: Int

    data object EmptyInitial : CagrError {
        override val messageRes: Int = R.string.cagr_error_empty_initial
    }

    data object EmptyFinal : CagrError {
        override val messageRes: Int = R.string.cagr_error_empty_final
    }

    data object EmptyDuration : CagrError {
        override val messageRes: Int = R.string.cagr_error_empty_duration
    }

    data object InvalidNumber : CagrError {
        override val messageRes: Int = R.string.cagr_error_invalid_number
    }

    data object InitialNotPositive : CagrError {
        override val messageRes: Int = R.string.cagr_error_initial_non_positive
    }

    data object FinalNegative : CagrError {
        override val messageRes: Int = R.string.cagr_error_final_negative
    }

    data object DurationNotPositive : CagrError {
        override val messageRes: Int = R.string.cagr_error_duration_non_positive
    }

    data object Overflow : CagrError {
        override val messageRes: Int = R.string.cagr_error_overflow
    }
}

sealed interface CagrCalculationOutcome {
    data class Success(val result: CagrResult) : CagrCalculationOutcome
    data class Failure(val error: CagrError) : CagrCalculationOutcome
}

data class CagrUiState(
    val initialValueText: String = "",
    val finalValueText: String = "",
    val durationYearsText: String = "",
    val result: CagrResult? = null,
    val error: CagrError? = null
)

class CagrCalculatorViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(CagrUiState())
    val uiState: StateFlow<CagrUiState> = _uiState.asStateFlow()

    fun onInitialValueChange(raw: String) {
        val filtered = filterDecimalInput(raw)
        _uiState.update { it.copy(initialValueText = filtered, error = null) }
    }

    fun onFinalValueChange(raw: String) {
        val filtered = filterDecimalInput(raw)
        _uiState.update { it.copy(finalValueText = filtered, error = null) }
    }

    fun onDurationChange(raw: String) {
        val filtered = filterDecimalInput(raw)
        _uiState.update { it.copy(durationYearsText = filtered, error = null) }
    }

    fun onCalculate() {
        val state = _uiState.value
        when (val outcome = calculateCagr(
            initialInput = state.initialValueText,
            finalInput = state.finalValueText,
            durationInput = state.durationYearsText
        )) {
            is CagrCalculationOutcome.Success -> {
                _uiState.update { it.copy(result = outcome.result, error = null) }
            }
            is CagrCalculationOutcome.Failure -> {
                _uiState.update { it.copy(result = null, error = outcome.error) }
            }
        }
    }

    fun onReset() {
        _uiState.value = CagrUiState()
    }

    companion object {
        fun calculateCagr(
            initialInput: String,
            finalInput: String,
            durationInput: String
        ): CagrCalculationOutcome {
            val trimmedInitial = initialInput.trim()
            val trimmedFinal = finalInput.trim()
            val trimmedDuration = durationInput.trim()

            if (trimmedInitial.isEmpty()) {
                return CagrCalculationOutcome.Failure(CagrError.EmptyInitial)
            }
            if (trimmedFinal.isEmpty()) {
                return CagrCalculationOutcome.Failure(CagrError.EmptyFinal)
            }
            if (trimmedDuration.isEmpty()) {
                return CagrCalculationOutcome.Failure(CagrError.EmptyDuration)
            }

            val initialValue = trimmedInitial.toDoubleOrNull()
                ?: return CagrCalculationOutcome.Failure(CagrError.InvalidNumber)
            val finalValue = trimmedFinal.toDoubleOrNull()
                ?: return CagrCalculationOutcome.Failure(CagrError.InvalidNumber)
            val years = trimmedDuration.toDoubleOrNull()
                ?: return CagrCalculationOutcome.Failure(CagrError.InvalidNumber)

            if (!initialValue.isFinite() || !finalValue.isFinite() || !years.isFinite()) {
                return CagrCalculationOutcome.Failure(CagrError.InvalidNumber)
            }
            if (initialValue <= 0.0) {
                return CagrCalculationOutcome.Failure(CagrError.InitialNotPositive)
            }
            if (finalValue < 0.0) {
                return CagrCalculationOutcome.Failure(CagrError.FinalNegative)
            }
            if (years <= 0.0) {
                return CagrCalculationOutcome.Failure(CagrError.DurationNotPositive)
            }

            val ratio = finalValue / initialValue
            val cagrPercent = if (ratio == 0.0) {
                -100.0
            } else {
                (ratio.pow(1.0 / years) - 1.0) * 100.0
            }
            val absoluteChange = finalValue - initialValue
            val totalReturnPercent = (absoluteChange / initialValue) * 100.0

            if (!cagrPercent.isFinite() || !absoluteChange.isFinite() || !totalReturnPercent.isFinite()) {
                return CagrCalculationOutcome.Failure(CagrError.Overflow)
            }

            return CagrCalculationOutcome.Success(
                CagrResult(
                    cagrPercent = cagrPercent,
                    initialValue = initialValue,
                    finalValue = finalValue,
                    durationYears = years,
                    absoluteChange = absoluteChange,
                    totalReturnPercent = totalReturnPercent
                )
            )
        }

        fun formatAmount(value: Double, locale: Locale = Locale.getDefault()): String {
            val fmt = NumberFormat.getNumberInstance(locale).apply {
                minimumFractionDigits = 0
                maximumFractionDigits = 2
            }
            return fmt.format(if (abs(value) < 0.005) 0.0 else value)
        }

        fun formatPercent(value: Double, locale: Locale = Locale.getDefault()): String {
            val cleaned = if (abs(value) < 0.005) 0.0 else value
            val fmt = NumberFormat.getNumberInstance(locale).apply {
                minimumFractionDigits = 2
                maximumFractionDigits = 2
            }
            val sign = if (cleaned > 0.0) "+" else ""
            return "$sign${fmt.format(cleaned)}%"
        }

        fun formatYears(value: Double, locale: Locale = Locale.getDefault()): String {
            val fmt = NumberFormat.getNumberInstance(locale).apply {
                minimumFractionDigits = 0
                maximumFractionDigits = 2
            }
            return fmt.format(value)
        }

        fun filterDecimalInput(input: String): String {
            var hasDot = false
            return buildString {
                for (ch in input) {
                    if (ch.isDigit()) {
                        append(ch)
                    } else if (ch == '.' && !hasDot) {
                        hasDot = true
                        append(ch)
                    }
                }
            }
        }
    }
}

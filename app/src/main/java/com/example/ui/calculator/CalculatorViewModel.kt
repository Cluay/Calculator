package com.example.ui.calculator

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.CalcHistoryEntry
import com.example.data.PreferencesRepository
import com.example.domain.ExpressionEvaluator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CalculatorUiState(
    val expression: String = "",
    val mainDisplay: String = "0",
    val previewResult: String = "",
    val justEvaluated: Boolean = false,
    val isScientificFull: Boolean = false,
    val showQuickSciRow: Boolean = false,
    val isDegreeMode: Boolean = true,
    val isSecondMode: Boolean = false
)

class CalculatorViewModel(
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CalculatorUiState())
    val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

    val history: StateFlow<List<CalcHistoryEntry>> = preferencesRepository.history
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val operators = setOf('+', '−', '×', '÷', '^')

    fun toggleQuickSciRow() {
        _uiState.update { state ->
            if (state.isScientificFull) {
                state.copy(isScientificFull = false)
            } else {
                state.copy(showQuickSciRow = !state.showQuickSciRow)
            }
        }
    }

    fun toggleFullScientific() {
        _uiState.update { it.copy(isScientificFull = !it.isScientificFull) }
    }

    fun toggleDegreeMode() {
        _uiState.update { state ->
            val nextDeg = !state.isDegreeMode
            val updatedPreview = computePreview(state.mainDisplay, nextDeg, state.justEvaluated)
            state.copy(isDegreeMode = nextDeg, previewResult = updatedPreview)
        }
    }

    fun toggleSecondMode() {
        _uiState.update { it.copy(isSecondMode = !it.isSecondMode) }
    }

    fun onDigit(digit: String) {
        _uiState.update { state ->
            if (state.justEvaluated || state.mainDisplay == "Error") {
                val initial = if (digit == ".") "0." else digit
                return@update state.copy(
                    expression = "",
                    mainDisplay = initial,
                    previewResult = "",
                    justEvaluated = false
                )
            }
            val current = state.mainDisplay
            val nextDisplay = when {
                digit == "." -> {
                    val lastToken = current.takeLastWhile { it.isDigit() || it == '.' }
                    if (lastToken.contains('.')) current
                    else if (lastToken.isEmpty()) "${current}0."
                    else "$current."
                }
                current == "0" -> digit
                else -> "$current$digit"
            }
            state.copy(
                mainDisplay = nextDisplay,
                previewResult = computePreview(nextDisplay, state.isDegreeMode, false)
            )
        }
    }

    fun onOperator(op: String) {
        _uiState.update { state ->
            val current = if (state.mainDisplay == "Error") "0" else state.mainDisplay
            val base = if (state.justEvaluated) current.replace(",", "") else current

            if (op == "%") {
                val next = if (base.isEmpty() || base.last() in operators || base.last() == '(') base else "$base%"
                return@update state.copy(
                    expression = if (state.justEvaluated) "" else state.expression,
                    mainDisplay = next,
                    previewResult = computePreview(next, state.isDegreeMode, false),
                    justEvaluated = false
                )
            }

            val opChar = op.first()
            val nextDisplay = when {
                base == "0" && opChar == '−' -> "−"
                base.isNotEmpty() && base.last() in operators -> base.dropLast(1) + opChar
                base.isNotEmpty() && base.last() == '(' && opChar != '−' -> base
                else -> base + opChar
            }

            state.copy(
                expression = if (state.justEvaluated) "" else state.expression,
                mainDisplay = nextDisplay,
                previewResult = computePreview(nextDisplay, state.isDegreeMode, false),
                justEvaluated = false
            )
        }
    }

    fun onParenthesis(paren: String) {
        _uiState.update { state ->
            val base = when {
                state.mainDisplay == "Error" -> ""
                state.justEvaluated -> if (paren == "(") "" else state.mainDisplay.replace(",", "")
                state.mainDisplay == "0" && paren == "(" -> ""
                else -> state.mainDisplay
            }
            val nextDisplay = base + paren
            state.copy(
                expression = if (state.justEvaluated) "" else state.expression,
                mainDisplay = nextDisplay.ifEmpty { "0" },
                previewResult = computePreview(nextDisplay, state.isDegreeMode, false),
                justEvaluated = false
            )
        }
    }

    fun onConstant(constant: String) {
        _uiState.update { state ->
            val nextDisplay = when {
                state.justEvaluated || state.mainDisplay == "Error" || state.mainDisplay == "0" -> constant
                else -> state.mainDisplay + constant
            }
            state.copy(
                expression = if (state.justEvaluated) "" else state.expression,
                mainDisplay = nextDisplay,
                previewResult = computePreview(nextDisplay, state.isDegreeMode, false),
                justEvaluated = false
            )
        }
    }

    fun onFunction(fnToken: String) {
        _uiState.update { state ->
            val current = if (state.mainDisplay == "Error") "0" else state.mainDisplay
            if (fnToken == "fact") {
                val base = if (state.justEvaluated) current.replace(",", "") else current
                val next = if (base.isNotEmpty() && (base.last().isDigit() || base.last() == ')')) "$base!" else base
                return@update state.copy(
                    expression = if (state.justEvaluated) "" else state.expression,
                    mainDisplay = next,
                    previewResult = computePreview(next, state.isDegreeMode, false),
                    justEvaluated = false
                )
            }
            if (fnToken == "inv") {
                val base = if (state.justEvaluated) current.replace(",", "") else current
                val next = if (base == "0") "1÷" else "1÷($base)"
                return@update state.copy(
                    expression = if (state.justEvaluated) "" else state.expression,
                    mainDisplay = next,
                    previewResult = computePreview(next, state.isDegreeMode, false),
                    justEvaluated = false
                )
            }
            if (fnToken == "sq") {
                val base = if (state.justEvaluated) current.replace(",", "") else current
                val next = "$base^2"
                return@update state.copy(
                    expression = if (state.justEvaluated) "" else state.expression,
                    mainDisplay = next,
                    previewResult = computePreview(next, state.isDegreeMode, false),
                    justEvaluated = false
                )
            }
            if (fnToken == "10^") {
                val prefix = if (state.justEvaluated || current == "0") "" else current
                val next = "${prefix}10^"
                return@update state.copy(
                    expression = if (state.justEvaluated) "" else state.expression,
                    mainDisplay = next,
                    previewResult = "",
                    justEvaluated = false
                )
            }
            if (fnToken == "e^") {
                val prefix = if (state.justEvaluated || current == "0") "" else current
                val next = "${prefix}e^"
                return@update state.copy(
                    expression = if (state.justEvaluated) "" else state.expression,
                    mainDisplay = next,
                    previewResult = "",
                    justEvaluated = false
                )
            }

            val prefix = if (state.justEvaluated || current == "0") "" else current
            val displayToken = if (fnToken == "sqrt") "√" else fnToken
            val next = "$prefix$displayToken("
            state.copy(
                expression = if (state.justEvaluated) "" else state.expression,
                mainDisplay = next,
                previewResult = "",
                justEvaluated = false
            )
        }
    }

    fun onClear() {
        _uiState.update {
            it.copy(
                expression = "",
                mainDisplay = "0",
                previewResult = "",
                justEvaluated = false
            )
        }
    }

    fun onBackspace() {
        _uiState.update { state ->
            if (state.justEvaluated || state.mainDisplay == "Error") {
                return@update state.copy(
                    expression = "",
                    mainDisplay = "0",
                    previewResult = "",
                    justEvaluated = false
                )
            }
            val cur = state.mainDisplay
            val funcSuffixes = listOf("asin(", "acos(", "atan(", "sin(", "cos(", "tan(", "sqrt(", "lg(", "ln(", "√(")
            val matchedSuffix = funcSuffixes.firstOrNull { cur.endsWith(it) }
            val next = when {
                matchedSuffix != null -> cur.dropLast(matchedSuffix.length).ifEmpty { "0" }
                cur.length <= 1 -> "0"
                else -> cur.dropLast(1).ifEmpty { "0" }
            }
            state.copy(
                mainDisplay = next,
                previewResult = computePreview(next, state.isDegreeMode, false)
            )
        }
    }

    fun onEquals(): Boolean {
        val state = _uiState.value
        val raw = state.mainDisplay
        if (raw == "Error" || raw.isBlank()) return false

        when (val result = ExpressionEvaluator.evaluate(raw, state.isDegreeMode)) {
            is ExpressionEvaluator.EvalResult.Success -> {
                val formattedExpr = "${ExpressionEvaluator.formatInputString(raw)} ="
                _uiState.update {
                    it.copy(
                        expression = formattedExpr,
                        mainDisplay = result.formatted,
                        previewResult = "",
                        justEvaluated = true
                    )
                }
                viewModelScope.launch {
                    preferencesRepository.addHistoryEntry(
                        CalcHistoryEntry(
                            expression = ExpressionEvaluator.formatInputString(raw),
                            result = result.formatted,
                            timestamp = System.currentTimeMillis()
                        )
                    )
                }
                return true
            }
            is ExpressionEvaluator.EvalResult.Error -> {
                _uiState.update {
                    it.copy(
                        expression = ExpressionEvaluator.formatInputString(raw),
                        mainDisplay = "Error",
                        previewResult = "",
                        justEvaluated = true
                    )
                }
                return false
            }
        }
    }

    fun applyHistoryResult(result: String) {
        _uiState.update {
            it.copy(
                expression = "",
                mainDisplay = result.replace(",", ""),
                previewResult = "",
                justEvaluated = false
            )
        }
    }

    fun syncFromFloating(
        expression: String,
        mainDisplay: String,
        justEvaluated: Boolean
    ) {
        val safeDisplay = mainDisplay.ifBlank { "0" }
        _uiState.update { state ->
            state.copy(
                expression = expression,
                mainDisplay = safeDisplay,
                previewResult = computePreview(safeDisplay, state.isDegreeMode, justEvaluated),
                justEvaluated = justEvaluated
            )
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            preferencesRepository.clearHistory()
        }
    }

    private fun computePreview(raw: String, isDegree: Boolean, justEvaluated: Boolean): String {
        if (justEvaluated || raw.isBlank() || raw == "0") return ""
        val hasOperatorOrFunc = raw.any {
            it in operators || it == '%' || it == '!' || it == '(' || it == 'π' || it == 'e' || it == '√' || it.isLetter()
        }
        if (!hasOperatorOrFunc) return ""
        return when (val res = ExpressionEvaluator.evaluate(raw, isDegree)) {
            is ExpressionEvaluator.EvalResult.Success -> res.formatted
            is ExpressionEvaluator.EvalResult.Error -> ""
        }
    }

    class Factory(
        private val preferencesRepository: PreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CalculatorViewModel(preferencesRepository) as T
        }
    }
}

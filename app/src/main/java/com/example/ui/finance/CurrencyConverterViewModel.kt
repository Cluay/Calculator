package com.example.ui.finance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.CachedExchangeRates
import com.example.data.CurrencyItem
import com.example.data.CurrencyMetadata
import com.example.data.CurrencyRepository
import com.example.data.RatesFetchResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CurrencyMath {

    /**
     * Computes cross-rate conversion:
     * Converted Amount = Amount * (Target Currency Rate / Source Currency Rate)
     */
    fun convert(amount: Double, sourceRate: Double, targetRate: Double): BigDecimal? {
        if (amount.isNaN() || amount.isInfinite() || amount < 0.0) return null
        if (sourceRate.isNaN() || sourceRate.isInfinite() || sourceRate <= 0.0) return null
        if (targetRate.isNaN() || targetRate.isInfinite() || targetRate <= 0.0) return null

        val amountBd = BigDecimal.valueOf(amount)
        val sourceBd = BigDecimal.valueOf(sourceRate)
        val targetBd = BigDecimal.valueOf(targetRate)
        val crossRate = targetBd.divide(sourceBd, MathContext.DECIMAL128)
        return amountBd.multiply(crossRate, MathContext.DECIMAL128)
    }

    fun formatConvertedAmount(value: BigDecimal?): String {
        if (value == null) return "—"
        if (value.compareTo(BigDecimal.ZERO) == 0) return "0"
        val absVal = value.abs()
        val scale = when {
            absVal >= BigDecimal("1000") -> 2
            absVal >= BigDecimal("1") -> 4
            else -> 6
        }
        val rounded = value.setScale(scale, RoundingMode.HALF_UP).stripTrailingZeros()
        val plain = rounded.toPlainString()
        return addThousandsCommas(plain)
    }

    fun formatRate(sourceRate: Double, targetRate: Double): String {
        val unitResult = convert(1.0, sourceRate, targetRate) ?: return "—"
        val scale = if (unitResult < BigDecimal("0.01")) 6 else 4
        return unitResult.setScale(scale, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
    }

    fun parseAmountInput(raw: String): Double? {
        val cleaned = raw.trim().replace(",", "")
        if (cleaned.isEmpty() || cleaned == ".") return 0.0
        val parsed = cleaned.toDoubleOrNull() ?: return null
        if (parsed.isNaN() || parsed.isInfinite() || parsed < 0.0) return null
        return parsed
    }

    fun addThousandsCommas(numeric: String): String {
        val dotIndex = numeric.indexOf('.')
        val intPart = if (dotIndex >= 0) numeric.substring(0, dotIndex) else numeric
        val decPart = if (dotIndex >= 0) numeric.substring(dotIndex) else ""
        if (intPart.isEmpty()) return numeric
        val grouped = buildString {
            for (i in intPart.indices) {
                if (i > 0 && (intPart.length - i) % 3 == 0) append(',')
                append(intPart[i])
            }
        }
        return grouped + decPart
    }
}

data class CurrencyConverterUiState(
    val fromCode: String = "USD",
    val toCode: String = "INR",
    val amountInput: String = "1",
    val convertedDisplay: String = "—",
    val exchangeRateDisplay: String = "",
    val inverseRateDisplay: String = "",
    val allCurrencies: List<CurrencyItem> = emptyList(),
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isUsingCachedData: Boolean = false,
    val errorMessage: String? = null,
    val lastUpdatedText: String = "",
    val nextUpdateUnix: Long = 0L
) {
    val fromCurrency: CurrencyItem
        get() = allCurrencies.find { it.code == fromCode } ?: CurrencyItem(
            code = fromCode,
            name = CurrencyMetadata.nameForCode(fromCode),
            symbol = CurrencyMetadata.symbolForCode(fromCode),
            flagEmoji = CurrencyMetadata.flagForCode(fromCode),
            rateFromBase = 0.0
        )

    val toCurrency: CurrencyItem
        get() = allCurrencies.find { it.code == toCode } ?: CurrencyItem(
            code = toCode,
            name = CurrencyMetadata.nameForCode(toCode),
            symbol = CurrencyMetadata.symbolForCode(toCode),
            flagEmoji = CurrencyMetadata.flagForCode(toCode),
            rateFromBase = 0.0
        )

    val filteredCurrencies: List<CurrencyItem>
        get() {
            val q = searchQuery.trim()
            if (q.isEmpty()) return allCurrencies
            return allCurrencies.filter { item ->
                item.code.contains(q, ignoreCase = true) ||
                    item.name.contains(q, ignoreCase = true) ||
                    item.symbol.contains(q, ignoreCase = true)
            }
        }
}

class CurrencyConverterViewModel(
    private val repository: CurrencyRepository,
    private val clockMillis: () -> Long = { System.currentTimeMillis() }
) : ViewModel() {

    private val _uiState = MutableStateFlow(CurrencyConverterUiState())
    val uiState: StateFlow<CurrencyConverterUiState> = _uiState.asStateFlow()

    private var rateMap: Map<String, Double> = emptyMap()
    private var hasInitialized = false

    fun onScreenOpened() {
        val nowSeconds = clockMillis() / 1000L
        val nextUpdate = _uiState.value.nextUpdateUnix
        if (!hasInitialized || rateMap.isEmpty() || (nextUpdate > 0L && nowSeconds >= nextUpdate)) {
            hasInitialized = true
            loadInitialAndRefreshIfNeeded()
        }
    }

    private fun loadInitialAndRefreshIfNeeded() {
        viewModelScope.launch {
            val cached = repository.getCachedRates()
            if (cached != null && cached.rates.isNotEmpty()) {
                applyRates(cached, isFromCache = true, warningMessage = null, isLoading = false)
            } else {
                _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            }

            when (val result = repository.loadRates(forceRefresh = false)) {
                is RatesFetchResult.Success -> {
                    applyRates(
                        data = result.data,
                        isFromCache = result.isFromCache,
                        warningMessage = result.warningMessage,
                        isLoading = false
                    )
                }
                is RatesFetchResult.Failure -> {
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            isRefreshing = false,
                            errorMessage = result.errorMessage
                        )
                    }
                }
            }
        }
    }

    fun onRefresh() {
        if (_uiState.value.isRefreshing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true, errorMessage = null) }
            when (val result = repository.loadRates(forceRefresh = true)) {
                is RatesFetchResult.Success -> {
                    applyRates(
                        data = result.data,
                        isFromCache = result.isFromCache,
                        warningMessage = result.warningMessage,
                        isLoading = false
                    )
                }
                is RatesFetchResult.Failure -> {
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            isRefreshing = false,
                            errorMessage = result.errorMessage
                        )
                    }
                }
            }
        }
    }

    fun onDigit(digit: String) {
        _uiState.update { state ->
            val cur = state.amountInput
            val next = when {
                digit == "." -> if (cur.contains('.')) cur else "$cur."
                cur == "0" -> digit
                cur.length >= 15 -> cur
                else -> "$cur$digit"
            }
            recalculate(state.copy(amountInput = next))
        }
        checkAndRefreshIfExpired()
    }

    fun onClear() {
        _uiState.update { state ->
            recalculate(state.copy(amountInput = "0"))
        }
    }

    fun onBackspace() {
        _uiState.update { state ->
            val next = if (state.amountInput.length > 1) state.amountInput.dropLast(1) else "0"
            recalculate(state.copy(amountInput = next))
        }
    }

    fun onAmountInputChanged(raw: String) {
        val sanitized = sanitizeDecimalString(raw)
        _uiState.update { state ->
            recalculate(state.copy(amountInput = sanitized))
        }
    }

    fun onSelectFromCurrency(code: String) {
        _uiState.update { state ->
            recalculate(state.copy(fromCode = code.uppercase(Locale.US), searchQuery = ""))
        }
        checkAndRefreshIfExpired()
    }

    fun onSelectToCurrency(code: String) {
        _uiState.update { state ->
            recalculate(state.copy(toCode = code.uppercase(Locale.US), searchQuery = ""))
        }
        checkAndRefreshIfExpired()
    }

    fun onSwapCurrencies() {
        _uiState.update { state ->
            recalculate(
                state.copy(
                    fromCode = state.toCode,
                    toCode = state.fromCode
                )
            )
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    private fun checkAndRefreshIfExpired() {
        val nextUpdate = _uiState.value.nextUpdateUnix
        val nowSeconds = clockMillis() / 1000L
        if (nextUpdate > 0L && nowSeconds >= nextUpdate && !_uiState.value.isRefreshing) {
            onRefresh()
        }
    }

    private fun applyRates(
        data: CachedExchangeRates,
        isFromCache: Boolean,
        warningMessage: String?,
        isLoading: Boolean
    ) {
        rateMap = data.rates
        val list = CurrencyMetadata.buildCurrencyList(data.rates)
        val formattedTime = formatTimestamp(data.timeLastUpdateUnix, data.fetchedAtMillis)

        _uiState.update { state ->
            val validFrom = if (data.rates.containsKey(state.fromCode)) state.fromCode else data.baseCode
            val validTo = if (data.rates.containsKey(state.toCode)) state.toCode else {
                list.firstOrNull { it.code != validFrom }?.code ?: data.baseCode
            }
            recalculate(
                state.copy(
                    fromCode = validFrom,
                    toCode = validTo,
                    allCurrencies = list,
                    isLoading = isLoading,
                    isRefreshing = false,
                    isUsingCachedData = isFromCache,
                    errorMessage = warningMessage,
                    lastUpdatedText = formattedTime,
                    nextUpdateUnix = data.timeNextUpdateUnix
                )
            )
        }
    }

    private fun recalculate(state: CurrencyConverterUiState): CurrencyConverterUiState {
        if (rateMap.isEmpty()) {
            return state.copy(
                convertedDisplay = "—",
                exchangeRateDisplay = "",
                inverseRateDisplay = ""
            )
        }
        val sourceRate = rateMap[state.fromCode]
        val targetRate = rateMap[state.toCode]
        val amount = CurrencyMath.parseAmountInput(state.amountInput)

        if (sourceRate == null || targetRate == null || amount == null) {
            return state.copy(
                convertedDisplay = "—",
                exchangeRateDisplay = "",
                inverseRateDisplay = ""
            )
        }

        val converted = CurrencyMath.convert(amount, sourceRate, targetRate)
        val forwardRate = CurrencyMath.formatRate(sourceRate, targetRate)
        val inverseRate = CurrencyMath.formatRate(targetRate, sourceRate)

        return state.copy(
            convertedDisplay = CurrencyMath.formatConvertedAmount(converted),
            exchangeRateDisplay = "1 ${state.fromCode} = $forwardRate ${state.toCode}",
            inverseRateDisplay = "1 ${state.toCode} = $inverseRate ${state.fromCode}"
        )
    }

    private fun sanitizeDecimalString(raw: String): String {
        if (raw.isEmpty()) return "0"
        var hasDot = false
        val filtered = buildString {
            for (ch in raw) {
                if (ch.isDigit()) {
                    append(ch)
                } else if (ch == '.' && !hasDot) {
                    hasDot = true
                    append(ch)
                }
            }
        }
        if (filtered.isEmpty()) return "0"
        if (filtered.startsWith(".")) return "0$filtered"
        return filtered.take(15)
    }

    private fun formatTimestamp(unixSeconds: Long, fallbackMillis: Long): String {
        val millis = if (unixSeconds > 0L) unixSeconds * 1000L else fallbackMillis
        if (millis <= 0L) return ""
        val fmt = SimpleDateFormat("MMM d, yyyy • HH:mm", Locale.getDefault())
        return fmt.format(Date(millis))
    }

    class Factory(
        private val repository: CurrencyRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CurrencyConverterViewModel(repository) as T
        }
    }
}

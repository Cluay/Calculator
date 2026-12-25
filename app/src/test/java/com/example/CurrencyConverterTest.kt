package com.example

import com.example.data.CachedExchangeRates
import com.example.data.CurrencyCacheStore
import com.example.data.CurrencyMetadata
import com.example.data.CurrencyRepository
import com.example.data.ExchangeRateApi
import com.example.data.OpenErApiResponse
import com.example.data.RatesFetchResult
import com.example.ui.finance.CurrencyConverterViewModel
import com.example.ui.finance.CurrencyMath
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class CurrencyConverterTest {

    private val testDispatcher = StandardTestDispatcher()

    private val sampleRates = mapOf(
        "USD" to 1.0,
        "INR" to 85.0,
        "EUR" to 0.92,
        "GBP" to 0.79,
        "AED" to 3.6725,
        "JPY" to 154.0,
        "CAD" to 1.42,
        "AUD" to 1.56,
        "CNY" to 7.28,
        "CHF" to 0.89,
        "SGD" to 1.35,
        "BRL" to 6.10,
        "ZAR" to 18.20
    )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class InMemoryCacheStore(initial: CachedExchangeRates? = null) : CurrencyCacheStore {
        var stored: CachedExchangeRates? = initial
        override suspend fun read(): CachedExchangeRates? = stored
        override suspend fun write(cache: CachedExchangeRates) {
            stored = cache
        }
    }

    private class FakeExchangeRateApi(
        private val handler: suspend (String) -> OpenErApiResponse
    ) : ExchangeRateApi {
        var callCount = 0
        override suspend fun getLatestRates(base: String): OpenErApiResponse {
            callCount++
            return handler(base)
        }
    }

    private fun createViewModel(
        api: ExchangeRateApi,
        cache: CurrencyCacheStore,
        nowMillis: Long = 1_700_000_000_000L
    ): CurrencyConverterViewModel {
        val repo = CurrencyRepository(
            api = api,
            cacheStore = cache,
            clockMillis = { nowMillis },
            ioDispatcher = testDispatcher,
            retryDelaysMs = listOf(10L, 10L)
        )
        return CurrencyConverterViewModel(repo, clockMillis = { nowMillis })
    }

    @Test
    fun crossRateConversions_majorPairs_areAccurate() = runTest {
        val api = FakeExchangeRateApi {
            OpenErApiResponse(
                result = "success",
                timeLastUpdateUnix = 1_700_000_000L,
                timeNextUpdateUnix = 1_700_086_400L,
                baseCode = "USD",
                rates = sampleRates
            )
        }
        val vm = createViewModel(api, InMemoryCacheStore())
        vm.onScreenOpened()
        advanceUntilIdle()

        // USD -> INR (1 USD = 85 INR)
        assertEquals("85", vm.uiState.value.convertedDisplay)

        // INR -> USD (85 INR = 1 USD)
        vm.onSelectFromCurrency("INR")
        vm.onSelectToCurrency("USD")
        vm.onAmountInputChanged("85")
        assertEquals("1", vm.uiState.value.convertedDisplay)

        // EUR -> INR (100 EUR = 100 * (85 / 0.92) = 9239.13)
        vm.onSelectFromCurrency("EUR")
        vm.onSelectToCurrency("INR")
        vm.onAmountInputChanged("100")
        assertEquals("9,239.13", vm.uiState.value.convertedDisplay)

        // GBP -> INR (10 GBP = 10 * (85 / 0.79) = 1075.95)
        vm.onSelectFromCurrency("GBP")
        vm.onSelectToCurrency("INR")
        vm.onAmountInputChanged("10")
        assertEquals("1,075.95", vm.uiState.value.convertedDisplay)

        // AED -> INR (10 AED = 10 * (85 / 3.6725) = 231.449966...)
        vm.onSelectFromCurrency("AED")
        vm.onSelectToCurrency("INR")
        vm.onAmountInputChanged("10")
        assertEquals("231.45", vm.uiState.value.convertedDisplay)

        // USD -> JPY (5 USD = 770 JPY)
        vm.onSelectFromCurrency("USD")
        vm.onSelectToCurrency("JPY")
        vm.onAmountInputChanged("5")
        assertEquals("770", vm.uiState.value.convertedDisplay)

        // International pairs: CAD -> AUD, CNY -> CHF, SGD -> ZAR
        vm.onSelectFromCurrency("CAD")
        vm.onSelectToCurrency("AUD")
        vm.onAmountInputChanged("100")
        assertEquals("109.8592", vm.uiState.value.convertedDisplay)

        vm.onSelectFromCurrency("CNY")
        vm.onSelectToCurrency("CHF")
        vm.onAmountInputChanged("100")
        assertEquals("12.2253", vm.uiState.value.convertedDisplay)

        vm.onSelectFromCurrency("SGD")
        vm.onSelectToCurrency("ZAR")
        vm.onAmountInputChanged("10")
        assertEquals("134.8148", vm.uiState.value.convertedDisplay)
    }

    @Test
    fun swapCurrencies_reversesDirectionAndUpdatesResult() = runTest {
        val api = FakeExchangeRateApi {
            OpenErApiResponse(
                result = "success",
                timeLastUpdateUnix = 1_700_000_000L,
                timeNextUpdateUnix = 1_700_086_400L,
                baseCode = "USD",
                rates = sampleRates
            )
        }
        val vm = createViewModel(api, InMemoryCacheStore())
        vm.onScreenOpened()
        advanceUntilIdle()

        vm.onAmountInputChanged("100")
        assertEquals("USD", vm.uiState.value.fromCode)
        assertEquals("INR", vm.uiState.value.toCode)
        assertEquals("8,500", vm.uiState.value.convertedDisplay)

        vm.onSwapCurrencies()
        assertEquals("INR", vm.uiState.value.fromCode)
        assertEquals("USD", vm.uiState.value.toCode)
        assertEquals("1.1765", vm.uiState.value.convertedDisplay)
    }

    @Test
    fun invalidInputs_handledGracefullyWithoutCrash() {
        assertNull(CurrencyMath.convert(-5.0, 1.0, 85.0))
        assertNull(CurrencyMath.convert(10.0, 0.0, 85.0))
        assertNull(CurrencyMath.convert(10.0, 1.0, -2.0))
        assertNull(CurrencyMath.convert(Double.NaN, 1.0, 85.0))
        assertEquals("—", CurrencyMath.formatConvertedAmount(null))
        assertEquals(0.0, CurrencyMath.parseAmountInput("")!!, 0.0)
        assertEquals(0.0, CurrencyMath.parseAmountInput(".")!!, 0.0)
        assertNull(CurrencyMath.parseAmountInput("abc"))
        assertNull(CurrencyMath.parseAmountInput("-10"))
    }

    @Test
    fun offlineWithoutCache_showsErrorState() = runTest {
        val api = FakeExchangeRateApi { throw IOException("No network") }
        val vm = createViewModel(api, InMemoryCacheStore(null))

        vm.onScreenOpened()
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isLoading)
        assertNotNull(vm.uiState.value.errorMessage)
        assertEquals("—", vm.uiState.value.convertedDisplay)
        // 1 initial + 2 retries = 3 attempts
        assertEquals(3, api.callCount)
    }

    @Test
    fun offlineWithCache_servesCachedConversionAndFlag() = runTest {
        val cached = CachedExchangeRates(
            baseCode = "USD",
            rates = sampleRates,
            timeLastUpdateUnix = 1_699_900_000L,
            timeNextUpdateUnix = 1_699_986_400L, // expired so it attempts refresh
            fetchedAtMillis = 1_699_900_000_000L
        )
        val api = FakeExchangeRateApi { throw IOException("Network unavailable") }
        val vm = createViewModel(api, InMemoryCacheStore(cached), nowMillis = 1_700_000_000_000L)

        vm.onScreenOpened()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.isUsingCachedData)
        assertEquals("85", vm.uiState.value.convertedDisplay)
        assertNotNull(vm.uiState.value.errorMessage)
    }

    @Test
    fun apiRetry_succeedsAfterTransientFailures() = runTest {
        var attempts = 0
        val api = FakeExchangeRateApi {
            attempts++
            if (attempts < 3) throw IOException("Temporary timeout")
            OpenErApiResponse(
                result = "success",
                timeLastUpdateUnix = 1_700_000_000L,
                timeNextUpdateUnix = 1_700_086_400L,
                baseCode = "USD",
                rates = sampleRates
            )
        }
        val repo = CurrencyRepository(
            api = api,
            cacheStore = InMemoryCacheStore(),
            clockMillis = { 1_700_000_000_000L },
            ioDispatcher = testDispatcher,
            retryDelaysMs = listOf(5L, 5L)
        )

        val result = repo.loadRates(forceRefresh = false)
        assertTrue(result is RatesFetchResult.Success)
        assertEquals(3, attempts)
    }

    @Test
    fun freshCache_skipsRedundantNetworkCall() = runTest {
        val cached = CachedExchangeRates(
            baseCode = "USD",
            rates = sampleRates,
            timeLastUpdateUnix = 1_700_000_000L,
            timeNextUpdateUnix = 1_700_086_400L,
            fetchedAtMillis = 1_700_000_000_000L
        )
        val api = FakeExchangeRateApi {
            error("Should not hit network when cache is still fresh")
        }
        val repo = CurrencyRepository(
            api = api,
            cacheStore = InMemoryCacheStore(cached),
            clockMillis = { 1_700_010_000_000L }, // before nextUpdateUnix
            ioDispatcher = testDispatcher
        )

        val result = repo.loadRates(forceRefresh = false)
        assertTrue(result is RatesFetchResult.Success)
        assertEquals(0, api.callCount)
    }

    @Test
    fun metadata_resolvesFlagsSymbolsAndSearch() = runTest {
        val list = CurrencyMetadata.buildCurrencyList(sampleRates)
        assertEquals(sampleRates.size, list.size)
        val inr = list.first { it.code == "INR" }
        assertEquals("₹", inr.symbol)
        assertTrue(inr.flagEmoji.isNotBlank())
        val aed = list.first { it.code == "AED" }
        assertEquals("د.إ", aed.symbol)
        assertTrue(aed.flagEmoji.isNotBlank())
    }
}

package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import java.io.IOException
import java.util.concurrent.TimeUnit

private val Context.currencyCacheStore: DataStore<Preferences> by preferencesDataStore(name = "currency_rates_cache")

@JsonClass(generateAdapter = true)
data class OpenErApiResponse(
    val result: String = "",
    @Json(name = "time_last_update_unix") val timeLastUpdateUnix: Long = 0L,
    @Json(name = "time_last_update_utc") val timeLastUpdateUtc: String = "",
    @Json(name = "time_next_update_unix") val timeNextUpdateUnix: Long = 0L,
    @Json(name = "base_code") val baseCode: String = "USD",
    val rates: Map<String, Double> = emptyMap(),
    @Json(name = "error-type") val errorType: String? = null
)

@JsonClass(generateAdapter = true)
data class CachedExchangeRates(
    val baseCode: String,
    val rates: Map<String, Double>,
    val timeLastUpdateUnix: Long,
    val timeNextUpdateUnix: Long,
    val fetchedAtMillis: Long
)

interface ExchangeRateApi {
    @GET("latest/{base}")
    suspend fun getLatestRates(@Path("base") base: String = "USD"): OpenErApiResponse
}

interface CurrencyCacheStore {
    suspend fun read(): CachedExchangeRates?
    suspend fun write(cache: CachedExchangeRates)
}

class DataStoreCurrencyCache(
    private val context: Context,
    private val moshi: Moshi
) : CurrencyCacheStore {

    private val cacheKey = stringPreferencesKey("cached_exchange_rates_v1")
    private val adapter = moshi.adapter(CachedExchangeRates::class.java)

    override suspend fun read(): CachedExchangeRates? {
        val prefs = context.currencyCacheStore.data.firstOrNull() ?: return null
        val json = prefs[cacheKey] ?: return null
        return try {
            adapter.fromJson(json)
        } catch (_: Exception) {
            null
        }
    }

    override suspend fun write(cache: CachedExchangeRates) {
        val json = adapter.toJson(cache)
        context.currencyCacheStore.edit { prefs ->
            prefs[cacheKey] = json
        }
    }
}

sealed interface RatesFetchResult {
    data class Success(
        val data: CachedExchangeRates,
        val isFromCache: Boolean,
        val warningMessage: String? = null
    ) : RatesFetchResult

    data class Failure(val errorMessage: String) : RatesFetchResult
}

class CurrencyRepository(
    private val api: ExchangeRateApi,
    private val cacheStore: CurrencyCacheStore,
    private val clockMillis: () -> Long = { System.currentTimeMillis() },
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val retryDelaysMs: List<Long> = listOf(500L, 1200L)
) {

    companion object {
        private const val MIN_MANUAL_REFRESH_INTERVAL_MS = 15_000L

        fun create(context: Context): CurrencyRepository {
            val moshi = Moshi.Builder()
                .addLast(KotlinJsonAdapterFactory())
                .build()
            val client = OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(10, TimeUnit.SECONDS)
                .build()
            val api = Retrofit.Builder()
                .baseUrl("https://open.er-api.com/v6/")
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(ExchangeRateApi::class.java)
            return CurrencyRepository(
                api = api,
                cacheStore = DataStoreCurrencyCache(context.applicationContext, moshi)
            )
        }
    }

    suspend fun getCachedRates(): CachedExchangeRates? = withContext(ioDispatcher) {
        cacheStore.read()
    }

    /**
     * Loads cached rates first and fetches from ExchangeRate-API only when no cache exists
     * or the provider's scheduled next update time has passed (preventing excessive API calls).
     */
    suspend fun loadRates(forceRefresh: Boolean = false): RatesFetchResult = withContext(ioDispatcher) {
        val cached = cacheStore.read()
        val nowMillis = clockMillis()
        val nowSeconds = nowMillis / 1000L

        if (!forceRefresh && cached != null && cached.rates.isNotEmpty()) {
            val isStillFresh = cached.timeNextUpdateUnix > 0L && nowSeconds < cached.timeNextUpdateUnix
            if (isStillFresh) {
                return@withContext RatesFetchResult.Success(
                    data = cached,
                    isFromCache = false
                )
            }
        }

        if (forceRefresh && cached != null && (nowMillis - cached.fetchedAtMillis) < MIN_MANUAL_REFRESH_INTERVAL_MS &&
            cached.timeNextUpdateUnix > 0L && nowSeconds < cached.timeNextUpdateUnix
        ) {
            return@withContext RatesFetchResult.Success(
                data = cached,
                isFromCache = false
            )
        }

        val networkResult = fetchWithRetry()
        networkResult.fold(
            onSuccess = { fresh ->
                cacheStore.write(fresh)
                RatesFetchResult.Success(
                    data = fresh,
                    isFromCache = false
                )
            },
            onFailure = { err ->
                if (cached != null && cached.rates.isNotEmpty()) {
                    RatesFetchResult.Success(
                        data = cached,
                        isFromCache = true,
                        warningMessage = mapErrorMessage(err)
                    )
                } else {
                    RatesFetchResult.Failure(mapErrorMessage(err))
                }
            }
        )
    }

    private suspend fun fetchWithRetry(): Result<CachedExchangeRates> {
        var lastError: Throwable? = null
        val totalAttempts = retryDelaysMs.size + 1
        for (attempt in 0 until totalAttempts) {
            try {
                val response = api.getLatestRates("USD")
                if (response.result != "success" || response.rates.isEmpty()) {
                    val reason = response.errorType ?: "Unexpected API response"
                    throw IllegalStateException("Exchange rate API error: $reason")
                }
                val normalizedRates = response.rates.toMutableMap().apply {
                    putIfAbsent(response.baseCode.uppercase(), 1.0)
                }
                return Result.success(
                    CachedExchangeRates(
                        baseCode = response.baseCode.uppercase(),
                        rates = normalizedRates,
                        timeLastUpdateUnix = response.timeLastUpdateUnix,
                        timeNextUpdateUnix = response.timeNextUpdateUnix,
                        fetchedAtMillis = clockMillis()
                    )
                )
            } catch (e: HttpException) {
                lastError = e
                // Do not retry 4xx client errors (e.g. 429 rate limit)
                if (e.code() in 400..499) break
            } catch (e: IOException) {
                lastError = e
            } catch (e: Exception) {
                lastError = e
                break
            }
            if (attempt < retryDelaysMs.size) {
                delay(retryDelaysMs[attempt])
            }
        }
        return Result.failure(lastError ?: IOException("Unable to fetch exchange rates"))
    }

    private fun mapErrorMessage(error: Throwable): String = when (error) {
        is HttpException -> if (error.code() == 429) {
            "Rate limit reached. Please try again in a few minutes."
        } else {
            "Server error (${error.code()}). Unable to refresh rates."
        }
        is IOException -> "No internet connection. Unable to reach exchange rate server."
        else -> error.message ?: "Unable to load exchange rates."
    }
}

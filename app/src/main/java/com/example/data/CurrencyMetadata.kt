package com.example.data

import java.util.Currency
import java.util.Locale

data class CurrencyItem(
    val code: String,
    val name: String,
    val symbol: String,
    val flagEmoji: String,
    val rateFromBase: Double
)

object CurrencyMetadata {

    private val customFlags = mapOf(
        "EUR" to "\uD83C\uDDEA\uD83C\uDDFA", // EU
        "USD" to "\uD83C\uDDFA\uD83C\uDDF8", // US
        "GBP" to "\uD83C\uDDEC\uD83C\uDDE7", // GB
        "INR" to "\uD83C\uDDEE\uD83C\uDDF3", // IN
        "AED" to "\uD83C\uDDE6\uD83C\uDDEA", // AE
        "AUD" to "\uD83C\uDDE6\uD83C\uDDFA", // AU
        "CAD" to "\uD83C\uDDE8\uD83C\uDDE6", // CA
        "JPY" to "\uD83C\uDDEF\uD83C\uDDF5", // JP
        "CNY" to "\uD83C\uDDE8\uD83C\uDDF3", // CN
        "CNH" to "\uD83C\uDDE8\uD83C\uDDF3", // CN
        "CHF" to "\uD83C\uDDE8\uD83C\uDDED", // CH
        "XAF" to "\uD83C\uDDE8\uD83C\uDDF2", // CM (Central African CFA)
        "XOF" to "\uD83C\uDDF8\uD83C\uDDF3", // SN (West African CFA)
        "XCD" to "\uD83C\uDDE6\uD83C\uDDEC", // AG (East Caribbean)
        "XPF" to "\uD83C\uDDF5\uD83C\uDDEB", // PF (CFP Franc)
        "ANG" to "\uD83C\uDDE8\uD83C\uDDFC", // CW
        "XCG" to "\uD83C\uDDE8\uD83C\uDDFC", // CW (Caribbean Guilder)
        "XDR" to "\uD83C\uDF10",             // Globe (IMF SDR)
        "BTC" to "\u20BF"
    )

    private val customSymbols = mapOf(
        "USD" to "$",
        "INR" to "₹",
        "EUR" to "€",
        "GBP" to "£",
        "AED" to "د.إ",
        "JPY" to "¥",
        "CNY" to "¥",
        "CNH" to "¥",
        "CAD" to "CA$",
        "AUD" to "A$",
        "NZD" to "NZ$",
        "SGD" to "S$",
        "HKD" to "HK$",
        "CHF" to "CHF",
        "KRW" to "₩",
        "RUB" to "₽",
        "TRY" to "₺",
        "BRL" to "R$",
        "ZAR" to "R",
        "MXN" to "MX$",
        "SEK" to "kr",
        "NOK" to "kr",
        "DKK" to "kr",
        "PLN" to "zł",
        "THB" to "฿",
        "IDR" to "Rp",
        "MYR" to "RM",
        "PHP" to "₱",
        "VND" to "₫",
        "SAR" to "﷼",
        "QAR" to "﷼",
        "KWD" to "د.ك",
        "BHD" to ".د.ب",
        "OMR" to "﷼",
        "EGP" to "E£",
        "NGN" to "₦",
        "KES" to "KSh",
        "PKR" to "₨",
        "BDT" to "৳",
        "LKR" to "Rs",
        "NPR" to "रू",
        "ILS" to "₪",
        "UAH" to "₴",
        "CZK" to "Kč",
        "HUF" to "Ft",
        "RON" to "lei",
        "ARS" to "AR$",
        "CLP" to "CL$",
        "COP" to "CO$",
        "PEN" to "S/"
    )

    private val customNames = mapOf(
        "CLF" to "Chilean Unit of Account (UF)",
        "CNH" to "Chinese Yuan (Offshore)",
        "FOK" to "Faroese Króna",
        "GGP" to "Guernsey Pound",
        "IMP" to "Isle of Man Pound",
        "JEP" to "Jersey Pound",
        "KID" to "Kiribati Dollar",
        "MRU" to "Mauritanian Ouguiya",
        "SLE" to "Sierra Leonean Leone",
        "STN" to "São Tomé and Príncipe Dobra",
        "TVD" to "Tuvaluan Dollar",
        "VES" to "Venezuelan Bolívar Soberano",
        "VED" to "Venezuelan Bolívar Digital",
        "XCG" to "Caribbean Guilder",
        "ZWL" to "Zimbabwean Dollar",
        "ZWG" to "Zimbabwe Gold"
    )

    private val popularOrder = listOf(
        "USD", "INR", "EUR", "GBP", "AED", "CAD", "AUD", "JPY", "CNY", "CHF", "SGD", "SAR"
    )

    fun flagForCode(code: String): String {
        val upper = code.uppercase(Locale.US)
        customFlags[upper]?.let { return it }
        if (upper.length < 2) return "\uD83C\uDFF3\uFE0F"
        val c1 = upper[0]
        val c2 = upper[1]
        if (c1 !in 'A'..'Z' || c2 !in 'A'..'Z') return "\uD83C\uDFF3\uFE0F"
        val first = 0x1F1E6 + (c1 - 'A')
        val second = 0x1F1E6 + (c2 - 'A')
        return String(Character.toChars(first)) + String(Character.toChars(second))
    }

    fun nameForCode(code: String): String {
        val upper = code.uppercase(Locale.US)
        customNames[upper]?.let { return it }
        return try {
            Currency.getInstance(upper).getDisplayName(Locale.ENGLISH)
        } catch (_: Exception) {
            upper
        }
    }

    fun symbolForCode(code: String): String {
        val upper = code.uppercase(Locale.US)
        customSymbols[upper]?.let { return it }
        return try {
            val sym = Currency.getInstance(upper).getSymbol(Locale.US)
            if (sym == upper) upper else sym
        } catch (_: Exception) {
            upper
        }
    }

    fun buildCurrencyList(rates: Map<String, Double>): List<CurrencyItem> {
        val priorityMap = popularOrder.withIndex().associate { it.value to it.index }
        return rates.entries
            .filter { it.value > 0.0 }
            .map { (code, rate) ->
                val upper = code.uppercase(Locale.US)
                CurrencyItem(
                    code = upper,
                    name = nameForCode(upper),
                    symbol = symbolForCode(upper),
                    flagEmoji = flagForCode(upper),
                    rateFromBase = rate
                )
            }
            .sortedWith(
                compareBy<CurrencyItem>(
                    { priorityMap[it.code] ?: Int.MAX_VALUE },
                    { it.code }
                )
            )
    }
}

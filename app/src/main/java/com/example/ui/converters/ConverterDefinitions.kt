package com.example.ui.converters

import androidx.annotation.StringRes
import com.example.R
import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode
import java.util.Locale
import kotlin.math.abs

enum class ConverterTool(
    val routeId: String,
    @StringRes val titleRes: Int
) {
    AGE("age", R.string.converter_age),
    AREA("area", R.string.converter_area),
    BMI("bmi", R.string.converter_bmi),
    DATA("data", R.string.converter_data),
    DATE("date", R.string.converter_date),
    DISCOUNT("discount", R.string.converter_discount),
    LENGTH("length", R.string.converter_length),
    MASS("mass", R.string.converter_mass),
    NUMERAL("numeral", R.string.converter_numeral),
    SPEED("speed", R.string.converter_speed),
    TEMPERATURE("temperature", R.string.converter_temperature),
    TIME("time", R.string.converter_time),
    VOLUME("volume", R.string.converter_volume);

    companion object {
        fun fromRouteId(id: String): ConverterTool =
            entries.find { it.routeId == id } ?: LENGTH
    }
}

data class UnitDef(
    val code: String,
    val name: String,
    val toBase: (Double) -> Double,
    val fromBase: (Double) -> Double
) {
    companion object {
        fun linear(code: String, name: String, factorToBase: Double): UnitDef = UnitDef(
            code = code,
            name = name,
            toBase = { it * factorToBase },
            fromBase = { it / factorToBase }
        )
    }
}

object UnitCatalog {
    fun unitsFor(tool: ConverterTool): List<UnitDef> = when (tool) {
        ConverterTool.LENGTH -> listOf(
            UnitDef.linear("m", "Meter", 1.0),
            UnitDef.linear("km", "Kilometer", 1000.0),
            UnitDef.linear("cm", "Centimeter", 0.01),
            UnitDef.linear("mm", "Millimeter", 0.001),
            UnitDef.linear("mi", "Mile", 1609.344),
            UnitDef.linear("yd", "Yard", 0.9144),
            UnitDef.linear("ft", "Foot", 0.3048),
            UnitDef.linear("in", "Inch", 0.0254),
            UnitDef.linear("nmi", "Nautical mile", 1852.0)
        )
        ConverterTool.AREA -> listOf(
            UnitDef.linear("m²", "Square meter", 1.0),
            UnitDef.linear("km²", "Square kilometer", 1_000_000.0),
            UnitDef.linear("ha", "Hectare", 10_000.0),
            UnitDef.linear("a", "Are", 100.0),
            UnitDef.linear("dm²", "Square decimeter", 0.01),
            UnitDef.linear("cm²", "Square centimeter", 0.0001),
            UnitDef.linear("mm²", "Square millimeter", 0.000001),
            UnitDef.linear("ac", "Acre", 4046.8564224),
            UnitDef.linear("mi²", "Square mile", 2_589_988.110336),
            UnitDef.linear("yd²", "Square yard", 0.83612736),
            UnitDef.linear("ft²", "Square foot", 0.09290304),
            UnitDef.linear("in²", "Square inch", 0.00064516),
            UnitDef.linear("rd²", "Square rod (Perch)", 25.29285264),
            UnitDef.linear("ch²", "Square chain", 404.68564224),
            UnitDef.linear("stremma", "Stremma", 1000.0)
        )
        ConverterTool.MASS -> listOf(
            UnitDef.linear("kg", "Kilogram", 1.0),
            UnitDef.linear("g", "Gram", 0.001),
            UnitDef.linear("mg", "Milligram", 0.000001),
            UnitDef.linear("t", "Metric ton", 1000.0),
            UnitDef.linear("lb", "Pound", 0.45359237),
            UnitDef.linear("oz", "Ounce", 0.028349523125),
            UnitDef.linear("st", "Stone", 6.35029318)
        )
        ConverterTool.DATA -> listOf(
            UnitDef.linear("bit", "Bit", 0.125),
            UnitDef.linear("B", "Byte", 1.0),
            UnitDef.linear("KB", "Kilobyte", 1024.0),
            UnitDef.linear("MB", "Megabyte", 1_048_576.0),
            UnitDef.linear("GB", "Gigabyte", 1_073_741_824.0),
            UnitDef.linear("TB", "Terabyte", 1_099_511_627_776.0),
            UnitDef.linear("PB", "Petabyte", 1_125_899_906_842_624.0),
            UnitDef.linear("Kbit", "Kilobit", 128.0),
            UnitDef.linear("Mbit", "Megabit", 131_072.0),
            UnitDef.linear("Gbit", "Gigabit", 134_217_728.0)
        )
        ConverterTool.SPEED -> listOf(
            UnitDef.linear("km/h", "Kilometer per hour", 1.0 / 3.6),
            UnitDef.linear("mph", "Mile per hour", 0.44704),
            UnitDef.linear("m/s", "Meter per second", 1.0),
            UnitDef.linear("kn", "Knot", 0.5144444444),
            UnitDef.linear("Ma", "Mach", 340.29)
        )
        ConverterTool.TEMPERATURE -> listOf(
            UnitDef("°C", "Celsius", toBase = { it }, fromBase = { it }),
            UnitDef("°F", "Fahrenheit", toBase = { (it - 32.0) * 5.0 / 9.0 }, fromBase = { it * 9.0 / 5.0 + 32.0 }),
            UnitDef("K", "Kelvin", toBase = { it - 273.15 }, fromBase = { it + 273.15 })
        )
        ConverterTool.TIME -> listOf(
            UnitDef.linear("hr", "Hour", 3600.0),
            UnitDef.linear("min", "Minute", 60.0),
            UnitDef.linear("s", "Second", 1.0),
            UnitDef.linear("ms", "Millisecond", 0.001),
            UnitDef.linear("d", "Day", 86400.0),
            UnitDef.linear("wk", "Week", 604800.0),
            UnitDef.linear("yr", "Year (365d)", 31_536_000.0)
        )
        ConverterTool.VOLUME -> listOf(
            UnitDef.linear("m³", "Cubic meter", 1000.0),
            UnitDef.linear("dm³", "Cubic decimeter", 1.0),
            UnitDef.linear("cm³", "Cubic centimeter (cc)", 0.001),
            UnitDef.linear("mm³", "Cubic millimeter", 0.000001),
            UnitDef.linear("hL", "Hectoliter", 100.0),
            UnitDef.linear("L", "Liter", 1.0),
            UnitDef.linear("dL", "Deciliter", 0.1),
            UnitDef.linear("cL", "Centiliter", 0.01),
            UnitDef.linear("mL", "Milliliter", 0.001),
            UnitDef.linear("ft³", "Cubic foot", 28.316846592),
            UnitDef.linear("in³", "Cubic inch", 0.016387064),
            UnitDef.linear("yd³", "Cubic yard", 764.554857984),
            UnitDef.linear("gal", "US gallon", 3.785411784),
            UnitDef.linear("imp gal", "Imperial gallon", 4.54609),
            UnitDef.linear("qt", "US quart", 0.946352946),
            UnitDef.linear("pt", "US pint", 0.473176473),
            UnitDef.linear("cup", "US cup", 0.2365882365),
            UnitDef.linear("fl oz", "US fluid ounce", 0.0295735295625),
            UnitDef.linear("imp fl oz", "Imperial fluid ounce", 0.0284130625),
            UnitDef.linear("tbsp", "Tablespoon (US)", 0.01478676478125),
            UnitDef.linear("tsp", "Teaspoon (US)", 0.00492892159375)
        )
        else -> emptyList()
    }

    fun defaultIndicesFor(tool: ConverterTool, units: List<UnitDef>): Pair<Int, Int> {
        if (units.size < 2) return 0 to 0
        return when (tool) {
            ConverterTool.DATA -> {
                val gb = units.indexOfFirst { it.code == "GB" }.takeIf { it >= 0 } ?: 0
                val mb = units.indexOfFirst { it.code == "MB" }.takeIf { it >= 0 } ?: 1
                gb to mb
            }
            ConverterTool.VOLUME -> {
                val liter = units.indexOfFirst { it.code == "L" }.takeIf { it >= 0 } ?: 0
                val ml = units.indexOfFirst { it.code == "mL" }.takeIf { it >= 0 } ?: 1
                liter to ml
            }
            ConverterTool.AREA -> {
                val sqm = units.indexOfFirst { it.code == "m²" }.takeIf { it >= 0 } ?: 0
                val sqft = units.indexOfFirst { it.code == "ft²" }.takeIf { it >= 0 } ?: 1
                sqm to sqft
            }
            else -> 0 to 1
        }
    }

    fun convert(value: Double, from: UnitDef, to: UnitDef): String {
        val base = from.toBase(value)
        val result = to.fromBase(base)
        return formatConvertedValue(result)
    }

    fun computeStretchArea(
        length: Double,
        lengthUnit: UnitDef,
        width: Double,
        widthUnit: UnitDef,
        targetAreaUnit: UnitDef
    ): String {
        val lengthMeters = lengthUnit.toBase(length)
        val widthMeters = widthUnit.toBase(width)
        val areaSqMeters = lengthMeters * widthMeters
        return formatConvertedValue(targetAreaUnit.fromBase(areaSqMeters))
    }

    private fun formatConvertedValue(result: Double): String {
        if (result.isNaN() || result.isInfinite()) return "0"
        val cleaned = if (abs(result) < 1e-12) 0.0 else result
        if (cleaned == 0.0) return "0"
        val absVal = abs(cleaned)
        if (absVal >= 1e12 || absVal < 1e-6) {
            return String.format(Locale.US, "%.6G", cleaned)
        }
        return BigDecimal(cleaned).setScale(6, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
    }
}

object NumeralConverter {
    private const val MAX_HEX_DIGITS = 16 // 64-bit unsigned range

    fun parseOrNull(input: String, radix: Int): BigInteger? {
        val cleaned = input.trim().removePrefix("#").uppercase(Locale.US)
        if (cleaned.isEmpty()) return null
        return try {
            val parsed = BigInteger(cleaned, radix)
            if (parsed < BigInteger.ZERO || parsed.toString(16).length > MAX_HEX_DIGITS) null else parsed
        } catch (_: NumberFormatException) {
            null
        }
    }

    fun convert(input: String, fromRadix: Int, toRadix: Int): String {
        val value = parseOrNull(input, fromRadix) ?: BigInteger.ZERO
        return value.toString(toRadix).uppercase(Locale.US)
    }
}

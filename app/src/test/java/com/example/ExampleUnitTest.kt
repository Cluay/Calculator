package com.example

import com.example.domain.ExpressionEvaluator
import com.example.ui.converters.ConverterTool
import com.example.ui.converters.NumeralConverter
import com.example.ui.converters.UnitCatalog
import com.example.ui.converters.computeAgeSummary
import com.example.ui.converters.computeDateBreakdown
import com.example.ui.converters.computeNextBirthdayDays
import com.example.ui.finance.CagrCalculationOutcome
import com.example.ui.finance.CagrCalculatorViewModel
import com.example.ui.finance.CagrError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class ExampleUnitTest {

    @Test
    fun standardArithmetic_respectsOrderOfOperations() {
        val res = ExpressionEvaluator.evaluate("2+3×4")
        assertTrue(res is ExpressionEvaluator.EvalResult.Success)
        assertEquals("14", (res as ExpressionEvaluator.EvalResult.Success).formatted)
    }

    @Test
    fun squareRoot_evaluatesStandardAndScientificExpressions() {
        val simple = ExpressionEvaluator.evaluate("√(9)")
        assertTrue(simple is ExpressionEvaluator.EvalResult.Success)
        assertEquals("3", (simple as ExpressionEvaluator.EvalResult.Success).formatted)

        val bare = ExpressionEvaluator.evaluate("√16")
        assertTrue(bare is ExpressionEvaluator.EvalResult.Success)
        assertEquals("4", (bare as ExpressionEvaluator.EvalResult.Success).formatted)

        val compound = ExpressionEvaluator.evaluate("√(9+16)")
        assertTrue(compound is ExpressionEvaluator.EvalResult.Success)
        assertEquals("5", (compound as ExpressionEvaluator.EvalResult.Success).formatted)

        val implicitMult = ExpressionEvaluator.evaluate("2√(9)")
        assertTrue(implicitMult is ExpressionEvaluator.EvalResult.Success)
        assertEquals("6", (implicitMult as ExpressionEvaluator.EvalResult.Success).formatted)

        val negative = ExpressionEvaluator.evaluate("√(-4)")
        assertTrue(negative is ExpressionEvaluator.EvalResult.Error)
    }

    @Test
    fun scientificFunctions_degreeAndFactorialWork() {
        val sinRes = ExpressionEvaluator.evaluate("sin(30)", isDegreeMode = true)
        assertTrue(sinRes is ExpressionEvaluator.EvalResult.Success)
        assertEquals(0.5, (sinRes as ExpressionEvaluator.EvalResult.Success).value, 1e-6)

        val factRes = ExpressionEvaluator.evaluate("5!")
        assertTrue(factRes is ExpressionEvaluator.EvalResult.Success)
        assertEquals("120", (factRes as ExpressionEvaluator.EvalResult.Success).formatted)
    }

    @Test
    fun divisionByZero_returnsError() {
        val res = ExpressionEvaluator.evaluate("10÷0")
        assertTrue(res is ExpressionEvaluator.EvalResult.Error)
    }

    @Test
    fun unitCatalog_convertsLengthAndTemperature() {
        val lengthUnits = UnitCatalog.unitsFor(ConverterTool.LENGTH)
        val meters = lengthUnits.first { it.code == "m" }
        val km = lengthUnits.first { it.code == "km" }
        assertEquals("2.5", UnitCatalog.convert(2500.0, meters, km))

        val tempUnits = UnitCatalog.unitsFor(ConverterTool.TEMPERATURE)
        val c = tempUnits.first { it.code == "°C" }
        val f = tempUnits.first { it.code == "°F" }
        assertEquals("212", UnitCatalog.convert(100.0, c, f))
    }

    @Test
    fun areaConverter_supportsStretchAndAreaUnits() {
        val lengthUnits = UnitCatalog.unitsFor(ConverterTool.LENGTH)
        val areaUnits = UnitCatalog.unitsFor(ConverterTool.AREA)

        val m = lengthUnits.first { it.code == "m" }
        val ft = lengthUnits.first { it.code == "ft" }
        val sqm = areaUnits.first { it.code == "m²" }
        val sqft = areaUnits.first { it.code == "ft²" }
        val hectare = areaUnits.first { it.code == "ha" }
        val are = areaUnits.first { it.code == "a" }

        assertEquals("50", UnitCatalog.computeStretchArea(10.0, m, 5.0, m, sqm))
        assertEquals("1", UnitCatalog.computeStretchArea(100.0, m, 100.0, m, hectare))
        assertEquals("100", UnitCatalog.computeStretchArea(100.0, m, 100.0, m, are))
        assertEquals("100", UnitCatalog.computeStretchArea(10.0, ft, 10.0, ft, sqft))
    }

    @Test
    fun dataConverter_convertsStandardDataUnits() {
        val dataUnits = UnitCatalog.unitsFor(ConverterTool.DATA)
        val byte = dataUnits.first { it.code == "B" }
        val bit = dataUnits.first { it.code == "bit" }
        val kb = dataUnits.first { it.code == "KB" }
        val mb = dataUnits.first { it.code == "MB" }
        val gb = dataUnits.first { it.code == "GB" }
        val tb = dataUnits.first { it.code == "TB" }

        assertEquals("8", UnitCatalog.convert(1.0, byte, bit))
        assertEquals("1024", UnitCatalog.convert(1.0, gb, mb))
        assertEquals("2048", UnitCatalog.convert(2.0, tb, gb))
        assertEquals("1", UnitCatalog.convert(1024.0, kb, mb))
    }

    @Test
    fun volumeConverter_convertsMiCalculatorUnits() {
        val volUnits = UnitCatalog.unitsFor(ConverterTool.VOLUME)
        val liter = volUnits.first { it.code == "L" }
        val ml = volUnits.first { it.code == "mL" }
        val cubicMeter = volUnits.first { it.code == "m³" }
        val cubicCm = volUnits.first { it.code == "cm³" }
        val gallon = volUnits.first { it.code == "gal" }

        assertEquals("1000", UnitCatalog.convert(1.0, liter, ml))
        assertEquals("1000", UnitCatalog.convert(1.0, cubicMeter, liter))
        assertEquals("1", UnitCatalog.convert(1.0, cubicCm, ml))
        assertEquals("3.785412", UnitCatalog.convert(1.0, gallon, liter))
    }

    @Test
    fun numeralConverter_supportsHashPrefixAndLargeValues() {
        assertEquals("101010", NumeralConverter.convert("42", 10, 2))
        assertEquals("52", NumeralConverter.convert("42", 10, 8))
        assertEquals("2A", NumeralConverter.convert("42", 10, 16))
        assertEquals("255", NumeralConverter.convert("#FF", 16, 10))
        assertEquals("1".repeat(64), NumeralConverter.convert("FFFFFFFFFFFFFFFF", 16, 2))
    }

    @Test
    fun dateAndAgeHelpers_computeExactCalendarDifferences() {
        val utc = TimeZone.getTimeZone("UTC")
        val start = Calendar.getInstance(utc).apply { set(2020, Calendar.JANUARY, 1, 0, 0, 0) }.timeInMillis
        val end = Calendar.getInstance(utc).apply { set(2025, Calendar.MARCH, 16, 0, 0, 0) }.timeInMillis
        val diff = computeDateBreakdown(start, end)
        assertEquals(5, diff.years)
        assertEquals(2, diff.months)
        assertEquals(15, diff.days)

        val bday = Calendar.getInstance(utc).apply { set(1998, Calendar.MAY, 15, 0, 0, 0) }.timeInMillis
        val sameDayTarget = Calendar.getInstance(utc).apply { set(2025, Calendar.MAY, 15, 0, 0, 0) }.timeInMillis
        assertEquals(0, computeNextBirthdayDays(bday, sameDayTarget))
    }

    @Test
    fun ageSummary_computesBreakdownTotalsAndNextBirthday() {
        val utc = TimeZone.getTimeZone("UTC")
        val dob = Calendar.getInstance(utc).apply { set(2010, Calendar.AUGUST, 16, 0, 0, 0) }.timeInMillis
        val today = Calendar.getInstance(utc).apply { set(2026, Calendar.DECEMBER, 21, 0, 0, 0) }.timeInMillis
        val summary = computeAgeSummary(dob, today, java.util.Locale.US)

        assertEquals(16, summary.breakdown.years)
        assertEquals(4, summary.breakdown.months)
        assertEquals(5, summary.breakdown.days)
        assertEquals(196, summary.breakdown.totalMonths)
        assertEquals(5971L, summary.breakdown.totalDays)
        assertEquals(853L, summary.totalWeeks)
        assertEquals(143304L, summary.totalHours)
        assertEquals(8598240L, summary.totalMinutes)
        assertEquals("Monday", summary.nextBirthdayWeekday)
        assertEquals(7, summary.nextBirthdayMonths)
        assertEquals(26, summary.nextBirthdayDays)
    }

    @Test
    fun cagrCalculator_computesPositiveNegativeZeroAndFractionalYears() {
        val growth = CagrCalculatorViewModel.calculateCagr("10000", "20000", "5")
        assertTrue(growth is CagrCalculationOutcome.Success)
        val growthRes = (growth as CagrCalculationOutcome.Success).result
        assertEquals(14.869835, growthRes.cagrPercent, 1e-4)
        assertEquals(10000.0, growthRes.absoluteChange, 1e-6)
        assertEquals(100.0, growthRes.totalReturnPercent, 1e-6)

        val decline = CagrCalculatorViewModel.calculateCagr("10000", "5000", "2")
        assertTrue(decline is CagrCalculationOutcome.Success)
        val declineRes = (decline as CagrCalculationOutcome.Success).result
        assertEquals(-29.289322, declineRes.cagrPercent, 1e-4)
        assertEquals(-5000.0, declineRes.absoluteChange, 1e-6)

        val totalLoss = CagrCalculatorViewModel.calculateCagr("10000", "0", "3")
        assertTrue(totalLoss is CagrCalculationOutcome.Success)
        assertEquals(-100.0, (totalLoss as CagrCalculationOutcome.Success).result.cagrPercent, 1e-6)

        val fractional = CagrCalculatorViewModel.calculateCagr("1000", "1500", "2.5")
        assertTrue(fractional is CagrCalculationOutcome.Success)
        assertEquals(17.607902, (fractional as CagrCalculationOutcome.Success).result.cagrPercent, 1e-4)
    }

    @Test
    fun cagrCalculator_validatesEmptyZeroNegativeAndInvalidInputs() {
        val emptyInitial = CagrCalculatorViewModel.calculateCagr("", "20000", "5")
        assertEquals(CagrCalculationOutcome.Failure(CagrError.EmptyInitial), emptyInitial)

        val emptyFinal = CagrCalculatorViewModel.calculateCagr("10000", "   ", "5")
        assertEquals(CagrCalculationOutcome.Failure(CagrError.EmptyFinal), emptyFinal)

        val emptyDuration = CagrCalculatorViewModel.calculateCagr("10000", "20000", "")
        assertEquals(CagrCalculationOutcome.Failure(CagrError.EmptyDuration), emptyDuration)

        val zeroInitial = CagrCalculatorViewModel.calculateCagr("0", "20000", "5")
        assertEquals(CagrCalculationOutcome.Failure(CagrError.InitialNotPositive), zeroInitial)

        val negativeInitial = CagrCalculatorViewModel.calculateCagr("-100", "20000", "5")
        assertEquals(CagrCalculationOutcome.Failure(CagrError.InitialNotPositive), negativeInitial)

        val negativeFinal = CagrCalculatorViewModel.calculateCagr("10000", "-50", "5")
        assertEquals(CagrCalculationOutcome.Failure(CagrError.FinalNegative), negativeFinal)

        val zeroDuration = CagrCalculatorViewModel.calculateCagr("10000", "20000", "0")
        assertEquals(CagrCalculationOutcome.Failure(CagrError.DurationNotPositive), zeroDuration)

        val negativeDuration = CagrCalculatorViewModel.calculateCagr("10000", "20000", "-3")
        assertEquals(CagrCalculationOutcome.Failure(CagrError.DurationNotPositive), negativeDuration)

        val invalidText = CagrCalculatorViewModel.calculateCagr("abc", "20000", "5")
        assertEquals(CagrCalculationOutcome.Failure(CagrError.InvalidNumber), invalidText)
    }

    @Test
    fun cagrCalculator_formatsValuesAndPercentagesCleanly() {
        val us = java.util.Locale.US
        assertEquals("10,000", CagrCalculatorViewModel.formatAmount(10000.0, us))
        assertEquals("12,345.67", CagrCalculatorViewModel.formatAmount(12345.674, us))
        assertEquals("+14.87%", CagrCalculatorViewModel.formatPercent(14.869835, us))
        assertEquals("-29.29%", CagrCalculatorViewModel.formatPercent(-29.289322, us))
        assertEquals("0.00%", CagrCalculatorViewModel.formatPercent(-0.0001, us))
        assertEquals("2.5", CagrCalculatorViewModel.formatYears(2.5, us))
        assertEquals("5", CagrCalculatorViewModel.formatYears(5.0, us))
    }
}

package com.example.ui.converters

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.ContextualHeader
import com.example.ui.components.NumericKeypadWithTallActions
import com.example.ui.components.TactileKeyButton
import com.example.ui.theme.MonoMediumStyle
import java.math.BigInteger

private sealed interface AreaPickerTarget {
    data object TargetAreaUnit : AreaPickerTarget
    data object LengthUnit : AreaPickerTarget
    data object WidthUnit : AreaPickerTarget
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnitConverterScreen(
    tool: ConverterTool,
    hapticsEnabled: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val units = remember(tool) { UnitCatalog.unitsFor(tool) }
    val defaultPair = remember(tool, units) { UnitCatalog.defaultIndicesFor(tool, units) }
    var unitIndexA by remember(tool) { mutableIntStateOf(defaultPair.first) }
    var unitIndexB by remember(tool) { mutableIntStateOf(defaultPair.second) }
    var activeSlot by remember(tool) { mutableIntStateOf(0) }
    var inputStr by remember(tool) { mutableStateOf("1") }
    var pickerForSlot by remember { mutableStateOf<Int?>(null) }

    // Area Stretch (Length × Width) state
    var isStretchMode by remember(tool) { mutableStateOf(false) }
    val lengthUnits = remember { UnitCatalog.unitsFor(ConverterTool.LENGTH) }
    var stretchLengthUnitIdx by remember(tool) { mutableIntStateOf(0) } // m
    var stretchWidthUnitIdx by remember(tool) { mutableIntStateOf(0) } // m
    var stretchTargetAreaIdx by remember(tool) { mutableIntStateOf(0) } // m²
    var activeStretchField by remember(tool) { mutableIntStateOf(0) } // 0 = length, 1 = width
    var stretchLengthStr by remember(tool) { mutableStateOf("10") }
    var stretchWidthStr by remember(tool) { mutableStateOf("5") }
    var areaPickerTarget by remember { mutableStateOf<AreaPickerTarget?>(null) }

    val unitA = units[unitIndexA]
    val unitB = units[unitIndexB]
    val activeUnit = if (activeSlot == 0) unitA else unitB
    val inputVal = inputStr.toDoubleOrNull() ?: 0.0

    val valueA = if (activeSlot == 0) inputStr else UnitCatalog.convert(inputVal, activeUnit, unitA)
    val valueB = if (activeSlot == 1) inputStr else UnitCatalog.convert(inputVal, activeUnit, unitB)

    fun appendDigit(current: String, d: String): String = when {
        d == "." -> if (current.contains('.')) current else "$current."
        current == "0" -> d
        current == "-0" -> "-$d"
        else -> "$current$d"
    }

    fun dropLastDigit(current: String): String =
        if (current.length > 1 && current != "-0") {
            val dropped = current.dropLast(1)
            if (dropped == "-" || dropped.isEmpty()) "0" else dropped
        } else {
            "0"
        }

    fun onDigit(d: String) {
        if (tool == ConverterTool.AREA && isStretchMode) {
            if (activeStretchField == 0) {
                stretchLengthStr = appendDigit(stretchLengthStr, d)
            } else {
                stretchWidthStr = appendDigit(stretchWidthStr, d)
            }
        } else {
            inputStr = appendDigit(inputStr, d)
        }
    }

    fun onToggleSign() {
        inputStr = if (inputStr.startsWith("-")) inputStr.drop(1) else "-$inputStr"
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        ContextualHeader(
            title = stringResource(tool.titleRes),
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(top = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (tool == ConverterTool.AREA) {
                AreaModeToggleBar(
                    isStretchMode = isStretchMode,
                    onSelectMode = { stretch ->
                        isStretchMode = stretch
                    }
                )
            }

            if (tool == ConverterTool.AREA && isStretchMode) {
                val lenUnit = lengthUnits[stretchLengthUnitIdx]
                val widUnit = lengthUnits[stretchWidthUnitIdx]
                val targetAreaUnit = units[stretchTargetAreaIdx]
                val stretchAreaStr = UnitCatalog.computeStretchArea(
                    length = stretchLengthStr.toDoubleOrNull() ?: 0.0,
                    lengthUnit = lenUnit,
                    width = stretchWidthStr.toDoubleOrNull() ?: 0.0,
                    widthUnit = widUnit,
                    targetAreaUnit = targetAreaUnit
                )

                ConverterUnitRow(
                    unit = lenUnit,
                    value = stretchLengthStr,
                    isActive = activeStretchField == 0,
                    subtitleOverride = stringResource(R.string.area_stretch_length) + " • ${lenUnit.name}",
                    onSelectUnit = { areaPickerTarget = AreaPickerTarget.LengthUnit },
                    onActivateRow = { activeStretchField = 0 }
                )

                ConverterUnitRow(
                    unit = widUnit,
                    value = stretchWidthStr,
                    isActive = activeStretchField == 1,
                    subtitleOverride = stringResource(R.string.area_stretch_width) + " • ${widUnit.name}",
                    onSelectUnit = { areaPickerTarget = AreaPickerTarget.WidthUnit },
                    onActivateRow = { activeStretchField = 1 }
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                        .testTag("area_stretch_result_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { areaPickerTarget = AreaPickerTarget.TargetAreaUnit }
                                .padding(horizontal = 6.dp, vertical = 6.dp)
                                .testTag("btn_stretch_target_unit"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Column {
                                Text(
                                    text = stringResource(R.string.area_stretch_result),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = targetAreaUnit.code,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Icon(
                                        imageVector = Icons.Filled.ArrowDropDown,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.End,
                            modifier = Modifier.weight(1f).padding(start = 12.dp)
                        ) {
                            Text(
                                text = stretchAreaStr,
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("txt_stretch_area_value")
                            )
                            Text(
                                text = targetAreaUnit.name,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                ConverterUnitRow(
                    unit = unitA,
                    value = valueA,
                    isActive = activeSlot == 0,
                    onSelectUnit = { pickerForSlot = 0 },
                    onActivateRow = {
                        if (activeSlot != 0) {
                            inputStr = valueA
                            activeSlot = 0
                        }
                    }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val unitRate = UnitCatalog.convert(1.0, unitA, unitB)
                    Text(
                        text = "1 ${unitA.code} = $unitRate ${unitB.code}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            val prevA = unitIndexA
                            unitIndexA = unitIndexB
                            unitIndexB = prevA
                        },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .testTag("btn_swap_units")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SwapVert,
                            contentDescription = stringResource(R.string.cd_swap_units),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                ConverterUnitRow(
                    unit = unitB,
                    value = valueB,
                    isActive = activeSlot == 1,
                    onSelectUnit = { pickerForSlot = 1 },
                    onActivateRow = {
                        if (activeSlot != 1) {
                            inputStr = valueB
                            activeSlot = 1
                        }
                    }
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }

        NumericKeypadWithTallActions(
            onDigit = ::onDigit,
            onClear = {
                if (tool == ConverterTool.AREA && isStretchMode) {
                    if (activeStretchField == 0) stretchLengthStr = "0" else stretchWidthStr = "0"
                } else {
                    inputStr = "0"
                }
            },
            onBackspace = {
                if (tool == ConverterTool.AREA && isStretchMode) {
                    if (activeStretchField == 0) {
                        stretchLengthStr = dropLastDigit(stretchLengthStr)
                    } else {
                        stretchWidthStr = dropLastDigit(stretchWidthStr)
                    }
                } else {
                    inputStr = dropLastDigit(inputStr)
                }
            },
            hapticsEnabled = hapticsEnabled,
            extraBottomLeftKey = if (tool == ConverterTool.TEMPERATURE) {
                { keyMod ->
                    TactileKeyButton(
                        onClick = ::onToggleSign,
                        hapticsEnabled = hapticsEnabled,
                        modifier = keyMod.testTag("key_toggle_sign")
                    ) {
                        Text(
                            text = "±",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            } else null
        )
    }

    pickerForSlot?.let { slot ->
        UnitPickerSheet(
            units = units,
            selectedIndex = if (slot == 0) unitIndexA else unitIndexB,
            onSelect = { index ->
                if (slot == 0) unitIndexA = index else unitIndexB = index
                pickerForSlot = null
            },
            onDismiss = { pickerForSlot = null }
        )
    }

    areaPickerTarget?.let { target ->
        val pickerList = when (target) {
            AreaPickerTarget.LengthUnit, AreaPickerTarget.WidthUnit -> lengthUnits
            AreaPickerTarget.TargetAreaUnit -> units
        }
        val selectedIdx = when (target) {
            AreaPickerTarget.LengthUnit -> stretchLengthUnitIdx
            AreaPickerTarget.WidthUnit -> stretchWidthUnitIdx
            AreaPickerTarget.TargetAreaUnit -> stretchTargetAreaIdx
        }
        UnitPickerSheet(
            units = pickerList,
            selectedIndex = selectedIdx,
            onSelect = { idx ->
                when (target) {
                    AreaPickerTarget.LengthUnit -> stretchLengthUnitIdx = idx
                    AreaPickerTarget.WidthUnit -> stretchWidthUnitIdx = idx
                    AreaPickerTarget.TargetAreaUnit -> stretchTargetAreaIdx = idx
                }
                areaPickerTarget = null
            },
            onDismiss = { areaPickerTarget = null }
        )
    }
}

@Composable
private fun AreaModeToggleBar(
    isStretchMode: Boolean,
    onSelectMode: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surface)
    ) {
        listOf(
            false to stringResource(R.string.area_mode_units),
            true to stringResource(R.string.area_mode_stretch)
        ).forEach { (stretchOption, label) ->
            val selected = isStretchMode == stretchOption
            Box(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                    .clickable { onSelectMode(stretchOption) }
                    .padding(vertical = 12.dp)
                    .testTag(if (stretchOption) "area_tab_stretch" else "area_tab_units"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UnitPickerSheet(
    units: List<UnitDef>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
        ) {
            itemsIndexed(units) { index, unit ->
                val isSelected = index == selectedIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(index) }
                        .padding(horizontal = 24.dp, vertical = 14.dp)
                        .testTag("unit_option_${unit.code}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = unit.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = unit.code,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConverterUnitRow(
    unit: UnitDef,
    value: String,
    isActive: Boolean,
    onSelectUnit: () -> Unit,
    onActivateRow: () -> Unit,
    subtitleOverride: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onActivateRow)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onSelectUnit)
                .padding(vertical = 8.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = unit.code,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Icon(
                imageVector = Icons.Filled.ArrowDropDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }

        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier.weight(1f).padding(start = 16.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.displayMedium,
                color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitleOverride ?: unit.name,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End
            )
        }
    }
}

@Composable
fun NumeralSystemScreen(
    hapticsEnabled: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bases = remember {
        listOf(
            "DEC" to 10,
            "BIN" to 2,
            "OCT" to 8,
            "HEX" to 16
        )
    }
    var activeIndex by remember { mutableIntStateOf(0) }
    var inputStr by remember { mutableStateOf("42") }
    var showHashPrefix by remember { mutableStateOf(true) }

    val activeRadix = bases[activeIndex].second
    val parsedDecimal = remember(inputStr, activeRadix) {
        NumeralConverter.parseOrNull(inputStr, activeRadix) ?: BigInteger.ZERO
    }

    fun formattedForRadix(radix: Int): String {
        return parsedDecimal.toString(radix).uppercase()
    }

    fun onChar(ch: String) {
        val digitVal = ch.toIntOrNull(16) ?: return
        if (digitVal >= activeRadix) return
        val next = if (inputStr == "0") ch else "$inputStr$ch"
        if (NumeralConverter.parseOrNull(next, activeRadix) != null) {
            inputStr = next
        }
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        ContextualHeader(
            title = stringResource(R.string.converter_numeral),
            onBack = onBack,
            trailingAction = {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (showHashPrefix) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showHashPrefix = !showHashPrefix }
                        .testTag("btn_numeral_hash_toggle")
                ) {
                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "#",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (showHashPrefix) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Tag,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.numeral_hash_subtitle),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            bases.forEachIndexed { idx, (label, radix) ->
                val isActive = idx == activeIndex
                val rawVal = if (isActive) inputStr else formattedForRadix(radix)
                val displayVal = if (showHashPrefix) "#$rawVal" else rawVal
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isActive) MaterialTheme.colorScheme.surfaceContainerLow
                            else MaterialTheme.colorScheme.surface
                        )
                        .clickable {
                            inputStr = formattedForRadix(radix)
                            activeIndex = idx
                        }
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                        .testTag("numeral_row_$label"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (isActive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest
                        ) {
                            Text(
                                text = "#$radix",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = displayVal,
                        style = MonoMediumStyle.copy(
                            fontSize = MaterialTheme.typography.headlineMedium.fontSize,
                            lineHeight = MaterialTheme.typography.headlineMedium.lineHeight
                        ),
                        color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f).padding(start = 12.dp)
                    )
                }
            }
        }

        // Hex + Digit Keypad
        Column(
            modifier = Modifier.padding(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("A", "B", "C", "D", "E", "F").forEach { hex ->
                    val enabled = (hex.toIntOrNull(16) ?: 99) < activeRadix
                    TactileKeyButton(
                        onClick = { onChar(hex) },
                        height = 48.dp,
                        enabled = enabled,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        hapticsEnabled = hapticsEnabled,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = hex,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        )
                    }
                }
            }

            listOf(
                listOf("7", "8", "9", "AC"),
                listOf("4", "5", "6", "DEL"),
                listOf("1", "2", "3", "0")
            ).forEach { row ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { key ->
                        when (key) {
                            "AC" -> TactileKeyButton(
                                onClick = { inputStr = "0" },
                                height = 56.dp,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                hapticsEnabled = hapticsEnabled,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("AC", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                            }
                            "DEL" -> TactileKeyButton(
                                onClick = { inputStr = if (inputStr.length > 1) inputStr.dropLast(1) else "0" },
                                height = 56.dp,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                hapticsEnabled = hapticsEnabled,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("⌫", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                            }
                            else -> {
                                val enabled = (key.toIntOrNull(16) ?: 99) < activeRadix
                                TactileKeyButton(
                                    onClick = { onChar(key) },
                                    height = 56.dp,
                                    enabled = enabled,
                                    hapticsEnabled = hapticsEnabled,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = key,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

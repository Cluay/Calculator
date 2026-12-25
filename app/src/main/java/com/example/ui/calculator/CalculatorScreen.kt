package com.example.ui.calculator

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.ExpressionEvaluator
import com.example.ui.components.TactileKeyButton

@Composable
fun CalculatorScreen(
    uiState: CalculatorUiState,
    hapticsEnabled: Boolean,
    onDigit: (String) -> Unit,
    onOperator: (String) -> Unit,
    onParenthesis: (String) -> Unit,
    onConstant: (String) -> Unit,
    onFunction: (String) -> Unit,
    onClear: () -> Unit,
    onBackspace: () -> Unit,
    onEquals: () -> Unit,
    onToggleFullScientific: () -> Unit,
    onToggleDegree: () -> Unit,
    onToggleSecond: () -> Unit,
    modifier: Modifier = Modifier
) {
    val displayText = if (uiState.justEvaluated) {
        uiState.mainDisplay
    } else {
        ExpressionEvaluator.formatInputString(uiState.mainDisplay)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(bottom = 8.dp),
        verticalArrangement = Arrangement.Bottom
    ) {
        // Expression & Result Display
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(bottom = if (uiState.isScientificFull) 12.dp else 16.dp),
            verticalArrangement = Arrangement.Bottom,
            horizontalAlignment = Alignment.End
        ) {
            val exprText = uiState.expression.ifEmpty {
                if (uiState.previewResult.isNotEmpty()) "= ${uiState.previewResult}" else ""
            }
            Text(
                text = exprText,
                style = if (uiState.isScientificFull) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp)
                    .testTag("calc_expression")
            )

            val scrollState = rememberScrollState()
            val dynamicFontSize = when {
                displayText.length > 14 -> 32.sp
                displayText.length > 10 -> 40.sp
                else -> 48.sp
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollState, reverseScrolling = true),
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    text = displayText,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = dynamicFontSize,
                        lineHeight = (dynamicFontSize.value + 8f).sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    modifier = Modifier.testTag("calc_display")
                )
            }
        }

        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant,
            thickness = 1.dp
        )

        Spacer(modifier = Modifier.height(if (uiState.isScientificFull) 8.dp else 12.dp))

        if (uiState.isScientificFull) {
            ScientificKeypadGrid(
                uiState = uiState,
                hapticsEnabled = hapticsEnabled,
                onDigit = onDigit,
                onOperator = onOperator,
                onParenthesis = onParenthesis,
                onConstant = onConstant,
                onFunction = onFunction,
                onClear = onClear,
                onBackspace = onBackspace,
                onEquals = onEquals,
                onToggleStandard = onToggleFullScientific,
                onToggleDegree = onToggleDegree,
                onToggleSecond = onToggleSecond
            )
        } else {
            StandardKeypadGrid(
                hapticsEnabled = hapticsEnabled,
                onDigit = onDigit,
                onOperator = onOperator,
                onClear = onClear,
                onBackspace = onBackspace,
                onEquals = onEquals,
                onToggleScientific = onToggleFullScientific
            )
        }
    }
}

@Composable
private fun StandardKeypadGrid(
    hapticsEnabled: Boolean,
    onDigit: (String) -> Unit,
    onOperator: (String) -> Unit,
    onClear: () -> Unit,
    onBackspace: () -> Unit,
    onEquals: () -> Unit,
    onToggleScientific: () -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val digitColor = MaterialTheme.colorScheme.onSurface

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Row 1: AC, Backspace, %, ÷
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TactileKeyButton(
                onClick = onClear,
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier.weight(1f).testTag("btn_ac")
            ) {
                Text(
                    text = stringResource(R.string.calc_all_clear),
                    style = MaterialTheme.typography.headlineMedium,
                    color = primaryColor
                )
            }
            TactileKeyButton(
                onClick = onBackspace,
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier.weight(1f).testTag("btn_backspace")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Backspace,
                    contentDescription = stringResource(R.string.cd_backspace),
                    tint = primaryColor,
                    modifier = Modifier.size(24.dp)
                )
            }
            TactileKeyButton(
                onClick = { onOperator("%") },
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier.weight(1f).testTag("btn_percent")
            ) {
                Text("%", style = MaterialTheme.typography.headlineMedium, color = primaryColor)
            }
            TactileKeyButton(
                onClick = { onOperator("÷") },
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier.weight(1f).testTag("btn_divide")
            ) {
                Text("÷", style = MaterialTheme.typography.headlineLarge, color = primaryColor)
            }
        }

        // Row 2: 7, 8, 9, ×
        StandardDigitOperatorRow(listOf("7", "8", "9"), "×", primaryColor, digitColor, hapticsEnabled, onDigit, onOperator)

        // Row 3: 4, 5, 6, −
        StandardDigitOperatorRow(listOf("4", "5", "6"), "−", primaryColor, digitColor, hapticsEnabled, onDigit, onOperator)

        // Row 4: 1, 2, 3, +
        StandardDigitOperatorRow(listOf("1", "2", "3"), "+", primaryColor, digitColor, hapticsEnabled, onDigit, onOperator)

        // Row 5: Sync, 0, ., =
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TactileKeyButton(
                onClick = onToggleScientific,
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier.weight(1f).testTag("btn_sci_toggle")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Sync,
                    contentDescription = stringResource(R.string.cd_switch_scientific),
                    tint = primaryColor,
                    modifier = Modifier.size(24.dp)
                )
            }
            TactileKeyButton(
                onClick = { onDigit("0") },
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier.weight(1f).testTag("btn_0")
            ) {
                Text("0", style = MaterialTheme.typography.headlineLarge, color = digitColor)
            }
            TactileKeyButton(
                onClick = { onDigit(".") },
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier.weight(1f).testTag("btn_decimal")
            ) {
                Text(".", style = MaterialTheme.typography.headlineLarge, color = digitColor)
            }
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                TactileKeyButton(
                    onClick = onEquals,
                    height = 64.dp,
                    containerColor = primaryColor,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    hapticsEnabled = hapticsEnabled,
                    shape = RoundedCornerShape(percent = 50),
                    modifier = Modifier.size(64.dp).testTag("btn_equals")
                ) {
                    Text(
                        text = "=",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun StandardDigitOperatorRow(
    digits: List<String>,
    op: String,
    primaryColor: Color,
    digitColor: Color,
    hapticsEnabled: Boolean,
    onDigit: (String) -> Unit,
    onOperator: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        digits.forEach { d ->
            TactileKeyButton(
                onClick = { onDigit(d) },
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier.weight(1f).testTag("btn_$d")
            ) {
                Text(d, style = MaterialTheme.typography.headlineLarge, color = digitColor)
            }
        }
        TactileKeyButton(
            onClick = { onOperator(op) },
            hapticsEnabled = hapticsEnabled,
            modifier = Modifier.weight(1f).testTag("btn_op_$op")
        ) {
            Text(op, style = MaterialTheme.typography.headlineLarge, color = primaryColor)
        }
    }
}

@Composable
private fun ScientificKeypadGrid(
    uiState: CalculatorUiState,
    hapticsEnabled: Boolean,
    onDigit: (String) -> Unit,
    onOperator: (String) -> Unit,
    onParenthesis: (String) -> Unit,
    onConstant: (String) -> Unit,
    onFunction: (String) -> Unit,
    onClear: () -> Unit,
    onBackspace: () -> Unit,
    onEquals: () -> Unit,
    onToggleStandard: () -> Unit,
    onToggleDegree: () -> Unit,
    onToggleSecond: () -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryText = MaterialTheme.colorScheme.onSurfaceVariant
    val digitColor = MaterialTheme.colorScheme.onSurface
    val rowHeight = 48.dp
    val bottomRowHeight = 56.dp

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        // Row 1: 2nd, deg/rad, sin/asin, cos/acos, tan/atan
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            SciTextKey(
                label = "2nd",
                color = if (uiState.isSecondMode) primaryColor else secondaryText,
                fontWeight = if (uiState.isSecondMode) FontWeight.SemiBold else FontWeight.Medium,
                height = rowHeight,
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier.weight(1f).testTag("btn_2nd"),
                onClick = onToggleSecond
            )
            SciTextKey(
                label = if (uiState.isDegreeMode) "deg" else "rad",
                color = secondaryText,
                height = rowHeight,
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier.weight(1f).testTag("btn_deg"),
                onClick = onToggleDegree
            )
            SciTextKey(
                label = if (uiState.isSecondMode) "sin⁻¹" else "sin",
                color = secondaryText,
                height = rowHeight,
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier.weight(1f),
                onClick = { onFunction(if (uiState.isSecondMode) "asin" else "sin") }
            )
            SciTextKey(
                label = if (uiState.isSecondMode) "cos⁻¹" else "cos",
                color = secondaryText,
                height = rowHeight,
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier.weight(1f),
                onClick = { onFunction(if (uiState.isSecondMode) "acos" else "cos") }
            )
            SciTextKey(
                label = if (uiState.isSecondMode) "tan⁻¹" else "tan",
                color = secondaryText,
                height = rowHeight,
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier.weight(1f),
                onClick = { onFunction(if (uiState.isSecondMode) "atan" else "tan") }
            )
        }

        // Row 2: x^y, lg, ln, (, )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            SciTextKey("xʸ", secondaryText, rowHeight, hapticsEnabled, Modifier.weight(1f)) { onOperator("^") }
            SciTextKey(
                label = if (uiState.isSecondMode) "10ˣ" else "lg",
                color = secondaryText,
                height = rowHeight,
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier.weight(1f),
                onClick = { onFunction(if (uiState.isSecondMode) "10^" else "lg") }
            )
            SciTextKey(
                label = if (uiState.isSecondMode) "eˣ" else "ln",
                color = secondaryText,
                height = rowHeight,
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier.weight(1f),
                onClick = { onFunction(if (uiState.isSecondMode) "e^" else "ln") }
            )
            SciTextKey("(", secondaryText, rowHeight, hapticsEnabled, Modifier.weight(1f)) { onParenthesis("(") }
            SciTextKey(")", secondaryText, rowHeight, hapticsEnabled, Modifier.weight(1f)) { onParenthesis(")") }
        }

        // Row 3: √ (or x²), AC, Backspace, %, ÷
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            SciTextKey(
                label = if (uiState.isSecondMode) "x²" else "√",
                color = if (uiState.isSecondMode) secondaryText else primaryColor,
                height = rowHeight,
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier.weight(1f).testTag("btn_sci_sqrt"),
                onClick = { onFunction(if (uiState.isSecondMode) "sq" else "sqrt") }
            )
            TactileKeyButton(
                onClick = onClear,
                height = rowHeight,
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier.weight(1f).testTag("btn_sci_ac")
            ) {
                Text(stringResource(R.string.calc_all_clear), style = MaterialTheme.typography.titleLarge, color = primaryColor)
            }
            TactileKeyButton(
                onClick = onBackspace,
                height = rowHeight,
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier.weight(1f).testTag("btn_sci_backspace")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Backspace,
                    contentDescription = stringResource(R.string.cd_backspace),
                    tint = primaryColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            TactileKeyButton(
                onClick = { onOperator("%") },
                height = rowHeight,
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier.weight(1f)
            ) {
                Text("%", style = MaterialTheme.typography.titleLarge, color = primaryColor)
            }
            TactileKeyButton(
                onClick = { onOperator("÷") },
                height = rowHeight,
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier.weight(1f)
            ) {
                Text("÷", style = MaterialTheme.typography.headlineMedium, color = primaryColor)
            }
        }

        // Row 4: x!, 7, 8, 9, ×
        SciDigitRow("x!", listOf("7", "8", "9"), "×", rowHeight, secondaryText, digitColor, primaryColor, hapticsEnabled, { onFunction("fact") }, onDigit, onOperator)

        // Row 5: 1/x, 4, 5, 6, −
        SciDigitRow("1/x", listOf("4", "5", "6"), "−", rowHeight, secondaryText, digitColor, primaryColor, hapticsEnabled, { onFunction("inv") }, onDigit, onOperator)

        // Row 6: π, 1, 2, 3, +
        SciDigitRow("π", listOf("1", "2", "3"), "+", rowHeight, secondaryText, digitColor, primaryColor, hapticsEnabled, { onConstant("π") }, onDigit, onOperator)

        // Row 7: sync, e, 0, ., =
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TactileKeyButton(
                onClick = onToggleStandard,
                height = bottomRowHeight,
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier.weight(1f).testTag("btn_std_toggle")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Sync,
                    contentDescription = stringResource(R.string.cd_switch_standard),
                    tint = primaryColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            TactileKeyButton(
                onClick = { onConstant("e") },
                height = bottomRowHeight,
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier.weight(1f)
            ) {
                Text("e", style = MaterialTheme.typography.headlineMedium, color = digitColor)
            }
            TactileKeyButton(
                onClick = { onDigit("0") },
                height = bottomRowHeight,
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier.weight(1f)
            ) {
                Text("0", style = MaterialTheme.typography.headlineLarge, color = digitColor)
            }
            TactileKeyButton(
                onClick = { onDigit(".") },
                height = bottomRowHeight,
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier.weight(1f)
            ) {
                Text(".", style = MaterialTheme.typography.headlineLarge, color = digitColor)
            }
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                TactileKeyButton(
                    onClick = onEquals,
                    height = bottomRowHeight,
                    containerColor = primaryColor,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.size(bottomRowHeight).testTag("btn_sci_equals")
                ) {
                    Text("=", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onPrimary)
                }
            }
        }
    }
}

@Composable
private fun SciTextKey(
    label: String,
    color: Color,
    height: Dp,
    hapticsEnabled: Boolean,
    modifier: Modifier = Modifier,
    fontWeight: FontWeight = FontWeight.Medium,
    onClick: () -> Unit
) {
    TactileKeyButton(
        onClick = onClick,
        height = height,
        hapticsEnabled = hapticsEnabled,
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = fontWeight),
            color = color
        )
    }
}

@Composable
private fun SciDigitRow(
    leftFnLabel: String,
    digits: List<String>,
    op: String,
    height: Dp,
    secondaryText: Color,
    digitColor: Color,
    primaryColor: Color,
    hapticsEnabled: Boolean,
    onLeftFn: () -> Unit,
    onDigit: (String) -> Unit,
    onOperator: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        SciTextKey(leftFnLabel, secondaryText, height, hapticsEnabled, Modifier.weight(1f), onClick = onLeftFn)
        digits.forEach { d ->
            TactileKeyButton(
                onClick = { onDigit(d) },
                height = height,
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier.weight(1f)
            ) {
                Text(d, style = MaterialTheme.typography.headlineLarge, color = digitColor)
            }
        }
        TactileKeyButton(
            onClick = { onOperator(op) },
            height = height,
            hapticsEnabled = hapticsEnabled,
            modifier = Modifier.weight(1f)
        ) {
            Text(op, style = MaterialTheme.typography.headlineMedium, color = primaryColor)
        }
    }
}

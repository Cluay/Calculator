package com.example.ui.calculator

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.ExpressionEvaluator
import com.example.ui.components.TactileKeyButton
import kotlin.math.roundToInt

/**
 * Interactive, draggable floating mini calculator window displayed inside the app
 * when the user taps the top-left Minimize button. Preserves exact CalculatorViewModel
 * state and provides a one-tap Float-Over-Apps (Android PiP) action as well as Maximize.
 */
@Composable
fun MiniFloatingCalculatorWindow(
    uiState: CalculatorUiState,
    onDigit: (String) -> Unit,
    onOperator: (String) -> Unit,
    onClear: () -> Unit,
    onBackspace: () -> Unit,
    onEquals: () -> Unit,
    onMaximize: () -> Unit,
    onEnterPip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        val cardWidthDp = minOf(maxWidth - 8.dp, 286.dp)
        val estimatedCardHeightDp = 392.dp
        val maxOffsetX = with(density) { (maxWidth - cardWidthDp).coerceAtLeast(0.dp).toPx() }
        val maxOffsetY = with(density) { (maxHeight - estimatedCardHeightDp).coerceAtLeast(0.dp).toPx() }

        var offsetX by remember(maxOffsetX) { mutableFloatStateOf(maxOffsetX * 0.5f) }
        var offsetY by remember(maxOffsetY) { mutableFloatStateOf(maxOffsetY * 0.85f) }

        val displayText = if (uiState.justEvaluated) {
            uiState.mainDisplay
        } else {
            ExpressionEvaluator.formatInputString(uiState.mainDisplay)
        }
        val exprText = uiState.expression.ifEmpty {
            if (uiState.previewResult.isNotEmpty()) "= ${uiState.previewResult}" else ""
        }

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = offsetX.coerceIn(0f, maxOffsetX).roundToInt(),
                        y = offsetY.coerceIn(0f, maxOffsetY).roundToInt()
                    )
                }
                .width(cardWidthDp)
                .shadow(
                    elevation = 16.dp,
                    shape = RoundedCornerShape(24.dp),
                    ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                    spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                )
                .border(
                    width = 1.5.dp,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(24.dp)
                )
                .testTag("mini_floating_calculator")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Draggable Header Bar: [Drag Pill + Title] | [PiP] [Maximize] [Close]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                        .pointerInput(maxOffsetX, maxOffsetY) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                offsetX = (offsetX + dragAmount.x).coerceIn(0f, maxOffsetX)
                                offsetY = (offsetY + dragAmount.y).coerceIn(0f, maxOffsetY)
                            }
                        }
                        .padding(start = 14.dp, end = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 22.dp, height = 4.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.65f))
                        )
                        Text(
                            text = stringResource(R.string.mini_calc_title),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onEnterPip,
                            modifier = Modifier.testTag("btn_mini_pip")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PictureInPictureAlt,
                                contentDescription = stringResource(R.string.cd_float_over_apps),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        IconButton(
                            onClick = onMaximize,
                            modifier = Modifier.testTag("btn_mini_maximize")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.OpenInFull,
                                contentDescription = stringResource(R.string.cd_maximize_calculator),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = onMaximize,
                            modifier = Modifier.testTag("btn_mini_close")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.cd_close_mini_calculator),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                // Compact Expression & Live Result Display
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = exprText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState(), reverseScrolling = true),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            text = displayText,
                            fontSize = if (displayText.length > 10) 24.sp else 30.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            modifier = Modifier.testTag("mini_calc_display")
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Working Compact 4x5 Keypad
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val primary = MaterialTheme.colorScheme.primary
                    val onSurface = MaterialTheme.colorScheme.onSurface
                    val keyHeight = 48.dp

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MiniKey("AC", primary, keyHeight, Modifier.weight(1f), onClear)
                        TactileKeyButton(
                            onClick = onBackspace,
                            height = keyHeight,
                            hapticsEnabled = false,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Backspace,
                                contentDescription = stringResource(R.string.cd_backspace),
                                tint = primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        MiniKey("%", primary, keyHeight, Modifier.weight(1f)) { onOperator("%") }
                        MiniKey("÷", primary, keyHeight, Modifier.weight(1f)) { onOperator("÷") }
                    }

                    MiniDigitRow(listOf("7", "8", "9"), "×", onSurface, primary, keyHeight, onDigit, onOperator)
                    MiniDigitRow(listOf("4", "5", "6"), "−", onSurface, primary, keyHeight, onDigit, onOperator)
                    MiniDigitRow(listOf("1", "2", "3"), "+", onSurface, primary, keyHeight, onDigit, onOperator)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TactileKeyButton(
                            onClick = onMaximize,
                            height = keyHeight,
                            hapticsEnabled = false,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.OpenInFull,
                                contentDescription = stringResource(R.string.cd_maximize_calculator),
                                tint = primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        MiniKey("0", onSurface, keyHeight, Modifier.weight(1f)) { onDigit("0") }
                        MiniKey(".", onSurface, keyHeight, Modifier.weight(1f)) { onDigit(".") }
                        TactileKeyButton(
                            onClick = onEquals,
                            height = keyHeight,
                            containerColor = primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            hapticsEnabled = false,
                            shape = RoundedCornerShape(percent = 50),
                            modifier = Modifier.weight(1f).testTag("mini_btn_equals")
                        ) {
                            Text(
                                text = "=",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniDigitRow(
    digits: List<String>,
    operator: String,
    digitColor: androidx.compose.ui.graphics.Color,
    opColor: androidx.compose.ui.graphics.Color,
    keyHeight: androidx.compose.ui.unit.Dp,
    onDigit: (String) -> Unit,
    onOperator: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        digits.forEach { d ->
            MiniKey(d, digitColor, keyHeight, Modifier.weight(1f)) { onDigit(d) }
        }
        MiniKey(operator, opColor, keyHeight, Modifier.weight(1f)) { onOperator(operator) }
    }
}

@Composable
private fun MiniKey(
    label: String,
    color: androidx.compose.ui.graphics.Color,
    height: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    TactileKeyButton(
        onClick = onClick,
        height = height,
        hapticsEnabled = false,
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
            color = color
        )
    }
}

/**
 * Clean, high-contrast readout rendered when Android enters native Picture-in-Picture
 * mode so the live calculator value stays visible over other apps on the phone.
 */
@Composable
fun PipCalculatorView(
    uiState: CalculatorUiState,
    modifier: Modifier = Modifier
) {
    val displayText = if (uiState.justEvaluated) {
        uiState.mainDisplay
    } else {
        ExpressionEvaluator.formatInputString(uiState.mainDisplay)
    }
    val exprText = uiState.expression.ifEmpty {
        if (uiState.previewResult.isNotEmpty()) "= ${uiState.previewResult}" else ""
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .border(2.dp, MaterialTheme.colorScheme.primary)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.mini_pip_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.End
            ) {
                if (exprText.isNotEmpty()) {
                    Text(
                        text = exprText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = displayText,
                    fontSize = if (displayText.length > 9) 24.sp else 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End
                )
            }
        }
    }
}

package com.example.ui.converters

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material.icons.outlined.Scale
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R

private sealed interface ToolIconSpec {
    data class Vector(val imageVector: ImageVector) : ToolIconSpec
    data class Drawable(@DrawableRes val resId: Int) : ToolIconSpec
}

private data class ConverterGridItem(
    val tool: ConverterTool,
    val iconSpec: ToolIconSpec
)

private val converterGridItems = listOf(
    ConverterGridItem(ConverterTool.AGE, ToolIconSpec.Drawable(R.drawable.ic_conv_age_2candles)),
    ConverterGridItem(ConverterTool.AREA, ToolIconSpec.Drawable(R.drawable.ic_conv_area_mi)),
    ConverterGridItem(ConverterTool.BMI, ToolIconSpec.Vector(Icons.Outlined.MonitorWeight)),
    ConverterGridItem(ConverterTool.DATA, ToolIconSpec.Drawable(R.drawable.ic_conv_data_mi)),
    ConverterGridItem(ConverterTool.DATE, ToolIconSpec.Drawable(R.drawable.ic_conv_date_mi)),
    ConverterGridItem(ConverterTool.DISCOUNT, ToolIconSpec.Vector(Icons.Outlined.Sell)),
    ConverterGridItem(ConverterTool.LENGTH, ToolIconSpec.Vector(Icons.Outlined.Straighten)),
    ConverterGridItem(ConverterTool.MASS, ToolIconSpec.Vector(Icons.Outlined.Scale)),
    ConverterGridItem(ConverterTool.NUMERAL, ToolIconSpec.Drawable(R.drawable.ic_conv_numeral_mi)),
    ConverterGridItem(ConverterTool.SPEED, ToolIconSpec.Vector(Icons.Outlined.Speed)),
    ConverterGridItem(ConverterTool.TEMPERATURE, ToolIconSpec.Vector(Icons.Outlined.Thermostat)),
    ConverterGridItem(ConverterTool.TIME, ToolIconSpec.Drawable(R.drawable.ic_conv_time_3oclock)),
    ConverterGridItem(ConverterTool.VOLUME, ToolIconSpec.Drawable(R.drawable.ic_conv_volume_mi))
)

private val converterGridRows = converterGridItems.chunked(3)

@Composable
fun ConvertersHubScreen(
    onSelectConverter: (ConverterTool) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        converterGridRows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowItems.forEach { item ->
                    val label = stringResource(item.tool.titleRes)
                    val painter = when (val spec = item.iconSpec) {
                        is ToolIconSpec.Vector -> rememberVectorPainter(spec.imageVector)
                        is ToolIconSpec.Drawable -> painterResource(spec.resId)
                    }
                    HubToolTile(
                        painter = painter,
                        label = label,
                        testTag = "converter_tile_${item.tool.routeId}",
                        onClick = { onSelectConverter(item.tool) },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(3 - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun HubToolTile(
    icon: ImageVector,
    label: String,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    HubToolTile(
        painter = rememberVectorPainter(icon),
        label = label,
        testTag = testTag,
        onClick = onClick,
        modifier = modifier
    )
}

@Composable
fun HubToolTile(
    painter: Painter,
    label: String,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick
            )
            .padding(vertical = 16.dp, horizontal = 4.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            painter = painter,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(30.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

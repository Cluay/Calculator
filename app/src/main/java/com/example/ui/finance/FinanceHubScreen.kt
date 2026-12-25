package com.example.ui.finance

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.RequestQuote
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.converters.HubToolTile

enum class FinanceTool(
    val routeId: String,
    @StringRes val titleRes: Int
) {
    CURRENCY("currency", R.string.finance_currency),
    GST("gst", R.string.finance_gst),
    INVESTMENT("investment", R.string.finance_investment),
    LOAN("loan", R.string.finance_loan),
    CAGR("cagr", R.string.finance_cagr)
}

private data class FinanceGridItem(
    val tool: FinanceTool,
    val icon: ImageVector
)

private val financeGridItems = listOf(
    FinanceGridItem(FinanceTool.CAGR, Icons.Outlined.QueryStats),
    FinanceGridItem(FinanceTool.CURRENCY, Icons.Outlined.CurrencyExchange),
    FinanceGridItem(FinanceTool.GST, Icons.Outlined.ReceiptLong),
    FinanceGridItem(FinanceTool.INVESTMENT, Icons.AutoMirrored.Outlined.TrendingUp),
    FinanceGridItem(FinanceTool.LOAN, Icons.Outlined.RequestQuote)
)

private val financeGridRows = financeGridItems.chunked(3)

@Composable
fun FinanceHubScreen(
    onSelectTool: (FinanceTool) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        financeGridRows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowItems.forEach { item ->
                    val label = stringResource(item.tool.titleRes)
                    HubToolTile(
                        icon = item.icon,
                        label = label,
                        testTag = "finance_tile_${item.tool.routeId}",
                        onClick = { onSelectTool(item.tool) },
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

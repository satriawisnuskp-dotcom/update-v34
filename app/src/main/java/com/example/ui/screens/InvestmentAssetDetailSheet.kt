package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.CandlestickChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PriceChange
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.InvestmentAsset
import com.example.data.model.InvestmentAssetType
import com.example.data.model.Transaction
import com.example.ui.components.FullScreenModalContainer
import com.example.ui.components.TradingViewChartMode
import com.example.ui.components.TradingViewWebView
import com.example.ui.components.fullScreenBottomSafePadding
import com.example.ui.components.fullScreenTopSafePadding
import com.example.ui.theme.AccentBlue
import com.example.ui.theme.AppThemeState
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkCardBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.ExpenseRedSoft
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.IncomeGreenSoft
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSubtle
import com.example.ui.theme.TextWhite
import com.example.ui.theme.contrastingContentColor
import com.example.util.CurrencyHelper
import com.example.util.ThousandsSeparatorVisualTransformation
import com.example.util.TradingViewHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

@Composable
fun InvestmentAssetDetailSheet(
    asset: InvestmentAsset,
    isBalanceHidden: Boolean,
    onBack: () -> Unit,
    onUpdateCurrentPrice: (Double) -> Unit,
    onEditAsset: () -> Unit,
    onDeleteAsset: () -> Unit,
    onRefreshLivePrice: (() -> Unit)? = null,
    isRefreshingLivePrice: Boolean = false,
    relatedTransactions: List<Transaction> = emptyList()
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val isDarkTheme = AppThemeState.isDarkMode
    var showUpdatePriceDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showFullscreenChart by remember { mutableStateOf(false) }
    var chartMode by remember { mutableStateOf(TradingViewChartMode.CANDLESTICK) }

    val pnlColor = if (asset.isProfit) IncomeGreen else ExpenseRed
    val pnlBg = if (asset.isProfit) IncomeGreenSoft else ExpenseRedSoft
    val pnlSign = if (asset.unrealizedProfitLoss >= 0.0) "+" else ""
    val formattedDate = remember(asset.purchaseDate) {
        SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("id-ID")).format(Date(asset.purchaseDate))
    }
    val formattedUpdatedAt = remember(asset.updatedAt) {
        SimpleDateFormat("dd MMM yyyy HH:mm", Locale.forLanguageTag("id-ID")).format(Date(asset.updatedAt))
    }

    val quantityDisplay = when {
        asset.isStock && asset.shareMultiplier >= 100.0 -> {
            val lotText = if (asset.quantity % 1.0 == 0.0) asset.quantity.toLong().toString() else String.format(Locale.US, "%.2f", asset.quantity)
            "$lotText Lot (${asset.totalUnitsOrShares.roundToLong()} lbr)"
        }
        asset.assetType == InvestmentAssetType.EMAS -> {
            val gText = if (asset.quantity % 1.0 == 0.0) asset.quantity.toLong().toString() else String.format(Locale.US, "%.3f", asset.quantity)
            "$gText gram"
        }
        else -> {
            val unitText = if (asset.quantity % 1.0 == 0.0) asset.quantity.toLong().toString() else String.format(Locale.US, "%.2f", asset.quantity)
            "$unitText ${asset.effectiveUnitLabel}"
        }
    }

    val tvSymbol = asset.tradingViewSymbol

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("screen_investment_asset_detail"),
        color = DarkBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("btn_back_investment_detail")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = TextWhite)
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = asset.name,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (tvSymbol.isNotBlank()) {
                                Text(text = tvSymbol, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = AccentBlue)
                                Text("•", fontSize = 11.sp, color = TextMuted)
                            }
                            Text(
                                text = asset.effectivePlatformName,
                                fontSize = 11.5.sp,
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onEditAsset, modifier = Modifier.testTag("btn_edit_investment_detail")) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Aset Investasi", tint = TextWhite)
                    }
                    IconButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.testTag("btn_delete_investment_detail")) {
                        Icon(Icons.Default.Delete, contentDescription = "Hapus Aset Investasi", tint = ExpenseRed)
                    }
                }
            }

            // Scrollable Body
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Hero Summary Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    border = BorderStroke(1.dp, DarkCardBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(shape = RoundedCornerShape(8.dp), color = AccentBlue.copy(alpha = 0.18f)) {
                                Text(
                                    text = asset.assetType.displayName,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AccentBlue,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = DarkSurfaceElevated,
                                border = BorderStroke(1.dp, DarkCardBorder)
                            ) {
                                Text(
                                    text = asset.effectivePlatformName,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextWhite,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text("Total Nilai Saat Ini", fontSize = 12.sp, color = TextMuted)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isBalanceHidden) "Rp ••••••••" else CurrencyHelper.formatRupiah(asset.currentValue),
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextWhite,
                            modifier = Modifier.testTag("detail_current_value")
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = pnlBg,
                            border = BorderStroke(1.dp, pnlColor.copy(alpha = 0.4f))
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (asset.isProfit) Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingDown,
                                    contentDescription = null,
                                    tint = pnlColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isBalanceHidden) {
                                        "Unrealized P/L: •••••• (${String.format(Locale.US, "%+.2f", asset.unrealizedProfitLossPercent)}%)"
                                    } else {
                                        "$pnlSign${CurrencyHelper.formatRupiah(asset.unrealizedProfitLoss)} (${String.format(Locale.US, "%+.2f", asset.unrealizedProfitLossPercent)}%)"
                                    },
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = pnlColor
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = DarkCardBorder.copy(alpha = 0.6f))
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            DetailMetricBox(
                                label = "Modal Diinvestasikan",
                                value = if (isBalanceHidden) "Rp ••••••" else CurrencyHelper.formatRupiah(asset.investedCapital),
                                modifier = Modifier.weight(1f)
                            )
                            DetailMetricBox(
                                label = "Jumlah Kepemilikan",
                                value = quantityDisplay,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            DetailMetricBox(
                                label = if (asset.isStock) "Harga Beli Avg / Lbr" else "Harga Beli Avg / ${asset.effectiveUnitLabel}",
                                value = if (isBalanceHidden) "Rp ••••" else CurrencyHelper.formatRupiah(asset.averageBuyPrice),
                                modifier = Modifier.weight(1f)
                            )
                            DetailMetricBox(
                                label = if (asset.isStock) "Harga Terkini / Lbr" else "NAB / Harga Terkini",
                                value = if (isBalanceHidden) "Rp ••••" else CurrencyHelper.formatRupiah(asset.currentPrice),
                                valueColor = pnlColor,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(text = "Dibeli: $formattedDate  •  Diperbarui: $formattedUpdatedAt", fontSize = 11.sp, color = TextSubtle)
                        Spacer(modifier = Modifier.height(14.dp))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { showUpdatePriceDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AccentBlue,
                                    contentColor = contrastingContentColor(AccentBlue)
                                ),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .height(48.dp)
                                    .testTag("btn_open_update_price_dialog")
                            ) {
                                Icon(Icons.Default.PriceChange, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Update Harga Terkini", fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                            }

                            if (onRefreshLivePrice != null) {
                                OutlinedButton(
                                    onClick = onRefreshLivePrice,
                                    enabled = !isRefreshingLivePrice,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, IncomeGreen.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("btn_sync_live_asset_price")
                                ) {
                                    if (isRefreshingLivePrice) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = IncomeGreen)
                                    } else {
                                        Icon(Icons.Default.Refresh, contentDescription = "Sinkron Harga Live", tint = IncomeGreen, modifier = Modifier.size(16.dp))
                                    }
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(if (isRefreshingLivePrice) "Sync..." else "Live Server", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = IncomeGreen)
                                }
                            }
                        }
                    }
                }

                // Instrument-Specific Metadata Card (Reksa Dana MI, Emas Merek, Deposito Tenor/Bunga, Catatan Onchain)
                if (asset.investmentManager.isNotBlank() || asset.externalProductId.isNotBlank() ||
                    asset.interestRate > 0.0 || asset.maturityDate > 0L || asset.notes.isNotBlank()
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = DarkSurface),
                        border = BorderStroke(1.dp, DarkCardBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Info, contentDescription = null, tint = AccentBlue, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Informasi Instrumen", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = TextWhite)
                            }
                            if (asset.investmentManager.isNotBlank()) {
                                val lbl = if (asset.assetType == InvestmentAssetType.EMAS) "Merek / Penyedia" else "Manajer Investasi"
                                InfoMetaRow(lbl, asset.investmentManager)
                            }
                            if (asset.externalProductId.isNotBlank()) {
                                InfoMetaRow("Kode / ID Produk", asset.externalProductId)
                            }
                            if (asset.interestRate > 0.0) {
                                InfoMetaRow("Bunga / Kupon", "${asset.interestRate}% p.a.")
                            }
                            if (asset.maturityDate > 0L) {
                                val matStr = SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("id-ID")).format(Date(asset.maturityDate))
                                InfoMetaRow("Tanggal Jatuh Tempo", matStr)
                            }
                            if (asset.notes.isNotBlank()) {
                                InfoMetaRow("Catatan", asset.notes)
                            }
                        }
                    }
                }

                // Related Transactions History
                if (relatedTransactions.isNotEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = DarkSurface),
                        border = BorderStroke(1.dp, DarkCardBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Riwayat Pembelian Terkait", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = TextWhite)
                            relatedTransactions.forEach { tx ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tx.title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextWhite)
                                        Text("${tx.dayOfMonth}/${tx.monthIndex}/${tx.year} · ${tx.accountName}", fontSize = 10.5.sp, color = TextMuted)
                                    }
                                    Text(
                                        text = if (isBalanceHidden) "Rp ••••" else CurrencyHelper.formatRupiah(tx.amount),
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AccentBlue
                                    )
                                }
                            }
                        }
                    }
                }

                // Live TradingView Charts for Saham (IDX/US/MY/PH), Crypto, & Gold
                if (tvSymbol.isNotBlank() && (asset.assetType == InvestmentAssetType.SAHAM ||
                        asset.assetType == InvestmentAssetType.CRYPTO ||
                        asset.assetType == InvestmentAssetType.EMAS)
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = DarkSurface),
                        border = BorderStroke(1.dp, DarkCardBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Ringkasan Pasar Live · $tvSymbol",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextWhite
                                    )
                                    Text("TradingView Mini Symbol Overview", fontSize = 11.sp, color = TextMuted)
                                }
                                IconButton(
                                    onClick = {
                                        try {
                                            val url = TradingViewHelper.getExternalTradingViewUrl(tvSymbol)
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                            context.startActivity(intent)
                                        } catch (_: Exception) {
                                            Toast.makeText(context, "Tidak dapat membuka peramban web", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Buka di TradingView", tint = TextMuted)
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            TradingViewWebView(
                                symbol = tvSymbol,
                                mode = TradingViewChartMode.OVERVIEW,
                                isDarkTheme = isDarkTheme,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(190.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(1.dp, DarkCardBorder, RoundedCornerShape(12.dp))
                                    .testTag("tradingview_mini_overview_webview")
                            )
                        }
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = DarkSurface),
                        border = BorderStroke(1.dp, DarkCardBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Grafik Teknikal Real-Time · $tvSymbol",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextWhite
                                    )
                                    Text("TradingView Advanced Real-Time Chart", fontSize = 11.sp, color = TextMuted)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(shape = RoundedCornerShape(10.dp), color = DarkSurfaceElevated, border = BorderStroke(0.5.dp, DarkCardBorder)) {
                                        Row(modifier = Modifier.padding(2.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (chartMode == TradingViewChartMode.CANDLESTICK) AccentBlue else Color.Transparent)
                                                    .clickable { chartMode = TradingViewChartMode.CANDLESTICK }
                                                    .padding(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.CandlestickChart,
                                                    contentDescription = "Mode Candlestick",
                                                    tint = if (chartMode == TradingViewChartMode.CANDLESTICK) Color.White else TextMuted,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (chartMode == TradingViewChartMode.OVERVIEW) AccentBlue else Color.Transparent)
                                                    .clickable { chartMode = TradingViewChartMode.OVERVIEW }
                                                    .padding(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.ShowChart,
                                                    contentDescription = "Mode Area Overview",
                                                    tint = if (chartMode == TradingViewChartMode.OVERVIEW) Color.White else TextMuted,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                    IconButton(onClick = { showFullscreenChart = true }) {
                                        Icon(Icons.Default.Fullscreen, contentDescription = "Layar Penuh Grafik", tint = TextMuted)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            TradingViewWebView(
                                symbol = tvSymbol,
                                mode = chartMode,
                                isDarkTheme = isDarkTheme,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(330.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(1.dp, DarkCardBorder, RoundedCornerShape(12.dp))
                                    .testTag("tradingview_advanced_chart_webview")
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Ketuk \"Live Server\" untuk menarik harga pasar terbaru secara otomatis, atau \"Update Harga Terkini\" untuk pengisian manual.",
                                fontSize = 11.sp,
                                color = TextMuted
                            )
                        }
                    }

                    if (showFullscreenChart) {
                        FullScreenModalContainer(onDismissRequest = { showFullscreenChart = false }) {
                            Surface(modifier = Modifier.fillMaxSize(), color = DarkBackground) {
                                Column(
                                    modifier = Modifier.fillMaxSize().fullScreenTopSafePadding().fullScreenBottomSafePadding()
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().background(DarkSurface).padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(onClick = { showFullscreenChart = false }) {
                                                Icon(Icons.Default.Close, contentDescription = "Tutup layar penuh", tint = TextWhite)
                                            }
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Column {
                                                Text(tvSymbol, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextWhite)
                                                Text(asset.name, fontSize = 11.sp, color = TextMuted)
                                            }
                                        }
                                        TextButton(onClick = {
                                            showFullscreenChart = false
                                            showUpdatePriceDialog = true
                                        }) {
                                            Text("Update Harga", color = AccentBlue, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    TradingViewWebView(symbol = tvSymbol, mode = chartMode, isDarkTheme = isDarkTheme, modifier = Modifier.fillMaxSize())
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    if (showUpdatePriceDialog) {
        var newPriceDigits by remember(asset.currentPrice) {
            mutableStateOf(asset.currentPrice.takeIf { it > 0.0 }?.roundToLong()?.toString() ?: "")
        }
        var priceError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showUpdatePriceDialog = false },
            containerColor = DarkSurface,
            title = { Text("Update Harga Terkini", fontWeight = FontWeight.Bold, color = TextWhite) },
            text = {
                Column {
                    Text(
                        text = "Masukkan harga pasar / NAB terbaru untuk ${asset.name}${if (asset.cleanTicker.isNotBlank()) " (${asset.cleanTicker})" else ""}.",
                        fontSize = 12.5.sp,
                        color = TextMuted
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = newPriceDigits,
                        onValueChange = { raw ->
                            newPriceDigits = raw.filter { it.isDigit() }.take(14)
                            priceError = null
                        },
                        label = { Text(if (asset.isStock) "Harga per Lembar" else "Harga / NAB per ${asset.effectiveUnitLabel}") },
                        prefix = { Text("Rp ", color = TextMuted, fontWeight = FontWeight.SemiBold) },
                        visualTransformation = ThousandsSeparatorVisualTransformation('.'),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentBlue,
                            unfocusedBorderColor = DarkCardBorder,
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite,
                            focusedContainerColor = DarkSurfaceElevated,
                            unfocusedContainerColor = DarkSurfaceElevated
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("input_update_current_price")
                    )
                    if (priceError != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(priceError ?: "", fontSize = 11.5.sp, color = ExpenseRed)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = newPriceDigits.toDoubleOrNull()
                        if (parsed == null || parsed <= 0.0) {
                            priceError = "Masukkan harga yang valid lebih dari 0."
                            return@Button
                        }
                        onUpdateCurrentPrice(parsed)
                        showUpdatePriceDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentBlue, contentColor = contrastingContentColor(AccentBlue)),
                    modifier = Modifier.testTag("btn_confirm_update_price")
                ) {
                    Text("Simpan Harga", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showUpdatePriceDialog = false }) { Text("Batal", color = TextMuted) }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = DarkSurface,
            title = { Text("Hapus Aset Investasi?", fontWeight = FontWeight.Bold, color = TextWhite) },
            text = { Text("Aset \"${asset.name}\" akan dihapus dari portofolio investasi Anda.", color = TextMuted, fontSize = 13.sp) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAsset()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed, contentColor = Color.White),
                    modifier = Modifier.testTag("btn_confirm_delete_investment")
                ) {
                    Text("Hapus", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showDeleteConfirm = false }, border = BorderStroke(1.dp, DarkCardBorder)) {
                    Text("Batal", color = TextMuted)
                }
            }
        )
    }
}

@Composable
private fun InfoMetaRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 11.5.sp, color = TextMuted)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextWhite,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DetailMetricBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = TextWhite
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = DarkSurfaceElevated,
        border = BorderStroke(0.8.dp, DarkCardBorder)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(label, fontSize = 10.5.sp, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = valueColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

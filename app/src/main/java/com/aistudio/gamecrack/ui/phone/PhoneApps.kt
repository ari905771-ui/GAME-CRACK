package com.aistudio.gamecrack.ui.phone

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import java.io.File
import com.aistudio.gamecrack.R
import com.aistudio.gamecrack.game.CityFictorUiState
import com.aistudio.gamecrack.game.CurrencyType
import com.aistudio.gamecrack.game.GameCatalog
import com.aistudio.gamecrack.game.MarketAsset
import com.aistudio.gamecrack.game.ShopCategory
import com.aistudio.gamecrack.game.ShopItem
import com.aistudio.gamecrack.game.accentColor
import com.aistudio.gamecrack.game.formatBc
import com.aistudio.gamecrack.game.formatIdr
import com.aistudio.gamecrack.game.formatPrice
import com.aistudio.gamecrack.game.formatUsd
import java.util.Locale

@Composable
fun DanaWalletApp(
    state: CityFictorUiState,
    onTopUpDana: (Long) -> Unit,
    onRefillDana: () -> Unit,
    onConvertIdrToUsd: (Double) -> Unit,
    onConvertUsdToIdr: (Double) -> Unit,
    onConvertUsdToBc: (Double) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = Color(0xFF0E4D8B),
                border = BorderStroke(1.dp, Color(0xFF3FA0FF).copy(alpha = 0.6f))
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Saldo DANA (Simulasi)", style = MaterialTheme.typography.labelLarge, color = Color(0xFFD6EBFF))
                    Text(formatIdr(state.wallet.danaIdr), style = MaterialTheme.typography.headlineSmall, color = Color.White)
                    HorizontalDivider(color = Color.White.copy(alpha = 0.18f), modifier = Modifier.padding(vertical = 4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Kas: ${formatIdr(state.wallet.cashIdr)}", style = MaterialTheme.typography.labelMedium, color = Color(0xFFD6EBFF))
                        OutlinedButton(
                            onClick = onRefillDana,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.6f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("dana_refill_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Isi DANA", color = Color.White, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        item {
            Text("Top Up Uang ke Game", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onTopUpDana(100_000L) }, modifier = Modifier.weight(1f).testTag("dana_topup_100k")) { Text("Rp 100rb") }
                Button(onClick = { onTopUpDana(250_000L) }, modifier = Modifier.weight(1f).testTag("dana_topup_250k")) { Text("Rp 250rb") }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onTopUpDana(500_000L) }, modifier = Modifier.weight(1f).testTag("dana_topup_500k")) { Text("Rp 500rb") }
                Button(onClick = { onTopUpDana(1_000_000L) }, modifier = Modifier.weight(1f).testTag("dana_topup_1jt")) { Text("Rp 1jt") }
            }
        }

        item {
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.CurrencyExchange, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text("Tukar Mata Uang (Rp / USD / BC)", style = MaterialTheme.typography.titleSmall)
                    }
                    Text("USD: ${formatUsd(state.wallet.usd)}  •  BC: ${formatBc(state.wallet.bc)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onConvertIdrToUsd(10.0) }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(6.dp)) { Text("Rp → $10", style = MaterialTheme.typography.labelSmall) }
                        OutlinedButton(onClick = { onConvertUsdToIdr(10.0) }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(6.dp)) { Text("$10 → Rp", style = MaterialTheme.typography.labelSmall) }
                        OutlinedButton(onClick = { onConvertUsdToBc(25.0) }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(6.dp)) { Text("$25 → BC", style = MaterialTheme.typography.labelSmall) }
                    }
                }
            }
        }

        if (state.transactions.isNotEmpty()) {
            item { Text("Riwayat Transaksi", style = MaterialTheme.typography.titleSmall) }
            items(state.transactions.take(8), key = { it.id }) { tx ->
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tx.title, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(tx.timestampLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(tx.amountText, style = MaterialTheme.typography.labelMedium, color = if (tx.isPositive) Color(0xFF2EC770) else MaterialTheme.colorScheme.secondary)
                }
            }
        }
    }
}

@Composable
fun TradingProApp(
    state: CityFictorUiState,
    onBuyAsset: (String, Double) -> Unit,
    onSellAsset: (String, Double) -> Unit
) {
    var selectedAssetId by remember { mutableStateOf("bc_usd") }
    var candlestickMode by remember { mutableStateOf(true) }
    val activeAsset = state.markets.find { it.id == selectedAssetId } ?: state.markets.first()
    val holding = state.holdings[activeAsset.id]
    val unitBase = if (activeAsset.id == "bc_usd") 0.01 else 1.0

    val totalEquityUsd = state.markets.sumOf { asset ->
        val qty = state.holdings[asset.id]?.quantity ?: 0.0
        val value = asset.currentPrice * qty
        when (asset.currency) {
            CurrencyType.USD -> value
            CurrencyType.IDR -> value / GameCatalog.USD_TO_IDR_RATE
            CurrencyType.BC -> value * (state.markets.firstOrNull { it.id == "bc_usd" }?.currentPrice ?: 2400.0)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Total Nilai Portofolio", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(formatUsd(totalEquityUsd), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = !candlestickMode,
                            onClick = { candlestickMode = false },
                            label = { Text("Garis", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("chart_mode_line")
                        )
                        FilterChip(
                            selected = candlestickMode,
                            onClick = { candlestickMode = true },
                            label = { Text("Candle", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("chart_mode_candle")
                        )
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                state.markets.forEach { asset ->
                    FilterChip(
                        selected = asset.id == activeAsset.id,
                        onClick = { selectedAssetId = asset.id },
                        label = { Text(asset.symbol, style = MaterialTheme.typography.labelLarge) },
                        modifier = Modifier.testTag("trade_chip_${asset.id}")
                    )
                }
            }
        }

        item {
            MarketProChartCard(asset = activeAsset, candlestickMode = candlestickMode)
        }

        item {
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val qty = holding?.quantity ?: 0.0
                    val pnl = if (holding != null && qty > 0.0) (activeAsset.currentPrice - holding.avgBuyPrice) * qty else 0.0
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Posisi Anda", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${String.format(Locale.US, "%.3f", qty)} ${activeAsset.symbol.substringBefore("/")}", style = MaterialTheme.typography.labelMedium)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Untung / Rugi (PnL)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = (if (pnl >= 0) "+" else "") + formatPrice(pnl, activeAsset.currency),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (pnl >= 0) Color(0xFF2EC770) else MaterialTheme.colorScheme.error
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onBuyAsset(activeAsset.id, unitBase) },
                            modifier = Modifier.weight(1f).height(44.dp).testTag("trade_buy_1x"),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E9B63)),
                            contentPadding = PaddingValues(4.dp)
                        ) { Text("Beli 1x", color = Color.White, style = MaterialTheme.typography.labelSmall) }
                        Button(
                            onClick = { onBuyAsset(activeAsset.id, unitBase * 5) },
                            modifier = Modifier.weight(1f).height(44.dp).testTag("trade_buy_5x"),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF157A4D)),
                            contentPadding = PaddingValues(4.dp)
                        ) { Text("Beli 5x", color = Color.White, style = MaterialTheme.typography.labelSmall) }
                        Button(
                            onClick = { onSellAsset(activeAsset.id, qty.coerceAtLeast(unitBase)) },
                            modifier = Modifier.weight(1f).height(44.dp).testTag("trade_sell_all"),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC94444)),
                            contentPadding = PaddingValues(4.dp)
                        ) { Text("Jual Semua", color = Color.White, style = MaterialTheme.typography.labelSmall) }
                    }
                }
            }
        }
    }
}

@Composable
private fun MarketProChartCard(asset: MarketAsset, candlestickMode: Boolean) {
    val isUp = asset.changePercent >= 0.0
    val lineColor = if (isUp) Color(0xFF00D4B4) else Color(0xFFFF6B6B)

    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(asset.name, style = MaterialTheme.typography.titleMedium)
                    Text(asset.symbol, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(formatPrice(asset.currentPrice, asset.currency), style = MaterialTheme.typography.titleMedium)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Icon(if (isUp) Icons.Rounded.TrendingUp else Icons.Rounded.TrendingDown, contentDescription = null, tint = lineColor, modifier = Modifier.size(14.dp))
                        Text(String.format(Locale.US, "%+.2f%%", asset.changePercent), style = MaterialTheme.typography.labelSmall, color = lineColor)
                    }
                }
            }

            Canvas(modifier = Modifier.fillMaxWidth().height(138.dp)) {
                val candles = asset.candles
                if (candles.size < 2) return@Canvas
                val minV = candles.minOf { it.low }
                val maxV = candles.maxOf { it.high }
                val range = (maxV - minV).coerceAtLeast(1e-6)
                fun yOf(v: Double): Float = size.height - (((v - minV) / range).toFloat() * (size.height - 16f) + 8f)

                // Subtle grid lines
                for (g in 1..3) {
                    val gy = size.height * (g / 4f)
                    drawLine(Color.White.copy(alpha = 0.08f), Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
                }

                if (candlestickMode) {
                    val slotW = size.width / candles.size
                    val bodyW = (slotW * 0.56f).coerceAtLeast(4f)
                    candles.forEachIndexed { idx, c ->
                        val cx = idx * slotW + slotW / 2f
                        val cColor = if (c.close >= c.open) Color(0xFF00D4B4) else Color(0xFFFF6B6B)
                        drawLine(cColor, Offset(cx, yOf(c.high)), Offset(cx, yOf(c.low)), strokeWidth = 2f)
                        val topY = minOf(yOf(c.open), yOf(c.close))
                        val botY = maxOf(yOf(c.open), yOf(c.close))
                        drawRect(cColor, Offset(cx - bodyW / 2f, topY), Size(bodyW, (botY - topY).coerceAtLeast(3f)))
                    }
                } else {
                    val stepX = size.width / (candles.size - 1)
                    val linePath = Path()
                    val fillPath = Path()
                    candles.forEachIndexed { idx, c ->
                        val x = idx * stepX
                        val y = yOf(c.close)
                        if (idx == 0) {
                            linePath.moveTo(x, y)
                            fillPath.moveTo(x, size.height)
                            fillPath.lineTo(x, y)
                        } else {
                            linePath.lineTo(x, y)
                            fillPath.lineTo(x, y)
                        }
                        if (idx == candles.lastIndex) {
                            fillPath.lineTo(x, size.height)
                            fillPath.close()
                            drawCircle(lineColor, radius = 6f, center = Offset(x, y))
                        }
                    }
                    drawPath(fillPath, Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.28f), Color.Transparent)))
                    drawPath(linePath, lineColor, style = Stroke(width = 4f, cap = StrokeCap.Round))
                }
            }
        }
    }
}

@Composable
fun OnlineShopApp(
    state: CityFictorUiState,
    onBuyOrEquipItem: (ShopItem) -> Unit,
    onResetCustomizations: () -> Unit,
    onUploadCharacterPhoto: () -> Unit,
    onApplyAvatarColorToJacket: () -> Unit,
    onCharacterNameChange: (String) -> Unit,
    onUploadCharacterJson: () -> Unit,
    onExportCharacterJson: () -> Unit
) {
    var category by remember { mutableStateOf(ShopCategory.ALL) }
    val items = remember(category) {
        if (category == ShopCategory.ALL) GameCatalog.shopItems
        else GameCatalog.shopItems.filter { it.category == category }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            CharacterUploadProfileCard(
                state = state,
                onUploadCharacterPhoto = onUploadCharacterPhoto,
                onApplyAvatarColorToJacket = onApplyAvatarColorToJacket,
                onCharacterNameChange = onCharacterNameChange,
                onUploadCharacterJson = onUploadCharacterJson,
                onExportCharacterJson = onExportCharacterJson
            )
        }
        item {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ShopCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.label) },
                        modifier = Modifier.testTag("shop_cat_${cat.name.lowercase()}")
                    )
                }
            }
        }
        item {
            OutlinedButton(
                onClick = onResetCustomizations,
                modifier = Modifier.fillMaxWidth().testTag("shop_reset_style")
            ) {
                Text("Kembalikan Gaya Karakter & Mobil ke Standar", style = MaterialTheme.typography.labelSmall)
            }
        }
        items(items, key = { it.id }) { item ->
            val owned = item.id in state.ownedItems
            val active = when (item.category) {
                ShopCategory.FASHION -> state.equippedSkin == item.id
                ShopCategory.HEADGEAR -> state.equippedHeadgear == item.id
                ShopCategory.VISOR -> state.equippedVisor == item.id
                ShopCategory.VEHICLE -> state.equippedCarPaint == item.id
                ShopCategory.GEAR -> item.unlocksDrone && owned && state.droneEnabled
                ShopCategory.PROPERTY -> false
                ShopCategory.ALL -> false
            }
            val equippable = item.category in setOf(ShopCategory.FASHION, ShopCategory.HEADGEAR, ShopCategory.VISOR, ShopCategory.VEHICLE) || item.unlocksDrone

            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(shape = CircleShape, color = accentColor(item.accentHex).copy(alpha = 0.25f), border = BorderStroke(1.5.dp, accentColor(item.accentHex)), modifier = Modifier.size(40.dp)) {}
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.name, style = MaterialTheme.typography.titleSmall)
                        Text(item.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                        Text(
                            text = if (owned) "Dimiliki" else formatPrice(item.price, item.currency),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (owned) Color(0xFF2EC770) else MaterialTheme.colorScheme.secondary
                        )
                    }
                    Button(
                        onClick = { onBuyOrEquipItem(item) },
                        enabled = !(owned && !equippable),
                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("shop_btn_${item.id}")
                    ) {
                        Text(
                            text = when {
                                active -> "Dipakai"
                                owned && equippable -> "Pakai"
                                owned -> "Punya"
                                else -> "Beli"
                            },
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CharacterUploadProfileCard(
    state: CityFictorUiState,
    onUploadCharacterPhoto: () -> Unit,
    onApplyAvatarColorToJacket: () -> Unit,
    onCharacterNameChange: (String) -> Unit,
    onUploadCharacterJson: () -> Unit,
    onExportCharacterJson: () -> Unit
) {
    val avatarFile = remember(state.characterProfile.avatarFilePath) {
        state.characterProfile.avatarFilePath?.let { File(it) }?.takeIf { it.exists() }
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                    modifier = Modifier.size(56.dp)
                ) {
                    if (avatarFile != null) {
                        AsyncImage(
                            model = avatarFile,
                            contentDescription = "Foto profil karakter",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = "Avatar standar",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Profil & Upload Karakter", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text(state.lastAutoSaveLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }

            OutlinedTextField(
                value = state.characterProfile.displayName,
                onValueChange = onCharacterNameChange,
                label = { Text("Nama Karakter") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("character_name_input")
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = onUploadCharacterPhoto,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f).height(44.dp).testTag("upload_character_photo_button")
                ) {
                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Upload Foto", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
                state.lastAvatarDominantHex?.let { hex ->
                    OutlinedButton(
                        onClick = onApplyAvatarColorToJacket,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f).height(44.dp).testTag("apply_avatar_color_button")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(hex),
                            border = BorderStroke(1.dp, Color.White),
                            modifier = Modifier.size(14.dp)
                        ) {}
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Warna Jaket", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = onUploadCharacterJson,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f).height(44.dp).testTag("upload_character_json_button")
                ) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Upload .JSON", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onExportCharacterJson,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f).height(44.dp).testTag("export_character_json_button")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Simpan .JSON", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun BrowserChromeApp(
    query: String,
    onQueryChange: (String) -> Unit,
    onOpenChromeSearch: (String) -> Unit
) {
    val quickChips = listOf("Trading BC", "Map Desa Kota", "DANA Top Up", "Aset Legal", "Event Game")
    val filtered = remember(query) {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) GameCatalog.browserDirectory
        else GameCatalog.browserDirectory.filter {
            it.title.lowercase(Locale.ROOT).contains(q) || it.snippet.lowercase(Locale.ROOT).contains(q) || it.queryTag.contains(q)
        }
    }
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Cari info, trading, map, atau aset...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("browser_search_input")
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = { onOpenChromeSearch(query.ifBlank { "City-Fictor Unity 3D game" }) },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("browser_open_chrome_button")
            ) {
                Icon(Icons.Rounded.Public, contentDescription = stringResource(R.string.cd_open_chrome), modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Buka & Cari di Chrome", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                quickChips.forEach { chip ->
                    FilterChip(selected = false, onClick = { onQueryChange(chip) }, label = { Text(chip, style = MaterialTheme.typography.labelSmall) })
                }
            }
        }
        items(filtered, key = { it.title }) { res ->
            Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainer, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(res.domain, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text(res.title, style = MaterialTheme.typography.titleSmall)
                    Text(res.snippet, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

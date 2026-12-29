package com.aistudio.gamecrack.ui.phone

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CandlestickChart
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aistudio.gamecrack.R
import com.aistudio.gamecrack.game.CityFictorUiState
import com.aistudio.gamecrack.game.EventSpec
import com.aistudio.gamecrack.game.MessageReply
import com.aistudio.gamecrack.game.MissionSpec
import com.aistudio.gamecrack.game.NpcMessageSpec
import com.aistudio.gamecrack.game.PhoneApp
import com.aistudio.gamecrack.game.ShopItem
import com.aistudio.gamecrack.game.TimeOfDayPreset
import com.aistudio.gamecrack.game.WaypointTarget
import com.aistudio.gamecrack.game.WeatherPreset
import com.aistudio.gamecrack.game.formatBc
import com.aistudio.gamecrack.game.formatIdr
import com.aistudio.gamecrack.game.formatUsd

@Composable
fun InGamePhoneOverlay(
    state: CityFictorUiState,
    onClosePhone: () -> Unit,
    onSelectApp: (PhoneApp) -> Unit,
    onTopUpDana: (Long) -> Unit,
    onRefillDana: () -> Unit,
    onConvertIdrToUsd: (Double) -> Unit,
    onConvertUsdToIdr: (Double) -> Unit,
    onConvertUsdToBc: (Double) -> Unit,
    onBuyAsset: (String, Double) -> Unit,
    onSellAsset: (String, Double) -> Unit,
    onBuyOrEquipItem: (ShopItem) -> Unit,
    onResetCustomizations: () -> Unit,
    onUploadCharacterPhoto: () -> Unit,
    onApplyAvatarColorToJacket: () -> Unit,
    onCharacterNameChange: (String) -> Unit,
    onUploadCharacterJson: () -> Unit,
    onExportCharacterJson: () -> Unit,
    onSetWaypoint: (WaypointTarget?) -> Unit,
    onReplyMessage: (NpcMessageSpec, MessageReply) -> Unit,
    onQueryChange: (String) -> Unit,
    onOpenChromeSearch: (String) -> Unit,
    onClaimMission: (MissionSpec) -> Unit,
    onClaimEvent: (EventSpec) -> Unit,
    onToggleLegalItem: (String) -> Unit,
    onPickLegalFile: () -> Unit,
    onClearLegalInspection: () -> Unit,
    onSetTimeOfDay: (TimeOfDayPreset) -> Unit,
    onSetWeather: (WeatherPreset) -> Unit,
    onResetPlayer: () -> Unit,
    onResetProgress: () -> Unit,
    onOpenStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.62f))
            .clickable(onClick = onClosePhone)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 410.dp)
                .fillMaxWidth()
                .fillMaxHeight(0.93f)
                .clickable(enabled = false) {},
            shape = RoundedCornerShape(32.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(2.5.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Status bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(horizontal = 18.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("City-Fictor OS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                        Surface(shape = MaterialTheme.shapes.extraSmall, color = MaterialTheme.colorScheme.secondaryContainer) {
                            Text(
                                text = stringResource(R.string.sim_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.SignalCellularAlt, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                        Icon(Icons.Rounded.BatteryChargingFull, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                    }
                }

                // Header bar inside apps
                if (state.currentPhoneApp != PhoneApp.HOME) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = { onSelectApp(PhoneApp.HOME) }, modifier = Modifier.testTag("phone_back_home")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_home_phone), tint = MaterialTheme.colorScheme.onSurface)
                        }
                        Text(
                            text = when (state.currentPhoneApp) {
                                PhoneApp.DANA -> "DANA Wallet"
                                PhoneApp.TRADING -> "Trading Pro"
                                PhoneApp.SHOP -> "Belanja & Kustom 3D"
                                PhoneApp.GPS -> "Peta Mini GPS"
                                PhoneApp.MESSAGES -> "Pesan NPC"
                                PhoneApp.BROWSER -> "Browser & Chrome"
                                PhoneApp.MISSIONS -> "Misi Cerita & Event"
                                PhoneApp.LEGAL_GUIDE -> "Panduan Aset Legal"
                                PhoneApp.SETTINGS -> "Shader & Cuaca"
                                PhoneApp.HOME -> ""
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        IconButton(onClick = onClosePhone, modifier = Modifier.testTag("phone_close_button")) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_close_phone), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    AnimatedContent(targetState = state.currentPhoneApp, label = "phone_app_switch") { app ->
                        when (app) {
                            PhoneApp.HOME -> PhoneHomeScreen(state, onSelectApp, onOpenStudio, onClosePhone)
                            PhoneApp.DANA -> DanaWalletApp(state, onTopUpDana, onRefillDana, onConvertIdrToUsd, onConvertUsdToIdr, onConvertUsdToBc)
                            PhoneApp.TRADING -> TradingProApp(state, onBuyAsset, onSellAsset)
                            PhoneApp.SHOP -> OnlineShopApp(
                                state = state,
                                onBuyOrEquipItem = onBuyOrEquipItem,
                                onResetCustomizations = onResetCustomizations,
                                onUploadCharacterPhoto = onUploadCharacterPhoto,
                                onApplyAvatarColorToJacket = onApplyAvatarColorToJacket,
                                onCharacterNameChange = onCharacterNameChange,
                                onUploadCharacterJson = onUploadCharacterJson,
                                onExportCharacterJson = onExportCharacterJson
                            )
                            PhoneApp.GPS -> GpsMapApp(state, onSetWaypoint)
                            PhoneApp.MESSAGES -> NpcMessagesApp(state, onReplyMessage)
                            PhoneApp.BROWSER -> BrowserChromeApp(state.browserQuery, onQueryChange, onOpenChromeSearch)
                            PhoneApp.MISSIONS -> MissionsEventsApp(state, onClaimMission, onClaimEvent, onSetWaypoint)
                            PhoneApp.LEGAL_GUIDE -> LegalAssetGuideApp(state, onToggleLegalItem, onPickLegalFile, onClearLegalInspection)
                            PhoneApp.SETTINGS -> PhoneSettingsApp(state, onSetTimeOfDay, onSetWeather, onResetPlayer, onResetProgress)
                        }
                    }
                }

                // Bottom Home Gesture Pill
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                        .clickable {
                            if (state.currentPhoneApp != PhoneApp.HOME) onSelectApp(PhoneApp.HOME) else onClosePhone()
                        }
                        .testTag("phone_home_bar"),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.outline, modifier = Modifier.width(108.dp).height(4.dp)) {}
                }
            }
        }
    }
}

@Composable
private fun PhoneHomeScreen(
    state: CityFictorUiState,
    onSelectApp: (PhoneApp) -> Unit,
    onOpenStudio: () -> Unit,
    onClosePhone: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.surfaceContainerLow,
                        MaterialTheme.colorScheme.surfaceContainerLowest
                    )
                )
            )
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(state.characterProfile.displayName.ifBlank { "HP Karakter" }, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground)
                Text("${state.zoneName} • ${state.weather.label} • ${state.lastAutoSaveLabel}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            IconButton(onClick = onClosePhone, modifier = Modifier.testTag("phone_home_close_button")) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_close_phone), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // Wallet summary widget
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Kas Game (Rp)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatIdr(state.wallet.cashIdr), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("DANA: ${formatIdr(state.wallet.danaIdr)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${formatUsd(state.wallet.usd)} • ${formatBc(state.wallet.bc)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }

        // Studio Kota 3D quick card (no Unity required)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .clickable(onClick = onOpenStudio)
                .testTag("phone_open_studio_card"),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.Layers, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Studio Kota 3D", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text(
                        "Gabung model, ubah ukuran & isi kota langsung (${state.placedObjects.size} objek)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }

        // 3x3 App Grid
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            PhoneAppIconTile("DANA", Icons.Rounded.AccountBalanceWallet, Color(0xFF1E90FF), { onSelectApp(PhoneApp.DANA) }, "phone_app_dana")
            PhoneAppIconTile("Trading", Icons.Rounded.CandlestickChart, MaterialTheme.colorScheme.primary, { onSelectApp(PhoneApp.TRADING) }, "phone_app_trading")
            PhoneAppIconTile("Belanja", Icons.Rounded.ShoppingBag, MaterialTheme.colorScheme.secondary, { onSelectApp(PhoneApp.SHOP) }, "phone_app_shop")
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            PhoneAppIconTile("GPS", Icons.Rounded.Map, Color(0xFF2EC770), { onSelectApp(PhoneApp.GPS) }, "phone_app_gps")
            PhoneAppIconTile("Pesan", Icons.Rounded.Forum, Color(0xFFFA579E), { onSelectApp(PhoneApp.MESSAGES) }, "phone_app_messages", badgeCount = state.unreadMessagesCount)
            PhoneAppIconTile("Chrome", Icons.Rounded.Public, Color(0xFF69B4FF), { onSelectApp(PhoneApp.BROWSER) }, "phone_app_browser")
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            PhoneAppIconTile("Misi", Icons.Rounded.EmojiEvents, Color(0xFFF5A623), { onSelectApp(PhoneApp.MISSIONS) }, "phone_app_missions", badgeCount = state.unclaimedMissionsCount + state.unclaimedEventsCount)
            PhoneAppIconTile("Aset Legal", Icons.Rounded.VerifiedUser, Color(0xFF00D4B4), { onSelectApp(PhoneApp.LEGAL_GUIDE) }, "phone_app_legal")
            PhoneAppIconTile("Shader", Icons.Rounded.Tune, Color(0xFF9C66F5), { onSelectApp(PhoneApp.SETTINGS) }, "phone_app_settings")
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Saldo Rp, $, BC, DANA & trading adalah simulasi virtual dalam game.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun PhoneAppIconTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    tag: String,
    badgeCount: Int = 0
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(88.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
            .testTag(tag)
    ) {
        Box {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = tint.copy(alpha = 0.2f),
                border = BorderStroke(1.5.dp, tint.copy(alpha = 0.65f)),
                modifier = Modifier.size(54.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(26.dp))
                }
            }
            if (badgeCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-4).dp).size(19.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("$badgeCount", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondary)
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
    }
}

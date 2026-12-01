/*
 * Copyright (c) TTox.Tech — https://www.ttox.tech | contact@ttox.tech
 * C0nX0le — 01 // Fluid Responsive Command Hub & Zero-Trust Hybrid Link Terminal
 */
package tech.ttox.c0nx0le.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tech.ttox.c0nx0le.R
import tech.ttox.c0nx0le.model.ControllerSkin
import tech.ttox.c0nx0le.model.EmulationTarget
import tech.ttox.c0nx0le.model.FeatureEligibility
import tech.ttox.c0nx0le.model.TransportMode
import tech.ttox.c0nx0le.ui.components.AutoResizeText
import tech.ttox.c0nx0le.ui.components.CarbonChassisBackdrop
import tech.ttox.c0nx0le.ui.components.CircularReadinessGauge
import tech.ttox.c0nx0le.ui.components.EsportsSurfaceCard
import tech.ttox.c0nx0le.ui.components.HardwareSegmentTab
import tech.ttox.c0nx0le.ui.components.HardwareTerminalField
import tech.ttox.c0nx0le.ui.components.SectionEyebrow
import tech.ttox.c0nx0le.ui.components.StatusPill
import tech.ttox.c0nx0le.ui.theme.AdaptiveViewportSpec
import tech.ttox.c0nx0le.ui.theme.LocalC0nX0leColors
import tech.ttox.c0nx0le.ui.theme.rememberAdaptiveViewport
import tech.ttox.c0nx0le.viewmodel.C0nX0leViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CommandHubScreen(
    viewModel: C0nX0leViewModel,
    onLaunchGamepad: () -> Unit,
    onOpenSensorLab: () -> Unit
) {
    val report by viewModel.deviceReport.collectAsStateWithLifecycle()
    val features by viewModel.featureMatrix.collectAsStateWithLifecycle()
    val profile by viewModel.activeProfile.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val selectedTransport by viewModel.selectedTransport.collectAsStateWithLifecycle()
    val hostIp by viewModel.hostIp.collectAsStateWithLifecycle()
    val hostPort by viewModel.hostPort.collectAsStateWithLifecycle()
    val pin by viewModel.pairingPin.collectAsStateWithLifecycle()
    val discoveredHosts by viewModel.discoveredHosts.collectAsStateWithLifecycle()
    val bondedBt by viewModel.bondedBtHosts.collectAsStateWithLifecycle()
    val selectedBt by viewModel.selectedBtHost.collectAsStateWithLifecycle()
    val liveSensors by viewModel.sensorReadings.collectAsStateWithLifecycle()
    val ext = LocalC0nX0leColors.current

    val supportedCount = features.count { it.eligibility is FeatureEligibility.Supported }
    val fallbackCount = features.count { it.eligibility is FeatureEligibility.DegradedFallback }
    val optInCount = features.count { it.eligibility is FeatureEligibility.PermissionRequired }
    val unsupportedCount = features.count { it.eligibility is FeatureEligibility.HardwareUnsupported }

    CarbonChassisBackdrop(textureAlpha = 0.14f) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val vp = rememberAdaptiveViewport(maxWidth, maxHeight)

            val telemetryCard: @Composable () -> Unit = {
                EsportsSurfaceCard {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (!ext.isOledStealth) {
                            Image(
                                painter = painterResource(id = R.drawable.img_c0nx0le_hero),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(vp.bannerHeight)
                                    .alpha(0.34f)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(vp.bannerHeight)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.Transparent,
                                                MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.88f),
                                                MaterialTheme.colorScheme.surfaceContainerLow
                                            )
                                        )
                                    )
                            )
                        }

                        Column(
                            modifier = Modifier.padding(vp.cardPad),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SectionEyebrow(
                                index = "01",
                                title = "DEVICE TELEMETRY",
                                trailing = {
                                    IconButton(
                                        onClick = { viewModel.refreshHardwareScan() },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("refresh_hardware_scan_button")
                                    ) {
                                        Icon(
                                            Icons.Default.Refresh,
                                            contentDescription = "Re-scan phone hardware",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularReadinessGauge(
                                    scorePercent = report.compatibilityScorePercent,
                                    modifier = Modifier.size(vp.readinessGaugeSize)
                                )

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    AutoResizeText(
                                        text = "${report.manufacturer} ${report.model}",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        minFontSize = 14.sp
                                    )
                                    AutoResizeText(
                                        text = "API ${report.androidSdkInt}  •  ${report.displayRefreshHz}Hz  •  ${report.hapticTier.label}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        minFontSize = 10.sp
                                    )

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        StatMicroBadge("RDY $supportedCount", ext.readyStatus)
                                        StatMicroBadge("FBK $fallbackCount", ext.fallbackStatus)
                                        StatMicroBadge("OPT $optInCount", MaterialTheme.colorScheme.primary)
                                        StatMicroBadge("N/A $unsupportedCount", MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        Icons.Default.Thermostat,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    AutoResizeText(
                                        text = "${liveSensors.thermalGuardState.label} • ${report.batteryPercent}% BAT",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        minFontSize = 10.sp
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                HardwareSegmentTab(
                                    label = "48-FEATURE LAB",
                                    selected = false,
                                    onClick = onOpenSensorLab,
                                    modifier = Modifier.testTag("open_hardware_audit_button")
                                )
                            }
                        }
                    }
                }
            }

            val skinAndEmulationCard: @Composable () -> Unit = {
                EsportsSurfaceCard {
                    Column(
                        modifier = Modifier.padding(vp.cardPad),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionEyebrow(index = "02", title = "HARDWARE SKIN & EMULATION")
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ControllerSkin.entries.forEach { skin ->
                                HardwareSegmentTab(
                                    label = skin.badge,
                                    selected = profile.skin == skin,
                                    onClick = { viewModel.switchSkin(skin) },
                                    modifier = Modifier.testTag("skin_chip_${skin.name.lowercase()}")
                                )
                            }
                        }
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            EmulationTarget.entries.forEach { target ->
                                HardwareSegmentTab(
                                    label = target.displayName,
                                    selected = profile.emulationTarget == target,
                                    accent = MaterialTheme.colorScheme.secondary,
                                    onClick = { viewModel.switchEmulationTarget(target) },
                                    modifier = Modifier.testTag("target_chip_${target.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            val deployGamepadButton: @Composable () -> Unit = {
                Button(
                    onClick = onLaunchGamepad,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(vp.primaryButtonHeight)
                        .testTag("launch_gamepad_button")
                ) {
                    Icon(Icons.Default.Gamepad, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    AutoResizeText(
                        text = "DEPLOY FULL-SCREEN GAMEPAD",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Bold,
                        minFontSize = 11.sp
                    )
                }
            }

            val linkTerminalCard: @Composable (Modifier) -> Unit = { cardModifier ->
                val clipboard = LocalClipboardManager.current
                EsportsSurfaceCard(
                    accentColor = if (telemetry.connected) ext.readyStatus else null,
                    modifier = cardModifier
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (vp.useTwoPane) Modifier.fillMaxHeight().verticalScroll(rememberScrollState()) else Modifier)
                            .padding(vp.cardPad),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionEyebrow(
                            index = "03",
                            title = "LINK TERMINAL",
                            trailing = {
                                StatusPill(
                                    text = if (telemetry.connected) "${telemetry.pollingHz}Hz • ${"%.1f".format(telemetry.rttMs)}ms" else "STANDBY",
                                    color = if (telemetry.connected) ext.readyStatus else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        )

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TransportMode.entries.forEach { mode ->
                                HardwareSegmentTab(
                                    label = mode.displayName,
                                    selected = selectedTransport == mode,
                                    onClick = { viewModel.selectTransport(mode) },
                                    modifier = Modifier.testTag("transport_chip_${mode.name.lowercase()}")
                                )
                            }
                        }

                        when (selectedTransport) {
                            TransportMode.WIFI_UDP, TransportMode.USB_BRIDGE -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    HardwareTerminalField(
                                        label = if (selectedTransport == TransportMode.USB_BRIDGE) "USB / ADB Host" else "PC LAN Address",
                                        value = hostIp,
                                        onValueChange = { viewModel.updateConnectionFields(it, hostPort, pin) },
                                        modifier = Modifier
                                            .weight(1.55f)
                                            .testTag("host_ip_input")
                                    )
                                    HardwareTerminalField(
                                        label = "UDP Port",
                                        value = hostPort.toString(),
                                        onValueChange = { txt ->
                                            val parsed = txt.filter { it.isDigit() }.toIntOrNull() ?: 55100
                                            viewModel.updateConnectionFields(hostIp, parsed, pin)
                                        },
                                        keyboardType = KeyboardType.Number,
                                        modifier = Modifier
                                            .weight(0.75f)
                                            .testTag("host_port_input")
                                    )
                                }

                                HardwareTerminalField(
                                    label = "6-Digit HMAC-SHA256 Pairing PIN",
                                    value = pin,
                                    onValueChange = { viewModel.updateConnectionFields(hostIp, hostPort, it) },
                                    keyboardType = KeyboardType.Number,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("pairing_pin_input")
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    HardwareSegmentTab(
                                        label = "PASTE PAIR URI",
                                        selected = false,
                                        accent = MaterialTheme.colorScheme.secondary,
                                        onClick = {
                                            val txt = clipboard.getText()?.text.orEmpty()
                                            viewModel.applyPairingUri(txt)
                                        },
                                        minHeight = 48.dp,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("paste_pair_uri_button")
                                    )
                                    if (selectedTransport == TransportMode.WIFI_UDP) {
                                        HardwareSegmentTab(
                                            label = "mDNS LAN SCAN",
                                            selected = discoveredHosts.isNotEmpty(),
                                            onClick = { viewModel.scanLanHosts() },
                                            minHeight = 48.dp,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("scan_lan_button")
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ext.recessedWell)
                                        .border(0.9.dp, ext.bezelHairline, RoundedCornerShape(10.dp))
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = if (selectedTransport == TransportMode.USB_BRIDGE) {
                                            "WIRED BRIDGE // Run 'pc-bridge/c0nx0le_bridge.py' + 'adb reverse udp:55100 udp:55100' (127.0.0.1) for sub-2 ms + real PC rumble."
                                        } else {
                                            "ZERO-TRUST UDP // Run 'pc-bridge/c0nx0le_bridge.py --pin $pin' on Linux/Windows. Status: ${telemetry.pairedHostName}"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (discoveredHosts.isNotEmpty()) {
                                    discoveredHosts.forEach { host ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(ext.readyStatus.copy(alpha = 0.12f))
                                                .border(0.9.dp, ext.readyStatus.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Default.Radar, contentDescription = null, tint = ext.readyStatus, modifier = Modifier.size(16.dp))
                                                AutoResizeText(
                                                    text = "${host.name} (${host.host}:${host.port})",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    minFontSize = 10.sp
                                                )
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            HardwareSegmentTab("SELECT", true, { viewModel.applyDiscoveredHost(host) })
                                        }
                                    }
                                }
                            }

                            TransportMode.DSU_CEMUHOOK -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ext.recessedWell)
                                        .border(0.9.dp, ext.bezelHairline, RoundedCornerShape(10.dp))
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text("Cemuhook DSU Motion Server (:26760)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        "Streams standard CRC32 DSUS v1001 6-axis gyro, accelerometer, sticks, touchpad, and buttons directly to Cemu, Dolphin, Yuzu/Ryujinx, and DS4Windows.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            TransportMode.BLUETOOTH_HID -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ext.recessedWell)
                                        .border(0.9.dp, ext.bezelHairline, RoundedCornerShape(10.dp))
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("Driverless Bluetooth Classic HID Gamepad", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        "Exposes a native 16-button, 4×16-bit stick, 2×8-bit trigger HID report descriptor + Desktop Mouse via BluetoothHidDevice — zero PC software required.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (bondedBt.isNotEmpty()) {
                                        Text(
                                            "TAP PAIRED PC TO CONNECT HID:",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        FlowRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            bondedBt.forEach { hostName ->
                                                HardwareSegmentTab(
                                                    label = hostName,
                                                    selected = selectedBt == hostName,
                                                    accent = ext.readyStatus,
                                                    onClick = { viewModel.selectBondedBtHost(hostName) }
                                                )
                                            }
                                        }
                                    } else {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                            Text(
                                                "Pair your PC in Android Bluetooth settings, then tap ESTABLISH BT LINK.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (vp.useTwoPane) {
                            Spacer(Modifier.weight(1f))
                        }

                        Button(
                            onClick = { viewModel.toggleConnection() },
                            shape = RoundedCornerShape(12.dp),
                            colors = if (telemetry.connected) {
                                ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            } else {
                                ButtonDefaults.buttonColors(containerColor = ext.readyStatus, contentColor = Color(0xFF001C07))
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(vp.primaryButtonHeight)
                                .testTag("toggle_connection_button")
                        ) {
                            Icon(Icons.Default.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            AutoResizeText(
                                text = if (telemetry.connected) "DISCONNECT (FAIL-SAFE NEUTRAL)" else "ESTABLISH ${selectedTransport.shortCode} LINK",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (telemetry.connected) MaterialTheme.colorScheme.onError else Color(0xFF001C07),
                                fontWeight = FontWeight.Bold,
                                minFontSize = 11.sp
                            )
                        }
                    }
                }
            }

            if (vp.useTwoPane) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = vp.screenPadH, vertical = vp.screenPadV),
                    horizontalArrangement = Arrangement.spacedBy(vp.paneGap)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.46f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(vp.sectionGap)
                    ) {
                        telemetryCard()
                        skinAndEmulationCard()
                        deployGamepadButton()
                    }
                    linkTerminalCard(
                        Modifier
                            .weight(0.54f)
                            .fillMaxHeight()
                    )
                }
            } else {
                // Spacious Portrait / Compact single-column mobile flow
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = vp.maxReadableContentWidth)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = vp.screenPadH, vertical = vp.screenPadV),
                        verticalArrangement = Arrangement.spacedBy(vp.sectionGap)
                    ) {
                        telemetryCard()
                        deployGamepadButton()
                        linkTerminalCard(Modifier.fillMaxWidth())
                        skinAndEmulationCard()
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMicroBadge(label: String, color: Color) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = color,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    )
}

/*
 * Copyright (c) TTox.Tech — https://www.ttox.tech | contact@ttox.tech
 * C0nX0le — 01 // Command Hub & Zero-Trust Hybrid Link Terminal
 */
package tech.ttox.c0nx0le.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tech.ttox.c0nx0le.R
import tech.ttox.c0nx0le.model.ControllerSkin
import tech.ttox.c0nx0le.model.EmulationTarget
import tech.ttox.c0nx0le.model.FeatureEligibility
import tech.ttox.c0nx0le.model.TransportMode
import tech.ttox.c0nx0le.ui.components.CarbonChassisBackdrop
import tech.ttox.c0nx0le.ui.components.CircularReadinessGauge
import tech.ttox.c0nx0le.ui.components.EsportsSurfaceCard
import tech.ttox.c0nx0le.ui.components.HardwareSegmentTab
import tech.ttox.c0nx0le.ui.components.HardwareTerminalField
import tech.ttox.c0nx0le.ui.components.SectionEyebrow
import tech.ttox.c0nx0le.ui.components.StatusPill
import tech.ttox.c0nx0le.ui.theme.LocalC0nX0leColors
import tech.ttox.c0nx0le.ui.theme.rememberAdaptiveViewport
import tech.ttox.c0nx0le.viewmodel.C0nX0leViewModel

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
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = vp.screenPadH, vertical = vp.screenPadV),
                horizontalArrangement = Arrangement.spacedBy(vp.paneGap)
            ) {
                // ── LEFT COCKPIT PANE (47%): Device Hardware Blueprint + Skin & Emulation Deck ──
                Column(
                    modifier = Modifier
                        .weight(0.47f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(vp.sectionGap)
                ) {
                    EsportsSurfaceCard {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (!ext.isOledStealth) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_ttox_circuit),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(vp.bannerHeight)
                                        .alpha(0.24f)
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(vp.bannerHeight)
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color.Transparent, MaterialTheme.colorScheme.surfaceContainerLow)
                                            )
                                        )
                                )
                            }

                            Column(modifier = Modifier.padding(vp.cardPad), verticalArrangement = Arrangement.spacedBy(vp.sectionGap)) {
                            SectionEyebrow(
                                index = "01",
                                title = "DEVICE TELEMETRY",
                                trailing = {
                                    IconButton(
                                        onClick = { viewModel.refreshHardwareScan() },
                                        modifier = Modifier
                                            .size(28.dp)
                                            .testTag("refresh_hardware_scan_button")
                                    ) {
                                        Icon(
                                            Icons.Default.Refresh,
                                            contentDescription = "Re-scan phone hardware",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularReadinessGauge(
                                    scorePercent = report.compatibilityScorePercent,
                                    modifier = Modifier.size(vp.readinessGaugeSize)
                                )

                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text(
                                        text = "${report.manufacturer} ${report.model}",
                                        style = MaterialTheme.typography.titleLarge,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "API ${report.androidSdkInt}  •  ${report.displayRefreshHz}Hz  •  ${report.hapticTier.label}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )

                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        StatMicroBadge("RDY $supportedCount", ext.readyStatus)
                                        StatMicroBadge("FBK $fallbackCount", ext.fallbackStatus)
                                        StatMicroBadge("OPT $optInCount", MaterialTheme.colorScheme.primary)
                                        StatMicroBadge("N/A $unsupportedCount", MaterialTheme.colorScheme.onSurfaceVariant)
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Icon(Icons.Default.Thermostat, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(13.dp))
                                            Text(
                                                "${liveSensors.thermalGuardState.label} • ${report.batteryPercent}%",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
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
                }

                EsportsSurfaceCard {
                    Column(modifier = Modifier.padding(vp.cardPad), verticalArrangement = Arrangement.spacedBy(vp.sectionGap)) {
                        SectionEyebrow(index = "02", title = "HARDWARE SKIN & EMULATION")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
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

                Button(
                    onClick = onLaunchGamepad,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(vp.primaryButtonHeight)
                        .testTag("launch_gamepad_button")
                ) {
                    Icon(Icons.Default.Gamepad, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("DEPLOY FULL-SCREEN GAMEPAD", style = MaterialTheme.typography.labelLarge)
                }
            }

            // ── RIGHT COCKPIT PANE (53%): Zero-Trust Hybrid Link Terminal ──
            EsportsSurfaceCard(
                accentColor = if (telemetry.connected) ext.readyStatus else null,
                modifier = Modifier
                    .weight(0.53f)
                    .fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(vp.cardPad),
                    verticalArrangement = Arrangement.spacedBy(vp.sectionGap)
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

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                HardwareTerminalField(
                                    label = if (selectedTransport == TransportMode.USB_BRIDGE) "USB / ADB Host" else "PC LAN Address",
                                    value = hostIp,
                                    onValueChange = { viewModel.updateConnectionFields(it, hostPort, pin) },
                                    modifier = Modifier
                                        .weight(1.5f)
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

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                HardwareTerminalField(
                                    label = "6-Digit HMAC-SHA256 Pairing PIN",
                                    value = pin,
                                    onValueChange = { viewModel.updateConnectionFields(hostIp, hostPort, it) },
                                    keyboardType = KeyboardType.Number,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("pairing_pin_input")
                                )
                                val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
                                HardwareSegmentTab(
                                    label = "PASTE URI",
                                    selected = false,
                                    accent = MaterialTheme.colorScheme.secondary,
                                    onClick = {
                                        val txt = clipboard.getText()?.text.orEmpty()
                                        viewModel.applyPairingUri(txt)
                                    },
                                    modifier = Modifier
                                        .height(44.dp)
                                        .testTag("paste_pair_uri_button")
                                )
                                if (selectedTransport == TransportMode.WIFI_UDP) {
                                    HardwareSegmentTab(
                                        label = "mDNS SCAN",
                                        selected = discoveredHosts.isNotEmpty(),
                                        onClick = { viewModel.scanLanHosts() },
                                        modifier = Modifier
                                            .height(44.dp)
                                            .testTag("scan_lan_button")
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(ext.recessedWell)
                                    .border(0.8.dp, ext.bezelHairline, RoundedCornerShape(7.dp))
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = if (selectedTransport == TransportMode.USB_BRIDGE) {
                                        "WIRED BRIDGE // Run 'pc-bridge/c0nx0le_bridge.py' + 'adb reverse udp:55100 udp:55100' (127.0.0.1) for sub-2 ms + real PC rumble."
                                    } else {
                                        "ZERO-TRUST UDP // Run 'pc-bridge/c0nx0le_bridge.py --pin $pin' on CachyOS/Windows. Status: ${telemetry.pairedHostName}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (discoveredHosts.isNotEmpty()) {
                                discoveredHosts.forEach { host ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(ext.readyStatus.copy(alpha = 0.12f))
                                            .border(0.8.dp, ext.readyStatus.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Default.Radar, contentDescription = null, tint = ext.readyStatus, modifier = Modifier.size(14.dp))
                                            Text("${host.name} (${host.host}:${host.port})", style = MaterialTheme.typography.labelMedium)
                                        }
                                        HardwareSegmentTab("SELECT", true, { viewModel.applyDiscoveredHost(host) })
                                    }
                                }
                            }
                        }

                        TransportMode.DSU_CEMUHOOK -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(ext.recessedWell)
                                    .border(0.8.dp, ext.bezelHairline, RoundedCornerShape(7.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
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
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(ext.recessedWell)
                                    .border(0.8.dp, ext.bezelHairline, RoundedCornerShape(7.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("Driverless Bluetooth Classic HID Gamepad", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "Exposes a native 16-button, 4×16-bit stick, 2×8-bit trigger HID report descriptor via BluetoothHidDevice — zero PC companion required.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (bondedBt.isNotEmpty()) {
                                    Text(
                                        "TAP PAIRED PC TO CONNECT HID:",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                                        Text(
                                            "Pair your PC in Android Bluetooth settings, then tap ESTABLISH BT LINK.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.weight(1f))

                    Button(
                        onClick = { viewModel.toggleConnection() },
                        shape = RoundedCornerShape(8.dp),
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
                        Icon(Icons.Default.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (telemetry.connected) "DISCONNECT (FAIL-SAFE NEUTRAL)" else "ESTABLISH ${selectedTransport.shortCode} LINK",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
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
            .clip(RoundedCornerShape(4.dp))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 5.dp, vertical = 2.dp)
    )
}

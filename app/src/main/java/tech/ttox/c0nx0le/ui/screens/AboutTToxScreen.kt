/*
 * Copyright (c) TTox.Tech — https://www.ttox.tech | contact@ttox.tech
 * C0nX0le — 04 // TTox.Tech Flagship Hardware Passport, Wire Protocol & Supply-Chain SBOM
 */
package tech.ttox.c0nx0le.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import tech.ttox.c0nx0le.BuildConfig
import tech.ttox.c0nx0le.R
import tech.ttox.c0nx0le.ui.components.C0nX0leMonogramIcon
import tech.ttox.c0nx0le.ui.components.CarbonChassisBackdrop
import tech.ttox.c0nx0le.ui.components.EsportsSurfaceCard
import tech.ttox.c0nx0le.ui.components.SectionEyebrow
import tech.ttox.c0nx0le.ui.components.StatusPill
import tech.ttox.c0nx0le.ui.theme.LocalC0nX0leColors
import tech.ttox.c0nx0le.ui.theme.rememberAdaptiveViewport

@Composable
fun AboutTToxScreen() {
    val ext = LocalC0nX0leColors.current

    CarbonChassisBackdrop(textureAlpha = 0.14f) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val vp = rememberAdaptiveViewport(maxWidth, maxHeight)
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = vp.screenPadH, vertical = vp.screenPadV)
                    .testTag("about_ttox_screen"),
                horizontalArrangement = Arrangement.spacedBy(vp.paneGap)
            ) {
                // ── LEFT PASSPORT PANE (47%): Brand Provenance + Supply-Chain SBOM ──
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
                                        .alpha(0.32f)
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
                                    index = "04",
                                    title = "HARDWARE PASSPORT",
                                    trailing = { StatusPill(text = "v${BuildConfig.VERSION_NAME}", color = MaterialTheme.colorScheme.primary) }
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    C0nX0leMonogramIcon(
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(vp.monogramHeaderSize)
                                    )
                                Column {
                                    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
                                    Text(
                                        "Engineered by ${stringResource(R.string.publisher_name)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(text = "ZERO ADS", color = ext.readyStatus)
                                StatusPill(text = "ZERO TRACKERS", color = ext.readyStatus)
                                StatusPill(text = "ZERO STORAGE PERM", color = MaterialTheme.colorScheme.primary)
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(ext.recessedWell)
                                    .border(0.8.dp, ext.bezelHairline, RoundedCornerShape(7.dp))
                                    .padding(10.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        "WEB   ${stringResource(R.string.publisher_website)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        "MAIL  ${stringResource(R.string.publisher_email)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        "PKG   ${BuildConfig.APPLICATION_ID}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                EsportsSurfaceCard {
                    Column(modifier = Modifier.padding(vp.cardPad), verticalArrangement = Arrangement.spacedBy(vp.sectionGap)) {
                        SectionEyebrow(index = "05", title = "MINIMAL SUPPLY-CHAIN SBOM")
                        SbomRow("UI & Lifecycle", "AndroidX Core, Activity, Lifecycle, Navigation, Compose BOM")
                        SbomRow("Serialization", "Kotlin Coroutines + kotlinx.serialization-json (local vault)")
                        SbomRow("Hardware & Crypto", "Pure Android SDK: DatagramSocket, NsdManager, BluetoothHidDevice, SensorManager, VibratorManager, javax.crypto.Mac")
                        SbomRow("Third-Party Bloat", "0 ad SDKs • 0 analytics • 0 HTTP wrappers • 0 ORM/DI frameworks")
                    }
                }
            }

            // ── RIGHT SPECIFICATION PANE (53%): Open Wire Protocols & Play Privacy Pledge ──
            Column(
                modifier = Modifier
                    .weight(0.53f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(vp.sectionGap)
            ) {
                EsportsSurfaceCard {
                    Column(modifier = Modifier.padding(vp.cardPad), verticalArrangement = Arrangement.spacedBy(vp.sectionGap)) {
                        SectionEyebrow(index = "06", title = "OPEN WIRE PROTOCOLS")
                        SpecBlock(
                            "Wi-Fi UDP + HMAC-SHA256 (:55100)",
                            "40-byte binary frame (32B state payload + 8B truncated HMAC tag) keyed from 6-digit PIN with monotonic replay guard for PC ViGEmBus (XInput / DualSense) & Linux uinput."
                        )
                        SpecBlock(
                            "USB Wired Bridge (127.0.0.1 / RNDIS)",
                            "Connect via Android USB Tethering or 'adb reverse udp:55100 udp:55100' for sub-2 ms zero-jitter tournament wired play while charging."
                        )
                        SpecBlock(
                            "Cemuhook DSU Motion Server (:26760)",
                            "Native CRC32 DSUS v1001 6-axis gyro, accelerometer, sticks, touchpad, and buttons consumable directly by Cemu, Dolphin, Yuzu/Ryujinx, and DS4Windows."
                        )
                        SpecBlock(
                            "Driverless Bluetooth Classic HID",
                            "Compliant 16-button, 4×16-bit stick, 2×8-bit trigger HID descriptor via Android BluetoothHidDevice — zero PC software needed."
                        )
                    }
                }

                EsportsSurfaceCard {
                    Column(modifier = Modifier.padding(vp.cardPad), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SectionEyebrow(index = "07", title = "GOOGLE PLAY PRIVACY PLEDGE")
                        Text(
                            "• Zero Storage & Zero Location permissions (SAF JSON profiles + Bluetooth neverForLocation).\n" +
                                "• Opt-in Mic & Front Camera run 100% locally in memory behind Prominent Disclosure and never leave the device.\n" +
                                "• Independent peripheral software by TTox.Tech — not affiliated with Microsoft or Sony.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun SbomRow(layer: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(layer.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun SpecBlock(title: String, body: String) {
    val ext = LocalC0nX0leColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(7.dp))
            .background(ext.recessedWell)
            .border(0.8.dp, ext.bezelHairline, RoundedCornerShape(7.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

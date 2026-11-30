/*
 * Copyright (c) TTox.Tech — https://www.ttox.tech | contact@ttox.tech
 * C0nX0le — Zero-Third-Party Local JSON Profile Vault & SAF Import/Export Repository
 */
package tech.ttox.c0nx0le.data

import android.content.Context
import android.net.Uri
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import tech.ttox.c0nx0le.model.ControllerSkin
import tech.ttox.c0nx0le.model.EmulationTarget
import tech.ttox.c0nx0le.model.GyroActivationMode
import tech.ttox.c0nx0le.model.LayoutProfile
import tech.ttox.c0nx0le.model.ResponseCurve
import java.io.File

class ProfileRepository(private val context: Context) {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val storageFile: File
        get() = File(context.filesDir, "c0nx0le_profiles_v1.json")

    fun loadProfiles(): List<LayoutProfile> {
        return try {
            if (!storageFile.exists()) {
                val defaults = builtInPresets()
                saveProfiles(defaults)
                defaults
            } else {
                val raw = storageFile.readText(Charsets.UTF_8)
                val parsed = json.decodeFromString<List<LayoutProfile>>(raw)
                if (parsed.isEmpty()) builtInPresets() else parsed
            }
        } catch (_: Throwable) {
            builtInPresets()
        }
    }

    fun saveProfiles(profiles: List<LayoutProfile>) {
        try {
            storageFile.writeText(json.encodeToString(profiles), Charsets.UTF_8)
        } catch (_: Throwable) {
        }
    }

    fun serializeSingleProfile(profile: LayoutProfile): String = json.encodeToString(profile)

    fun deserializeSingleProfile(rawJson: String): LayoutProfile? {
        return try {
            json.decodeFromString<LayoutProfile>(rawJson)
        } catch (_: Throwable) {
            null
        }
    }

    fun exportProfileToUri(uri: Uri, profile: LayoutProfile): Boolean {
        return try {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(serializeSingleProfile(profile).toByteArray(Charsets.UTF_8))
            }
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun importProfileFromUri(uri: Uri): LayoutProfile? {
        return try {
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: return null
            deserializeSingleProfile(text)
        } catch (_: Throwable) {
            null
        }
    }

    companion object {
        fun builtInPresets(): List<LayoutProfile> = listOf(
            LayoutProfile(
                id = "preset_xbox_fps",
                name = "X-Style Velocity FPS",
                genre = "Competitive Shooter • XInput",
                skin = ControllerSkin.XBOX_VELOCITY,
                emulationTarget = EmulationTarget.XBOX_XINPUT,
                responseCurve = ResponseCurve.DUAL_ZONE,
                gyroEnabled = true,
                gyroActivationMode = GyroActivationMode.TRIGGER_L2,
                flickStickEnabled = true,
                dualStageTriggersEnabled = true,
                rearTapPaddlesEnabled = true
            ),
            LayoutProfile(
                id = "preset_ps_tactical",
                name = "P-Style DualSense Pro",
                genre = "Action & Emulation • DualSense",
                skin = ControllerSkin.PLAYSTATION_PULSE,
                emulationTarget = EmulationTarget.DUALSENSE_PS,
                responseCurve = ResponseCurve.S_CURVE,
                gyroEnabled = true,
                gyroActivationMode = GyroActivationMode.ALWAYS_ON,
                dualStageTriggersEnabled = true,
                boundaryDetentsEnabled = true
            ),
            LayoutProfile(
                id = "preset_racing_wheel",
                name = "Tilt-Racing Sim Wheel",
                genre = "Sim Racing • Roll Steering",
                skin = ControllerSkin.TACTICAL_CARBON,
                emulationTarget = EmulationTarget.XBOX_XINPUT,
                responseCurve = ResponseCurve.LINEAR,
                gyroEnabled = false,
                tiltSteeringEnabled = true,
                tiltSteeringMaxDeg = 50f,
                dualStageTriggersEnabled = true
            ),
            LayoutProfile(
                id = "preset_a11y_onehand",
                name = "One-Handed Inclusive A11y",
                genre = "Accessibility • High Contrast",
                skin = ControllerSkin.HIGH_CONTRAST_A11Y,
                emulationTarget = EmulationTarget.BLUETOOTH_HID,
                responseCurve = ResponseCurve.S_CURVE,
                stickyTriggerLatchA11y = true,
                oneHandedMode = true,
                ffittsHitExpansion = true
            ),
            LayoutProfile(
                id = "preset_oled_stealth",
                name = "OLED Carbon Marathon",
                genre = "Zero Burn-In • Night Session",
                skin = ControllerSkin.OLED_STEALTH,
                emulationTarget = EmulationTarget.XBOX_XINPUT,
                oledBurnInShift = true,
                ambientAutoContrast = true
            )
        )
    }
}

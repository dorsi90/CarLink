package com.carlink.app.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.carlink.app.R
import com.carlink.core.settings.AdvancedSetting
import com.carlink.core.settings.Control

/** UI translations keep engine setting keys and stored option values unchanged. */
@Composable
internal fun localizedAdvancedSetting(setting: AdvancedSetting): AdvancedSetting {
    val ids = when (setting.id) {
        "cp_scale" -> R.string.carlink_advanced_cp_scale_title to R.string.carlink_advanced_cp_scale_description
        "cp_fps" -> R.string.carlink_advanced_cp_fps_title to R.string.carlink_advanced_cp_fps_description
        "cp_width" -> R.string.carlink_advanced_cp_width_title to R.string.carlink_advanced_cp_width_description
        "cp_dock" -> R.string.carlink_advanced_cp_dock_title to R.string.carlink_advanced_cp_dock_description
        "cp_hide_top" -> R.string.carlink_advanced_cp_hide_top_title to R.string.carlink_advanced_cp_hide_top_description
        "cp_hide_bottom" -> R.string.carlink_advanced_cp_hide_bottom_title to R.string.carlink_advanced_cp_hide_bottom_description
        "cp_hevc" -> R.string.carlink_advanced_cp_hevc_title to R.string.carlink_advanced_cp_hevc_description
        "cp_adapt_pip" -> R.string.carlink_advanced_cp_adapt_pip_title to R.string.carlink_advanced_cp_adapt_pip_description
        "cp_direct_output" -> R.string.carlink_advanced_cp_direct_output_title to R.string.carlink_advanced_cp_direct_output_description
        "cp_hevc_sw" -> R.string.carlink_advanced_cp_hevc_sw_title to R.string.carlink_advanced_cp_hevc_sw_description
        "cp_smooth" -> R.string.carlink_advanced_cp_smooth_title to R.string.carlink_advanced_cp_smooth_description
        "cp_media_stream" -> R.string.carlink_advanced_cp_media_stream_title to R.string.carlink_advanced_cp_media_stream_description
        "cp_nav_stream" -> R.string.carlink_advanced_cp_nav_stream_title to R.string.carlink_advanced_cp_nav_stream_description
        "cp_focus" -> R.string.carlink_advanced_cp_focus_title to R.string.carlink_advanced_cp_focus_description
        "cp_yield" -> R.string.carlink_advanced_cp_yield_title to R.string.carlink_advanced_cp_yield_description
        "cp_buffered_music" -> R.string.carlink_advanced_cp_buffered_music_title to R.string.carlink_advanced_cp_buffered_music_description
        "cp_echo" -> R.string.carlink_advanced_cp_echo_title to R.string.carlink_advanced_cp_echo_description
        "cp_voice" -> R.string.carlink_advanced_cp_voice_title to R.string.carlink_advanced_cp_voice_description
        "cp_p2p_channel" -> R.string.carlink_advanced_cp_p2p_channel_title to R.string.carlink_advanced_cp_p2p_channel_description
        "cp_usb_charging" -> R.string.carlink_advanced_cp_usb_charging_title to R.string.carlink_advanced_cp_usb_charging_description
        "cp_fingers" -> R.string.carlink_advanced_cp_fingers_title to R.string.carlink_advanced_cp_fingers_description
        "cp_debug" -> R.string.carlink_advanced_cp_debug_title to R.string.carlink_advanced_cp_debug_description
        "aa_resolution" -> R.string.carlink_advanced_aa_resolution_title to R.string.carlink_advanced_aa_resolution_description
        "aa_fps" -> R.string.carlink_advanced_aa_fps_title to R.string.carlink_advanced_aa_fps_description
        "aa_dpi" -> R.string.carlink_advanced_aa_dpi_title to R.string.carlink_advanced_aa_dpi_description
        "aa_codec" -> R.string.carlink_advanced_aa_codec_title to R.string.carlink_advanced_aa_codec_description
        "aa_screen_mode" -> R.string.carlink_advanced_aa_screen_mode_title to R.string.carlink_advanced_aa_screen_mode_description
        "aa_stretch" -> R.string.carlink_advanced_aa_stretch_title to R.string.carlink_advanced_aa_stretch_description
        "aa_sw_decode" -> R.string.carlink_advanced_aa_sw_decode_title to R.string.carlink_advanced_aa_sw_decode_description
        "aa_view_mode" -> R.string.carlink_advanced_aa_view_mode_title to R.string.carlink_advanced_aa_view_mode_description
        "aa_sw_decoder" -> R.string.carlink_advanced_aa_sw_decoder_title to R.string.carlink_advanced_aa_sw_decoder_description
        "aa_sink" -> R.string.carlink_advanced_aa_sink_title to R.string.carlink_advanced_aa_sink_description
        "aa_separate" -> R.string.carlink_advanced_aa_separate_title to R.string.carlink_advanced_aa_separate_description
        "aa_static_focus" -> R.string.carlink_advanced_aa_static_focus_title to R.string.carlink_advanced_aa_static_focus_description
        "aa_playback_focus" -> R.string.carlink_advanced_aa_playback_focus_title to R.string.carlink_advanced_aa_playback_focus_description
        "aa_mic_source" -> R.string.carlink_advanced_aa_mic_source_title to R.string.carlink_advanced_aa_mic_source_description
        "aa_mic_aec" -> R.string.carlink_advanced_aa_mic_aec_title to R.string.carlink_advanced_aa_mic_aec_description
        "aa_mic_ns" -> R.string.carlink_advanced_aa_mic_ns_title to R.string.carlink_advanced_aa_mic_ns_description
        "aa_mic_agc" -> R.string.carlink_advanced_aa_mic_agc_title to R.string.carlink_advanced_aa_mic_agc_description
        "aa_aac" -> R.string.carlink_advanced_aa_aac_title to R.string.carlink_advanced_aa_aac_description
        "aa_rotary" -> R.string.carlink_advanced_aa_rotary_title to R.string.carlink_advanced_aa_rotary_description
        "aa_media_keys" -> R.string.carlink_advanced_aa_media_keys_title to R.string.carlink_advanced_aa_media_keys_description
        "aa_version_exchange" -> R.string.carlink_advanced_aa_version_exchange_title to R.string.carlink_advanced_aa_version_exchange_description
        "aa_p2p_24" -> R.string.carlink_advanced_aa_p2p_24_title to R.string.carlink_advanced_aa_p2p_24_description
        "aa_p2p_channel" -> R.string.carlink_advanced_aa_p2p_channel_title to R.string.carlink_advanced_aa_p2p_channel_description
        "aa_quick_reconnect" -> R.string.carlink_advanced_aa_quick_reconnect_title to R.string.carlink_advanced_aa_quick_reconnect_description
        "aa_fps_counter" -> R.string.carlink_advanced_aa_fps_counter_title to R.string.carlink_advanced_aa_fps_counter_description
        "aa_low_latency" -> R.string.carlink_advanced_aa_low_latency_title to R.string.carlink_advanced_aa_low_latency_description
        else -> return setting
    }
    val control = setting.control
    val translatedControl = if (control is Control.Choice) Control.Choice(
        control.options.map { it.copy(label = advancedOptionLabel(it.label)) }, control.read, control.write,
    ) else control
    return setting.copy(title = stringResource(ids.first), description = stringResource(ids.second), control = translatedControl)
}

@Composable
private fun advancedOptionLabel(label: String): String {
    val id = when (label) {
        "Automatic" -> R.string.carlink_advanced_option_0
        "Media" -> R.string.carlink_advanced_option_1
        "Alarm" -> R.string.carlink_advanced_option_2
        "Notification" -> R.string.carlink_advanced_option_3
        "System" -> R.string.carlink_advanced_option_4
        "Accessibility" -> R.string.carlink_advanced_option_5
        "250 mm (largest)" -> R.string.carlink_advanced_option_6
        "400 mm (smallest)" -> R.string.carlink_advanced_option_7
        "Driver side" -> R.string.carlink_advanced_option_8
        "Bottom" -> R.string.carlink_advanced_option_9
        "Automatic, 2.4 GHz" -> R.string.carlink_advanced_option_10
        "Automatic, 5 GHz" -> R.string.carlink_advanced_option_11
        "Channel 1" -> R.string.carlink_advanced_option_12
        "Channel 6" -> R.string.carlink_advanced_option_13
        "Channel 11" -> R.string.carlink_advanced_option_14
        "Channel 36" -> R.string.carlink_advanced_option_15
        "Channel 149" -> R.string.carlink_advanced_option_16
        "Normal" -> R.string.carlink_advanced_option_17
        "Reduced (1.5 A)" -> R.string.carlink_advanced_option_18
        "Low (0.5 A)" -> R.string.carlink_advanced_option_19
        "Two fingers" -> R.string.carlink_advanced_option_20
        "Three fingers" -> R.string.carlink_advanced_option_21
        "Four fingers" -> R.string.carlink_advanced_option_22
        "100 (widescreen layout)" -> R.string.carlink_advanced_option_23
        "Full screen" -> R.string.carlink_advanced_option_24
        "Full screen, avoid the notch" -> R.string.carlink_advanced_option_25
        "Keep the status bar" -> R.string.carlink_advanced_option_26
        "Keep both bars" -> R.string.carlink_advanced_option_27
        "Head unit's own" -> R.string.carlink_advanced_option_28
        "Built-in FFmpeg" -> R.string.carlink_advanced_option_29
        "Always" -> R.string.carlink_advanced_option_30
        "Never" -> R.string.carlink_advanced_option_31
        "Raw microphone" -> R.string.carlink_advanced_option_32
        "Voice recognition" -> R.string.carlink_advanced_option_33
        "Voice communication" -> R.string.carlink_advanced_option_34
        "Bluetooth headset" -> R.string.carlink_advanced_option_35
        "Unless Bluetooth audio is on" -> R.string.carlink_advanced_option_36
        else -> return label
    }
    return stringResource(id)
}

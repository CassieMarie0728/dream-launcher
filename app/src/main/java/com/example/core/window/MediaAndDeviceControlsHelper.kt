package com.example.core.window

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.provider.Settings
import android.view.KeyEvent
import com.example.core.data.local.AppEntry
import com.example.notifications.BlackoutNotificationListenerService

data class MediaDeckSnapshot(
    val trackTitle: String?,
    val artist: String?,
    val sourcePackage: String?,
    val isPlaying: Boolean,
    val volumeCurrent: Int,
    val volumeMax: Int,
    val isMuted: Boolean,
    val outputRouteLabel: String
)

enum class SystemPanelTarget {
    INTERNET,
    BLUETOOTH,
    DISPLAY
}

object MediaAndDeviceControlsHelper {

    fun readMediaDeckSnapshot(context: Context): MediaDeckSnapshot {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val volumeCurrent = runCatching { am?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0 }.getOrDefault(0)
        val volumeMax = runCatching { am?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15 }.getOrDefault(15).coerceAtLeast(1)
        val isMuted = runCatching {
            am?.isStreamMute(AudioManager.STREAM_MUSIC) ?: (volumeCurrent == 0)
        }.getOrDefault(volumeCurrent == 0)

        val outputRouteLabel = readAudioOutputRoute(am)

        var trackTitle: String? = null
        var artist: String? = null
        var sourcePackage: String? = null
        var isPlaying = runCatching { am?.isMusicActive == true }.getOrDefault(false)

        // Safely read active MediaSession metadata only if Notification Access is already active
        runCatching {
            if (BlackoutNotificationListenerService.isNotificationAccessEnabled(context)) {
                val msm = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
                val component = ComponentName(context, BlackoutNotificationListenerService::class.java)
                val controllers = msm?.getActiveSessions(component).orEmpty()
                val primary = controllers.firstOrNull {
                    it.playbackState?.state == PlaybackState.STATE_PLAYING
                } ?: controllers.firstOrNull()

                if (primary != null) {
                    val meta = primary.metadata
                    trackTitle = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
                        ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
                    artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                        ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
                    sourcePackage = primary.packageName
                    val state = primary.playbackState?.state
                    if (state != null) {
                        isPlaying = state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING
                    }
                }
            }
        }

        return MediaDeckSnapshot(
            trackTitle = trackTitle?.takeIf { it.isNotBlank() },
            artist = artist?.takeIf { it.isNotBlank() },
            sourcePackage = sourcePackage,
            isPlaying = isPlaying,
            volumeCurrent = volumeCurrent,
            volumeMax = volumeMax,
            isMuted = isMuted,
            outputRouteLabel = outputRouteLabel
        )
    }

    private fun readAudioOutputRoute(am: AudioManager?): String {
        if (am == null) return "SPEAKER"
        return runCatching {
            val devices = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            when {
                devices.any {
                    it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                        it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                        it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                        it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER
                } -> "BT AUDIO"
                devices.any {
                    it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                        it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                        it.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                        it.type == AudioDeviceInfo.TYPE_USB_DEVICE
                } -> "WIRED"
                else -> "SPEAKER"
            }
        }.getOrDefault("SPEAKER")
    }

    fun dispatchMediaKey(context: Context, keyCode: Int): Boolean {
        return runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
            am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
            true
        }.getOrDefault(false)
    }

    fun adjustMediaVolume(context: Context, delta: Int) {
        runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            val dir = when {
                delta > 0 -> AudioManager.ADJUST_RAISE
                delta < 0 -> AudioManager.ADJUST_LOWER
                else -> AudioManager.ADJUST_SAME
            }
            am.adjustStreamVolume(AudioManager.STREAM_MUSIC, dir, 0)
        }
    }

    fun toggleMediaMute(context: Context) {
        runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_TOGGLE_MUTE, 0)
        }
    }

    fun readRingerModeLabel(context: Context): String {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return "NORMAL"
        return when (runCatching { am.ringerMode }.getOrDefault(AudioManager.RINGER_MODE_NORMAL)) {
            AudioManager.RINGER_MODE_SILENT -> "SILENT"
            AudioManager.RINGER_MODE_VIBRATE -> "VIBRATE"
            else -> "RING"
        }
    }

    fun cycleRingerMode(context: Context): String {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return "RING"
        val current = runCatching { am.ringerMode }.getOrDefault(AudioManager.RINGER_MODE_NORMAL)
        val next = when (current) {
            AudioManager.RINGER_MODE_NORMAL -> AudioManager.RINGER_MODE_VIBRATE
            AudioManager.RINGER_MODE_VIBRATE -> AudioManager.RINGER_MODE_SILENT
            else -> AudioManager.RINGER_MODE_NORMAL
        }
        try {
            am.ringerMode = next
        } catch (_: SecurityException) {
            // Android requires Notification Policy Access on some devices to enter RINGER_MODE_SILENT;
            // fall back cleanly to toggling Normal <-> Vibrate.
            val fallback = if (current == AudioManager.RINGER_MODE_VIBRATE) {
                AudioManager.RINGER_MODE_NORMAL
            } else {
                AudioManager.RINGER_MODE_VIBRATE
            }
            runCatching { am.ringerMode = fallback }
        }
        return readRingerModeLabel(context)
    }

    fun openSystemPanel(context: Context, target: SystemPanelTarget): Boolean {
        val intent = when (target) {
            SystemPanelTarget.INTERNET -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
                } else {
                    Intent(Settings.ACTION_WIFI_SETTINGS)
                }
            }
            SystemPanelTarget.BLUETOOTH -> Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
            SystemPanelTarget.DISPLAY -> Intent(Settings.ACTION_DISPLAY_SETTINGS)
        }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        return runCatching {
            context.startActivity(intent)
            true
        }.getOrElse {
            if (target == SystemPanelTarget.INTERNET) {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                    true
                }.getOrDefault(false)
            } else {
                false
            }
        }
    }

    fun selectTopFrequentApps(apps: List<AppEntry>, limit: Int = 5): List<AppEntry> {
        return apps
            .filter { !it.isHidden }
            .sortedWith(
                compareByDescending<AppEntry> { it.usageCount }
                    .thenByDescending { it.isFavorite }
                    .thenBy { (it.customLabel ?: it.label).lowercase() }
            )
            .take(limit)
    }

    fun formatCountdown(seconds: Int): String {
        val clamped = seconds.coerceAtLeast(0)
        val mins = clamped / 60
        val secs = clamped % 60
        return "%02d:%02d".format(mins, secs)
    }
}

package com.example.dualaudio

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.provider.Settings

enum class Status { SUPPORTED, UNSUPPORTED, UNKNOWN }

data class Check(val title: String, val status: Status, val detail: String)

class CapabilityRepository(private val context: Context) {

    private val audio = context.getSystemService(AudioManager::class.java)

    fun runChecks(): List<Check> = listOf(
        device(),
        vivoVersion(),
        multiAudioFocus(),
        dumpPermission(),
        activePlayers(),
        mediaSessions(),
        perAppVolume(),
        simultaneousControl()
    )

    private fun device() = Check(
        "Device",
        Status.SUPPORTED,
        "${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE} " +
            "(API ${Build.VERSION.SDK_INT}), build ${Build.DISPLAY}"
    )

    private fun vivoVersion(): Check {
        val keys = listOf("ro.vivo.os.name", "ro.vivo.os.version", "ro.vivo.os.build.display.id")
        val values = keys.map { getProp(it) }.filter { it.isNotBlank() }
        return if (values.isEmpty()) {
            Check("Vivo OS version", Status.UNKNOWN, "Not readable. Check Settings > About phone.")
        } else {
            Check("Vivo OS version", Status.SUPPORTED, values.joinToString(", "))
        }
    }

    private fun getProp(key: String): String = try {
        val process = ProcessBuilder("getprop", key).start()
        process.inputStream.bufferedReader().use { it.readText().trim() }
    } catch (e: Exception) {
        ""
    }

    private fun multiAudioFocus(): Check {
        val title = "multi_audio_focus_enabled"
        return try {
            val value = Settings.System.getInt(context.contentResolver, title)
            Check(
                title, Status.UNKNOWN,
                "Value is $value. A value of 1 does not prove Vivo honours it. Test with two apps."
            )
        } catch (e: Settings.SettingNotFoundException) {
            Check(title, Status.UNKNOWN, "Not set on this phone (Android default is off).")
        } catch (e: SecurityException) {
            Check(title, Status.UNKNOWN, "Android blocked this app from reading it.")
        }
    }

    private fun dumpPermission(): Check {
        val granted = context.checkSelfPermission("android.permission.DUMP") ==
            PackageManager.PERMISSION_GRANTED
        return Check(
            "DUMP permission (one-time ADB)",
            if (granted) Status.SUPPORTED else Status.UNSUPPORTED,
            if (granted) "Granted. Session volume control can be tested in the next stage."
            else "Not granted. Normal apps do not get it."
        )
    }

    /** Android hides which app owns each player from normal apps. */
    private fun activePlayers(): Check {
        val configs = audio.activePlaybackConfigurations
        val media = configs.count { it.audioAttributes.usage == AudioAttributes.USAGE_MEDIA }
        return Check(
            "Active audio players",
            Status.SUPPORTED,
            "${configs.size} active, $media of them media. App names are hidden by Android."
        )
    }

    private fun mediaSessions(): Check {
        val title = "Apps with media sessions"
        return try {
            val manager = context.getSystemService(MediaSessionManager::class.java)
            val sessions = manager.getActiveSessions(
                ComponentName(context, PlaybackListenerService::class.java)
            )
            val lines = sessions.map {
                val state = if (it.playbackState?.state == PlaybackState.STATE_PLAYING) {
                    "playing"
                } else {
                    "not playing"
                }
                "${appName(it.packageName)}: $state"
            }
            Check(
                title, Status.SUPPORTED,
                if (lines.isEmpty()) "No sessions right now." else lines.joinToString("\n")
            )
        } catch (e: SecurityException) {
            Check(title, Status.UNKNOWN, "Turn on notification access to see them.")
        }
    }

    private fun appName(packageName: String): String = try {
        val pm = context.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
    } catch (e: PackageManager.NameNotFoundException) {
        packageName
    }

    private fun perAppVolume() = Check(
        "Per-app volume from this app",
        Status.UNSUPPORTED,
        "Not available in this build. Check Vivo's Sound & vibration settings for a built-in option."
    )

    private fun simultaneousControl() = Check(
        "Turn on simultaneous audio from this app",
        Status.UNSUPPORTED,
        "A normal app cannot change how other apps handle audio focus."
    )
}

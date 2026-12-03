package com.example.maya

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import org.json.JSONObject

object PhoneActions {

    // हिंदी में बोले ऐप के नाम को अंग्रेज़ी नाम से जोड़ने के लिए
    private val aliases = mapOf(
        "यूट्यूब" to "youtube",
        "व्हाट्सएप" to "whatsapp",
        "वॉट्सऐप" to "whatsapp",
        "कैमरा" to "camera",
        "गैलरी" to "gallery",
        "गूगल" to "google",
        "क्रोम" to "chrome",
        "मैप्स" to "maps",
        "सेटिंग" to "settings"
    )

    fun run(c: Context, name: String, input: JSONObject): String {
        return try {
            when (name) {
                "open_camera" -> {
                    start(c, Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
                    "कैमरा खुल गया"
                }
                "open_app" -> openApp(c, input.getString("app_name"))
                "open_settings" -> openSettings(c, input.optString("page", "main"))
                "torch" -> torch(c, input.getBoolean("on"))
                "set_alarm" -> {
                    val i = Intent(AlarmClock.ACTION_SET_ALARM)
                        .putExtra(AlarmClock.EXTRA_HOUR, input.getInt("hour"))
                        .putExtra(AlarmClock.EXTRA_MINUTES, input.getInt("minute"))
                        .putExtra(AlarmClock.EXTRA_MESSAGE, input.optString("label", "माया अलार्म"))
                        .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
                    start(c, i)
                    "अलार्म लग गया"
                }
                "set_timer" -> {
                    val i = Intent(AlarmClock.ACTION_SET_TIMER)
                        .putExtra(AlarmClock.EXTRA_LENGTH, input.getInt("seconds"))
                        .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
                    start(c, i)
                    "टाइमर शुरू हो गया"
                }
                "dial_number" -> {
                    start(c, Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + input.getString("number"))))
                    "डायलर खुल गया, कॉल का बटन आप खुद दबाइए"
                }
                "lock_phone" -> sendGlobal("lock")
                "go_home" -> sendGlobal("home")
                "go_back" -> sendGlobal("back")
                "remember_fact" -> {
                    MemoryStore.addFact(c, input.getString("fact"))
                    "याद रख लिया"
                }
                else -> "यह काम मुझे नहीं आता"
            }
        } catch (e: Exception) {
            "काम नहीं हो पाया: " + (e.message ?: "अज्ञात गड़बड़")
        }
    }

    private fun start(c: Context, i: Intent) {
        // एक्सेसिबिलिटी सर्विस चालू हो तो उसी से खोलो, ताकि बैकग्राउंड में भी काम करे
        val starter: Context = MayaAccessibilityService.instance ?: c
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        starter.startActivity(i)
    }

    private fun openApp(c: Context, wanted: String): String {
        val key = aliases[wanted.trim()] ?: wanted.trim()
        val pm = c.packageManager
        val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = pm.queryIntentActivities(main, 0)
        val match = apps.firstOrNull {
            it.loadLabel(pm).toString().contains(key, ignoreCase = true)
        } ?: return wanted + " नाम का ऐप नहीं मिला"
        val launch = pm.getLaunchIntentForPackage(match.activityInfo.packageName)
            ?: return "ऐप खुल नहीं पाया"
        start(c, launch)
        return match.loadLabel(pm).toString() + " खुल गया"
    }

    private fun openSettings(c: Context, page: String): String {
        val action = when (page.lowercase()) {
            "wifi" -> Settings.ACTION_WIFI_SETTINGS
            "bluetooth" -> Settings.ACTION_BLUETOOTH_SETTINGS
            "display" -> Settings.ACTION_DISPLAY_SETTINGS
            "sound" -> Settings.ACTION_SOUND_SETTINGS
            "battery" -> Intent.ACTION_POWER_USAGE_SUMMARY
            "apps" -> Settings.ACTION_APPLICATION_SETTINGS
            else -> Settings.ACTION_SETTINGS
        }
        start(c, Intent(action))
        return "सेटिंग्स खुल गई"
    }

    private fun torch(c: Context, on: Boolean): String {
        val cm = c.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val id = cm.cameraIdList.firstOrNull {
            cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: return "इस फ़ोन में टॉर्च नहीं मिली"
        cm.setTorchMode(id, on)
        return if (on) "टॉर्च चालू" else "टॉर्च बंद"
    }

    private fun sendGlobal(kind: String): String {
        val svc = MayaAccessibilityService.instance
            ?: return "पहले फ़ोन की एक्सेसिबिलिटी सेटिंग में माया को चालू कीजिए"
        return svc.doGlobal(kind)
    }
}

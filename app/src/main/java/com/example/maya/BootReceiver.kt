package com.example.maya

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED &&
            KeyStore.getSetting(context, "always_on", false)
        ) {
            try {
                context.startForegroundService(Intent(context, MayaService::class.java))
            } catch (e: Exception) {
                // नए एंड्रॉइड में बूट के बाद माइक सर्विस शुरू नहीं हो सकती,
                // ऐसे में ऐप एक बार खोलना पड़ेगा
            }
        }
    }
}

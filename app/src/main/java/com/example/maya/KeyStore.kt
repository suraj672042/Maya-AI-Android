package com.example.maya

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

object KeyStore {
    @Volatile
    private var cached: SharedPreferences? = null

    private fun prefs(c: Context): SharedPreferences {
        cached?.let { return it }
        val app = c.applicationContext
        val created = EncryptedSharedPreferences.create(
            app,
            "maya_secure",
            MasterKey.Builder(app).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
        cached = created
        return created
    }

    fun saveApiKey(c: Context, key: String) {
        prefs(c).edit().putString("api_key", key).apply()
    }

    fun getApiKey(c: Context): String? = prefs(c).getString("api_key", null)

    fun saveSetting(c: Context, name: String, value: Boolean) {
        prefs(c).edit().putBoolean(name, value).apply()
    }

    fun getSetting(c: Context, name: String, def: Boolean): Boolean =
        prefs(c).getBoolean(name, def)

    fun saveString(c: Context, name: String, value: String) {
        prefs(c).edit().putString(name, value).apply()
    }

    fun getString(c: Context, name: String, def: String): String =
        prefs(c).getString(name, def) ?: def
}

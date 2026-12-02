package com.example.maya

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

object KeyStore {
    private fun prefs(c: Context) = EncryptedSharedPreferences.create(
        c, "maya_secure",
        MasterKey.Builder(c).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    fun saveApiKey(c: Context, key: String) = prefs(c).edit().putString("api_key", key).apply()
    fun getApiKey(c: Context): String? = prefs(c).getString("api_key", null)
    fun saveSetting(c: Context, name: String, value: Boolean) = prefs(c).edit().putBoolean(name, value).apply()
    fun getSetting(c: Context, name: String, def: Boolean) = prefs(c).getBoolean(name, def)
}

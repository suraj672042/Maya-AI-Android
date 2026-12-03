package com.example.maya

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController

@Composable
fun SettingRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
fun SettingsScreen(nav: NavController) {
    val ctx = LocalContext.current
    var alwaysOn by remember { mutableStateOf(KeyStore.getSetting(ctx, "always_on", false)) }
    var wakeWord by remember { mutableStateOf(KeyStore.getSetting(ctx, "wake_word", true)) }
    var femaleVoice by remember { mutableStateOf(KeyStore.getSetting(ctx, "female_voice", true)) }
    var memory by remember { mutableStateOf(KeyStore.getSetting(ctx, "memory", true)) }
    var confirmRisky by remember { mutableStateOf(KeyStore.getSetting(ctx, "confirm_risky", true)) }
    var model by remember { mutableStateOf(KeyStore.getString(ctx, "model", ClaudeClient.DEFAULT_MODEL)) }
    var info by remember { mutableStateOf("") }

    Column(
        Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState())
    ) {
        Text("सेटिंग्स", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(16.dp))
        SettingRow("हमेशा चालू रहे (बैकग्राउंड में)", alwaysOn) {
            alwaysOn = it
            KeyStore.saveSetting(ctx, "always_on", it)
        }
        SettingRow("जगाने वाला शब्द इस्तेमाल करें", wakeWord) {
            wakeWord = it
            KeyStore.saveSetting(ctx, "wake_word", it)
        }
        SettingRow("महिला आवाज़", femaleVoice) {
            femaleVoice = it
            KeyStore.saveSetting(ctx, "female_voice", it)
        }
        SettingRow("बातें याद रखें", memory) {
            memory = it
            KeyStore.saveSetting(ctx, "memory", it)
        }
        SettingRow("ज़रूरी काम से पहले पूछें", confirmRisky) {
            confirmRisky = it
            KeyStore.saveSetting(ctx, "confirm_risky", it)
        }
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = model,
            onValueChange = {
                model = it
                KeyStore.saveString(ctx, "model", it.trim())
            },
            label = { Text("एआई मॉडल का नाम") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))
        OutlinedButton(onClick = {
            MemoryStore.clear(ctx)
            info = "बातचीत का इतिहास मिटा दिया"
        }) { Text("बातचीत का इतिहास मिटाएँ") }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = {
            MemoryStore.clearFacts(ctx)
            info = "याद रखी बातें मिटा दीं"
        }) { Text("याद रखी बातें मिटाएँ") }
        if (info.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(info)
        }
        Spacer(Modifier.height(16.dp))
        OutlinedButton(onClick = { nav.navigate("apikey") }) { Text("एपीआई कुंजी बदलें") }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = { nav.popBackStack() }) { Text("वापस") }
    }
}

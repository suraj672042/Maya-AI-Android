package com.example.maya

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
        Switch(checked, onChange)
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

    Column(
        Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState())
    ) {
        Text("सेटिंग्स", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(16.dp))
        SettingRow("हमेशा चालू रहे (बैकग्राउंड में)", alwaysOn) {
            alwaysOn = it; KeyStore.saveSetting(ctx, "always_on", it)
        }
        SettingRow("जगाने वाला शब्द इस्तेमाल करें", wakeWord) {
            wakeWord = it; KeyStore.saveSetting(ctx, "wake_word", it)
        }
        SettingRow("महिला आवाज़", femaleVoice) {
            femaleVoice = it; KeyStore.saveSetting(ctx, "female_voice", it)
        }
        SettingRow("बातें याद रखें", memory) {
            memory = it; KeyStore.saveSetting(ctx, "memory", it)
        }
        SettingRow("ज़रूरी काम से पहले पूछें", confirmRisky) {
            confirmRisky = it; KeyStore.saveSetting(ctx, "confirm_risky", it)
        }
        Spacer(Modifier.height(16.dp))
        OutlinedButton(onClick = { nav.navigate("apikey") }) { Text("एपीआई कुंजी बदलें") }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = { nav.popBackStack() }) { Text("वापस") }
    }
}

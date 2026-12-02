package com.example.maya

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(nav: NavController) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val client = remember { ClaudeClient(ctx) }
    val history = remember { MemoryStore.load(ctx) }
    val holder = remember { arrayOfNulls<VoiceEngine>(1) }
    var status by remember { mutableStateOf("बटन दबाकर बोलिए") }
    var reply by remember { mutableStateOf("") }
    var serviceOn by remember { mutableStateOf(KeyStore.getSetting(ctx, "always_on", false)) }

    DisposableEffect(Unit) {
        val v = VoiceEngine(
            ctx,
            onHeard = { text ->
                status = "आपने कहा: " + text
                scope.launch {
                    val r = client.ask(history, text)
                    reply = r
                    holder[0]?.speak(r)
                }
            },
            onPartial = { status = it },
            onError = { status = "समझ नहीं आया, फिर से बोलिए" }
        )
        holder[0] = v
        v.start()
        onDispose {
            v.stop()
            holder[0] = null
        }
    }

    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = { nav.navigate("settings") }) { Text("सेटिंग्स") }
        }
        Spacer(Modifier.weight(1f))
        Text(status, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(16.dp))
        if (reply.isNotBlank()) Text(reply)
        Spacer(Modifier.height(32.dp))
        Button(
            onClick = { holder[0]?.listen() },
            enabled = !serviceOn
        ) { Text("बोलिए") }
        Spacer(Modifier.height(16.dp))
        OutlinedButton(onClick = {
            val i = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(i)
        }) { Text("फ़ोन कंट्रोल चालू करें") }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("हमेशा चालू (बैकग्राउंड)", Modifier.weight(1f))
            Switch(
                checked = serviceOn,
                onCheckedChange = { on ->
                    serviceOn = on
                    KeyStore.saveSetting(ctx, "always_on", on)
                    val i = Intent(ctx, MayaService::class.java)
                    if (on) ctx.startForegroundService(i) else ctx.stopService(i)
                }
            )
        }
        Spacer(Modifier.weight(1f))
    }
}

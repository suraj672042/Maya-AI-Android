package com.example.maya

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.provider.Settings
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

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

    fun hasPermission(p: String): Boolean =
        ContextCompat.checkSelfPermission(ctx, p) == PackageManager.PERMISSION_GRANTED

    val camLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bmp: Bitmap? ->
        if (bmp != null) {
            scope.launch {
                status = "देख रही हूँ..."
                val b64 = withContext(Dispatchers.Default) {
                    val out = ByteArrayOutputStream()
                    bmp.compress(Bitmap.CompressFormat.JPEG, 85, out)
                    Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                }
                val r = client.ask(history, "यह तस्वीर देखकर हिंदी में बताओ कि इसमें क्या है।", b64)
                reply = r
                status = "बटन दबाकर बोलिए"
                holder[0]?.speak(r)
            }
        }
    }

    DisposableEffect(Unit) {
        val v = VoiceEngine(
            ctx,
            onHeard = { text ->
                status = "आपने कहा: $text"
                scope.launch {
                    val r = client.ask(history, text)
                    reply = r
                    holder[0]?.speak(r)
                }
            },
            onPartial = { status = it },
            onFail = { status = "समझ नहीं आया, फिर से बोलिए" }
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
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = { nav.navigate("settings") }) { Text("सेटिंग्स") }
        }
        Spacer(Modifier.height(24.dp))
        Text(status, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(16.dp))
        if (reply.isNotBlank()) Text(reply)
        Spacer(Modifier.height(32.dp))
        Button(
            onClick = {
                if (hasPermission(Manifest.permission.RECORD_AUDIO)) {
                    status = "सुन रही हूँ..."
                    holder[0]?.listen()
                } else {
                    status = "पहले माइक की अनुमति दीजिए"
                }
            },
            enabled = !serviceOn
        ) { Text("बोलिए") }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(onClick = {
            if (hasPermission(Manifest.permission.CAMERA)) {
                camLauncher.launch(null)
            } else {
                status = "पहले कैमरा की अनुमति दीजिए"
            }
        }) { Text("कैमरा से दिखाइए") }
        Spacer(Modifier.height(12.dp))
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
                    if (on && !hasPermission(Manifest.permission.RECORD_AUDIO)) {
                        status = "पहले माइक की अनुमति दीजिए"
                    } else {
                        serviceOn = on
                        KeyStore.saveSetting(ctx, "always_on", on)
                        val i = Intent(ctx, MayaService::class.java)
                        if (on) ctx.startForegroundService(i) else ctx.stopService(i)
                    }
                }
            )
        }
    }
}

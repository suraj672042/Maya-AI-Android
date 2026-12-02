package com.example.maya

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(nav: NavController) {
    val ctx = LocalContext.current
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(2800, easing = LinearEasing))
        delay(300)
        val next = if (KeyStore.getApiKey(ctx).isNullOrBlank()) "apikey" else "home"
        nav.navigate(next) { popUpTo("splash") { inclusive = true } }
    }

    Box(Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(R.drawable.maya_logo),
            contentDescription = "माया",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Column(
            Modifier.align(Alignment.BottomCenter).padding(horizontal = 40.dp, vertical = 72.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("MAYA", color = Color.White, fontSize = 44.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 10.sp)
            Spacer(Modifier.height(12.dp))
            Text("एक सेकंड... लोड हो रहा है", color = Color.White.copy(alpha = 0.85f), fontSize = 15.sp)
            Spacer(Modifier.height(16.dp))
            Box(
                Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.15f))
            ) {
                Box(
                    Modifier.fillMaxWidth(progress.value).fillMaxHeight().clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(Color(0xFF64B5F6), Color(0xFFF48FB1))))
                )
            }
        }
    }
}

package com.example.maya

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.navigation.NavController
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(nav: NavController) {
    val ctx = LocalContext.current

    LaunchedEffect(Unit) {
        delay(2800)
        val next = if (KeyStore.getApiKey(ctx).isNullOrBlank()) "apikey" else "home"
        nav.navigate(next) { popUpTo("splash") { inclusive = true } }
    }

    Box(Modifier.fillMaxSize()) {
        // तस्वीर में MAYA और लोडिंग पट्टी पहले से बनी हुई है
        Image(
            painter = painterResource(R.drawable.maya_logo),
            contentDescription = "माया",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

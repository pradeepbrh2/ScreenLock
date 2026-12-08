package com.screenlock.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {
    private val overlayPermission = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        overlayPermission.value = Settings.canDrawOverlays(this)
        setContent {
            MaterialTheme {
                ScreenLockHome(
                    overlayGranted = overlayPermission.value,
                    onGrantOverlay = ::requestOverlayPermission,
                    onStartLock = ::startLockService,
                    onStopLock = ::stopLockService
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        overlayPermission.value = Settings.canDrawOverlays(this)
    }

    private fun requestOverlayPermission() {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName")
        )
        startActivity(intent)
    }

    private fun startLockService() {
        val intent = Intent(this, TouchBlockService::class.java)
            .setAction(TouchBlockService.ACTION_START)
        ContextCompat.startForegroundService(this, intent)
        finish()
    }

    private fun stopLockService() {
        startService(
            Intent(this, TouchBlockService::class.java)
                .setAction(TouchBlockService.ACTION_STOP)
        )
    }
}

@Composable
private fun ScreenLockHome(
    overlayGranted: Boolean,
    onGrantOverlay: () -> Unit,
    onStartLock: () -> Unit,
    onStopLock: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text("Screen Lock", style = MaterialTheme.typography.headlineLarge)
            Spacer(Modifier.height(8.dp))
            Text(
                "Protect video calls from accidental touches by little hands.",
                style = MaterialTheme.typography.bodyLarge
            )
            Spacer(Modifier.height(28.dp))
            Text(
                if (overlayGranted) "Overlay permission: Granted"
                else "Overlay permission: Required"
            )
            Spacer(Modifier.height(12.dp))

            if (!overlayGranted) {
                Button(onClick = onGrantOverlay, modifier = Modifier.fillMaxWidth()) {
                    Text("Grant overlay permission")
                }
            } else {
                Button(onClick = onStartLock, modifier = Modifier.fillMaxWidth()) {
                    Text("Activate touch lock")
                }
                TextButton(onClick = onStopLock, modifier = Modifier.fillMaxWidth()) {
                    Text("Stop lock (also available in notification)")
                }
            }

            Spacer(Modifier.height(20.dp))
            Text(
                "While locked, double-tap the centre lock symbol to unlock. " +
                    "The persistent notification also has an emergency Stop action.",
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "MVP: manual activation only. Automatic call detection is not included yet.",
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}

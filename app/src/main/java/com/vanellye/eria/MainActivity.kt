package com.vanellye.eria

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.Button
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.vanellye.eria.orchid.OrchidSymbolManagerActivity
import com.vanellye.eria.pet.PetPresenceService
import com.vanellye.eria.pet.PetRegistry

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val registeredPets = PetRegistry.all(this)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    Column {
                        Button(
                            onClick = { startActivity(Intent(this@MainActivity, OrchidSymbolManagerActivity::class.java)) },
                            modifier = Modifier.padding(12.dp)
                        ) { Text("ORCHID • Private Symbols & Keyboard") }
                        Text(
                            text = "DIG • Embedded companions\n" + registeredPets.joinToString("\n") {
                                "✧ ${it.name} — ${it.species}"
                            },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                        Button(
                            onClick = { startPetPresence() },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        ) { Text("DIG • Show floating pets") }
                        Button(
                            onClick = { stopService(Intent(this@MainActivity, PetPresenceService::class.java)) },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        ) { Text("DIG • Hide floating pets") }
                        CodeGenRoute()
                    }
                }
            }
        }
    }

    private fun startPetPresence() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
            )
            return
        }
        val service = Intent(this, PetPresenceService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(service)
        else startService(service)
    }
}

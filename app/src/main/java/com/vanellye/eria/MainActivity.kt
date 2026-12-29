package com.vanellye.eria

import android.content.Intent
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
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
                        ) { Text(stringResource(R.string.orchid_private_symbols_keyboard)) }
                        Text(
                            text = buildString {
                                append(getString(R.string.dig_embedded_companions))
                                registeredPets.forEach {
                                    append('\n')
                                    append(getString(R.string.pet_line_format, it.name, it.species))
                                }
                            },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                        Button(
                            onClick = { startPetPresence() },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        ) { Text(stringResource(R.string.pet_show_floating)) }
                        Button(
                            onClick = { stopService(PetPresenceService.serviceIntent(this@MainActivity)) },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        ) { Text(stringResource(R.string.pet_hide_floating)) }
                        CodeGenRoute()
                    }
                }
            }
        }
    }

    private fun startPetPresence() {
        if (!Settings.canDrawOverlays(this)) {
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    "package:$packageName".toUri()
                )
            )
            return
        }
        val service = PetPresenceService.serviceIntent(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(service)
        else startService(service)
    }
}

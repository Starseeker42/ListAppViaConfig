package com.example.listappviaconfig.ui

import android.util.Patterns
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.listappviaconfig.data.ApiSettings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
fun SettingsDialog(
    onDismiss: () -> Unit,
    onSaved: () -> Unit
){
    val context = LocalContext.current
    val settings = remember(context) {
        ApiSettings(context)
    }

    var ip by rememberSaveable() {
        mutableStateOf(settings.ip)
    }

    val ipValid = Patterns.IP_ADDRESS
        .matcher(ip.trim())
        .matches()

    var port by rememberSaveable() {
        mutableStateOf(settings.port.toString())
    }

    val portNumber = port.toIntOrNull()
    val portValid = portNumber != null && portNumber in 1..65535

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("API-Verbindungseinstellungen")
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedTextField(
                    value = ip,
                    onValueChange = {ip = it},
                    label = { Text("IP-Adresse")},
                    singleLine = true,
                    isError = !ipValid
                )

                OutlinedTextField(
                    value = port,
                    onValueChange = { port = it },
                    label = { Text("Port") },
                    singleLine = true,
                    isError = !portValid,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number
                    )
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = ipValid && portValid,
                onClick = {
                    settings.save(
                        ip = ip,
                        port = requireNotNull(portNumber)
                    )
                    onSaved()
                }
            ) {
                Text("Speichern")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Abbrechen")
            }
        }
    )
}

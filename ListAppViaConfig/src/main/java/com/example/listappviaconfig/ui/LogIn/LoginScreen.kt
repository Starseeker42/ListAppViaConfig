package com.example.listappviaconfig.ui.LogIn

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LoginScreen(
    isLoading: Boolean,
    errorMessage: String?,
    onRegisterClicked: () -> Unit,
    onLogin: (String, String) -> Unit
) {
    var benutzer by rememberSaveable { mutableStateOf("") }

    var kennwort by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Login",
            fontSize = 28.sp,
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(bottom = 32.dp)
        )
        OutlinedTextField(
            value = benutzer,
            onValueChange = { benutzer = it },
            label = { Text("Benutzername") },
            singleLine = true,
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = kennwort,
            onValueChange = { kennwort = it },
            label = { Text("Kennwort") },
            singleLine = true,
            enabled = !isLoading,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password
            ),
            modifier = Modifier.fillMaxWidth()
        )

        errorMessage?.let {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.error
            )
        }

        Button(
            onClick = { onLogin(benutzer.trim(), kennwort) },
            enabled = !isLoading &&
                    benutzer.isNotBlank() &&
                    kennwort.isNotEmpty(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isLoading) "Anmeldung läuft …" else "Anmelden")
        }

        Button(
            onClick = onRegisterClicked,
            enabled = !isLoading
        ) {
            Text("Benutzer anlegen")
        }
    }
}


@Preview
@Composable
fun LoginPreview(){
    LoginScreen(
        isLoading = false,
        errorMessage = "",
        onRegisterClicked = {},
        onLogin =  { _, _ -> }
    )
}
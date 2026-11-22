package com.example.listappviaconfig.ui

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.listappviaconfig.data.DataClasses.SqlListShort
import com.example.listappviaconfig.data.DemoListRepository
import com.example.listappviaconfig.ui.theme.ListAppViaTableTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StartScreen(
    uiState: ListAppUiState,
    benutzer: String,
    onListSelected: (String) -> Unit,
    onListCreateButtonClicked: () -> Unit,
    onListUpdateButtonClicked: (String) -> Unit,
    onListViewButtonClicked: (String) -> Unit,
    onListDeleteButtonClicked: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val canSelect = !uiState.isLoading && uiState.errorMessage == null && uiState.lists.isNotEmpty()
    val selectedList = uiState.selectedList

    val context = LocalContext.current
    LaunchedEffect(uiState.listsDurationMs) {
        uiState.listsDurationMs?.let { duration ->
            Toast.makeText(
                context,
                "API-Abfrage Listen holen: $duration ms",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { Text("Wähle eine Liste aus oder erstelle eine neue.") }
        if (uiState.isLoading) {
            item { CircularProgressIndicator() }
        }
        uiState.errorMessage?.let { message ->
            item { Text(message) }
            item { Button(onClick = onRetry) { Text("Erneut laden") } }
        }
        if (!uiState.isLoading && uiState.errorMessage == null && uiState.lists.isEmpty()) {
            item { Text("Es sind noch keine Listen vorhanden.") }
        }
        item {
            ExposedDropdownMenuBox(
                expanded = expanded && canSelect,
                onExpandedChange = { expanded = it && canSelect },
            ) {
                OutlinedTextField(
                    value = uiState.selectedList?.liste.orEmpty(),
                    onValueChange = { },
                    readOnly = true,
                    enabled = canSelect,
                    label = { Text("Liste auswählen") },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded && canSelect)
                    },
                    modifier = Modifier
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = canSelect)
                        .fillMaxWidth(),
                )
                ExposedDropdownMenu(
                    expanded = expanded && canSelect,
                    onDismissRequest = { expanded = false },
                ) {
                    uiState.lists.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option.liste + "  [" + option.besitzer + "]") },
                            onClick = {
                                onListSelected(option.fileName)
                                expanded = false
                            },
                        )
                    }
                }
            }
        }
        item {
            Button(
                onClick = { uiState.selectedList?.let { onListViewButtonClicked(it.fileName) } },
                enabled = canSelect && uiState.selectedList != null,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Liste öffnen") }
        }
        item {
            Button(onClick = onListCreateButtonClicked, modifier = Modifier.fillMaxWidth()) {
                Text("Neue Liste erstellen")
            }
        }
        item {
            Button(
                onClick = {uiState.selectedList?.let { onListUpdateButtonClicked(it.fileName) }},
                enabled = canSelect && uiState.selectedList != null && selectedList?.besitzer == benutzer,
                modifier = Modifier.fillMaxWidth()) {
                Text("Liste anpassen")
            }
        }
        item {
            Button(
                onClick = onListDeleteButtonClicked,
                enabled = uiState.selectedList != null && !uiState.isLoading && selectedList?.besitzer == benutzer,
                modifier = Modifier.fillMaxWidth()) {
                Text("Liste löschen")
            }
        }
        item {
            Text("Angemeldet als: $benutzer")
        }
    }
}

@Preview(showBackground = true)
@Composable
fun StartScreenPreview() {
    ListAppViaTableTheme(dynamicColor = false) {
        StartScreen(
            uiState = ListAppUiState(
                lists = listOf(
                    SqlListShort(liste = "Artikel", besitzer = "ad", sichtbarkeit = "public", fileName = "ad_public_Artikel" ),
                    SqlListShort(liste = "Kontokorrent",besitzer = "alexander", sichtbarkeit = "public", fileName = "ad_public_Kontokorrent" ),
                    ),
                selectedListFileName = "ad_public_Artikel",
            ),
            benutzer = "ad",
            onListSelected = {},
            onListCreateButtonClicked = {},
            onListViewButtonClicked = {},
            onRetry = {},
            onListDeleteButtonClicked = {},
            onListUpdateButtonClicked = {},
            modifier = Modifier,
        )
    }
}

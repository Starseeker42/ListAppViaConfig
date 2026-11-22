package com.example.listappviaconfig.ui.ListCreate

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.listappviaconfig.data.DataClasses.SqlListShort
import com.example.listappviaconfig.data.DataClasses.SqlTableFields
import com.example.listappviaconfig.data.DataClasses.SqlTables
import com.example.listappviaconfig.ui.theme.ListAppViaTableTheme

@Composable
fun ListCreateScreen(
    tables: List<SqlTables>,
    tablesLoading: Boolean,
    tablesError: String?,
    onRetry: () -> Unit,
    uiState: ListCreateState,
    onListNameChange: (String) -> Unit,
    onTableSearchChange: (String) -> Unit,
    onTableSearchFinished: () -> Unit,
    onTableSelected: (SqlTables) -> Unit,
    onOpenColumns: () -> Unit,
    onDismissColumns: () -> Unit,
    onReloadColumns: () -> Unit,
    onConfirmColumns: (Set<String>) -> Unit,
    onFieldChange: (ColumnDraft) -> Unit,
    onRemoveField: (String) -> Unit,
    onCancel: () -> Unit,
    onSave: ()-> Unit,
    modifier: Modifier = Modifier,
    onReloadList: () -> Unit = {},
    existingLists: List<SqlListShort>,
    editingListFileName: String? = null,
    benutzer: String,
    update: Boolean, //False = Insert, True = Update
    onSichtbarkeitChange: (String) -> Unit,

    ) {
    if (uiState.initialLoading) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    val initialError = uiState.initialError
    val context = LocalContext.current

    if (initialError != null) {
        Column(
            modifier = modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(initialError)

            Button(onClick = onReloadList) {
                Text("Erneut laden")
            }

            TextButton(onClick = onCancel) {
                Text("Abbrechen")
            }
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            OutlinedTextField(
                value = uiState.listName,
                onValueChange = onListNameChange,
                label = { Text("Liste") },
                placeholder = { Text("Listenname eingeben") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if(update) {
            item{
                OutlinedTextField(
                    value = uiState.selectedTable
                        ?.let { "${it.schema}.${it.name}" }
                        .orEmpty(),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Tabelle") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            item {
                when {
                    tablesLoading -> CircularProgressIndicator()
                    tablesError != null -> Column {
                        Text(tablesError)
                        TextButton(onClick = onRetry) { Text("Tabellen erneut laden") }
                    }
                    tables.isEmpty() -> Text("Keine Tabellen vorhanden.")
                    else -> SearchableTableDropdown(
                        tables = tables,
                        query = uiState.tableSearch,
                        onQueryChange = onTableSearchChange,
                        onSearchFinished = onTableSearchFinished,
                        onSelected = onTableSelected,
                    )
                }
            }
        }

        item {
            SichtbarkeitDropdown(
                value = uiState.sichtbarkeit,
                onChange = onSichtbarkeitChange
            )
        }

        item {
            OutlinedButton(
                onClick = onOpenColumns,
                enabled = uiState.selectedTable != null && uiState.tableInputConfirmed,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Spalten auswählen") }
        }

        if (uiState.fields.isNotEmpty()) {
            item { Text("Ausgewählte Spalten", style = MaterialTheme.typography.titleMedium) }
        }
        items(uiState.fields, key = { it.name }) { field ->
            val number = field.number.toIntOrNull()
            val duplicate = number != null && uiState.fields.count {
                it.number.toIntOrNull() == number
            } > 1
            ColumnEditorRow(
                field = field,
                duplicateNumber = duplicate,
                onChange = onFieldChange,
                onRemove = { onRemoveField(field.name) },
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
                    Text("Abbrechen")
                }
                //Speichern wird im nächsten Schritt implementiert.
                //Es wird verhindert, dass eine Liste mit bereits vorhandenem Namen erneut angelegt wird
                Button(
                    onClick = {
                        val nameExists = existingLists.any { list ->
                            list.fileName != editingListFileName &&
                                    list.liste.trim().equals(
                                        uiState.listName.trim(),
                                        ignoreCase = true
                                    ) &&
                                    list.besitzer.trim().equals(
                                        benutzer,
                                        ignoreCase = true
                                    )
                        }

                        if (nameExists) {
                            Toast.makeText(
                                context,
                                "Eine Liste mit diesem Namen existiert bereits für den aktuellen Benutzer.",
                                Toast.LENGTH_LONG
                            ).show()
                        } else {
                            onSave()
                        }
                    },
                    enabled = true,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Speichern")
                }
            }
        }
    }

    if (uiState.columnDialogOpen) {
        ColumnSelectionDialog(
            tableName = uiState.selectedTable?.let(::tableLabel).orEmpty(),
            columns = uiState.availableColumns,
            initiallySelected = uiState.fields.map { it.name },
            loading = uiState.columnsLoading,
            error = uiState.columnsError,
            onRetry = onReloadColumns,
            onDismiss = onDismissColumns,
            onConfirm = onConfirmColumns,
        )
    }
}

//Dropdown der Tabellenauswahl
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchableTableDropdown(
    tables: List<SqlTables>,
    query: String,
    onQueryChange: (String) -> Unit,
    onSearchFinished: () -> Unit,
    onSelected: (SqlTables) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val options = tables.filter { tableLabel(it).contains(query.trim(), ignoreCase = true) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = query,
            onValueChange = { onQueryChange(it); expanded = true },
            label = { Text("Tabelle auswählen") },
            placeholder = { Text("Tabellenname suchen") },
            singleLine = true,
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(
                    expanded = expanded,
                    modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.SecondaryEditable),
                )
            },
            modifier = Modifier
                .onFocusChanged {
                    if (!it.isFocused) {
                        onSearchFinished()
                        expanded = false
                    }
                }
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable)
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            if (options.isEmpty()) {
                DropdownMenuItem(text = { Text("Keine passende Tabelle gefunden") }, onClick = {}, enabled = false)
            }
            options.forEach { table ->
                DropdownMenuItem(
                    text = { Text(tableLabel(table)) },
                    onClick = { expanded = false; onSelected(table) },
                )
            }
        }
    }
}

//Dialog zur Spaltenauswahl
@Composable
private fun ColumnSelectionDialog(
    tableName: String,
    columns: List<SqlTableFields>,
    initiallySelected: List<String>,
    loading: Boolean,
    error: String?,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (Set<String>) -> Unit,
) {
    // Temporäre Auswahl: Abbrechen verändert die bestehenden Zeilen nicht.
    var selected by rememberSaveable(tableName) {
        mutableStateOf(ArrayList(initiallySelected))
    }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = MaterialTheme.shapes.large, tonalElevation = 6.dp) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Spalten auswählen", style = MaterialTheme.typography.titleLarge)
                Text(tableName)
                when {
                    loading -> CircularProgressIndicator()
                    error != null -> {
                        Text(error)
                        TextButton(onClick = onRetry) { Text("Erneut laden") }
                    }
                    columns.isEmpty() -> Text("Die Tabelle enthält keine auswählbaren Spalten.")
                    else -> LazyColumn(modifier = Modifier
                        .weight(1f, fill = false)
                        .heightIn(max = 360.dp)) {
                        items(columns, key = { it.name }) { column ->
                            val checked = column.name in selected
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .toggleable(value = checked, role = Role.Checkbox) { value ->
                                        selected = ArrayList(
                                            if (value) selected + column.name else selected - column.name,
                                        )
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(checked = checked, onCheckedChange = null)
                                Text(column.name, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) { Text("Abbrechen") }
                    TextButton(
                        onClick = { onConfirm(selected.toSet()) },
                        enabled = !loading && error == null,
                    ) { Text("Übernehmen") }
                }
            }
        }
    }
}

//Karte für ausgewählte Spalte
@Composable
private fun ColumnEditorRow(
    field: ColumnDraft,
    duplicateNumber: Boolean,
    onChange: (ColumnDraft) -> Unit,
    onRemove: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(field.name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                RemoveColumnButton(field.name, onRemove)
            }
            OutlinedTextField(
                value = field.title,
                onValueChange = { onChange(field.copy(title = it)) },
                label = { Text("Titel") },
                singleLine = true,
                isError = field.title.isBlank(),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = field.number,
                    onValueChange = { onChange(field.copy(number = it)) },
                    label = { Text("Spaltennummer") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = (field.number.toIntOrNull() ?: 0) <= 0 || duplicateNumber,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = field.width,
                    onValueChange = { onChange(field.copy(width = it)) },
                    label = { Text("Breite (%)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = (field.width.toIntOrNull() ?: 0) <= 0,
                    modifier = Modifier.weight(1f),
                )
            }
            if (duplicateNumber) Text("Die Spaltennummer ist bereits vergeben.", color = MaterialTheme.colorScheme.error)
            AlignmentDropdown(field.alignment) { onChange(field.copy(alignment = it)) }
        }
    }
}

//Auswahl für Sichtbarkeit
@Composable
private fun SichtbarkeitDropdown(value: String, onChange: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text("Sichtbarkeit: $value")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            listOf("public", "private").forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = { onChange(option); expanded = false },
                )
            }
        }
    }
}

//Auswahl für Ausrichtung
@Composable
private fun AlignmentDropdown(value: String, onChange: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text("Orientierung: $value")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            listOf("left", "right", "center").forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = { onChange(option); expanded = false },
                )
            }
        }
    }
}

//Ausgewählte Spalte entfernen
@Composable
private fun RemoveColumnButton(name: String, onClick: () -> Unit) {
    val circleColor = MaterialTheme.colorScheme.errorContainer
    val crossColor = MaterialTheme.colorScheme.onErrorContainer
    IconButton(
        onClick = onClick,
        modifier = Modifier.semantics { contentDescription = "Spalte $name entfernen" },
    ) {
        // Kleine sichtbare Schaltfläche, reguläre 48-dp-Touchfläche.
        Canvas(modifier = Modifier.size(24.dp)) {
            drawCircle(circleColor)
            val low = size.width * 0.32f
            val high = size.width * 0.68f
            drawLine(crossColor, Offset(low, low), Offset(high, high), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
            drawLine(crossColor, Offset(low, high), Offset(high, low), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
        }
    }
}


@Preview(showBackground = true, widthDp = 380, heightDp = 850)
@Composable
private fun ListCreateEditorPreview() {
    ListAppViaTableTheme(dynamicColor = false) {
        ListCreateScreen(
            tables = listOf(SqlTables("dbo", "KHKArtikel")),
            tablesLoading = false,
            tablesError = null,
            onRetry = {},
            uiState = ListCreateState(
                listName = "Artikelübersicht",
                tableSearch = "dbo.KHKArtikel",
                selectedTable = SqlTables("dbo", "KHKArtikel"),
                tableInputConfirmed = true,
                fields = listOf(
                    ColumnDraft("Artikelnummer", "varchar", number = "1"),
                ),
            ),
            onListNameChange = {},
            onTableSearchChange = {},
            onTableSearchFinished = {},
            onTableSelected = {},
            onOpenColumns = {},
            onDismissColumns = {},
            onReloadColumns = {},
            onConfirmColumns = {},
            onFieldChange = {},
            onRemoveField = {},
            onCancel = {},
            onSave = {},
            update = false,
            onReloadList = {},
            existingLists = listOf(
                SqlListShort(
                    "ad_public_Artikel",
                    "Artikel",
                    "ad",
                    "public",
                ),
                SqlListShort(
                    "ad_public_Adresse",
                    "Adresse",
                    "ad",
                    "public",
                )
            ),
            editingListFileName = "ad_public_Artikel",
            onSichtbarkeitChange = { },
            benutzer = "ad"
        )
    }
}

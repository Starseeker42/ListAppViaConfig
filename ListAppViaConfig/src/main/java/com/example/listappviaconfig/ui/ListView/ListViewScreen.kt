package com.example.listappviaconfig.ui.ListView

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import com.example.listappviaconfig.data.DataClasses.SqlContentRow
import com.example.listappviaconfig.data.DataClasses.SqlListColumn
import androidx.compose.ui.platform.LocalFocusManager
import com.example.listappviaconfig.data.ApiHttpException
import com.example.listappviaconfig.data.ApiResponseException
import com.example.listappviaconfig.data.userMessage
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.Locale

@Composable
fun ListViewScreen(
    uiState: ListViewPagingState,
    rows: LazyPagingItems<SqlContentRow>,
    onSortChanged: (String) -> Unit,
    onFilterInputChanged: (String, String) -> Unit,
    onFilterConfirmed: (String) -> Unit,
    onFilterCleared: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val measurement = uiState.lastPageLoad
    LaunchedEffect(measurement?.requestId) {
        if (measurement != null) {
            Toast.makeText(
                context,
                "API-Seite ${measurement.page}: ${measurement.durationMs} ms",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    val refresh = rows.loadState.refresh
    when {
        uiState.columns.isEmpty() && rows.itemCount == 0 && refresh is LoadState.Loading -> {
            Column(
                modifier = modifier.fillMaxSize().padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator()
                Text("Liste wird geladen …")
            }
        }
        uiState.columns.isEmpty() && rows.itemCount == 0 && refresh is LoadState.Error -> {
            PagingStatus(
                state = refresh,
                label = "Liste konnte nicht geladen werden.",
                onRetry = { rows.retry() },
                modifier = modifier
            )
        }
        else -> {
            Column(modifier = modifier.fillMaxSize()) {
                if (refresh is LoadState.Loading || refresh is LoadState.Error) {
                    PagingStatus(
                        state = refresh,
                        label = "Liste wird aktualisiert.",
                        onRetry = { rows.retry() }
                    )
                }
                if (uiState.columns.isEmpty()) {
                    Text("Keine Spalten vorhanden.", Modifier.padding(16.dp))
                } else {
                    ContentTable(
                        uiState = uiState,
                        rows = rows,
                        onSortChanged = onSortChanged,
                        onFilterInputChanged = onFilterInputChanged,
                        onFilterConfirmed = onFilterConfirmed,
                        onFilterCleared = onFilterCleared,
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    )
                }
            }
        }
    }
}

//Vollständige Liste, Titel, Filter, Inhalt
@Composable
private fun ContentTable(
    uiState: ListViewPagingState,
    rows: LazyPagingItems<SqlContentRow>,
    onSortChanged: (String) -> Unit,
    onFilterInputChanged: (String, String) -> Unit,
    onFilterConfirmed: (String) -> Unit,
    onFilterCleared: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val columns = uiState.columns
    val listState = rememberLazyListState()
    val horizontalScroll = rememberScrollState()
    val focusManager = LocalFocusManager.current
    var selectedRow by remember(uiState.sort) {
        mutableStateOf<SqlContentRow?>(null)
    }

    LaunchedEffect(uiState.sort) {
        listState.scrollToItem(0)
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columnWidths = columns.map { column ->
            maxWidth * (column.breite.toFloat() / 100f)
        }
        val tableWidth = maxWidth

        Column(
            modifier = Modifier
                .fillMaxSize()
                .horizontalScroll(horizontalScroll)
                .width(tableWidth)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primaryContainer),
                verticalAlignment = Alignment.CenterVertically
            ) {
                columns.forEachIndexed { index, column ->
                    Text(
                        text = column.titel + if (uiState.sort.column == column.name) {
                            if (uiState.sort.ascending) " ▲" else " ▼"
                        } else {
                            ""
                        },
                        style = MaterialTheme.typography.titleSmall,
                        textAlign = column.orientierung.toTextAlign(),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .width(columnWidths[index])
                            .clickable { onSortChanged(column.name) }
                            .padding(8.dp)
                    )
                }
            }

            //Filterzeile
            if(uiState.filterVisible) {
                Row (
                    modifier = Modifier.height(IntrinsicSize.Min)
                ){
                    columns.forEachIndexed { index, column ->
                        Box(
                            modifier = Modifier
                                .width(columnWidths[index])
                                .fillMaxHeight()
                        ){
                            FilterField(
                                value = uiState.filterInputs[column.name].orEmpty(),
                                dataType = column.datentyp,
                                textAlign = column.orientierung.toTextAlign(),
                                onChange = { value ->
                                    onFilterInputChanged(column.name, value)
                                },
                                onConfirm = {
                                    onFilterConfirmed(column.name)
                                    focusManager.clearFocus()
                                },
                                onClear = {
                                    onFilterCleared(column.name)
                                },
                                modifier = Modifier
                                    .width(columnWidths[index])
                                    .padding(8.dp)
                            )

                            if (index < columns.lastIndex) {
                                VerticalDivider(
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .fillMaxHeight(),
                                    thickness = 1.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                            }
                        }

                    }
                }

            }
            HorizontalDivider()


            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxWidth().weight(1f)
            ) {
                if (rows.loadState.prepend !is LoadState.NotLoading) {
                    item(key = "paging_prepend") {
                        PagingStatus(
                            state = rows.loadState.prepend,
                            label = "Vorherige Datensätze laden …",
                            onRetry = { rows.retry() }
                        )
                    }
                }

                if (rows.itemCount == 0 && rows.loadState.refresh is LoadState.NotLoading) {
                    item(key = "paging_empty") {
                        Text("Keine Datensätze vorhanden.", Modifier.padding(16.dp))
                    }
                }

                items(
                    count = rows.itemCount,
                    key = rows.itemKey { it.position }
                ) { index ->
                    val row = rows[index]
                    if (row == null) {
                        Box(Modifier.fillMaxWidth().height(40.dp))
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                                .heightIn(min = 40.dp)
                                .clickable { selectedRow = row },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            columns.forEachIndexed { columnIndex, column ->
                                Box(
                                    modifier = Modifier
                                        .width(columnWidths[columnIndex])
                                        .fillMaxHeight()
                                ) {
                                    Text(
                                        text = row.values.getOrNull(columnIndex).orEmpty(),
                                        textAlign = column.orientierung.toTextAlign(),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.fillMaxWidth().padding(8.dp)
                                    )
                                    if (columnIndex < columns.lastIndex) {
                                        VerticalDivider(
                                            modifier = Modifier
                                                .align(Alignment.CenterEnd)
                                                .fillMaxHeight(),
                                            thickness = 1.dp,
                                            color = MaterialTheme.colorScheme.outlineVariant
                                        )
                                    }
                                }
                            }
                        }
                        HorizontalDivider()
                    }
                }

                if (rows.loadState.append !is LoadState.NotLoading) {
                    item(key = "paging_append") {
                        PagingStatus(
                            state = rows.loadState.append,
                            label = "Weitere Datensätze laden …",
                            onRetry = { rows.retry() }
                        )
                    }
                }
            }
        }
    }

    selectedRow?.let { row ->
        RowDetailsDialog(
            columns = columns,
            row = row,
            onDismiss = { selectedRow = null }
        )
    }
}

//Ladeanzeige
@Composable
private fun PagingStatus(
    state: LoadState,
    label: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when (state) {
            is LoadState.Loading -> {
                CircularProgressIndicator()
                Text(label)
            }
            is LoadState.Error -> {
                Text(state.error.userMessage())
                Button(onClick = onRetry) { Text("Erneut versuchen") }
            }
            is LoadState.NotLoading -> Unit
        }
    }
}

//Dialog zum vertikalen Anzeigen einer Spalte
@Composable
private fun RowDetailsDialog(
    columns: List<SqlListColumn>,
    row: SqlContentRow,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Datensatz ${row.position + 1}") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                columns.forEachIndexed { index, column ->
                    OutlinedTextField(
                        value = row.values.getOrNull(index).orEmpty(),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(column.titel) },
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Schließen") }
        }
    )
}

//Feld in Filterzeile
@Composable
private fun FilterField(
    value: String,
    dataType: String,
    textAlign: TextAlign,
    onChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val circleColor = MaterialTheme.colorScheme.errorContainer
    val crossColor = MaterialTheme.colorScheme.onErrorContainer

    Row(
        modifier = modifier.heightIn(min = 24.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BasicTextField(
            value = value,
            onValueChange = { newValue ->
                if(validFilterInput(newValue, dataType)){
                    onChange(newValue)
                }
            },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = textAlign
            ),
            keyboardOptions = KeyboardOptions(
                keyboardType = when {
                    dataType.isIntegerType() -> KeyboardType.Number
                    dataType.isDecimalType() -> KeyboardType.Decimal
                    else -> KeyboardType.Text
                },
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = { onConfirm() }
            ),
            modifier = Modifier.weight(1f)
        )

        if (value.isNotEmpty()) {
            IconButton(
                onClick = onClear,
                modifier = Modifier.semantics { contentDescription = "Filter leeren" },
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
    }
}

private fun String.toTextAlign(): TextAlign =
    when (lowercase()) {
        "right" -> TextAlign.Right
        "center" -> TextAlign.Center
        else -> TextAlign.Left
    }

private fun String.sqlBaseType(): String =
    substringBefore("(")
        .trim()
        .lowercase(Locale.ROOT)

//Datentypen der Datenbank unterscheiden
private fun String.isIntegerType(): Boolean =
    sqlBaseType() in setOf(
        "tinyint", "smallint", "int", "bigint", "bit"
    )

private fun String.isDecimalType(): Boolean =
    sqlBaseType() in setOf(
        "decimal", "numeric", "money", "smallmoney",
        "float", "real"
    )

private fun validFilterInput(
    value: String,
    dataType: String
): Boolean = when {
    dataType.isIntegerType() ->
        value.matches(Regex("-?[0-9]*"))

    dataType.isDecimalType() ->
        value.matches(Regex("-?[0-9]*([.,][0-9]*)?"))

    else -> true
}
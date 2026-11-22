package com.example.listappviaconfig.ui.ListCreate

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.listappviaconfig.data.DataClasses.SqlList
import com.example.listappviaconfig.data.DataClasses.SqlTableFields
import com.example.listappviaconfig.data.DataClasses.SqlTables
import com.example.listappviaconfig.data.userMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

class ListCreateViewmodel(
    private val loadTableFields: suspend (SqlTables) -> List<SqlTableFields>,
    private val saveRequest: suspend (String, JSONObject) -> Unit,
    private val updateRequest: suspend (String, JSONObject) -> String,
    private val loadListComplete: suspend (String) -> SqlList,
    private val updateFileName: String? = null
) : ViewModel() {
    private val _uiState = MutableStateFlow(ListCreateState(initialLoading = updateFileName != null))
    val uiState = _uiState.asStateFlow()
    private var loadJob: Job? = null
    private var requestVersion = 0
    private var saveJob: Job? = null
    private var initialJob: Job? = null
    private var initializedListFileName: String? = null

    fun changeListName(listName: String) {
        _uiState.update {it.copy(listName = listName)}
    }

    fun changeTableSearch(value: String) {
        _uiState.update { it.copy(tableSearch = value, tableInputConfirmed = false) }
    }

    fun finishTableSearch() {
        _uiState.update { state ->
            state.copy(
                tableSearch = state.selectedTable?.let(::tableLabel).orEmpty(),
                tableInputConfirmed = state.selectedTable != null,
            )
        }
    }

    // Nur mit einer tatsächlich im Dropdown angeklickten Tabelle aufrufen.
    fun selectTable(table: SqlTables) {
        val changed = _uiState.value.selectedTable != table
        _uiState.update { state ->
            state.copy(
                selectedTable = table,
                tableSearch = tableLabel(table),
                tableInputConfirmed = true,
                availableColumns = if (changed) emptyList() else state.availableColumns,
                fields = if (changed) emptyList() else state.fields,
                columnsError = null,
                columnDialogOpen = true,
            )
        }
        if (changed || _uiState.value.availableColumns.isEmpty()) reloadColumns()
    }

    //Spaltenauswahl öffnen
    fun openColumnDialog() {
        val state = _uiState.value
        if (state.selectedTable != null && state.tableInputConfirmed) {
            _uiState.update { it.copy(columnDialogOpen = true) }
        }
    }

    //Spaltenauswahl schließen
    fun closeColumnDialog() {
        _uiState.update { it.copy(columnDialogOpen = false) }
    }

    //Spaltenauswahl neu befüllen
    fun reloadColumns() {
        val table = _uiState.value.selectedTable ?: return
        loadJob?.cancel()
        val version = ++requestVersion
        _uiState.update { it.copy(columnsLoading = true, columnsError = null) }
        loadJob = viewModelScope.launch {
            try {
                val columns = withContext(Dispatchers.IO) {
                    loadTableFields(table)
                }.distinctBy { it.name }
                if (version == requestVersion) {
                    _uiState.update { it.copy(availableColumns = columns, columnsLoading = false) }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (version == requestVersion) {
                    _uiState.update {
                        it.copy(
                            columnsLoading = false,
                            columnsError = error.userMessage()
                        )
                    }
                }
            }
        }
    }

    fun confirmColumns(names: Set<String>) {
        if (_uiState.value.columnsLoading || _uiState.value.columnsError != null) return

        //
        _uiState.update {state ->
            val fields = reconcileColumns(
                previous = state.fields,
                available = state.availableColumns,
                selectedNames = names
            )

            //Breite nur bei erstem Erstellen setzen, nicht bei nachträglichen Änderungen
            state.copy(
                fields = if (state.fields.isEmpty()) {
                    distributeColumnWidths(fields)
                } else {
                    fields
                },
                columnDialogOpen = false
            )
        }
    }

    //Spaltenfeld aktualisieren
    fun updateField(field: ColumnDraft) {
        _uiState.update { state ->
            state.copy(fields = state.fields.map { current ->
                // Feldname und SQL-Datentyp sind unveränderbar, rein informativ.
                if (current.name == field.name) current.copy(
                    title = field.title,
                    number = field.number,
                    width = field.width,
                    alignment = field.alignment.takeIf { it in setOf("left", "right", "center") }
                        ?: current.alignment,
                ) else current
            })
        }
    }

    //Spaltenfeld entfernen
    fun removeField(name: String) {
        _uiState.update { it.copy(fields = it.fields.filterNot { field -> field.name == name }) }
    }

    //Eingestellte Liste speichern
    fun saveList(
            benutzer: String,
            onSaved: () -> Unit,
            onValidationError: (String) -> Unit
    ) {
        if(saveJob?.isActive == true) return

        val state = _uiState.value
        val table = state.selectedTable ?: return
        saveJob = viewModelScope.launch {
            try {
                require(state.tableInputConfirmed)
                require(state.listName.isNotBlank())
                require(state.fields.isNotEmpty())

                val columns = JSONArray()
                var totalWidth = 0
                val usedColumnNumbers = mutableSetOf<Int>()

                state.fields.forEach { field ->
                    val number = field.number.toInt()
                    val width = field.width.toInt()
                    totalWidth += width
                    require(number > 0 && width > 0)
                    require(field.title.isNotBlank())
                    require(usedColumnNumbers.add(number)) {
                        onValidationError(
                            "Die Spaltennummer $number wurde mehrfach vergeben."
                        )
                        return@launch
                    }

                    columns.put(
                        JSONObject()
                            .put("spalte", field.name)
                            .put("titel", field.title)
                            .put("datentyp", field.dataType)
                            .put("spaltennummer", number)
                            .put("orientierung", field.alignment)
                            .put("breite", width)
                    )
                }

                //Prüfen ob Spaltenbreiten 100 % ergeben
                if(totalWidth != 100) {
                    onValidationError(
                        "Die Spaltenbreiten müssen zusammen 100 % ergeben. " +
                                "Aktuell: $totalWidth %."
                    )
                    return@launch
                }

                val body = JSONObject()
                    .put("liste", state.listName.trim())
                    .put("schema", table.schema)
                    .put("tabelle", table.name)
                    .put("besitzer", benutzer)
                    .put("sichtbarkeit", state.sichtbarkeit)
                    .put("spalten", columns)

                if (updateFileName != null) {
                    updateRequest(updateFileName, body)
                } else {
                    saveRequest("", body)
                }

                Log.d("ListCreate", "Liste gespeichert")
                onSaved()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Log.e("ListCreate", "Speichern fehlgeschlagen", error)
                onValidationError(error.userMessage())
            }

            //onSaved()
        }
    }

    //Im Änderungsmodus Daten der ausgewählten Liste laden
    fun loadListToUpdate(
        fileName: String,
        forceReload: Boolean = false
    ){
        if (updateFileName != fileName) return
        if (initialJob?.isActive == true) return

        if (!forceReload && initializedListFileName == fileName) {
            return
        }



        _uiState.update {
            it.copy(initialLoading = true, initialError = null)
        }

        initialJob = viewModelScope.launch {
            try {
                val list = withContext(Dispatchers.IO) {
                    loadListComplete(fileName)
                }

                Log.d(
                    "LoadListTest",
                    "Benutzer = ${list.besitzer} " +
                            "Sichtbarkeit = ${list.sichtbarkeit}"
                )

                val table = SqlTables(
                    schema = list.schema,
                    name = list.tabelle
                )

                val availableFields = withContext(Dispatchers.IO) {
                    loadTableFields(table)
                }.distinctBy { it.name }


                val drafts = list.spalten
                    .sortedBy { it.spaltennummer }
                    .map { field ->
                        ColumnDraft(
                            name = field.spalte,
                            dataType = field.datentyp,
                            title = field.titel,
                            number = field.spaltennummer.toString(),
                            width = field.breite.toString(),
                            alignment = field.orientierung
                        )
                    }

                _uiState.update {
                    it.copy(
                        listName = list.liste,
                        sichtbarkeit = list.sichtbarkeit,
                        selectedTable = table,
                        tableSearch = tableLabel(table),
                        tableInputConfirmed = true,
                        availableColumns = availableFields,
                        fields = drafts,
                        columnDialogOpen = false,
                        initialLoading = false,
                        initialError = null
                    )
                }

                initializedListFileName = list.fileName
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Log.e("ListUpdate", "Vorbelegung fehlgeschlagen", error)

                _uiState.update {
                    it.copy(
                        initialLoading = false,
                        initialError = error.userMessage()
                    )
                }
            }
        }
    }

    fun changeSichtbarkeit(value: String) {
        if (value !in listOf("public", "private")) return

        _uiState.update {
            it.copy(sichtbarkeit = value)
        }
    }

    //Bestehende Bearbeitungen erhalten; neue Felder in API-Reihenfolge anhängen.
    fun reconcileColumns(
        previous: List<ColumnDraft>,
        available: List<SqlTableFields>,
        selectedNames: Set<String>,
    ): List<ColumnDraft> {
        val availableNames = available.map { it.name }.toSet()
        val retained = previous.filter { it.name in selectedNames && it.name in availableNames }
        val retainedNames = retained.map { it.name }.toSet()
        var nextNumber = (retained.mapNotNull { it.number.toIntOrNull() }.maxOrNull() ?: 0) + 1
        val added = available.distinctBy { it.name }
            .filter { it.name in selectedNames && it.name !in retainedNames }
            .map {
                ColumnDraft(
                    name = it.name,
                    dataType = it.dataType,
                    number = (nextNumber++).toString(),
                )
            }
        return retained + added
    }

    //Spaltenbreite auf gewählte Spalten aufteilen
    fun distributeColumnWidths(fields: List<ColumnDraft>): List<ColumnDraft> {
        if (fields.isEmpty()) return fields

        val count = fields.size
        val baseWidth = 100 / count
        val remainder = 100 % count

        return fields.mapIndexed { index, field ->
            val additionalWidth =
                if (index >= count - remainder) 1 else 0

            field.copy(
                width = (baseWidth + additionalWidth).toString()
            )
        }
    }

    companion object {
        fun factory(
            loadTableFields: suspend (SqlTables) -> List<SqlTableFields>,
            saveRequest: suspend (String, JSONObject) -> Unit,
            updateRequest: suspend (String, JSONObject) -> String,
            loadListFields: suspend (String) -> SqlList,
            updateFileName: String? = null
        ) = viewModelFactory {
            initializer {
                ListCreateViewmodel(
                    loadTableFields = loadTableFields,
                    saveRequest = saveRequest,
                    updateRequest = updateRequest,
                    loadListComplete = loadListFields,
                    updateFileName = updateFileName
                )
            }
        }
    }
}

package com.example.listappviaconfig.ui

import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.listappviaconfig.data.ApiHttpException
import com.example.listappviaconfig.data.ApiResponseException
import com.example.listappviaconfig.data.DataClasses.SqlList
import com.example.listappviaconfig.data.DataClasses.SqlTableFields
import com.example.listappviaconfig.data.DataClasses.SqlTables
import com.example.listappviaconfig.data.ListRepositoryInterface
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject

class StartViewmodel(
    private val repositoryInterface: ListRepositoryInterface,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ListAppUiState(selectedListFileName = savedStateHandle[SELECTED_LIST_NAME]),
    )
    val uiState: StateFlow<ListAppUiState> = _uiState.asStateFlow()
    private var loadJob: Job? = null

    private var deleteJob: Job? = null

    //lädt Listenauswahl
    fun loadLists(benutzer: String) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null,
                    listsDurationMs = null
                )
            }

            try {
                val startedAt = SystemClock.elapsedRealtime()
                val lists = repositoryInterface.getLists(benutzer)
                val durationMs = SystemClock.elapsedRealtime() - startedAt
                val selectedListFileName = _uiState.value.selectedListFileName?.takeIf { fileName -> lists.any { it.fileName == fileName } }
                savedStateHandle[SELECTED_LIST_NAME] = selectedListFileName
                _uiState.update {
                    it.copy(
                        lists = lists,
                        selectedListFileName = selectedListFileName,
                        isLoading = false,
                        listsDurationMs = durationMs
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = error.userMessage()) }
            }
        }
    }

    //speichert Schlüsselwert der ausgewählten Liste
    fun selectList(fileName: String) {
        if (_uiState.value.lists.any { it.fileName == fileName }) {
            savedStateHandle[SELECTED_LIST_NAME] = fileName
            _uiState.update { it.copy(selectedListFileName = fileName) }
        }
    }

    //ausgewählte Liste löschen
    fun deleteList(benutzer: String) {

        if(deleteJob?.isActive == true) return

        val listName = _uiState.value.selectedListFileName ?: return

        deleteJob = viewModelScope.launch {
            try {
                repositoryInterface.deleteList(listName)

                savedStateHandle[SELECTED_LIST_NAME] = null

                //Stand der Maske zurücksetzen
                _uiState.update { state ->
                    state.copy(
                        selectedListFileName = null,
                        lists = state.lists.filterNot { it.fileName == listName } //ToDo: Prüfen
                    )

                }

            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Log.e("ListDelete", error.userMessage(), error)
                _uiState.update { it.copy(isLoading = false, errorMessage = error.userMessage()) }
            }

            //Listen neu laden
            loadLists(benutzer)
        }
    }

    //lädt Tabellenauswahl
    fun loadTables() {
       if(_uiState.value.tablesLoading) return

       viewModelScope.launch {
           _uiState.update {
               it.copy(
                   tablesLoading = true,
                   tablesError = null,
               )
           }

           try{
               val tables = repositoryInterface.getTables()

               _uiState.update {
                   it.copy(
                       tables = tables,
                       tablesLoading = false,
                   )
               }
           } catch (cancelled: CancellationException){
               throw cancelled
           } catch (error: Exception){
               _uiState.update {
                   it.copy(
                       tablesLoading = false,
                       tablesError = error.userMessage()
                   )
               }
           }
       }
    }

    //Spalten zu ausgewählter Tabelle holen
    suspend fun getTableFields(table: SqlTables): List<SqlTableFields> {
        return repositoryInterface.getTableFields(table.schema, table.name)
    }

    suspend fun saveListRequest(fileName: String, body: JSONObject): String {
        return repositoryInterface.saveList(fileName, body)
    }

    suspend fun getListCompleteRequest(fileName: String): SqlList {
        return repositoryInterface.getListComplete(fileName)
    }

    suspend fun updateListRequest(fileName: String, body: JSONObject): String {
        return repositoryInterface.saveList(fileName, body)
    }

    private fun Exception.userMessage(): String = when (this) {
        is ApiHttpException -> "Listen konnten nicht geladen werden (HTTP $statusCode)."
        is ApiResponseException -> "Die API hat ein unerwartetes Listenformat geliefert."
        is SocketTimeoutException -> "Zeitüberschreitung beim Laden der Listen. Bitte erneut versuchen."
        is UnknownHostException -> "Der API-Server wurde nicht gefunden."
        is IOException -> "Keine Verbindung zur API. Bitte Netzwerk und Serveradresse prüfen."
        else -> "Listen konnten nicht geladen werden."
    }

    companion object {
        private const val SELECTED_LIST_NAME = "selectedListName"

        fun factory(repository: ListRepositoryInterface) = viewModelFactory {
            initializer {
                StartViewmodel(
                    repositoryInterface = repository,
                    savedStateHandle = createSavedStateHandle()
                )
            }
        }
    }
}

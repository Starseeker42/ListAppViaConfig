package com.example.listappviaconfig.ui.ListView

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.cachedIn
import com.example.listappviaconfig.data.DataClasses.CONTENT_PAGE_SIZE
import com.example.listappviaconfig.data.ListRepositoryInterface
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.util.Locale

class ListViewViewModel(
    private val repositoryInterface: ListRepositoryInterface,
    private val fileName: String
) : ViewModel() {

    private val _uiState = MutableStateFlow(ListViewPagingState())
    val uiState = _uiState.asStateFlow()
    private val generation = AtomicLong()
    private val measurementIds = AtomicLong()

    @OptIn(ExperimentalCoroutinesApi::class)
    val rows = _uiState
        .map { ListContentQuery(sort = it.sort, filters = it.activeFilters) }
        .distinctUntilChanged()
        .flatMapLatest { query ->
            val currentGeneration = generation.incrementAndGet()
            Pager(
                config = PagingConfig(
                    pageSize = CONTENT_PAGE_SIZE,
                    initialLoadSize = CONTENT_PAGE_SIZE,
                    prefetchDistance = 20,
                    maxSize = CONTENT_PAGE_SIZE * 10,
                    enablePlaceholders = false
                ),
                pagingSourceFactory = {
                    ListContentPagingSource(
                        repositoryInterface = repositoryInterface,
                        fileName = fileName,
                        sortColumn = query.sort.column,
                        ascending = query.sort.ascending,
                        filters = query.filters,
                        onPageLoaded = { page, pageNumber, duration ->
                            if (generation.get() == currentGeneration) {
                                val measurement = PageLoadMeasurement(
                                    requestId = measurementIds.incrementAndGet(),
                                    page = pageNumber,
                                    durationMs = duration
                                )
                                _uiState.update { state ->
                                    if (state.sort == query.sort && state.activeFilters == query.filters) {
                                        state.copy(
                                            // Reihenfolge nicht umsortieren:
                                            // Zeilenwerte sind positionsbezogen.
                                            columns = page.columns,
                                            lastPageLoad = measurement
                                        )
                                    } else {
                                        state
                                    }
                                }
                            }
                        }
                    )
                }
            ).flow
        }
        .cachedIn(viewModelScope)

    //Sortierung änder, Spalte und Richtung
    fun changeSort(column: String) {
        _uiState.update { state ->
            if (state.columns.none { it.name == column }) {
                state
            } else {
                state.copy(
                    sort = ListContentSort(
                        column = column,
                        ascending = if (state.sort.column == column) {
                            !state.sort.ascending
                        } else {
                            true
                        }
                    ),
                    lastPageLoad = null
                )
            }
        }
    }

    //speichert Filter in Bearbeitung zu Parameter
    fun changeFilterInput(column: String, value: String) {
        _uiState.update { state ->
            if (state.columns.none { it.name == column }) {
                state
            } else {
                state.copy(filterInputs = state.filterInputs + (column to value))
            }
        }
    }

    //gesetzte Filter bestätigen, löst neu laden der Liste aus
    fun confirmFilter(column: String) {
        _uiState.update { state ->
            if (state.columns.none { it.name == column }) {
                state
            } else {
                val input = state.filterInputs[column].orEmpty().trim()
                val dataType = state.columns.first { it.name == column }.datentyp
                    .substringBefore('(')
                    .trim()
                    .substringAfterLast('.')
                    .lowercase(Locale.ROOT)
                // SQL-CONVERT liefert für diese Typen einen Dezimalpunkt.
                val value = if (dataType in setOf(
                        "decimal", "numeric", "money", "smallmoney", "float", "real"
                    )) {
                    input.replace(',', '.')
                } else {
                    input
                }
                val filters = if (value.isEmpty()) {
                    state.activeFilters - column
                } else {
                    state.activeFilters + (column to value)
                }

                if (filters == state.activeFilters) {
                    state
                } else {
                    state.copy(
                        activeFilters = filters,
                        lastPageLoad = null
                    )
                }
            }
        }
    }

    //Filter für bestimmte Spalte leeren
    fun clearFilter(column: String) {
        _uiState.update { state ->
            state.copy(
                filterInputs = state.filterInputs - column,
                activeFilters = state.activeFilters - column,
                lastPageLoad = if (column in state.activeFilters) {
                    null
                } else {
                    state.lastPageLoad
                }
            )
        }
    }

    //Sichtbarkeit der Filterzeile an-/ausschalten
    fun toggleFilterVisibility() {
        _uiState.update { it.copy(filterVisible = !it.filterVisible) }
    }

    companion object {
        fun factory(
            repository: ListRepositoryInterface,
            fileName: String
        ) = viewModelFactory {
            initializer {
                ListViewViewModel(repository, fileName)
            }
        }
    }
}

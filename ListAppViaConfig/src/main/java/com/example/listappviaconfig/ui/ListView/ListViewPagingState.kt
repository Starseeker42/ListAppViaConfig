package com.example.listappviaconfig.ui.ListView

import com.example.listappviaconfig.data.DataClasses.SqlListColumn

data class ListContentSort(
    val column: String? = null,
    val ascending: Boolean = true
)

data class PageLoadMeasurement(
    val requestId: Long,
    val page: Int,
    val durationMs: Long
)

data class ListViewPagingState(
    val columns: List<SqlListColumn> = emptyList(),
    val sort: ListContentSort = ListContentSort(),
    val filterVisible: Boolean = false,
    val filterInputs: Map<String, String> = emptyMap(), //Eingabe
    val activeFilters: Map<String, String> = emptyMap(), //bestätigte Werte, werden an API gesendet.
    val lastPageLoad: PageLoadMeasurement? = null
)

internal data class ListContentQuery(
    val sort: ListContentSort,
    val filters: Map<String, String>
)
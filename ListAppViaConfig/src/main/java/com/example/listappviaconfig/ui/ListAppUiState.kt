package com.example.listappviaconfig.ui

import com.example.listappviaconfig.data.DataClasses.SqlTables
import com.example.listappviaconfig.data.DataClasses.SqlListShort

data class ListAppUiState(
    val lists: List<SqlListShort> = emptyList(),
    val selectedListFileName: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val tables: List<SqlTables> = emptyList(),
    val tablesLoading: Boolean = false,
    val tablesError: String? = null,
    val contentLoading: Boolean = false,
    val contentError: String? = null,
    val contentDurationMs: Long? = null,
    val listsDurationMs: Long? = null,
    val filterVisible: Boolean = false,
) {
    val selectedList: SqlListShort?
        get() =  lists.firstOrNull { it.fileName  == selectedListFileName }
}

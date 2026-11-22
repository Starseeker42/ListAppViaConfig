package com.example.listappviaconfig.ui.ListCreate

import com.example.listappviaconfig.data.DataClasses.SqlTableFields
import com.example.listappviaconfig.data.DataClasses.SqlTables

const val DEFAULT_COLUMN_WIDTH = "25"

data class ColumnDraft(
    val name: String,
    val dataType: String,
    val title: String = name,
    val number: String,
    val width: String = DEFAULT_COLUMN_WIDTH,
    val alignment: String = defaultAlignment(dataType),
)

data class ListCreateState(
    val listName: String = "",
    val tableSearch: String = "",
    val selectedTable: SqlTables? = null,
    val tableInputConfirmed: Boolean = false,
    val availableColumns: List<SqlTableFields> = emptyList(),
    val columnsLoading: Boolean = false,
    val columnsError: String? = null,
    val columnDialogOpen: Boolean = false,
    val fields: List<ColumnDraft> = emptyList(),
    val initialLoading: Boolean = false,
    val initialError: String? = null,
    val sichtbarkeit: String = "private",
)

fun tableLabel(table: SqlTables) = "${table.schema}.${table.name}"

fun defaultAlignment(dataType: String): String {
    val type = dataType.trim().lowercase().substringBefore('(').trim()
        .substringAfterLast('.')
    return if (type in setOf(
            "tinyint", "smallint", "int", "bigint", "decimal", "numeric",
            "float", "real", "money", "smallmoney",
        )) "right" else "left"
}

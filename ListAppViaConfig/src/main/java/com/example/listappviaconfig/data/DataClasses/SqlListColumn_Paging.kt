package com.example.listappviaconfig.data.DataClasses

const val CONTENT_PAGE_SIZE = 100

data class SqlListColumn(
    val name: String,
    val titel: String,
    val nummer: Int,
    val datentyp: String,
    val breite: Int,
    val orientierung: String
)

data class SqlContentRow(
    val position: Long,
    val values: List<String?>
)

data class SqlContentPage(
    val columns: List<SqlListColumn>,
    val rows: List<SqlContentRow>,
    val hasMore: Boolean
)
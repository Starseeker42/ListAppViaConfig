package com.example.listappviaconfig.data.DataClasses

data class SqlList(
    val fileName: String,
    val liste: String,
    val schema: String,
    val tabelle: String,
    val besitzer: String,
    val sichtbarkeit: String, //Public oder Private
    val spalten: List<SqlListFields>
)

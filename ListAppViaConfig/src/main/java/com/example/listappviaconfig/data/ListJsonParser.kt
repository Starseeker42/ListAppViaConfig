package com.example.listappviaconfig.data

import com.example.listappviaconfig.data.DataClasses.SqlListFields
import com.example.listappviaconfig.data.DataClasses.SqlList as ListDefinition
import org.json.JSONException
import org.json.JSONObject

internal object ListJsonParser {
    fun parse(json: String, fileName: String): ListDefinition {
        val objekt = JSONObject(json)

        val listenNameSplit = fileName
            .removeSuffix(".json")
            .split("_", limit = 3)

        require(listenNameSplit.size == 3 && listenNameSplit.all { it.isNotBlank() }) {
            "Das Format des Dateinamen ist ungültig: Erwartet wird Besitzer_Sichtbarkeit_Listenname."
        }

        val array = objekt.getJSONArray("spalten")

        val spalten = (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)

            SqlListFields(
                spalte = item.requiredString("spalte"),
                titel = item.requiredString("titel"),
                datentyp = item.requiredString("datentyp"),
                spaltennummer = item.getInt("spaltennummer"),
                orientierung = item.requiredString("orientierung"),
                breite = item.getInt("breite")
            )
        }

        return ListDefinition(
            fileName = fileName,
            liste = listenNameSplit[2],
            schema = objekt.requiredString("schema"),
            tabelle = objekt.requiredString("tabelle"),
            besitzer = listenNameSplit[1],
            sichtbarkeit = listenNameSplit[0],
            spalten = spalten
        )
    }

    private fun JSONObject.requiredString(key: String): String =
        get(key) as? String ?: throw JSONException("$key muss eine Zeichenfolge sein.")
}

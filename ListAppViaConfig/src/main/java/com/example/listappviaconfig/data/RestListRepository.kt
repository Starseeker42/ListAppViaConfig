package com.example.listappviaconfig.data

import android.os.SystemClock
import android.util.Log
import com.example.listappviaconfig.data.DataClasses.CONTENT_PAGE_SIZE
import com.example.listappviaconfig.data.DataClasses.SqlContentPage
import com.example.listappviaconfig.data.DataClasses.SqlContentRow
import com.example.listappviaconfig.data.DataClasses.SqlTableFields
import com.example.listappviaconfig.data.DataClasses.SqlList
import com.example.listappviaconfig.data.DataClasses.SqlListColumn
import com.example.listappviaconfig.data.DataClasses.SqlListShort
import com.example.listappviaconfig.data.DataClasses.SqlTables
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import androidx.core.net.toUri

class ApiHttpException(
    val statusCode: Int,
    message: String = "API antwortet mit HTTP $statusCode."
) : IOException(message)

class ApiResponseException(cause: Throwable) : IOException("Die API-Antwort entspricht nicht dem Listenformat.", cause)

//Netzwerk und JSON-Verarbeitung laufen außerhalb des UI-Threads.
class RestListRepository(
    baseUrl: String = ApiConfig.BASE_URL,
    private  val baseURLProvider: () -> String = { baseUrl},
    private val tokenProvider: () -> String?,
    private val connectionFactory: (URL) -> HttpURLConnection = {
        it.openConnection() as HttpURLConnection
    },
) : ListRepositoryInterface {

    private fun HttpURLConnection.addAuthHeader() {
        val token = tokenProvider()
            ?.takeIf { it.isNotBlank() }
            ?: throw ApiHttpException(
                401,
                "Bitte erneut anmelden."
            )

        setRequestProperty(
            "Authorization",
            "Bearer $token"
        )
    }

    //alle Listendefinitionen holen, im Kurzformat
    override suspend fun getLists(benutzer: String): List<SqlListShort> = withContext(Dispatchers.IO) {
        val listsUrl = URL(
            "${baseURLProvider().trimEnd('/')}/api/tables/json/Lists"
        )

        require(
            listsUrl.protocol == "http" ||
                    listsUrl.protocol == "https"
        )

        val connection = connectionFactory(listsUrl)
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("Accept", "application/json")
            connection.addAuthHeader()

            val startedAt = SystemClock.elapsedRealtime()

            val status = connection.responseCode

            val headersReceivedAt  = SystemClock.elapsedRealtime()

            connection.checkApiResponse(status)

            val json = connection.inputStream
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }

            val bodyReadAt = SystemClock.elapsedRealtime()

            val array = JSONArray(json)

            val result: List<SqlListShort> =  (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)

                SqlListShort(
                    fileName = item.getString("listenNameGanz"),
                    liste = item.getString("liste"),
                    besitzer = item.getString("besitzer"),
                    sichtbarkeit = item.getString("sichtbarkeit"),
                )
            }

            val parsedAt = SystemClock.elapsedRealtime()

            Log.d(
                "ListTiming",
                "JSON-Version: " +
                        "bis HTTP-Status=${headersReceivedAt - startedAt} ms, " +
                        "Antwort lesen=${bodyReadAt - headersReceivedAt} ms, " +
                        "JSON verarbeiten=${parsedAt - bodyReadAt} ms, " +
                        "Gesamt=${parsedAt - startedAt} ms"
            )

            result
        } finally {
            connection.disconnect()
        }
    }

    //vollständige Listeninformationen samt Spalten zu ausgewählter liste holen
    override suspend fun getListComplete(fileName: String): SqlList  = withContext(Dispatchers.IO) {
        val listsUrl = URL(
            "${baseURLProvider().trimEnd('/')}/api/tables/json/"+ fileName +"/ListFields"
        )

        require(
            listsUrl.protocol == "http" ||
                    listsUrl.protocol == "https"
        )

        val connection = connectionFactory(listsUrl)
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("Accept", "application/json")
            connection.addAuthHeader()

            val status = connection.responseCode
            connection.checkApiResponse(status)

            val json = connection.inputStream
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }


            ListJsonParser.parse(json, fileName)
        } finally {
            connection.disconnect()
        }
    }

    //Tabellen in Datenbank holen
    override suspend fun getTables(): List<SqlTables> = withContext(Dispatchers.IO) {
        val tablesUrl = URL(
            "${baseURLProvider().trimEnd('/')}/api/tables"
        )

        require(
            tablesUrl.protocol == "http" ||
                    tablesUrl.protocol == "https"
        )

        val connection = connectionFactory(tablesUrl)

        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            connection.setRequestProperty(
                "Accept",
                "application/json"
            )
            connection.addAuthHeader()

            val status = connection.responseCode
            connection.checkApiResponse(status)

            val json = connection.inputStream
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }

            val array = JSONArray(json)

            (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)

                SqlTables(
                    schema = item.getString("schema"),
                    name = item.getString("name")
                )
            }
        } finally {
            connection.disconnect()
        }
    }

    //Spalteninformationen zu ausgewählter Tabelle holen
    override suspend fun getTableFields(schema: String, table: String): List<SqlTableFields> = withContext(Dispatchers.IO) {
        val tablesUrl = URL(
            "${baseURLProvider().trimEnd('/')}/api/tables/" + schema + "/" + table + "/columns"
        )

        require(
            tablesUrl.protocol == "http" ||
                    tablesUrl.protocol == "https"
        )

        val connection = connectionFactory(tablesUrl)

        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            connection.setRequestProperty(
                "Accept",
                "application/json"
            )
            connection.addAuthHeader()

            val status = connection.responseCode
            connection.checkApiResponse(status)

            val json = connection.inputStream
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }

            val array = JSONArray(json)

            (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)

                SqlTableFields(
                    name = item.getString("name"),
                    dataType = item.getString("dataType"),
                    maxLength = item.getInt("maxLength"),
                    nullable = item.getBoolean("nullable")
                )
            }
        } finally {
            connection.disconnect()
        }
    }

    //Liste neu anlegen oder ändern
    override suspend fun saveList(fileName: String, body: JSONObject): String = withContext(Dispatchers.IO) {
        //Unterschiedliche URLs je nachdem ob mit Filename (Änderung) oder ohne (Erstellung)
        val url = if (fileName.isEmpty()) {
           URL( "${baseURLProvider().trimEnd('/')}/api/tables/json/WriteList")
        } else {
            URL("${baseURLProvider().trimEnd('/')}/api/tables/json/"+ fileName +"/WriteList")
        }

        val connection = connectionFactory(url)
        Log.d("WriteList", "fileName=[$fileName], URL=$url")
        try {
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            connection.instanceFollowRedirects = false
            connection.setRequestProperty(
                "Content-Type", "application/json; charset=utf-8"
            )
            connection.setRequestProperty("Accept", "application/json")
            connection.addAuthHeader()

            connection.outputStream
                .bufferedWriter(Charsets.UTF_8)
                .use { it.write(body.toString()) }

            val status = connection.responseCode
            connection.checkApiResponse(status)

            val response = connection.inputStream
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }

            JSONObject(response).getString("fileName")
        } finally {
            connection.disconnect()
        }
    }

    //Liste löschen
    override suspend fun deleteList(fileName: String): String = withContext(Dispatchers.IO) {
        val url = URL(
            "${baseURLProvider().trimEnd('/')}/api/tables/json/"+ fileName +"/DeleteList"
        )
        val connection = connectionFactory(url)

        try {
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            connection.instanceFollowRedirects = false
            connection.setRequestProperty(
                "Content-Type", "application/json; charset=utf-8"
            )
            connection.setRequestProperty("Accept", "application/json")
            connection.addAuthHeader()

            connection.outputStream
                .bufferedWriter(Charsets.UTF_8)
                .use { it.write(fileName) }

            val status = connection.responseCode
            connection.checkApiResponse(status)

            val response = connection.inputStream
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }

            JSONObject(response).getString("listname")
        } finally {
            connection.disconnect()
        }
    }

    //Liste samt Inhalt holen, seitenweise
    override suspend fun getListContentPage(
        fileName: String,
        page: Int,
        sortColumn: String?,
        ascending: Boolean,
        filters: Map<String, String>
    ): SqlContentPage = withContext(Dispatchers.IO) {
        require(fileName.isNotBlank())
        require(page >= 1)

        val builder = "${baseURLProvider().trimEnd('/')}/api/tables/json".toUri().buildUpon()
            .appendPath(fileName)
            .appendPath("ListContent")
            .appendQueryParameter("page", page.toString())
            .appendQueryParameter("ascending", ascending.toString())

        filters.forEach { (column, value) ->
            if (value.isNotBlank()) {
                builder.appendQueryParameter(
                    "filters[$column]",
                    value
                )
            }
        }

        if (!sortColumn.isNullOrBlank()) {
            builder.appendQueryParameter("sortColumn", sortColumn)
        }

        val url = URL(builder.build().toString())
        require(url.protocol == "http" || url.protocol == "https")
        val connection = connectionFactory(url)

        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("Accept", "application/json")
            connection.addAuthHeader()

            val startedAt = SystemClock.elapsedRealtime()

            val status = connection.responseCode

            val headersReceivedAt  = SystemClock.elapsedRealtime()

            connection.checkApiResponse(status)

            val json = connection.inputStream
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }

            val bodyReadAt = SystemClock.elapsedRealtime()

            val responseObject = JSONObject(json)
            val columnsArray = responseObject.getJSONArray("columns")
            val rowsArray = responseObject.getJSONArray("rows")
            val hasMore = responseObject.getBoolean("hasMore")

            require(rowsArray.length() <= CONTENT_PAGE_SIZE) {
                "Die API liefert mehr als $CONTENT_PAGE_SIZE Datensätze pro Seite."
            }
            require(rowsArray.length() > 0 || !hasMore) {
                "Die API meldet weitere Seiten, liefert aber keine Datensätze."
            }
            if (responseObject.has("page")) {
                require(responseObject.getInt("page") == page) {
                    "Die API hat eine andere Seite als angefordert geliefert."
                }
            }

            val columns = (0 until columnsArray.length()).map { index ->
                val column = columnsArray.getJSONObject(index)
                SqlListColumn(
                    name = column.getString("name"),
                    titel = column.getString("titel"),
                    nummer = column.getInt("nummer"),
                    datentyp = column.getString("datentyp"),
                    breite = column.getInt("breite"),
                    orientierung = column.getString("orientierung")
                )
            }

            val offset = (page - 1L) * CONTENT_PAGE_SIZE
            val rows = (0 until rowsArray.length()).map { rowIndex ->
                val row = rowsArray.getJSONArray(rowIndex)
                require(row.length() == columns.size) {
                    "Zeile und Spaltenmetadaten haben unterschiedliche Längen."
                }
                SqlContentRow(
                    position = offset + rowIndex,
                    values = (0 until row.length()).map { columnIndex ->
                        if (row.isNull(columnIndex)) {
                            null
                        } else {
                            row.get(columnIndex).toString()
                        }
                    }
                )
            }

            val result = SqlContentPage(
                columns = columns,
                rows = rows,
                hasMore = hasMore
            )

            val parsedAt = SystemClock.elapsedRealtime()
            Log.d(
                "ListTiming",
                "Page=$page, " +
                        "bis HTTP-Status=${headersReceivedAt - startedAt} ms, " +
                        "Antwort lesen=${bodyReadAt - headersReceivedAt} ms, " +
                        "JSON verarbeiten=${parsedAt - bodyReadAt} ms, " +
                        "Gesamt=${parsedAt - startedAt} ms"
            )

            result
        } finally {
            connection.disconnect()
        }
    }
}


private fun HttpURLConnection.checkApiResponse(status: Int) {
    if (status in 200..299) return

    val body = errorStream
        ?.bufferedReader(Charsets.UTF_8)
        ?.use { it.readText() }
        .orEmpty()

    throw ApiHttpException(
        statusCode = status,
        message = parseApiError(body, status)
    )
}

private fun parseApiError(body: String, status: Int): String {
    val fallback = "API antwortet mit HTTP $status."

    if (body.isBlank()) return fallback

    val response = try {
        org.json.JSONTokener(body).nextValue()
    } catch (_: org.json.JSONException) {
        return fallback
    }

    return when (response) {
        // BadRequest("Fehlermeldung"), als Text oder JSON-String
        is String -> response.takeIf { it.isNotBlank() } ?: fallback

        is JSONObject -> {
            val errors = response.optJSONObject("errors")
            val messages = mutableListOf<String>()

            // Automatische Validierungsfehler von ASP.NET Core
            if (errors != null) {
                for (key in errors.keys()) {
                    val entries = errors.optJSONArray(key) ?: continue

                    for (index in 0 until entries.length()) {
                        messages.add(entries.getString(index))
                    }
                }
            }

            messages.takeIf { it.isNotEmpty() }?.joinToString("\n")
                ?: response.optString("message").takeIf { it.isNotBlank() }
                ?: response.optString("detail").takeIf { it.isNotBlank() }
                ?: response.optString("title").takeIf { it.isNotBlank() }
                ?: fallback
        }

        else -> fallback
    }
}

fun Throwable.userMessage(): String = when (this) {
    is ApiHttpException ->
        message ?: "Die API hat einen Fehler gemeldet."

    is java.net.SocketTimeoutException ->
        "Zeitüberschreitung. Bitte erneut versuchen."

    is java.net.UnknownHostException ->
        "Der API-Server wurde nicht gefunden."

    is java.net.ConnectException ->
        "Der API-Server ist nicht erreichbar."

    is IOException ->
        "Verbindung fehlgeschlagen. Bitte Netzwerk und Server prüfen."

    is IllegalArgumentException ->
        "Bitte prüfe die eingegebenen Werte."

    else ->
        "Ein unerwarteter Fehler ist aufgetreten."
}
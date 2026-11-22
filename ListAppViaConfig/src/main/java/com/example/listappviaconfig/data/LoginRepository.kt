package com.example.listappviaconfig.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class LoginResult(
    val benutzer: String,
    val angemeldet: Boolean,
    val token: String = "",
    val expiresAtUtc: String? = null
)

class LoginRepository (
    baseUrl: String = ApiConfig.BASE_URL,
    private  val baseURLProvider: () -> String = { baseUrl},
    private val connectionFactory: (URL) -> HttpURLConnection = {
        it.openConnection() as HttpURLConnection
    },
) : LoginRepositoryInterface {

    override suspend fun login(
        benutzer: String,
        kennwort: String
    ): LoginResult = withContext(Dispatchers.IO) {
        val url = URL(
            "${baseURLProvider().trimEnd('/')}/api/tables/Login"
        )
        val connection = connectionFactory(url)

        try {
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            connection.instanceFollowRedirects = false

            connection.setRequestProperty(
                "Content-Type",
                "application/json; charset=utf-8"
            )
            connection.setRequestProperty("Accept", "application/json")

            val body = JSONObject()
                .put("benutzer", benutzer.trim())
                .put("kennwort", kennwort)

            connection.outputStream
                .bufferedWriter(Charsets.UTF_8)
                .use { writer ->
                    writer.write(body.toString())
                }

            when (val status = connection.responseCode) {
                in 200..299 -> {
                    val response = connection.inputStream
                        .bufferedReader(Charsets.UTF_8)
                        .use { it.readText() }

                    val json = JSONObject(response)

                    LoginResult(
                        benutzer = json.getString("benutzer"),
                        angemeldet = true,
                        token = json.getString("token"),
                        expiresAtUtc = json.optString("expiresAtUtc")
                    )
                }

                401 -> LoginResult(
                    benutzer = "",
                    angemeldet = false
                )

                else -> throw ApiHttpException(status)
            }
        } finally {
            connection.disconnect()
        }
    }

    override suspend fun register(
        benutzer: String,
        kennwort: String
    ): Boolean = withContext(Dispatchers.IO) {
        val url = URL(
            "${baseURLProvider().trimEnd('/')}/api/tables/Register"
        )
        val connection = connectionFactory(url)

        try {
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            connection.instanceFollowRedirects = false

            connection.setRequestProperty(
                "Content-Type",
                "application/json; charset=utf-8"
            )
            connection.setRequestProperty("Accept", "application/json")

            val body = JSONObject()
                .put("benutzer", benutzer.trim())
                .put("kennwort", kennwort)

            connection.outputStream
                .bufferedWriter(Charsets.UTF_8)
                .use { writer ->
                    writer.write(body.toString())
                }

            return@withContext when (connection.responseCode) {
                in 200..299 -> true
                409 -> false // Benutzer bereits vorhanden
                else -> throw ApiHttpException(connection.responseCode)
            }
        } finally {
            connection.disconnect()
        }
    }


}
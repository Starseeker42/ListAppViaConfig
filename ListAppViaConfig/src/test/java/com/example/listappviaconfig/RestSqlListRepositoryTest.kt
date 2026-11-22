package com.example.listappviaconfig

import com.example.listappviaconfig.data.ApiHttpException
import com.example.listappviaconfig.data.ApiResponseException
import com.example.listappviaconfig.data.ListJsonParser
import com.example.listappviaconfig.data.RestListRepository
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.runBlocking
import org.json.JSONException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test

class RestSqlListRepositoryTest {
    private val sample = """
        [
          {"id":1,"list":"Artikel","table":"KHKArtikel"},
          {"id":2,"list":"Adressen","table":"KHKAdressen"}
        ]
    """.trimIndent()

    /* @Test
    fun apiNamesAreMappedToExistingDataClass() {
        val lists = ListJsonParser.parse(sample)
        assertEquals(2, lists.size)
        assertEquals(1, lists[0].id)
        assertEquals("Artikel", lists[0].liste)
        assertEquals("KHKArtikel", lists[0].tabelle)
        assertEquals("Adressen", lists[1].liste)
    }

    @Test
    fun emptyArrayIsAValidResult() {
        assertTrue(ListJsonParser.parse("[]").isEmpty())
    }

    @Test
    fun nullNameIsRejectedInsteadOfBeingDisplayedAsNull() {
        assertThrows(JSONException::class.java) {
            ListJsonParser.parse("""[{"id":1,"list":null,"table":"KHKArtikel"}]""")
        }
    }

    @Test
    fun duplicateIdsAreRejectedToKeepNavigationUnambiguous() {
        assertThrows(JSONException::class.java) {
            ListJsonParser.parse("""[
                {"id":1,"list":"A","table":"A"},
                {"id":1,"list":"B","table":"B"}
            ]""")
        }
    }

    @Test
    fun missingTableIsRejected() {
        assertThrows(JSONException::class.java) {
            ListJsonParser.parse("""[{"id":1,"list":"Artikel"}]""")
        }
    }

    @Test
    fun requestUsesCorrectRouteAndClosesConnection() = runBlocking {
        val connection = FakeConnection(200, sample)
        var requestedUrl = ""
        val repository = RestListRepository("http://192.168.2.128:5010/") { url ->
            requestedUrl = url.toString()
            connection
        }
        assertEquals(2, repository.getLists().size)
        assertEquals("http://192.168.2.128:5010/api/tables/Lists", requestedUrl)
        assertEquals("GET", connection.requestMethod)
        assertEquals("application/json", connection.getRequestProperty("Accept"))
        assertTrue(connection.disconnected)
    }

    @Test
    fun httpFailureIsReportedAndConnectionIsClosed() {
        val connection = FakeConnection(403, "")
        val repository = RestListRepository(connectionFactory = { connection })
        val error = assertThrows(ApiHttpException::class.java) {
            runBlocking { repository.getLists() }
        }
        assertEquals(403, error.statusCode)
        assertTrue(connection.disconnected)
    }

    @Test
    fun malformedResponseIsReportedAndConnectionIsClosed() {
        val connection = FakeConnection(200, "<html>Login</html>")
        val repository = RestListRepository(connectionFactory = { connection })
        assertThrows(ApiResponseException::class.java) {
            runBlocking { repository.getLists() }
        }
        assertTrue(connection.disconnected)
    }*/

    private class FakeConnection(
        private val status: Int,
        private val body: String,
    ) : HttpURLConnection(URL("http://test.invalid")) {
        var disconnected = false
            private set
        override fun getResponseCode() = status
        override fun getInputStream(): InputStream = ByteArrayInputStream(body.toByteArray(Charsets.UTF_8))
        override fun disconnect() { disconnected = true }
        override fun usingProxy() = false
        override fun connect() = Unit
    }
}

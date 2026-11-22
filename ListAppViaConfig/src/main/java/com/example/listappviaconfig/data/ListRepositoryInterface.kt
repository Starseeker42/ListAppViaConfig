package com.example.listappviaconfig.data

import com.example.listappviaconfig.data.DataClasses.CONTENT_PAGE_SIZE
import com.example.listappviaconfig.data.DataClasses.SqlContentPage
import com.example.listappviaconfig.data.DataClasses.SqlContentRow
import com.example.listappviaconfig.data.DataClasses.SqlTableFields
import com.example.listappviaconfig.data.DataClasses.SqlTables
import org.json.JSONObject
import com.example.listappviaconfig.data.DataClasses.SqlList
import com.example.listappviaconfig.data.DataClasses.SqlListColumn
import com.example.listappviaconfig.data.DataClasses.SqlListFields
import com.example.listappviaconfig.data.DataClasses.SqlListShort

// Beispieldaten
interface ListRepositoryInterface {
    suspend fun getLists(benutzer: String): List<SqlListShort>
    suspend fun getListComplete(fileName: String): SqlList
    suspend fun getTables(): List<SqlTables>
    suspend fun getTableFields(schema: String, table: String): List<SqlTableFields>
    suspend fun saveList(fileName: String, body: JSONObject): String
    suspend fun deleteList(fileName: String): String
    suspend fun getListContentPage(
        fileName: String,
        page: Int,
        sortColumn: String?,
        ascending: Boolean,
        filters: Map<String, String>
    ): SqlContentPage
}

// Beispieldaten
class DemoListRepository : ListRepositoryInterface {
    override suspend fun getLists(benutzer: String) = listOf(
        SqlListShort(liste = "Artikel", besitzer = "ad", sichtbarkeit = "public", fileName = "ad_public_Artikel" ),
        SqlListShort(liste = "Kontokorrent",besitzer = "alexander", sichtbarkeit = "public", fileName = "ad_public_Kontokorrent" ),
    )

    override suspend fun getListComplete(fileName: String): SqlList = SqlList(
        fileName = "ad_public_Artikel",
        liste = "Artikel",
        schema = "dbo",
        tabelle = "KHKArtikel",
        besitzer = "ad",
        sichtbarkeit = "public",
        spalten = listOf(
            SqlListFields(
                spalte = "Artikelnummer",
                titel = "Artikelnummer",
                datentyp = "varchar(31)",
                spaltennummer = 1,
                orientierung = "left",
                breite = 1
            ),
            SqlListFields(
                spalte = "Matchcode",
                titel = "Matchcode",
                datentyp = "varchar(50)",
                spaltennummer = 2,
                orientierung = "left",
                breite = 1
            ),
            SqlListFields(
                spalte = "Artikelgruppe",
                titel = "Artikelgruppe",
                datentyp = "varchar(10)",
                spaltennummer = 3,
                orientierung = "left",
                breite = 1
            )
        )
    )


    override suspend fun getTables(): List<SqlTables> =
        listOf(
            SqlTables("dbo", "KHKArtikel"),
            SqlTables("dbo", "KHKAdressen")
        )

    override suspend fun getTableFields(schema: String, table: String): List<SqlTableFields> =
        listOf(
            SqlTableFields("Artikelnummer", "varchar", 31, false ),
            SqlTableFields("Matchcode", "varchar", 50, true),
            SqlTableFields("Verkaufsmengeneinheit", "varchar", 5, true),
            SqlTableFields("PreiseinheitVK", "smallint", 2, true)
        )

    override suspend fun saveList(fileName: String, body: JSONObject): String {
        TODO("Preview not implemented")
    }

    override suspend fun deleteList(fileName: String): String {
        TODO("Preview not implemented")
    }

    override suspend fun getListContentPage(
        fileName: String,
        page: Int,
        sortColumn: String?,
        ascending: Boolean,
        filters: Map<String, String>
    ): SqlContentPage {
        require(page >= 1)
        val columns = listOf(
            SqlListColumn("Artikelnummer", "Artikelnummer", 1, "varchar", 40, "left"),
            SqlListColumn("Matchcode", "Matchcode", 2, "varchar", 60, "left")
        )
        val source = listOf(
            listOf<String?>("00000111", "GefahrgutTest1"),
            listOf<String?>("00000123", "TestArtikel")
        )
        val sortIndex = columns.indexOfFirst { it.name == sortColumn }
        val ordered = if (sortIndex >= 0) {
            val comparator = compareBy<List<String?>> { it[sortIndex].orEmpty() }
            source.sortedWith(if (ascending) comparator else comparator.reversed())
        } else {
            source
        }
        val offset = (page - 1L) * CONTENT_PAGE_SIZE
        val values = if (offset >= ordered.size) emptyList() else {
            ordered.drop(offset.toInt()).take(CONTENT_PAGE_SIZE)
        }
        return SqlContentPage(
            columns = columns,
            rows = values.mapIndexed { index, row -> SqlContentRow(offset + index, row) },
            hasMore = offset + values.size < ordered.size
        )
    }
}

package com.contaapp.android.data

import com.contaapp.android.domain.BankAccountBalance
import com.contaapp.android.domain.CategoryOption
import com.contaapp.android.domain.Movement
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException
import java.io.StringWriter

class MovementQueryTest {
    @Test
    fun exportIncludesMoreThanTwentyThousandWithoutAnyUiRows() {
        val total = 20101
        var calls = 0
        var lastProgress = 0 to 0
        val query = MovementQuery(fetch = { _, page ->
            calls++
            response(total, page, ((page - 1) * 100 until minOf(page * 100, total)).map { row(it) })
        }, map = ::movement)
        val writer = StringWriter()

        val exported = query.exportCsv(MovementFilters(), writer, emptyList(), emptyList()) { loaded, count ->
            lastProgress = loaded to count
        }

        assertEquals(total, exported)
        assertEquals(202, calls)
        assertEquals(total to total, lastProgress)
        assertTrue(writer.toString().startsWith("\uFEFFfecha,"))
        assertTrue(writer.toString().contains("\"m20100\""))
        assertEquals(total + 1, writer.toString().split("\r\n").count { it.isNotEmpty() })
    }

    @Test
    fun totalsComeFromTheCompleteServerQueryNotTheSignOfRows() {
        val query = MovementQuery(fetch = { _, page ->
            response(101, page, ((page - 1) * 100 until minOf(page * 100, 101)).map { row(it) }, income = 800.0, expense = 125.0)
        }, map = ::movement)

        val result = query.read(MovementFilters(), emptyList(), emptyList()) { _, _ -> }

        assertEquals(101, result.items.size)
        assertEquals(800.0, result.totals.single().income, 0.0)
        assertEquals(125.0, result.totals.single().expense, 0.0)
        assertEquals(675.0, result.totals.single().net, 0.0)
    }

    @Test
    fun groupedTypesVisitEveryStreamAndMergeTotalsByCurrency() {
        val visited = mutableListOf<String?>()
        val query = MovementQuery(fetch = { filters, page ->
            visited += filters.type
            response(1, page, listOf(row(filters.type.hashCode())), currency = if (filters.type == "deposito") "USD" else "EUR", income = 10.0)
        }, map = ::movement)

        val result = query.read(MovementFilters(type = MovementTypeGroups.Income), emptyList(), emptyList()) { _, _ -> }

        assertEquals(listOf("ingreso", "transferencia_entrada", "deposito"), visited)
        assertEquals(3, result.items.size)
        assertEquals(listOf("EUR", "USD"), result.totals.map { it.currency })
        assertEquals(20.0, result.totals.first().net, 0.0)
        assertEquals(10.0, result.totals.last().net, 0.0)
    }

    @Test(expected = IOException::class)
    fun repeatedPageIsAnErrorRatherThanSilentDeduplication() {
        val query = MovementQuery(fetch = { _, page ->
            response(101, page, if (page == 1) (0..99).map { row(it) } else listOf(row(0)))
        }, map = ::movement)
        query.read(MovementFilters(), emptyList(), emptyList()) { _, _ -> }
    }

    @Test(expected = IOException::class)
    fun missingLastRowsAreAnErrorRatherThanTruncation() {
        val query = MovementQuery(fetch = { _, page ->
            response(101, page, if (page == 1) (0..99).map { row(it) } else emptyList())
        }, map = ::movement)
        query.read(MovementFilters(), emptyList(), emptyList()) { _, _ -> }
    }

    @Test(expected = IOException::class)
    fun changedTotalsBetweenPagesAreRejected() {
        val query = MovementQuery(fetch = { _, page ->
            response(101, page, if (page == 1) (0..99).map { row(it) } else listOf(row(100)), income = page.toDouble())
        }, map = ::movement)
        query.read(MovementFilters(), emptyList(), emptyList()) { _, _ -> }
    }

    @Test
    fun localFiltersApplyAfterAllPagesAndAlsoToCsv() {
        val query = MovementQuery(fetch = { _, page ->
            response(101, page, ((page - 1) * 100 until minOf(page * 100, 101)).map {
                row(it).put("loanId", "loan").put("isDuplicate", it == 100)
            })
        }, map = ::movement)
        val filters = MovementFilters(onlyLinked = true, onlyDuplicates = true)
        val account = BankAccountBalance("a", "Banco", "Cuenta", 0.0, "USD")
        val result = query.read(filters, emptyList(), listOf(account)) { _, _ -> }
        val writer = StringWriter()
        val count = query.exportCsv(filters, writer, emptyList(), listOf(account)) { _, _ -> }

        assertEquals(listOf("m100"), result.items.map { it.id })
        assertEquals(1, result.totals.single().count)
        assertEquals("USD", result.totals.single().currency)
        assertEquals(1, count)
        assertTrue(writer.toString().contains("\"m100\""))
        assertFalse(writer.toString().contains("\"m99\""))
    }

    @Test
    fun localTotalsRespectExcludedCategoriesAndUncategorizedFallback() {
        val rows = listOf(
            row(0).put("amount", -40).put("type", "gastos").put("loanId", "loan"),
            row(1).put("amount", -10).put("type", "gastos").put("loanId", "loan").put("categoryId", "excluded"),
            row(2).put("amount", 100).put("type", "transferencia_entrada").put("loanId", "loan")
        )
        val query = MovementQuery(fetch = { _, page -> response(3, page, rows) }, map = ::movement)
        val categories = listOf(CategoryOption("excluded", "Excluida", null, null, "expense", true))
        val result = query.read(MovementFilters(onlyLinked = true), categories, emptyList()) { _, _ -> }

        assertEquals(3, result.totals.single().count)
        assertEquals(40.0, result.totals.single().expense, 0.0)
        assertEquals(-40.0, result.totals.single().net, 0.0)
    }

    @Test
    fun csvQuotesTextAndBlocksSpreadsheetFormulasWithoutChangingNumbers() {
        assertEquals("\"'=SUM(A1:A2)\"", csvCell("=SUM(A1:A2)"))
        assertEquals("\"'@test\"", csvCell("@test"))
        assertEquals("\"texto, con \"\"comillas\"\"\nsegunda linea\"", csvCell("texto, con \"comillas\"\nsegunda linea"))
        assertEquals("-12.5", csvCell(-12.5))
    }

    @Test
    fun failureDuringCsvPropagatesInsteadOfReportingSuccess() {
        val query = MovementQuery(fetch = { _, page ->
            if (page == 2) throw IOException("Sin conexion")
            response(101, page, (0..99).map { row(it) })
        }, map = ::movement)
        try {
            query.exportCsv(MovementFilters(), StringWriter(), emptyList(), emptyList()) { _, _ -> }
            fail("No se debe dar por terminada una exportacion parcial")
        } catch (expected: IOException) {
            assertEquals("Sin conexion", expected.message)
        }
    }

    private fun row(id: Int) = JSONObject().put("_id", "m$id").put("description", "m$id").put("amount", 1).put("accountId", "a")

    private fun response(total: Int, page: Int, rows: List<JSONObject>, currency: String = "EUR", income: Double = 0.0, expense: Double = 0.0): JSONObject = JSONObject()
        .put("data", JSONArray(rows))
        .put("pagination", JSONObject().put("page", page).put("total", total).put("totalPages", (total + 99) / 100))
        .put("totals", JSONArray().put(JSONObject().put("currency", currency).put("count", total).put("income", income).put("expense", expense).put("net", income - expense)))

    private fun movement(json: JSONObject) = Movement(
        id = json.getString("_id"), date = "2026-01-01", description = json.getString("description"),
        amount = json.getDouble("amount"), type = json.optString("type"), accountId = json.optString("accountId"),
        categoryId = json.optString("categoryId").takeIf { it.isNotBlank() }, categoryName = null,
        accountName = null, reviewed = false, notes = null, parentMovementId = null, financingId = null,
        loanId = json.optString("loanId").takeIf { it.isNotBlank() }, propertyId = null, insuranceId = null,
        hasSplits = false, isDuplicate = json.optBoolean("isDuplicate")
    )
}

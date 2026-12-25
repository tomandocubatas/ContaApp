package com.contaapp.android.data

import com.contaapp.android.domain.BankAccountBalance
import com.contaapp.android.domain.CategoryOption
import com.contaapp.android.domain.Movement
import com.contaapp.android.domain.MovementResult
import com.contaapp.android.domain.MovementTotal
import org.json.JSONObject
import java.io.IOException
import java.io.Writer

internal class MovementQuery(
    private val fetch: (MovementFilters, Int) -> JSONObject,
    private val map: (JSONObject) -> Movement
) {
    private data class Page(val items: List<JSONObject>, val page: Int, val pages: Int, val total: Int, val totals: List<MovementTotal>)

    private fun page(filters: MovementFilters, number: Int): Page {
        val response = fetch(filters, number)
        val pagination = response.getJSONObject("pagination")
        val rows = response.getJSONArray("data")
        val totals = response.getJSONArray("totals")
        return Page(
            items = (0 until rows.length()).map { rows.getJSONObject(it) },
            page = pagination.getInt("page"),
            pages = pagination.getInt("totalPages"),
            total = pagination.getInt("total"),
            totals = (0 until totals.length()).map { i ->
                val row = totals.getJSONObject(i)
                MovementTotal(row.getString("currency"), row.getInt("count"), row.getDouble("income"), row.getDouble("expense"), row.getDouble("net"))
            }
        ).also {
            if (it.page != number || it.total < 0 || it.pages < 0 || (it.total > 0 && it.pages == 0)) {
                throw IOException("La API devolvio una paginacion no valida")
            }
            if (it.totals.sumOf { total -> total.count } != it.total) {
                throw IOException("La API devolvio totales incompletos")
            }
        }
    }

    private fun scan(
        filters: MovementFilters,
        progress: (Int, Int) -> Unit,
        consume: (Movement) -> Unit
    ): List<MovementTotal> {
        val types = movementTypeValues(filters.type).ifEmpty { listOf(null) }
        val streams = types.map { type ->
            val query = filters.copy(type = type)
            query to page(query, 1)
        }
        val total = streams.sumOf { it.second.total }
        var loaded = 0
        progress(0, total)
        for ((query, first) in streams) {
            val seen = HashSet<String>()
            var current = first
            while (true) {
                if (current.total != first.total || current.pages != first.pages || current.totals != first.totals) {
                    throw IOException("Los movimientos cambiaron durante la consulta. Vuelve a intentarlo.")
                }
                for (json in current.items) {
                    val movement = map(json)
                    if (movement.id.isBlank() || !seen.add(movement.id)) {
                        throw IOException("La API repitio movimientos entre paginas. Vuelve a intentarlo.")
                    }
                    if (filters.accepts(movement)) consume(movement)
                    loaded++
                }
                progress(loaded, total)
                if (current.page >= first.pages) break
                if (current.items.isEmpty()) throw IOException("La API devolvio una pagina incompleta")
                current = page(query, current.page + 1)
            }
            if (seen.size != first.total) throw IOException("La API no devolvio todos los movimientos")
        }
        return mergeTotals(streams.flatMap { it.second.totals })
    }

    fun read(
        filters: MovementFilters,
        categories: List<CategoryOption>,
        accounts: List<BankAccountBalance>,
        progress: (Int, Int) -> Unit
    ): MovementResult {
        val items = mutableListOf<Movement>()
        val totals = scan(filters, progress) { items += it }
        return MovementResult(
            items.sortedWith(compareByDescending<Movement> { it.date }.thenByDescending { it.id }),
            if (filters.onlyLinked || filters.onlyDuplicates) localTotals(items, categories, accounts) else totals
        )
    }

    fun exportCsv(
        filters: MovementFilters,
        writer: Writer,
        categories: List<CategoryOption>,
        accounts: List<BankAccountBalance>,
        progress: (Int, Int) -> Unit
    ): Int {
        val categoryById = categories.associateBy { it.id }
        val accountById = accounts.associateBy { it.id }
        writer.write("\uFEFFfecha,descripcion,importe,moneda,tipo,categoria,cuenta,revisado,notas\r\n")
        var count = 0
        scan(filters, progress) { movement ->
            val account = accountById[movement.accountId]
            val row: List<Any> = listOf(
                movement.date.take(10), movement.description, movement.amount,
                account?.currency ?: "EUR", movement.type,
                categoryById[movement.categoryId]?.name ?: movement.categoryName.orEmpty(),
                account?.accountName ?: movement.accountName.orEmpty(), movement.reviewed,
                movement.notes.orEmpty()
            )
            writer.write(row.joinToString(",") { csvCell(it) } + "\r\n")
            count++
        }
        writer.flush()
        return count
    }
}

private fun MovementFilters.accepts(movement: Movement): Boolean {
    val linked = movement.loanId != null || movement.financingId != null || movement.propertyId != null ||
        movement.insuranceId != null || movement.parentMovementId != null || movement.hasSplits
    return (!onlyLinked || linked) && (!onlyDuplicates || movement.isDuplicate)
}

private fun mergeTotals(totals: List<MovementTotal>): List<MovementTotal> = totals.groupBy { it.currency }
    .map { (currency, rows) ->
        MovementTotal(currency, rows.sumOf { it.count }, rounded(rows.sumOf { it.income }), rounded(rows.sumOf { it.expense }), rounded(rows.sumOf { it.net }))
    }.sortedBy { it.currency }

private fun localTotals(items: List<Movement>, categories: List<CategoryOption>, accounts: List<BankAccountBalance>): List<MovementTotal> {
    val categoryById = categories.associateBy { it.id }
    val accountById = accounts.associateBy { it.id }
    return items.groupBy { accountById[it.accountId]?.currency ?: "EUR" }.map { (currency, rows) ->
        var income = 0.0
        var expense = 0.0
        rows.forEach { movement ->
            val category = categoryById[movement.categoryId]
            val kind = if (category?.excludeFromAccounting == true) null else category?.type ?: when (movement.type) {
                "ingreso" -> "income"
                "gastos" -> "expense"
                else -> null
            }
            if (kind == "income") income += movement.amount
            if (kind == "expense") expense -= movement.amount
        }
        MovementTotal(currency, rows.size, rounded(income), rounded(expense), rounded(income - expense))
    }.sortedBy { it.currency }
}

private fun rounded(value: Double) = Math.round(value * 100.0) / 100.0

internal fun csvCell(value: Any): String {
    if (value is Number || value is Boolean) return value.toString()
    val text = value.toString()
    val safe = if (text.firstOrNull() in listOf('=', '+', '-', '@', '\t', '\r')) "'$text" else text
    return "\"${safe.replace("\"", "\"\"")}\""
}

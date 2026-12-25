package com.contaapp.android.data

import com.contaapp.android.core.network.ApiClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class BudgetsAndSavingsRepositoryTest {
    private lateinit var server: MockWebServer
    private lateinit var repository: ContaRepository

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        repository = ContaRepository(ApiClient { server.url("/api").toString() })
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun parsesBudgetsWithCategoriesAndSortsActiveFirst() {
        server.enqueue(
            MockResponse().setBody(
                """
                [
                  {
                    "_id": "b-old",
                    "name": "Noviembre",
                    "startDate": "2026-11-01T00:00:00.000Z",
                    "endDate": "2026-11-30T23:59:59.000Z",
                    "status": "closed",
                    "totalBudgeted": 1000,
                    "totalSpent": 950,
                    "categories": []
                  },
                  {
                    "_id": "b-active",
                    "name": "Diciembre",
                    "startDate": "2026-12-01T00:00:00.000Z",
                    "endDate": "2026-12-31T23:59:59.000Z",
                    "status": "active",
                    "method": "envelopes",
                    "totalBudgeted": 1500,
                    "totalSpent": 1200,
                    "categories": [
                      {"categoryId": "c1", "categoryName": "Supermercado", "limit": 500, "used": 450, "percentageUsed": 90, "status": "warning", "reservedAmount": 50}
                    ]
                  }
                ]
                """.trimIndent()
            )
        )

        val budgets = repository.budgets("tok")
        assertEquals(2, budgets.size)
        assertEquals("b-active", budgets.first().id)
        assertEquals("envelopes", budgets.first().method)
        assertEquals(1, budgets.first().categories.size)
        assertEquals("Supermercado", budgets.first().categories.first().categoryName)
        assertEquals(50.0, budgets.first().categories.first().reservedAmount, 0.01)
    }

    @Test
    fun parsesSavingsGoalsEmergencyAndAnnual() {
        server.enqueue(
            MockResponse().setBody(
                """
                [
                  {
                    "_id": "g1",
                    "name": "Viaje Japón",
                    "targetAmount": 4000,
                    "targetDate": "2027-06-01",
                    "accountName": "Ahorro",
                    "currency": "EUR",
                    "progress": {"saved": 2500, "left": 1500, "percentage": 62.5, "monthsLeft": 6, "monthlyNeeded": 250, "monthlyPace": 300, "estimatedDate": "2027-05-01", "status": "on_track"}
                  }
                ]
                """.trimIndent()
            )
        )
        server.enqueue(
            MockResponse().setBody(
                """
                {"currency":"EUR","targetMonths":6,"saved":12000,"target":15000,"monthlyExpense":2500,"basis":"fixed","monthsCovered":4.8,"missing":3000}
                """.trimIndent()
            )
        )
        server.enqueue(
            MockResponse().setBody(
                """
                {"items":[{"_id":"a1","name":"Seguro Coche","amount":600,"next":"2027-03-01","monthly":50,"shouldHave":450,"daysLeft":66}],"monthly":50,"shouldHave":450}
                """.trimIndent()
            )
        )

        val goals = repository.savingsGoals("tok")
        val emergency = repository.emergencyFund("tok")
        val annual = repository.annualExpenses("tok")

        assertEquals(1, goals.size)
        assertEquals("Viaje Japón", goals.first().name)
        assertEquals(62.5, goals.first().percentage, 0.01)
        assertEquals(4.8, emergency.monthsCovered!!, 0.01)
        assertEquals(3000.0, emergency.missing, 0.01)
        assertEquals(1, annual.items.size)
        assertEquals(66, annual.items.first().daysLeft)
    }
}

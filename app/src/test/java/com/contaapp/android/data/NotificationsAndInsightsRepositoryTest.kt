package com.contaapp.android.data

import com.contaapp.android.core.network.ApiClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class NotificationsAndInsightsRepositoryTest {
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
    fun parsesNotificationsUnreadAndPrioritizesHighUnreadFirst() {
        server.enqueue(
            MockResponse().setBody(
                """
                [
                  {"id":"n1","type":"info","priority":"low","title":"Leída","message":"ok","read":true,"times":1,"createdAt":"2026-12-24T10:00:00Z","snoozedUntil":null},
                  {"id":"n2","type":"debt","priority":"high","title":"Cuota próxima","message":"Vence en 2 días","read":false,"times":2,"createdAt":"2026-12-25T09:00:00Z","snoozedUntil":null}
                ]
                """.trimIndent()
            )
        )
        server.enqueue(MockResponse().setBody("""{"count":3}"""))

        val list = repository.notifications("tok")
        val count = repository.unreadNotificationsCount("tok")

        assertEquals(2, list.size)
        assertEquals("n2", list.first().id)
        assertEquals(2, list.first().times)
        assertEquals(3, count)
    }

    @Test
    fun parsesFxWealthHealthAndWatch() {
        server.enqueue(
            MockResponse().setBody(
                """
                {
                  "base": "EUR",
                  "total": 45000.5,
                  "properties": 20000,
                  "debts": 5000,
                  "parts": [
                    {"currency":"EUR","accounts":25000,"count":2,"converted":25000,"rate":1,"date":"2026-12-25"},
                    {"currency":"USD","accounts":5500,"count":1,"converted":5000.5,"rate":0.9092,"date":"2026-12-25"}
                  ]
                }
                """.trimIndent()
            )
        )
        server.enqueue(
            MockResponse().setBody(
                """
                {
                  "score": 84,
                  "level": "good",
                  "factors": {"budgetCompliance":{"score":80},"savingsTrend":{"score":90},"movementReview":{"score":82}},
                  "recommendations": ["Revisa 4 movimientos pendientes"]
                }
                """.trimIndent()
            )
        )
        server.enqueue(
            MockResponse().setBody(
                """
                {
                  "currency": "EUR",
                  "totals": {"count": 1, "monthly": 12.99, "yearly": 155.88},
                  "subscriptions": [{"merchant":"Spotify","amount":12.99,"monthly":12.99,"cadence":"mensual","nextDate":"2027-01-05"}],
                  "signals": [{"id":"s1","title":"Subida luz","message":"+18% este mes","severity":"warning"}]
                }
                """.trimIndent()
            )
        )

        val wealth = repository.fxWealth("tok")
        val health = repository.financialHealth("tok")
        val watch = repository.insightsWatch("tok")

        assertEquals("EUR", wealth.base)
        assertEquals(2, wealth.parts.size)
        assertEquals(84.0, health.score!!, 0.01)
        assertEquals(3, health.factors.size)
        assertEquals(1, watch.subscriptions.size)
        assertEquals(12.99, watch.subscriptionsMonthly, 0.01)
        assertEquals(1, watch.signals.size)
    }
}

package com.contaapp.android.data

import com.contaapp.android.core.network.ApiClient
import com.contaapp.android.core.network.ApiException
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

class ContaRepositoryTest {
    private lateinit var server: MockWebServer
    private lateinit var repository: ContaRepository

    @Before
    fun setUp() {
        server = MockWebServer().also { it.start() }
        repository = ContaRepository(ApiClient { server.url("/api/").toString() })
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun movementListAndExportUseIdenticalInclusiveFilters() {
        val emptyPage = """{"data":[],"pagination":{"page":1,"total":0,"totalPages":0},"totals":[]}"""
        server.enqueue(MockResponse().setBody(emptyPage))
        val filters = MovementFilters(text = "luz >50", type = "gastos", reviewed = false,
            dateFrom = "2026-01-01", dateTo = "2026-01-31", accountId = "a", categoryId = "c", minAmount = -500.0, maxAmount = 0.0)
        repository.movementResult("t", filters)
        val listRequest = server.takeRequest()

        server.enqueue(MockResponse().setBody("[]"))
        server.enqueue(MockResponse().setBody("""{"accounts":[]}"""))
        server.enqueue(MockResponse().setBody(emptyPage))
        assertEquals(0, repository.exportMovementsCsv("t", filters, java.io.StringWriter()))
        server.takeRequest()
        server.takeRequest()
        val exportRequest = server.takeRequest()

        assertEquals(listRequest.path, exportRequest.path)
        assertEquals("2026-01-31", listRequest.requestUrl!!.queryParameter("dateTo"))
        assertEquals("luz >50", listRequest.requestUrl!!.queryParameter("text"))
        assertEquals("false", listRequest.requestUrl!!.queryParameter("reviewed"))
        assertEquals("-500.0", listRequest.requestUrl!!.queryParameter("amountMin"))
    }

    @Test(expected = IllegalStateException::class)
    fun login_doesNotAcceptSecureCookieOverPlainHttp() {
        server.enqueue(MockResponse()
            .addHeader("Set-Cookie", "__Secure-contmovapp_refresh=not-for-http; Path=/api/auth; Secure; HttpOnly")
            .setBody("""{"accessToken":"a","user":{}}"""))
        repository.login("ana@x.es", "pw")
    }

    @Test(expected = IllegalStateException::class)
    fun login_doesNotConfuseDeviceCookieWithRefreshToken() {
        server.enqueue(MockResponse()
            .addHeader("Set-Cookie", "contmovapp_device=device-id; Path=/api/auth; HttpOnly")
            .setBody("""{"accessToken":"a","user":{}}"""))
        repository.login("ana@x.es", "pw")
    }

    @Test
    fun login_acceptsRefreshTokenFromHttpOnlyCookie() {
        server.enqueue(MockResponse()
            .addHeader("Set-Cookie", "contmovapp_refresh=cookie-token; Path=/api/auth; HttpOnly; SameSite=Strict")
            .setBody("""{"accessToken":"a","user":{"name":"Ana","email":"ana@x.es"}}"""))
        assertEquals("cookie-token", repository.login("ana@x.es", "pw").refreshToken)
    }

    @Test
    fun refresh_acceptsRotatedCookieWithoutBodyRefreshToken() {
        server.enqueue(MockResponse()
            .addHeader("Set-Cookie", "contmovapp_refresh=rotated-token; Path=/api/auth; HttpOnly")
            .setBody("""{"accessToken":"a2"}"""))
        assertEquals("rotated-token", repository.refresh("r1").refreshToken)
    }

    @Test
    fun verifyTwoFactor_acceptsSessionCookie() {
        server.enqueue(MockResponse()
            .addHeader("Set-Cookie", "contmovapp_refresh=verified-token; Path=/api/auth; HttpOnly")
            .setBody("""{"accessToken":"a","user":{}}"""))
        assertEquals("verified-token", repository.verifyTwoFactor("pending", "123456").refreshToken)
    }

    @Test
    fun login_returnsSession() {
        server.enqueue(
            MockResponse().setBody(
                """{"accessToken":"a","refreshToken":"r","user":{"name":"Ana","email":"ana@x.es"}}"""
            )
        )

        val session = repository.login("ana@x.es", "pw")

        assertEquals("a", session.accessToken)
        assertEquals("r", session.refreshToken)
        assertEquals("Ana", session.name)
    }

    @Test
    fun login_twoFactorRequired_throwsWithPendingToken() {
        server.enqueue(MockResponse().setBody("""{"requiresTwoFactor":true,"pendingToken":"p1"}"""))

        try {
            repository.login("ana@x.es", "pw")
            fail("Debia pedir doble factor")
        } catch (error: TwoFactorRequiredException) {
            assertEquals("p1", error.pendingToken)
        }
    }

    @Test(expected = IllegalStateException::class)
    fun login_withoutTokens_fails() {
        server.enqueue(MockResponse().setBody("""{"user":{}}"""))

        repository.login("ana@x.es", "pw")
    }

    @Test
    fun refresh_withoutAccessToken_isTreatedAsExpiredSession() {
        server.enqueue(MockResponse().setBody("""{"refreshToken":"r2"}"""))

        try {
            repository.refresh("r1")
            fail("Debia lanzar ApiException")
        } catch (error: ApiException) {
            assertEquals(401, error.statusCode)
        }
    }

    @Test
    fun refresh_keepsOldRefreshTokenWhenServerOmitsIt() {
        server.enqueue(MockResponse().setBody("""{"accessToken":"a2"}"""))

        val session = repository.refresh("r1")

        assertEquals("a2", session.accessToken)
        assertEquals("r1", session.refreshToken)
    }

    @Test
    fun dashboard_missingKpis_yieldZerosNotNaN() {
        server.enqueue(MockResponse().setBody("""{"kpis":{"income":12.5}}"""))

        val dashboard = repository.dashboard("t")

        assertEquals(12.5, dashboard.income, 0.0)
        assertEquals(0.0, dashboard.expense, 0.0)
        assertFalse(dashboard.totalBalance.isNaN())
        assertFalse(dashboard.reviewedPct.isNaN())
    }

    @Test
    fun accountBalances_usesComputedBalanceAndDefaults() {
        server.enqueue(
            MockResponse().setBody(
                """{"accounts":[
                    {"_id":"a1","bankName":"BBVA","name":"Nomina","computedBalance":100.5,"currency":"USD"},
                    {"id":"a2","bank":"ING","accountName":"Ahorro"}
                ]}"""
            )
        )

        val accounts = repository.accountBalances("t")

        assertEquals(2, accounts.size)
        assertEquals(100.5, accounts[0].balance, 0.0)
        assertEquals("USD", accounts[0].currency)
        assertEquals(0.0, accounts[1].balance, 0.0)
        assertEquals("EUR", accounts[1].currency)
        assertEquals("ING", accounts[1].bankName)
    }

    @Test
    fun movements_pagesUntilShortPageAndKeepsAll() {
        server.enqueue(MockResponse().setBody(movementsPage(100, 0, total = 103)))
        server.enqueue(MockResponse().setBody(movementsPage(3, 100, total = 103)))

        val movements = repository.movements("t")

        assertEquals(103, movements.size)
        assertEquals(2, server.requestCount)
        assertTrue(server.takeRequest().path!!.contains("page=1"))
        assertTrue(server.takeRequest().path!!.contains("page=2"))
    }

    @Test
    fun movements_continuesBeyondTenPages() {
        repeat(12) { server.enqueue(MockResponse().setBody(movementsPage(100, it * 100, total = 1201))) }
        server.enqueue(MockResponse().setBody(movementsPage(1, 1200, total = 1201)))

        val movements = repository.movements("t")

        assertEquals(1201, movements.size)
        assertEquals(13, server.requestCount)
    }

    @Test
    fun movements_singleShortPage_makesOneRequest() {
        server.enqueue(MockResponse().setBody(movementsPage(2, 0)))

        assertEquals(2, repository.movements("t").size)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun insuranceOverview_usesOneCompleteListAndBackendAnnualPremiums() {
        server.enqueue(MockResponse().setBody("""{"success":true,"data":[
            {"_id":"i1","name":"Hogar","status":"active","company":{"name":"Compania"},
             "endDate":"2026-03-02T00:00:00.000Z","premium":{"amount":10,"frequency":"monthly","annualizedAmount":120}},
            {"_id":"i2","name":"Auto","status":"pending_renewal","endDate":"2026-01-01",
             "premium":{"amount":200,"frequency":"quarterly","annualizedAmount":800}},
            {"_id":"i3","name":"Caducado","status":"expired","endDate":"2025-12-31","premium":{"annualizedAmount":900}},
            {"_id":"i4","name":"Baja","status":"active","isCancelled":true,"endDate":"2026-02-01","premium":{"annualizedAmount":900}}
        ]}"""))

        val result = repository.insuranceOverview("t", LocalDate.of(2026, 1, 1))

        assertEquals(4, result.policies.size)
        assertEquals(2, result.summary.activeCount)
        assertEquals(920.0, result.summary.annualPremium, 0.0)
        assertEquals(2, result.summary.expiringSoon)
        assertEquals("Compania", result.policies.first().company)
        assertEquals("monthly", result.policies.first().periodicity)
        assertEquals("cancelled", result.policies.last().status)
        assertEquals(listOf("2026-01-01", "2026-03-02"), result.renewals.map { it.date })
        assertEquals(1, server.requestCount)
        val request = server.takeRequest()
        assertEquals("/api/insurances/all", request.path)
        assertEquals("Bearer t", request.getHeader("Authorization"))
    }

    @Test
    fun insuranceOverview_groupsRenewalsAndExcludesDatesOutsideWindow() {
        server.enqueue(MockResponse().setBody("""{"data":[
            {"_id":"a","name":"Vida","status":"active","renewalDate":"2026-02-01T10:00:00Z","endDate":"2027-01-01"},
            {"_id":"b","name":"Auto","status":"pending_renewal","endDate":"2026-02-01"},
            {"_id":"c","name":"Futuro","status":"active","endDate":"2026-03-03"},
            {"_id":"d","name":"Sin fecha","status":"active"},
            {"_id":"e","name":"Fecha invalida","status":"active","endDate":"desconocida"},
            {"_id":"f","name":"Pasado","status":"expired","endDate":"2025-12-31"}
        ]}"""))

        val result = repository.insuranceOverview("t", LocalDate.of(2026, 1, 1))

        assertEquals(2, result.summary.expiringSoon)
        assertEquals(2, result.renewals.first().count)
        assertEquals(listOf("Auto", "Vida"), result.renewals.first().names)
        assertEquals(listOf("2026-02-01", "2026-03-03"), result.renewals.map { it.date })
    }

    @Test
    fun insuranceOverview_emptyPortfolioHasNoRenewalsOrPremium() {
        server.enqueue(MockResponse().setBody("""{"success":true,"data":[]}"""))

        val result = repository.insuranceOverview("t", LocalDate.of(2026, 1, 1))

        assertEquals(0, result.summary.activeCount)
        assertEquals(0.0, result.summary.annualPremium, 0.0)
        assertTrue(result.renewals.isEmpty())
    }

    @Test
    fun insuranceOverview_httpFailureDoesNotRequestRemovedRoutes() {
        server.enqueue(MockResponse().setResponseCode(401).setBody("""{"message":"Sesion caducada"}"""))
        try {
            repository.insuranceOverview("t")
            fail("Debia propagar el error de sesion")
        } catch (error: ApiException) {
            assertEquals(401, error.statusCode)
        }
        assertEquals(1, server.requestCount)
        assertEquals("/api/insurances/all", server.takeRequest().path)
    }

    @Test(expected = org.json.JSONException::class)
    fun insuranceOverview_missingListIsNotAnEmptyPortfolio() {
        server.enqueue(MockResponse().setBody("""{"success":true}"""))
        repository.insuranceOverview("t")
    }

    @Test
    fun insuranceCoverages_usesExistingWrappedEndpoint() {
        server.enqueue(MockResponse().setBody("""{"success":true,"data":[
            {"type":"home","maxCoverage":100000,"totalPremium":250,"ratio":400}
        ]}"""))
        val coverage = repository.insuranceCoverages("t").single()
        assertEquals(100000.0, coverage.maxCoverage, 0.0)
        assertEquals("/api/insurances/coverage-comparison", server.takeRequest().path)
    }

    @Test
    fun rentalPropertyMonths_keepsPropertyAndYearResultsSeparate() {
        server.enqueue(MockResponse().setBody("""{"months":[
            {"month":1,"monthName":"Enero","income":600,"expense":100,"profit":500,"profitability":83.33}
        ]}"""))
        server.enqueue(MockResponse().setBody("""{"success":true,"data":{"months":[
            {"month":2,"monthName":"Febrero","income":400,"expense":500,"profit":-100,"profitability":-25}
        ]}}"""))
        server.enqueue(MockResponse().setBody("""{"months":[]}"""))

        val first = repository.rentalPropertyMonths("t", "property-a", 2025)
        val second = repository.rentalPropertyMonths("t", "property-b", 2026)
        val otherYear = repository.rentalPropertyMonths("t", "property-a", 2026)

        assertEquals(500.0, first.single().profit, 0.0)
        assertEquals(-100.0, second.single().profit, 0.0)
        assertEquals(2, second.single().month)
        assertTrue(otherYear.isEmpty())
        assertEquals("/api/properties/property-a/monthly-summary?year=2025", server.takeRequest().path)
        assertEquals("/api/properties/property-b/monthly-summary?year=2026", server.takeRequest().path)
        assertEquals("/api/properties/property-a/monthly-summary?year=2026", server.takeRequest().path)
    }

    @Test
    fun rentalPropertyMonths_failureNeverReturnsPreviouslyLoadedMonths() {
        server.enqueue(MockResponse().setBody("""{"months":[{"month":1,"profit":500}]}"""))
        server.enqueue(MockResponse().setResponseCode(500).setBody("""{"message":"Error"}"""))
        assertEquals(500.0, repository.rentalPropertyMonths("t", "a", 2025).single().profit, 0.0)
        try {
            repository.rentalPropertyMonths("t", "b", 2026)
            fail("No se deben reutilizar meses de otro inmueble")
        } catch (error: ApiException) {
            assertEquals(500, error.statusCode)
        }
    }

    @Test(expected = org.json.JSONException::class)
    fun rentalPropertyMonths_missingMonthsIsAnErrorNotEmptyData() {
        server.enqueue(MockResponse().setBody("""{"success":true,"data":{}}"""))
        repository.rentalPropertyMonths("t", "property-a", 2026)
    }

    @Test
    fun movements_followsTotalPagesEvenWhenServerCapsPageSize() {
        server.enqueue(MockResponse().setBody(movementsPage(100, 0, totalPages = 2)))
        server.enqueue(MockResponse().setBody(movementsPage(100, 100, totalPages = 2)))
        server.enqueue(MockResponse().setBody(movementsPage(100, 200, totalPages = 2)))

        assertEquals(200, repository.movements("t").size)
        assertEquals(2, server.requestCount)
    }

    private fun movementsPage(count: Int, offset: Int, totalPages: Int? = null, total: Int = totalPages?.times(100) ?: (offset + count)): String {
        val items = (0 until count).joinToString(",") { i ->
            """{"_id":"m${offset + i}","date":"2026-10-01","description":"d","amount":1.0,"type":"expense"}"""
        }
        val pages = totalPages ?: ((total + 99) / 100)
        return """{"data":[$items],"pagination":{"page":${offset / 100 + 1},"limit":100,"total":$total,"totalPages":$pages},
            "totals":[{"currency":"EUR","count":$total,"income":$total,"expense":0,"net":$total}]}"""
    }
}

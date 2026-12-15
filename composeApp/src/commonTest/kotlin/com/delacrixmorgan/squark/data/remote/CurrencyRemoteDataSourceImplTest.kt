package com.delacrixmorgan.squark.data.remote

import com.delacrixmorgan.squark.domain.model.result.errorOrNull
import com.delacrixmorgan.squark.domain.model.result.getOrNull
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class CurrencyRemoteDataSourceImplTest {

    private val primaryHost = "cdn.jsdelivr.net"
    private val fallbackHost = "latest.currency-api.pages.dev"

    private fun MockRequestHandleScope.ratesJson(myr: Double) = respond(
        content = """{"date":"2026-12-14","usd":{"myr":$myr,"aud":1.5}}""",
        status = HttpStatusCode.OK,
        headers = headersOf(HttpHeaders.ContentType, "application/json"),
    )

    private fun dataSource(
        handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
    ): Pair<CurrencyRemoteDataSourceImpl, MutableList<String>> {
        val hosts = mutableListOf<String>()
        val client = HttpClient(
            MockEngine { request ->
                hosts += request.url.host
                handler(request)
            },
        ) {
            expectSuccess = true
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        }
        return CurrencyRemoteDataSourceImpl(client) to hosts
    }

    @Test
    fun `uses primary when it succeeds`() = runTest {
        val (source, hosts) = dataSource { ratesJson(myr = 4.0) }

        val result = source.getLiveRates()

        assertEquals(4.0, result.getOrNull()?.rates?.get("myr"))
        assertEquals(listOf(primaryHost), hosts)
    }

    @Test
    fun `falls back when primary fails`() = runTest {
        val (source, hosts) = dataSource { request ->
            if (request.url.host == primaryHost) respondError(HttpStatusCode.ServiceUnavailable)
            else ratesJson(myr = 4.2)
        }

        val result = source.getLiveRates()

        assertEquals(4.2, result.getOrNull()?.rates?.get("myr"))
        assertEquals(listOf(primaryHost, fallbackHost), hosts)
    }

    @Test
    fun `falls back when primary returns no rates`() = runTest {
        val (source, hosts) = dataSource { request ->
            if (request.url.host == primaryHost) {
                respond(
                    content = """{"date":"2026-12-14"}""",
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            } else {
                ratesJson(myr = 4.2)
            }
        }

        val result = source.getLiveRates()

        assertEquals(4.2, result.getOrNull()?.rates?.get("myr"))
        assertEquals(listOf(primaryHost, fallbackHost), hosts)
    }

    @Test
    fun `returns error when both mirrors fail`() = runTest {
        val (source, hosts) = dataSource { respondError(HttpStatusCode.NotFound) }

        val result = source.getLiveRates()

        assertNull(result.getOrNull())
        assertNotNull(result.errorOrNull()?.cause)
        assertEquals(listOf(primaryHost, fallbackHost), hosts)
    }
}

package com.delacrixmorgan.squark.data.remote

import com.delacrixmorgan.squark.data.remote.dto.ExchangeRatesResponseDto
import com.delacrixmorgan.squark.domain.model.result.Result
import com.delacrixmorgan.squark.domain.model.result.exception.DataError.RemoteError
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import kotlinx.coroutines.CancellationException

/**
 * Fetches USD-based rates from https://github.com/fawazahmed0/exchange-api (no API key).
 *
 * The project asks clients to fall back to its Cloudflare mirror when jsDelivr fails,
 * so [RATE_URLS] are tried in order and the first usable response wins.
 */
class CurrencyRemoteDataSourceImpl(
    private val httpClient: HttpClient,
) : CurrencyRemoteDataSource {

    companion object {
        val RATE_URLS = listOf(
            "https://cdn.jsdelivr.net/npm/@fawazahmed0/currency-api@latest/v1/currencies/usd.min.json",
            "https://latest.currency-api.pages.dev/v1/currencies/usd.min.json",
        )
    }

    override suspend fun getLiveRates(): Result<ExchangeRatesResponseDto, RemoteError> {
        var lastError: Exception? = null
        for (url in RATE_URLS) {
            try {
                val response: ExchangeRatesResponseDto = httpClient.get(url).body()
                if (response.rates.isNotEmpty()) return Result.success(response)
                lastError = IllegalStateException("No rates returned from $url")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
            }
        }
        return Result.error(RemoteError(message = lastError?.message, cause = lastError))
    }
}

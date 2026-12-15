package com.delacrixmorgan.squark.data.mapper

import com.delacrixmorgan.squark.data.local.CurrencyLocalDataSource
import com.delacrixmorgan.squark.data.local.entity.CurrencyRatesEntity
import com.delacrixmorgan.squark.data.remote.dto.ExchangeRatesResponseDto
import com.delacrixmorgan.squark.domain.model.Currency
import kotlin.time.Clock

/**
 * Converts between the currency DTO, the cached entity, and the domain model.
 *
 * The API keys rates by lowercase code (e.g. `myr`) against a USD base; the entity and
 * model use the uppercase 3-letter code. Display names come from the bundled
 * [CurrencyLocalDataSource.currencyNames]; codes without a known name are dropped.
 */
class CurrencyMapper {

    private companion object {
        const val BASE_CODE = "USD"
    }

    /** Uppercase code -> rate-to-USD map from the API response. */
    fun dtoToEntity(dto: ExchangeRatesResponseDto): CurrencyRatesEntity = CurrencyRatesEntity(
        // Always pin the base at 1.0 so USD survives a refresh even if the API omits it.
        quotes = dto.rates.entries.associate { (code, rate) ->
            code.uppercase() to rate
        } + (BASE_CODE to 1.0),
        updatedAt = Clock.System.now(),
    )

    fun dtoToModel(dto: ExchangeRatesResponseDto): List<Currency> =
        ratesToModel(dtoToEntity(dto).quotes)

    fun entityToModel(entity: CurrencyRatesEntity): List<Currency> =
        ratesToModel(entity.quotes)

    fun modelToEntity(model: List<Currency>): CurrencyRatesEntity = CurrencyRatesEntity(
        quotes = model.associate { it.code to it.rateToUSD },
        updatedAt = Clock.System.now(),
    )

    private fun ratesToModel(rates: Map<String, Double>): List<Currency> =
        rates.mapNotNull { (code, rate) ->
            val name = CurrencyLocalDataSource.currencyNames[code] ?: return@mapNotNull null
            Currency(code = code, name = name, rateToUSD = rate)
        }.sortedBy { it.code }
}

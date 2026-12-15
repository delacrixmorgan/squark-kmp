package com.delacrixmorgan.squark.data.mapper

import com.delacrixmorgan.squark.data.remote.dto.ExchangeRatesResponseDto
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CurrencyMapperTest {

    private val mapper = CurrencyMapper()

    @Test
    fun `dtoToModel uppercases codes and resolves names`() {
        val dto = ExchangeRatesResponseDto(
            date = "2026-12-14",
            rates = mapOf("myr" to 4.0, "aud" to 1.5),
        )

        val model = mapper.dtoToModel(dto)

        // Sorted by code; base currency (USD) is injected.
        assertEquals(listOf("AUD", "MYR", "USD"), model.map { it.code })
        val myr = model.first { it.code == "MYR" }
        assertEquals(4.0, myr.rateToUSD)
        assertEquals("Malaysian Ringgit", myr.name)
    }

    @Test
    fun `dtoToModel drops codes without a known name`() {
        val dto = ExchangeRatesResponseDto(
            rates = mapOf("myr" to 4.0, "zzz" to 9.9, "1inch" to 20.0),
        )

        val model = mapper.dtoToModel(dto)

        // MYR + injected USD; ZZZ and crypto codes have no known name and are dropped.
        assertEquals(listOf("MYR", "USD"), model.map { it.code })
        assertNull(model.firstOrNull { it.code == "ZZZ" })
    }

    @Test
    fun `dtoToModel includes base currency at rate 1 even without a usd entry`() {
        val dto = ExchangeRatesResponseDto(
            rates = mapOf("myr" to 4.0, "aud" to 1.5),
        )

        val model = mapper.dtoToModel(dto)

        val usd = model.first { it.code == "USD" }
        assertEquals(1.0, usd.rateToUSD)
        assertEquals("United States Dollar", usd.name)
    }

    @Test
    fun `model round-trips through entity`() {
        val dto = ExchangeRatesResponseDto(
            rates = mapOf("myr" to 4.0, "aud" to 1.5),
        )
        val model = mapper.dtoToModel(dto)

        val entity = mapper.modelToEntity(model)
        val restored = mapper.entityToModel(entity)

        assertEquals(model, restored)
    }
}

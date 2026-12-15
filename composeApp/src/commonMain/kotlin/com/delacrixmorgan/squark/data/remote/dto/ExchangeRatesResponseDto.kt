package com.delacrixmorgan.squark.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Response of GET https://cdn.jsdelivr.net/npm/@fawazahmed0/currency-api@latest/v1/currencies/usd.json
 * (https://github.com/fawazahmed0/exchange-api).
 *
 * The rates object is keyed by the base currency (`usd`), and its keys are lowercase codes
 * (`myr`, `aud`), each holding how many units of that currency one USD buys.
 */
@Serializable
data class ExchangeRatesResponseDto(
    val date: String = "",
    @SerialName("usd") val rates: Map<String, Double> = emptyMap(),
)

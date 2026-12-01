package io.github.untalfranfernandez.pontus.vendor.opensea

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class TokenBalancesDto(
    @SerialName("token_balances") val tokenBalances: List<TokenBalanceDto>,
    val next: String? = null,
)

@Serializable
internal data class TokenBalanceDto(
    val address: String,
    val chain: String,
    val name: String,
    val symbol: String,
    val decimals: Int,
    @SerialName("quantity_raw") val quantityRaw: String,
    @SerialName("usd_value") val usdValue: String? = null,
    @SerialName("image_url") val imageUrl: String? = null,
)

@Serializable
internal data class NftsDto(
    val nfts: List<NftDto>,
    val next: String? = null,
)

@Serializable
internal data class NftDto(
    val identifier: String,
    val collection: String,
    val contract: String,
    @SerialName("token_standard") val tokenStandard: String,
    @SerialName("quantity_string") val quantityString: String,
    val name: String? = null,
    val description: String? = null,
    @SerialName("display_image_url") val displayImageUrl: String? = null,
    @SerialName("display_animation_url") val displayAnimationUrl: String? = null,
)

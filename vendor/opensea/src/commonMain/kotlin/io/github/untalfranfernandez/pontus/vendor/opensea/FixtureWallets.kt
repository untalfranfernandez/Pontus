package io.github.untalfranfernandez.pontus.vendor.opensea

/** Reserved wallet addresses served by [fixtureEngine] besides the three sample wallets. */
public object FixtureWallets {
    /** Serves vitalik's recorded files, except polygon NFTs, which fail with HTTP 500 (one chain failing). */
    @Suppress("ktlint:standard:property-naming") // the name is the spec'd API
    public const val ChainFailure: String = "0xfa11fa11fa11fa11fa11fa11fa11fa11fa11fa11"
}

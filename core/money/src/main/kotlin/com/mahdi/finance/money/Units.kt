package com.mahdi.finance.money

/**
 * A fiat recording unit. [exponent] is the number of recording digits: IQD 0 (whole dinars,
 * owner decision 2026-12-14), USD 2. Amounts are stored as Long counts of 10^-exponent.
 */
public data class CurrencyUnit(val code: String, val exponent: Int) {
    init {
        require(code.length == 3 && code.all { it in 'A'..'Z' }) { "ISO 4217 code expected" }
        require(exponent in 0..4) { "exponent must be 0..4" }
    }

    public companion object {
        public val IQD: CurrencyUnit = CurrencyUnit("IQD", 0)
        public val USD: CurrencyUnit = CurrencyUnit("USD", 2)
        public val EUR: CurrencyUnit = CurrencyUnit("EUR", 2)

        /** Recording exponents for currencies the app can activate (03 §3). */
        public val CATALOGUE: List<CurrencyUnit> = listOf(
            IQD, USD, EUR,
            CurrencyUnit("SAR", 2), CurrencyUnit("AED", 2), CurrencyUnit("KWD", 3),
            CurrencyUnit("JOD", 3), CurrencyUnit("TRY", 2), CurrencyUnit("IRR", 0),
            CurrencyUnit("GBP", 2),
        )

        public fun of(code: String): CurrencyUnit =
            CATALOGUE.firstOrNull { it.code == code } ?: throw IllegalArgumentException("Unknown currency $code")
    }
}

/** A quantity-based asset (crypto, shares). [decimals] = atomic precision: BTC 8, ETH 18. */
public data class AssetUnit(val symbol: String, val decimals: Int) {
    init {
        require(decimals in 0..18) { "decimals must be 0..18" }
    }

    public companion object {
        public val BTC: AssetUnit = AssetUnit("BTC", 8)
        public val ETH: AssetUnit = AssetUnit("ETH", 18)
    }
}

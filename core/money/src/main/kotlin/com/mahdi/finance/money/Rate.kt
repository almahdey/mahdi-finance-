package com.mahdi.finance.money

/**
 * An FX rate or a price, kept as exact canonical decimal text (05 §5.1).
 * Convention: units of the quote/book currency per 1 whole unit of the foreign currency
 * (USD→IQD 1310). Inverse rates are never stored; division is done exactly when needed.
 */
@JvmInline
public value class Rate private constructor(public val canonical: String) {

    public val ratio: Ratio get() = DecimalText.ratioOf(canonical)

    override fun toString(): String = canonical

    public companion object {
        /** Parses user or stored text; throws [MoneyException] FORMAT/NON_POSITIVE/SCALE/SIZE. */
        public fun parse(text: String): Rate = Rate(DecimalText.canonicalRate(text))

        public fun parseOrNull(text: String): Rate? = try {
            parse(text)
        } catch (_: MoneyException) {
            null
        }
    }
}

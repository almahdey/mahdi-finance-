package com.mahdi.finance.money

/** Typed failures of the money model. Codes match the golden vectors' `expect_error`. */
public enum class MoneyError {
    FORMAT,
    PRECISION,
    OVERFLOW,
    NON_POSITIVE,
    SCALE,
    SIZE,
    ALLOCATION_INPUT,
    RELIEF_INPUT,
}

public class MoneyException(public val error: MoneyError, message: String? = null) :
    ArithmeticException(message ?: error.name)

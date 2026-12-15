package com.mahdi.finance.ledger


/** Seed chart of accounts (03 §2). Codes are stable identifiers. */
object ChartOfAccounts {
    const val OPENING_EQUITY = "3100"
    const val FX_GAIN = "4400"
    const val FX_LOSS = "5940"
    const val OVERTIME_BONUS = "4120"
    const val REALIZED_GAIN = "4330"
    const val REALIZED_LOSS = "5930"
    const val DIVIDENDS = "4310"
    const val INTEREST_INCOME = "4320"
    const val INTEREST_EXPENSE = "5910"
    const val BANK_FEES = "5920"
    const val BAD_DEBTS = "5950"
    const val OTHER_RECEIVABLES = "1230"
    const val BILLS_PAYABLE = "2130"

    data class Seed(
        val code: String,
        val nameEn: String,
        val nameAr: String,
        val type: AccountType,
        val subtype: AccountSubtype,
        val placeholder: Boolean = false,
        val system: Boolean = false,
        val parent: String? = null,
    )

    private fun g(code: String, en: String, ar: String, t: AccountType, parent: String? = null) =
        Seed(code, en, ar, t, AccountSubtype.GROUP, placeholder = true, system = true, parent = parent)

    private fun inc(code: String, en: String, ar: String, system: Boolean = false, parent: String = "4000") =
        Seed(code, en, ar, AccountType.INCOME, AccountSubtype.INCOME, system = system, parent = parent)

    private fun exp(code: String, en: String, ar: String, system: Boolean = false, parent: String = "5000") =
        Seed(code, en, ar, AccountType.EXPENSE, AccountSubtype.EXPENSE, system = system, parent = parent)

    /** Group and single (non per-entity) accounts. Per-currency/per-entity leaves are created by the app. */
    val SEED: List<Seed> = listOf(
        g("1000", "Assets", "الأصول", AccountType.ASSET),
        g("1100", "Cash and Cash Equivalents", "النقد وما يعادله", AccountType.ASSET, "1000"),
        g("1200", "Receivables", "الذمم المدينة", AccountType.ASSET, "1000"),
        Seed("1230", "Other Receivables and Refundable Deposits", "ذمم مدينة أخرى وتأمينات مستردة", AccountType.ASSET, AccountSubtype.RECEIVABLE_OTHER, parent = "1200"),
        g("1300", "Investments", "الاستثمارات", AccountType.ASSET, "1000"),
        g("1400", "Digital Assets", "الأصول الرقمية", AccountType.ASSET, "1000"),
        g("1500", "Personal Fixed Assets", "الأصول الشخصية الثابتة", AccountType.ASSET, "1000"),
        g("2000", "Liabilities", "الالتزامات", AccountType.LIABILITY),
        g("2100", "Short-term Liabilities", "التزامات قصيرة الأجل", AccountType.LIABILITY, "2000"),
        Seed("2130", "Bills Payable", "فواتير مستحقة الدفع", AccountType.LIABILITY, AccountSubtype.PAYABLE, parent = "2100"),
        g("2200", "Long-term Liabilities", "التزامات طويلة الأجل", AccountType.LIABILITY, "2000"),
        g("3000", "Equity (Net Worth)", "حقوق الملكية (صافي الثروة)", AccountType.EQUITY),
        Seed("3100", "Opening Balance Equity", "رصيد الافتتاح", AccountType.EQUITY, AccountSubtype.OPENING_EQUITY, system = true, parent = "3000"),
        g("4000", "Income", "الإيرادات", AccountType.INCOME),
        g("4100", "Employment Income", "دخل العمل", AccountType.INCOME, "4000"),
        inc("4120", "Overtime and Bonuses", "عمل إضافي ومكافآت", parent = "4100"),
        inc("4200", "Business and Freelance Income", "دخل الأعمال الحرة"),
        g("4300", "Investment Income", "دخل الاستثمار", AccountType.INCOME, "4000"),
        inc("4310", "Dividends", "أرباح موزعة", true, "4300"),
        inc("4320", "Interest Income", "فوائد/عوائد دائنة", true, "4300"),
        inc("4330", "Realized Gains on Investments", "أرباح محققة من الاستثمار", true, "4300"),
        inc("4400", "Realized FX Gains", "أرباح فروقات عملة محققة", true),
        inc("4500", "Gifts and Support Received", "هدايا ومساعدات مستلمة"),
        inc("4900", "Other Income", "إيرادات أخرى"),
        g("5000", "Expenses", "المصروفات", AccountType.EXPENSE),
        exp("5100", "Housing and Rent", "السكن والإيجار"),
        exp("5200", "Utilities", "الخدمات (كهرباء، مولدة، ماء، إنترنت)"),
        exp("5300", "Food and Groceries", "الطعام والمواد الغذائية"),
        exp("5400", "Transport and Fuel", "النقل والوقود"),
        exp("5500", "Health and Medical", "الصحة والعلاج"),
        exp("5600", "Education", "التعليم"),
        exp("5700", "Family Support", "إعالة الأسرة"),
        exp("5750", "Religious Obligations", "الحقوق الشرعية (خمس، زكاة، صدقات)"),
        exp("5800", "Personal and Clothing", "مصاريف شخصية وملابس"),
        exp("5850", "Leisure and Travel", "ترفيه وسفر"),
        g("5900", "Financial Costs", "تكاليف مالية", AccountType.EXPENSE, "5000"),
        exp("5910", "Interest Expense", "فوائد مدينة", parent = "5900"),
        exp("5920", "Bank and Transfer Fees", "رسوم مصرفية وتحويل", parent = "5900"),
        exp("5930", "Realized Losses on Investments", "خسائر محققة من الاستثمار", true, "5900"),
        exp("5940", "Realized FX Losses", "خسائر فروقات عملة محققة", true, "5900"),
        exp("5950", "Bad Debts Written Off", "ديون معدومة", parent = "5900"),
        exp("5990", "Other Expenses", "مصروفات أخرى"),
    )

    /** Per-entity leaf templates (03 §2, rule 5). */
    enum class Template(
        val prefix: String,
        val nameEn: String,
        val nameAr: String,
        val type: AccountType,
        val subtype: AccountSubtype,
        val parent: String,
        val liquid: Boolean = false,
        val restricted: Boolean = false,
    ) {
        CASH("1110", "Cash on Hand", "نقد في اليد", AccountType.ASSET, AccountSubtype.CASH, "1100", liquid = true),
        BANK("1120", "Bank Account", "حساب مصرفي", AccountType.ASSET, AccountSubtype.BANK, "1100", liquid = true),
        WALLET("1130", "Mobile Wallet", "محفظة إلكترونية", AccountType.ASSET, AccountSubtype.WALLET, "1100", liquid = true),
        TERM_DEPOSIT("1140", "Term Deposit", "وديعة لأجل", AccountType.ASSET, AccountSubtype.TERM_DEPOSIT, "1100", restricted = true),
        EMPLOYMENT_RECEIVABLE("1210", "Employment Receivable", "مستحقات العمل", AccountType.ASSET, AccountSubtype.RECEIVABLE_EMPLOYMENT, "1200"),
        LOAN_RECEIVABLE("1220", "Loans Receivable", "قروض ممنوحة", AccountType.ASSET, AccountSubtype.RECEIVABLE_LOAN, "1200"),
        INVESTMENT("1310", "Investment", "استثمار", AccountType.ASSET, AccountSubtype.INVESTMENT, "1300"),
        DIGITAL_ASSET("1410", "Digital Asset", "أصل رقمي", AccountType.ASSET, AccountSubtype.DIGITAL_ASSET, "1400"),
        FIXED_ASSET("1510", "Fixed Asset", "أصل ثابت", AccountType.ASSET, AccountSubtype.FIXED_ASSET, "1500"),
        CREDIT_CARD("2110", "Credit Card", "بطاقة ائتمان", AccountType.LIABILITY, AccountSubtype.CREDIT_CARD, "2100"),
        ADVANCE_LIABILITY("2120", "Income Advance", "سلفة على الدخل", AccountType.LIABILITY, AccountSubtype.ADVANCE_LIABILITY, "2100"),
        LOAN_PAYABLE("2140", "Loan Payable", "قرض مستحق", AccountType.LIABILITY, AccountSubtype.LOAN_PAYABLE, "2100"),
        WAGE_INCOME("4110", "Wage Income", "أجور", AccountType.INCOME, AccountSubtype.INCOME, "4100"),
    }
}

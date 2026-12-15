package com.mahdi.finance.ui.design

import androidx.compose.ui.graphics.vector.ImageVector
import com.mahdi.finance.data.TxnType
import com.mahdi.finance.data.db.AccountEntity
import com.mahdi.finance.ui.Fmt

/**
 * Plain-language faces for ledger objects: an icon and a short everyday name. Nothing here is
 * stored; the chart of accounts keeps its full names and codes.
 */
object Visuals {
    private data class Face(val icon: ImageVector, val ar: String, val en: String)

    private val byCode: Map<String, Face> by lazy {
        mapOf(
            "5100" to Face(Ic.HouseLineDuo, "السكن والإيجار", "Housing"),
            "5200" to Face(Ic.LightbulbDuo, "الخدمات", "Utilities"),
            "5300" to Face(Ic.CartDuo, "طعام وبقالة", "Groceries"),
            "5400" to Face(Ic.GasPumpDuo, "وقود ومواصلات", "Transport"),
            "5500" to Face(Ic.HeartbeatDuo, "صحة", "Health"),
            "5600" to Face(Ic.GraduationDuo, "تعليم", "Education"),
            "5700" to Face(Ic.HandHeartDuo, "إعالة الأسرة", "Family"),
            "5750" to Face(Ic.MosqueDuo, "الحقوق الشرعية", "Religious dues"),
            "5800" to Face(Ic.ShirtDuo, "شخصي وملابس", "Personal"),
            "5850" to Face(Ic.AirplaneDuo, "ترفيه وسفر", "Leisure & travel"),
            "5910" to Face(Ic.PercentDuo, "فوائد مدفوعة", "Interest paid"),
            "5920" to Face(Ic.BankDuo, "رسوم مصرفية", "Bank fees"),
            "5930" to Face(Ic.PercentDuo, "خسارة استثمار", "Investment loss"),
            "5940" to Face(Ic.PercentDuo, "خسارة فرق عملة", "Currency loss"),
            "5950" to Face(Ic.PercentDuo, "ديون لن تُسترد", "Debts written off"),
            "5990" to Face(Ic.DotsDuo, "مصروفات أخرى", "Other spending"),
            "4120" to Face(Ic.GiftDuo, "إضافي ومكافآت", "Overtime & bonuses"),
            "4200" to Face(Ic.LaptopDuo, "عمل حر", "Freelance"),
            "4310" to Face(Ic.PiggyDuo, "أرباح موزعة", "Dividends"),
            "4320" to Face(Ic.PercentDuo, "فوائد وعوائد", "Interest earned"),
            "4330" to Face(Ic.PiggyDuo, "ربح استثمار", "Investment gain"),
            "4400" to Face(Ic.PercentDuo, "ربح فرق عملة", "Currency gain"),
            "4500" to Face(Ic.GiftDuo, "هدايا ومساعدات", "Gifts received"),
            "4900" to Face(Ic.DotsDuo, "دخل آخر", "Other income"),
        )
    }

    /** Keyword hints for categories the user created (both languages). */
    private val hints: List<Pair<List<String>, ImageVector>> by lazy {
        listOf(
            listOf("مطعم", "مطاعم", "قهوة", "كافي", "restaurant", "cafe", "coffee", "dining") to Ic.ForkKnifeDuo,
            listOf("سيارة", "سيارات", "car", "vehicle") to Ic.CarDuo,
            listOf("هاتف", "موبايل", "انترنت", "إنترنت", "phone", "mobile", "internet") to Ic.PhoneDuo,
            listOf("اشتراك", "سينما", "subscription", "cinema", "film", "streaming") to Ic.FilmDuo,
            listOf("رياضة", "نادي", "gym", "sport") to Ic.BarbellDuo,
            listOf("حيوان", "قطة", "pet", "cat", "dog") to Ic.PawDuo,
            listOf("طفل", "أطفال", "اطفال", "baby", "kids", "child") to Ic.BabyDuo,
            listOf("ماء", "water") to Ic.DropDuo,
            listOf("كهرباء", "مولد", "مولدة", "electric", "generator") to Ic.LightbulbDuo,
            listOf("صيانة", "تصليح", "repair", "maintenance") to Ic.WrenchDuo,
            listOf("حلاق", "صالون", "salon", "barber", "hair") to Ic.ScissorsDuo,
            listOf("تسوق", "تسوّق", "shopping") to Ic.BagDuo,
            listOf("هدية", "هدايا", "gift") to Ic.GiftDuo,
            listOf("سفر", "travel", "trip") to Ic.AirplaneDuo,
            listOf("نقل", "باص", "تاكسي", "bus", "taxi") to Ic.BusDuo,
            listOf("إيجار", "ايجار", "rent") to Ic.KeyDuo,
            listOf("فواتير", "فاتورة", "bill") to Ic.ReceiptDuo,
        )
    }

    private fun root(code: String) = code.substringBefore('-')

    /** Icon for an income or expense category. */
    fun categoryIcon(a: AccountEntity?): ImageVector {
        if (a == null) return Ic.DotsDuo
        val r = root(a.code)
        if (r == "4110") return Ic.Briefcase
        if (a.code.contains('-') && (r == "5990" || r == "4900")) {
            val n = (a.nameEn + " " + a.nameAr).lowercase()
            hints.firstOrNull { (keys, _) -> keys.any { n.contains(it) } }?.let { return it.second }
            return Ic.Tag
        }
        return byCode[r]?.icon ?: Ic.DotsDuo
    }

    /** Short everyday name for a category (custom categories keep the user's own name). */
    fun categoryName(a: AccountEntity?, arabic: Boolean = Fmt.arabicLayout): String {
        if (a == null) return ""
        val r = root(a.code)
        if (r == "4110") return if (arabic) "أجور" else "Wages"
        if (a.code.contains('-')) return if (arabic) a.nameAr else a.nameEn
        val f = byCode[r] ?: return if (arabic) a.nameAr else a.nameEn
        return if (arabic) f.ar else f.en
    }

    /** Icon for a money or wealth account; [kind] is the optional wealth kind of a fixed asset. */
    fun accountIcon(a: AccountEntity?, kind: String? = null): ImageVector = when (a?.subtype) {
        "CASH" -> Ic.MoneyDuo
        "BANK" -> Ic.BankDuo
        "WALLET" -> Ic.WalletDuo
        "CREDIT_CARD" -> Ic.CardDuo
        "TERM_DEPOSIT" -> Ic.PiggyDuo
        "INVESTMENT" -> Ic.ChartUp
        "DIGITAL_ASSET" -> Ic.BitcoinDuo
        "FIXED_ASSET" -> wealthIcon(kind)
        "RECEIVABLE_EMPLOYMENT" -> Ic.Briefcase
        "RECEIVABLE_LOAN", "RECEIVABLE_OTHER" -> Ic.Handshake
        "LOAN_PAYABLE", "PAYABLE" -> Ic.Handshake
        "ADVANCE_LIABILITY" -> Ic.Hourglass
        else -> Ic.WalletDuo
    }

    /**
     * Everyday name for an account that exists per person or employer. The ledger keeps names
     * like "Loans Receivable — Ali"; people read "Ali owes you". [person] is the counterparty's
     * name; without one, or for any other account, the stored name is used.
     */
    fun accountName(a: AccountEntity, person: String?, arabic: Boolean): String {
        val p = person?.let { Fmt.FSI + it + Fmt.PDI }
        val stored = if (arabic) a.nameAr else a.nameEn
        // "Digital Asset — BTC" → "BTC": the holding, not the ledger heading above it.
        if (a.subtype == "INVESTMENT" || a.subtype == "DIGITAL_ASSET") return stored.substringAfter(" — ", stored)
        if (p == null) return stored
        return when (a.subtype) {
            "RECEIVABLE_EMPLOYMENT" -> if (arabic) "أجور لم تستلمها من $p" else "Unpaid wages from $p"
            "RECEIVABLE_LOAN" -> if (arabic) "لك عند $p" else "$p owes you"
            "LOAN_PAYABLE" -> if (arabic) "دَين $p عليك" else "You owe $p"
            "ADVANCE_LIABILITY" -> if (arabic) "مبلغ مقدَّم من $p" else "Advance from $p"
            else -> stored
        }
    }

    fun wealthIcon(kind: String?): ImageVector = when (kind) {
        "LAND" -> Ic.LandDuo
        "PROPERTY" -> Ic.BuildingsDuo
        "GOLD" -> Ic.DiamondDuo
        "VEHICLE" -> Ic.CarDuo
        "BUSINESS" -> Ic.StorefrontDuo
        else -> Ic.KeyDuo
    }

    /** Icon for a transaction type when no category applies. */
    fun typeIcon(type: String): ImageVector = when (type) {
        TxnType.TRANSFER.name -> Ic.Transfer
        TxnType.EXCHANGE.name -> Ic.Exchange
        TxnType.WORK.name -> Ic.Timer
        TxnType.WAGE_PAYMENT.name -> Ic.Briefcase
        TxnType.ADVANCE.name, TxnType.ADVANCE_REPAY.name -> Ic.Hourglass
        TxnType.DEBT.name -> Ic.Handshake
        TxnType.INVEST.name -> Ic.ChartUp
        TxnType.INVEST_INCOME.name -> Ic.Coins
        TxnType.OPENING.name -> Ic.Flag
        else -> Ic.DotsDuo
    }
}

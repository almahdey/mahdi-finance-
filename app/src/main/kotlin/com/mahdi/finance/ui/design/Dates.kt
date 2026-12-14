package com.mahdi.finance.ui.design

import com.mahdi.finance.ui.Fmt
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/** Dates as people say them: Iraqi month names in Arabic, relative words near today. */
object Dates {
    private val arMonths = listOf("كانون الثاني", "شباط", "آذار", "نيسان", "أيار", "حزيران", "تموز", "آب", "أيلول", "تشرين الأول", "تشرين الثاني", "كانون الأول")
    private val enMonths = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
    private val enShort = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    private val arDays = mapOf(
        DayOfWeek.MONDAY to "الاثنين", DayOfWeek.TUESDAY to "الثلاثاء", DayOfWeek.WEDNESDAY to "الأربعاء", DayOfWeek.THURSDAY to "الخميس",
        DayOfWeek.FRIDAY to "الجمعة", DayOfWeek.SATURDAY to "السبت", DayOfWeek.SUNDAY to "الأحد",
    )

    private val ar get() = Fmt.arabicLayout

    fun month(m: Int, arabic: Boolean = ar): String = if (arabic) arMonths[m - 1] else enMonths[m - 1]

    /** Axis-size month name ("تموز", "Jul"). */
    fun monthShort(m: Int, arabic: Boolean = ar): String = if (arabic) arMonths[m - 1] else enShort[m - 1]

    fun monthYear(ym: YearMonth, withYear: Boolean = true): String =
        month(ym.monthValue) + if (withYear) " " + Fmt.digits(ym.year.toString()) else ""

    fun weekday(d: LocalDate): String = if (ar) arDays.getValue(d.dayOfWeek) else d.dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() }

    /** "14 كانون الأول" / "14 December". */
    fun dayMonth(d: LocalDate): String = if (ar) Fmt.digits(d.dayOfMonth.toString()) + " " + month(d.monthValue) else Fmt.digits(d.dayOfMonth.toString()) + " " + month(d.monthValue)

    /** "الاثنين 14 كانون الأول" / "Monday 14 December". */
    fun full(d: LocalDate): String = weekday(d) + " " + dayMonth(d)

    /** Today, tomorrow, yesterday, or "in N days" / "N days ago" (Arabic number agreement). */
    /** [relative] for the middle of a sentence ("in 10 days", "today"). */
    fun relativeInline(d: LocalDate, today: LocalDate): String =
        relative(d, today).let { if (ar) it else it.replaceFirstChar { c -> c.lowercaseChar() } }

    fun relative(d: LocalDate, today: LocalDate): String {
        val n = ChronoUnit.DAYS.between(today, d).toInt()
        if (!ar) return when {
            n == 0 -> "Today"
            n == 1 -> "Tomorrow"
            n == -1 -> "Yesterday"
            n > 1 -> "In ${Fmt.digits(n.toString())} days"
            else -> "${Fmt.digits((-n).toString())} days ago"
        }
        val k = kotlin.math.abs(n)
        val count = when {
            k == 2 -> "يومين"
            k in 3..10 -> Fmt.digits(k.toString()) + " أيام"
            else -> Fmt.digits(k.toString()) + " يوماً"
        }
        return when {
            n == 0 -> "اليوم"
            n == 1 -> "غداً"
            n == -1 -> "أمس"
            n > 0 -> "بعد $count"
            else -> "قبل $count"
        }
    }

    /** Day heading for lists: relative word for today/yesterday, else weekday + date. */
    fun heading(d: LocalDate, today: LocalDate): String {
        val n = ChronoUnit.DAYS.between(today, d).toInt()
        return if (n == 0 || n == -1) relative(d, today) else full(d)
    }

    fun parse(s: String?): LocalDate? = s?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
}

package com.pocketweibo.ui.reminder

import java.time.LocalDate
import java.util.Locale

/**
 * Chinese lunar calendar conversion, covering 1900–2100.
 * Based on the standard algorithm with lunarInfo table (200+ hex values).
 */
internal data class LunarDate(
    /** Chinese year, e.g. 2024 */
    val year: Int,
    /** Lunar month, 1..12 */
    val month: Int,
    /** Lunar day, 1..30 */
    val day: Int,
    /** Whether this lunar month is a leap month */
    val isLeapMonth: Boolean
)

private val lunarInfo = intArrayOf(
    0x04bd8, 0x04ae0, 0x0a570, 0x054d5, 0x0d260, 0x0d950, 0x16554, 0x056a0, 0x09ad0, 0x055d2,
    0x04ae0, 0x0a5b6, 0x0a4d0, 0x0d250, 0x1d255, 0x0b540, 0x0d6a0, 0x0ada2, 0x095b0, 0x14977,
    0x04970, 0x0a4b0, 0x0b4b5, 0x06a50, 0x06d40, 0x1ab54, 0x02b60, 0x09570, 0x052f2, 0x04970,
    0x06566, 0x0d4a0, 0x0ea50, 0x06e95, 0x05ad0, 0x02b60, 0x186e3, 0x092e0, 0x1c8d7, 0x0c950,
    0x0d4a0, 0x1d8a6, 0x0b550, 0x056a0, 0x1a5b4, 0x025d0, 0x092d0, 0x0d2b2, 0x0a950, 0x0b557,
    0x06ca0, 0x0b550, 0x15355, 0x04da0, 0x0a5b0, 0x14573, 0x052b0, 0x0a9a8, 0x0e950, 0x06aa0,
    0x0aea6, 0x0ab50, 0x04b60, 0x0aae4, 0x0a570, 0x05260, 0x0f263, 0x0d950, 0x05b57, 0x056a0,
    0x096d0, 0x04dd5, 0x04ad0, 0x0a4d0, 0x0d4d4, 0x0d250, 0x0d558, 0x0b540, 0x0b6a0, 0x195a6,
    0x095b0, 0x049b0, 0x0a974, 0x0a4b0, 0x0b27a, 0x06a50, 0x06d40, 0x0af46, 0x0ab60, 0x09570,
    0x04af5, 0x04970, 0x064b0, 0x074a3, 0x0ea50, 0x06b58, 0x055c0, 0x0ab60, 0x096d5, 0x092e0,
    0x0c960, 0x0d954, 0x0d4a0, 0x0da50, 0x07552, 0x056a0, 0x0abb7, 0x025d0, 0x092d0, 0x0cab5,
    0x0a950, 0x0b4a0, 0x0baa4, 0x0ad50, 0x055d9, 0x04ba0, 0x0a5b0, 0x15176, 0x052b0, 0x0a930,
    0x07954, 0x06aa0, 0x0ad50, 0x05b52, 0x04b60, 0x0a6e6, 0x0a4e0, 0x0d260, 0x0ea65, 0x0d530,
    0x05aa0, 0x076a3, 0x096d0, 0x04bdb, 0x04ad0, 0x0a4d0, 0x1d0b6, 0x0d250, 0x0d520, 0x0dd45,
    0x0b5a0, 0x056d0, 0x055b2, 0x049b0, 0x0a577, 0x0a4b0, 0x0aa50, 0x1b255, 0x06d20, 0x0ada0,
    0x14b63, 0x09370, 0x049f8, 0x04970, 0x064b0, 0x168a6, 0x0ea50, 0x06b20, 0x1a6c4, 0x0aae0,
    0x0a2e0, 0x0d2e3, 0x0c960, 0x0d557, 0x0d4a0, 0x0da50, 0x05d55, 0x056a0, 0x0a6d0, 0x055d4,
    0x052d0, 0x0a9b8, 0x0a950, 0x0b4a0, 0x0b6a6, 0x0ad50, 0x055a0, 0x0aba4, 0x0a5b0, 0x052b0,
    0x0b273, 0x06930, 0x07337, 0x06aa0, 0x0ad50, 0x14b55, 0x04b60, 0x0a570, 0x054e4, 0x0d160,
    0x0e968, 0x0d520, 0x0daa0, 0x16aa6, 0x056d0, 0x04ae0, 0x0a9d4, 0x0a2d0, 0x0d150, 0x0f252,
    0x0d520
)

/** 1900-01-31 (epoch day -25537) is Chinese lunar year 1900 month 1 day 1. */
private const val LUNAR_BASE_EPOCH_DAY = -25537L

internal fun lunarDateForEpochDay(epochDay: Long): LunarDate? {
    var offset = (epochDay - LUNAR_BASE_EPOCH_DAY).toInt()
    if (offset < 0) return null
    var lunarYear = 1900
    while (lunarYear <= 2100) {
        val yearDays = lunarYearDays(lunarYear)
        if (offset < yearDays) break
        offset -= yearDays
        lunarYear++
    }
    // outside supported range
    if (lunarYear > 2100) return null
    val leap = lunarLeapMonth(lunarYear)
    var month = 1
    while (month <= 12) {
        val days = monthDays(lunarYear, month)
        if (offset < days) {
            return LunarDate(lunarYear, month, offset + 1, false)
        }
        offset -= days
        // leap month inserted right after regular month `leap`
        if (leap > 0 && month == leap) {
            val leapDays = leapDays(lunarYear)
            if (offset < leapDays) {
                return LunarDate(lunarYear, leap, offset + 1, true)
            }
            offset -= leapDays
        }
        month++
    }
    return null
}

private fun lunarYearDays(year: Int): Int {
    var days = 0
    for (m in 1..12) {
        days += monthDays(year, m)
    }
    // add leap month if present
    val leap = lunarLeapMonth(year)
    if (leap > 0) {
        days += leapDays(year)
    }
    return days
}

private fun lunarLeapMonth(year: Int): Int {
    return lunarInfo[year - 1900] and 0x0f
}

private fun leapDays(year: Int): Int {
    val leap = lunarLeapMonth(year)
    return if (leap > 0) if ((lunarInfo[year - 1900] and 0x10000) != 0) 30 else 29 else 0
}

private fun monthDays(year: Int, month: Int): Int {
    val bit = 0x10000 shr month
    return if ((lunarInfo[year - 1900] and bit) != 0) 30 else 29
}

private val LUNAR_DAY_NAMES = arrayOf(
    "初一", "初二", "初三", "初四", "初五", "初六", "初七", "初八", "初九", "初十",
    "十一", "十二", "十三", "十四", "十五", "十六", "十七", "十八", "十九", "二十",
    "廿一", "廿二", "廿三", "廿四", "廿五", "廿六", "廿七", "廿八", "廿九", "三十"
)

private val LUNAR_MONTH_NAMES = arrayOf(
    "正月", "二月", "三月", "四月", "五月", "六月", "七月", "八月", "九月", "十月", "冬月", "腊月"
)

private val LUNAR_MONTH_NAMES_TRADITIONAL = arrayOf(
    "正月", "二月", "三月", "四月", "五月", "六月", "七月", "八月", "九月", "十月", "冬月", "臘月"
)

/** Format lunar month name: 1→正月 ... 12→腊月 (traditional: 臘月), with leap prefix 闰/閏. */
internal fun lunarMonthText(month: Int, isLeap: Boolean, traditional: Boolean = false): String {
    require(month in 1..12) { "lunar month out of range: $month" }
    val names = if (traditional) LUNAR_MONTH_NAMES_TRADITIONAL else LUNAR_MONTH_NAMES
    val prefix = if (isLeap) (if (traditional) "閏" else "闰") else ""
    return "$prefix${names[month - 1]}"
}

/**
 * Compact label under a solar day cell: lunar month name on the 1st day of a lunar month
 * (so month transitions and leap months read naturally, e.g. 正月 / 闰二月), otherwise 初二..三十.
 */
internal fun lunarCellLabel(lunar: LunarDate, traditional: Boolean = false): String {
    require(lunar.day in 1..30) { "lunar day out of range: ${lunar.day}" }
    if (lunar.day == 1) return lunarMonthText(lunar.month, lunar.isLeapMonth, traditional)
    return LUNAR_DAY_NAMES[lunar.day - 1]
}

/** True for Chinese UI locales (zh-CN / zh-TW / zh-HK ...). */
internal fun isChineseLocale(locale: Locale?): Boolean =
    locale?.language.equals("zh", ignoreCase = true)

/** True for Traditional Chinese locales (zh-TW / zh-HK / zh-MO / zh-Hant). */
internal fun isTraditionalChineseLocale(locale: Locale?): Boolean {
    if (locale == null || !isChineseLocale(locale)) return false
    if (locale.script.equals("Hant", ignoreCase = true)) return true
    return locale.country.uppercase(Locale.ROOT) in setOf("TW", "HK", "MO")
}

/** Convert a LocalDate (Gregorian) to LunarDate. Returns null when outside 1900–2100 lunar years. */
internal fun solarToLunarDate(date: LocalDate): LunarDate? = lunarDateForEpochDay(date.toEpochDay())

/**
 * Finds the next solar epoch day strictly after [startEpochDayExclusive] whose lunar date has the
 * given [month] and [day]. When that lunar month has fewer days (e.g. 29 vs day 30), falls back to
 * the last day of that month. [leapOnly] true matches only a leap month, false only a regular
 * month, null matches either; callers can retry with a looser preference when no leap month exists.
 */
internal fun nextLunarMonthDayEpochDay(
    startEpochDayExclusive: Long,
    month: Int,
    day: Int,
    leapOnly: Boolean?
): Long? {
    if (month !in 1..12 || day !in 1..30) return null
    var prevEpoch = startEpochDayExclusive
    var prevLunar = solarToLunarDate(LocalDate.ofEpochDay(prevEpoch))
    for (offset in 1..800) {
        val epoch = startEpochDayExclusive + offset
        val lunar = solarToLunarDate(LocalDate.ofEpochDay(epoch)) ?: return null
        val prevMatches = prevLunar != null && prevLunar.month == month &&
            (leapOnly == null || prevLunar.isLeapMonth == leapOnly)
        // New lunar month starts (day resets to 1): if the previous month was the target and
        // had fewer days than requested, use its last day.
        if (prevMatches && lunar.day == 1 && prevLunar!!.day < day) return prevEpoch
        if (lunar.month == month && lunar.day == day &&
            (leapOnly == null || lunar.isLeapMonth == leapOnly)
        ) {
            return epoch
        }
        prevEpoch = epoch
        prevLunar = lunar
    }
    return null
}

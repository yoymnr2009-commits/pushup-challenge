package com.yochanan.pushup

import android.content.Context
import java.time.LocalDate
import java.time.temporal.ChronoUnit

object Challenge {
    val START: LocalDate = LocalDate.of(2027, 1, 1)
    val END: LocalDate = LocalDate.of(2027, 12, 31)

    fun dayNumber(date: LocalDate = LocalDate.now()): Int =
        ChronoUnit.DAYS.between(START, date).toInt() + 1

    /** יעד לתאריך: יום 1 = 1, יום 365 = 365. לפני ההתחלה = 1 (אימון). */
    fun targetFor(date: LocalDate = LocalDate.now()): Int = dayNumber(date).coerceIn(1, 365)
    fun todayTarget(): Int = targetFor(LocalDate.now())

    fun isDone(ctx: Context, date: LocalDate): Boolean =
        Store.countFor(ctx, date) > 0 && Store.countFor(ctx, date) >= targetFor(date)

    /** רצף ימים שהושלמו עד היום (או עד אתמול אם היום עוד לא הושלם). */
    fun streak(ctx: Context): Int {
        var d = LocalDate.now()
        if (!isDone(ctx, d)) d = d.minusDays(1)
        var s = 0
        while (!d.isBefore(START) && isDone(ctx, d)) { s++; d = d.minusDays(1) }
        return s
    }

    fun totalDone(ctx: Context): Int {
        var sum = 0; var d = START
        val today = LocalDate.now()
        while (!d.isAfter(today) && !d.isAfter(END)) { sum += Store.countFor(ctx, d); d = d.plusDays(1) }
        return sum
    }
}

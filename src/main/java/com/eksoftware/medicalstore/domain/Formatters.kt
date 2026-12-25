package com.eksoftware.medicalstore.domain

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object Formatters {
    const val CURRENCY_SYMBOL = "Rs."

    private val moneyFormat = DecimalFormat("#,##0.00", DecimalFormatSymbols(Locale.US))
    private val plainDecimalFormat = DecimalFormat("0.00", DecimalFormatSymbols(Locale.US))
    private val percentFormat = DecimalFormat("0.##", DecimalFormatSymbols(Locale.US))

    private val dateTimeFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
    private val dateOnlyFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    private val monthYearFormat = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
    private val dayKeyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val fileStampFormat = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)

    fun money(amount: Double): String = "$CURRENCY_SYMBOL ${moneyFormat.format(BillingCalculator.round2(amount))}"

    fun decimal(amount: Double): String = plainDecimalFormat.format(BillingCalculator.round2(amount))

    fun amountOnly(amount: Double): String = moneyFormat.format(BillingCalculator.round2(amount))

    fun percent(value: Double): String = "${percentFormat.format(BillingCalculator.round2(value))}%"

    fun dateTime(millis: Long): String = dateTimeFormat.format(Date(millis))

    fun dateOnly(millis: Long): String = dateOnlyFormat.format(Date(millis))

    fun monthYear(year: Int, monthZeroBased: Int): String {
        val cal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return monthYearFormat.format(cal.time)
    }

    fun dayKey(millis: Long): String = dayKeyFormat.format(Date(millis))

    fun fileStamp(millis: Long = System.currentTimeMillis()): String = fileStampFormat.format(Date(millis))

    fun startOfDay(year: Int, monthZeroBased: Int, dayOfMonth: Int): Long {
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, dayOfMonth)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun endOfDay(year: Int, monthZeroBased: Int, dayOfMonth: Int): Long {
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, dayOfMonth)
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }

    fun startOfMonth(year: Int, monthZeroBased: Int): Long {
        return startOfDay(year, monthZeroBased, 1)
    }

    fun endOfMonth(year: Int, monthZeroBased: Int): Long {
        val cal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        return endOfDay(year, monthZeroBased, maxDay)
    }

    fun startOfToday(): Long {
        val now = Calendar.getInstance()
        return startOfDay(
            now.get(Calendar.YEAR),
            now.get(Calendar.MONTH),
            now.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun endOfToday(): Long {
        val now = Calendar.getInstance()
        return endOfDay(
            now.get(Calendar.YEAR),
            now.get(Calendar.MONTH),
            now.get(Calendar.DAY_OF_MONTH)
        )
    }
}

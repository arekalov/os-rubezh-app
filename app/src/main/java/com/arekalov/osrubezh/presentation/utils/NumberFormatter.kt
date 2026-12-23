package com.arekalov.osrubezh.presentation.utils

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

object NumberFormatter {
    private val formatter = DecimalFormat("#,###").apply {
        decimalFormatSymbols = DecimalFormatSymbols(Locale.getDefault()).apply {
            groupingSeparator = ' '
        }
    }
    
    fun format(number: Long): String {
        return formatter.format(number)
    }
    
    fun format(number: Int): String {
        return formatter.format(number)
    }
    
    fun format(number: Double): String {
        return if (number == number.toLong().toDouble()) {
            formatter.format(number.toLong())
        } else {
            val df = DecimalFormat("#,##0.#######").apply {
                decimalFormatSymbols = DecimalFormatSymbols(Locale.getDefault()).apply {
                    groupingSeparator = ' '
                    decimalSeparator = '.'
                }
            }
            df.format(number)
        }
    }

    fun formatTwoDecimals(number: Double): String {
        if (!number.isFinite()) return number.toString()
        val decimalFormatter = DecimalFormat("#,##0.00").apply {
            decimalFormatSymbols = DecimalFormatSymbols(Locale.ROOT).apply {
                groupingSeparator = ' '
                decimalSeparator = '.'
            }
            roundingMode = RoundingMode.HALF_UP
        }
        return decimalFormatter.format(BigDecimal.valueOf(number))
    }
}

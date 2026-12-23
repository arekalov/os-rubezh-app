package com.arekalov.osrubezh

import androidx.compose.ui.text.AnnotatedString
import com.arekalov.osrubezh.presentation.components.ThousandsVisualTransformation
import com.arekalov.osrubezh.presentation.utils.NumberFormatter
import org.junit.Assert.assertEquals
import org.junit.Test

class ThousandsVisualTransformationTest {
    @Test fun groupsIntegerPartAndPreservesDecimalSeparator() {
        val examples = mapOf(
            "" to "",
            "12" to "12",
            "123" to "123",
            "1234" to "1 234",
            "1000000" to "1 000 000",
            "1234567.8900" to "1 234 567.8900",
            "1234567,8900" to "1 234 567,8900",
            "1000," to "1 000,",
            ".123456" to ".123456"
        )
        examples.forEach { (raw, expected) ->
            val transformed = ThousandsVisualTransformation.filter(AnnotatedString(raw))
            assertEquals(expected, transformed.text.text)
            for (offset in 0..raw.length) {
                val visibleOffset = transformed.offsetMapping.originalToTransformed(offset)
                assertEquals(offset, transformed.offsetMapping.transformedToOriginal(visibleOffset))
            }
        }
    }

    @Test fun cursorCanMoveAcrossEveryGroupingSpace() {
        val transformed = ThousandsVisualTransformation.filter(AnnotatedString("1234567,8"))
        assertEquals("1 234 567,8", transformed.text.text)
        val offsets = (0..transformed.text.length).map {
            transformed.offsetMapping.transformedToOriginal(it)
        }
        assertEquals(listOf(0, 1, 1, 2, 3, 4, 4, 5, 6, 7, 8, 9), offsets)
    }

    @Test fun roundedNumbersKeepZeroesInIntegerPart() {
        assertEquals("1 000", NumberFormatter.format(999.999999999))
        assertEquals("0", NumberFormatter.format(0.000000001))
        assertEquals("1 234 567.89", NumberFormatter.format(1234567.89))
    }

    @Test fun economicsNumbersAlwaysHaveTwoDecimalsAndRoundHalfUp() {
        assertEquals("0.00", NumberFormatter.formatTwoDecimals(0.0))
        assertEquals("1 234.50", NumberFormatter.formatTwoDecimals(1234.5))
        assertEquals("2.68", NumberFormatter.formatTwoDecimals(2.675))
        assertEquals("-2.68", NumberFormatter.formatTwoDecimals(-2.675))
        assertEquals("100.00", NumberFormatter.formatTwoDecimals(99.995))
        assertEquals("478 714.26", NumberFormatter.formatTwoDecimals(478714.2614050705))
    }
}

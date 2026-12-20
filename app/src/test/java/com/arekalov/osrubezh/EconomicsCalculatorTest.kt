package com.arekalov.osrubezh

import com.arekalov.osrubezh.data.calculator.*
import org.junit.Assert.assertEquals
import org.junit.Test

class EconomicsCalculatorTest {
    // Expected results from recalculating the supplied V17 workbook on invented inputs.
    private fun assertAnswer(expected: Double, result: EconomicsResult) =
        assertEquals(expected, result.answer, 0.00001)

    @Test fun taxesMatchSheet1() {
        assertAnswer(61600.0, EconomicsCalculator.tax(2026, false, false, 610000.0, true,
            listOf(Expense(122000.0, VatKind.INCLUDED), Expense(61000.0, VatKind.INCLUDED),
                Expense(50000.0, VatKind.EXCLUDED), Expense(4400.0, VatKind.VAT_ONLY))))
        assertAnswer(22000.0, EconomicsCalculator.tax(2024, false, true, 360000.0, true,
            listOf(Expense(60000.0, VatKind.INCLUDED), Expense(24000.0, VatKind.INCLUDED),
                Expense(90000.0, VatKind.EXCLUDED), Expense(6000.0, VatKind.VAT_ONLY))))
        assertAnswer(25200.0, EconomicsCalculator.tax(2018, false, false, 200000.0, false,
            listOf(Expense(59000.0, VatKind.INCLUDED), Expense(10000.0, VatKind.EXEMPT),
                Expense(1800.0, VatKind.VAT_ONLY))))
    }

    @Test fun pertMatchesSheet2() {
        val result = EconomicsCalculator.pert(3200.0, listOf(PertEstimate(4.0, 8.0, 16.0),
            PertEstimate(6.0, 12.0, 24.0), PertEstimate(10.0, 20.0, 40.0),
            PertEstimate(3.0, 6.0, 9.0)))
        assertAnswer(197835.0, result)
        assertEquals(197834.653856416, result.details.single { it.label == "Стоимость до округления" }.value, 0.00001)
    }

    @Test fun refundMatchesSheet3() {
        assertAnswer(510000.0, EconomicsCalculator.refund(1200000.0, 200000.0, true,
            0.5, 20, 14, 80000.0, 30000.0))
        assertAnswer(0.0, EconomicsCalculator.refund(1200000.0, 200000.0, true,
            0.5, 13, 14, 80000.0, 30000.0))
    }

    @Test fun sprintsMatchSheet4() {
        assertAnswer(8.0, EconomicsCalculator.sprint(true, 432.0, 72.0, 24.0, 2.0,
            12.0, 0.0, 0.0, 0.0, 0.0, null))
        assertAnswer(466.0, EconomicsCalculator.sprint(false, 8.0, 70.0, 0.0, 0.0,
            8.0, 0.0, 0.0, 0.0, 2.0, 13.0))
        assertAnswer(604.0, EconomicsCalculator.sprint(false, 7.0, 100.0, 20.0, 0.0,
            8.0, 0.0, 0.0, 40.0, 0.0, null))
        assertAnswer(8.0, EconomicsCalculator.sprint(true, 610.0, 90.0, 30.0, 0.0,
            10.0, 2.0, 15.0, 0.0, 0.0, null))
        assertAnswer(8.0, EconomicsCalculator.sprint(true, 760.0, 120.0, 30.0, 0.0,
            20.0, 0.0, 0.0, 40.0, 0.0, null))
    }

    @Test fun bonusMatchesSheet5() {
        assertAnswer(271694.0, EconomicsCalculator.bonus(2026, true, 174000.0, 2879000.0))
    }
}

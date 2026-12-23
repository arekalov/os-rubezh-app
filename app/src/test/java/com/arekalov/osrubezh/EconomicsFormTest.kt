package com.arekalov.osrubezh

import com.arekalov.osrubezh.presentation.economics.EconomicsTask
import com.arekalov.osrubezh.presentation.economics.fieldsFor
import com.arekalov.osrubezh.presentation.economics.solveEconomicsTask
import com.arekalov.osrubezh.presentation.main.mainMenuItems
import com.arekalov.osrubezh.presentation.navigation.Screen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class EconomicsFormTest {
    private val taxes = mapOf(
        "price" to "410400",
        "expense0" to "51600", "expense1" to "44400",
        "kind2" to "Без НДС", "expense2" to "70000",
        "kind3" to "Где НДС", "expense3" to "4200"
    )

    private val refund = mapOf(
        "contract" to "2900000", "deposit" to "720000", "daily" to "0,4",
        "delay" to "15", "deadline" to "14", "cap" to "186000", "fine" to "92800"
    )

    private val combinedSprints = mapOf(
        "velocityMode" to "На команду", "velocity" to "100",
        "vacationMode" to "Да", "vacation" to "2", "added" to "10",
        "difficultMode" to "Да", "difficult" to "2", "extra" to "5",
        "refactorMode" to "Да", "refactor" to "30",
        "changeMode" to "Да", "after" to "3", "newAdded" to "15"
    )

    // These are the actual fields and selectable options used by the watch UI.
    private fun assertFormAnswer(
        task: EconomicsTask,
        expected: Double,
        inputs: Map<String, String>
    ) {
        val fields = fieldsFor(task, inputs).associateBy { it.key }
        inputs.forEach { (key, value) ->
            assertTrue("Missing visible field: $key", key in fields)
            val options = fields.getValue(key).options
            assertTrue("Missing option $value for $key", options.isEmpty() || value in options)
        }
        val result = solveEconomicsTask(task, inputs)
        assertEquals(expected, result.answer, 0.0001)
        assertTrue(result.details.all { it.formula.isNotBlank() })
        assertTrue(result.details.last().substitution?.isNotBlank() == true)
        assertEquals(result.answer, result.details.last().value, 0.0001)
    }

    @Test fun fiveMenuDestinations() {
        assertEquals(listOf("1. НДС / прибыль", "2. PERT", "3. Задаток / пени",
            "4. Спринты", "5. Премия"), EconomicsTask.entries.map { it.title })
        assertEquals(5, EconomicsTask.entries.map { it.route }.toSet().size)
        assertEquals("Шпаргалка", mainMenuItems.first().title)
        assertEquals(Screen.CheatSheet.route, mainMenuItems.first().route)
        assertEquals(EconomicsTask.entries.map { it.route }, mainMenuItems.drop(1).map { it.route })
    }

    // Original examples from the supplied V17 workbook.
    @Test fun vatIncludedInPrice() {
        assertFormAnswer(EconomicsTask.TAX, 34200.0, taxes)
    }

    @Test fun profitTax() {
        assertFormAnswer(EconomicsTask.TAX, 8550.0, taxes + mapOf(
            "mode" to "Налог на прибыль", "it" to "Есть"))
    }

    @Test fun vatExcludedFromPrice() {
        assertFormAnswer(EconomicsTask.TAX, 97783.33333, mapOf(
            "year" to "2023", "price" to "650000", "vat" to "Без НДС", "count" to "3",
            "expense0" to "66100", "kind1" to "Не облагаются", "expense1" to "51000",
            "kind2" to "Где НДС", "expense2" to "21200"))
    }

    @Test fun pertProjectCost() {
        assertFormAnswer(EconomicsTask.PERT, 478714.2614050705, mapOf(
            "rate" to "5400",
            "o0" to "16", "m0" to "32", "p0" to "64",
            "o1" to "2", "m1" to "6", "p1" to "32",
            "o2" to "2", "m2" to "8", "p2" to "64"))
    }

    @Test fun depositRefundWithPenaltyAndFine() {
        assertFormAnswer(EconomicsTask.REFUND, 1706800.0, refund)
    }

    @Test fun sprintCountWithVacation() {
        assertFormAnswer(EconomicsTask.SPRINT, 9.0, mapOf(
            "target" to "345", "developers" to "2", "individual" to "29",
            "vacationMode" to "Да", "vacation" to "3", "added" to "10"))
    }

    @Test fun backlogWithChangedAdditionRate() {
        assertFormAnswer(EconomicsTask.SPRINT, 600.0, mapOf(
            "mode" to "Исходный бэклог", "target" to "9", "velocityMode" to "На команду",
            "velocity" to "80", "added" to "10", "changeMode" to "Да",
            "after" to "3", "newAdded" to "15"))
    }

    @Test fun backlogWithRefactoring() {
        assertFormAnswer(EconomicsTask.SPRINT, 1106.0, mapOf(
            "mode" to "Исходный бэклог", "target" to "9", "developers" to "4",
            "individual" to "35", "added" to "11", "refactorMode" to "Да",
            "refactor" to "55"))
    }

    @Test fun sprintCountWithDifficultSprints() {
        assertFormAnswer(EconomicsTask.SPRINT, 10.0, mapOf(
            "target" to "1205", "developers" to "5", "individual" to "29",
            "added" to "20", "difficultMode" to "Да", "difficult" to "3",
            "extra" to "15"))
    }

    @Test fun sprintCountWithRefactoring() {
        assertFormAnswer(EconomicsTask.SPRINT, 11.0, mapOf(
            "target" to "621", "developers" to "3", "individual" to "27",
            "added" to "20", "refactorMode" to "Да", "refactor" to "50"))
    }

    @Test fun bonusWithContributionThreshold() {
        assertFormAnswer(EconomicsTask.BONUS, 183574.4828, mapOf(
            "year" to "2024", "bonus" to "110000", "paid" to "2175000"))
    }

    @Test fun progressiveBonusIsEnabledByDefaultAndCanBeDisabled() {
        val inputs = mapOf("year" to "2026", "it" to "Есть", "bonus" to "174000", "paid" to "2879000")
        val field = fieldsFor(EconomicsTask.BONUS, inputs).single { it.key == "progressiveNdfl" }
        assertTrue(field.checkbox)
        assertEquals("true", field.default)
        assertFormAnswer(EconomicsTask.BONUS, 277871.50588235294, inputs)
        assertFormAnswer(EconomicsTask.BONUS, 271694.0, inputs + ("progressiveNdfl" to "false"))
    }

    @Test fun insuranceRateSelectorIsOnlyAvailableIn2026() {
        val inputs = mapOf("year" to "2026", "it" to "Есть", "bonus" to "85000", "paid" to "2929000")
        val field = fieldsFor(EconomicsTask.BONUS, inputs).single { it.key == "insuranceRate2026" }
        assertEquals(listOf("15,1%", "15%"), field.options)
        assertEquals("15,1%", field.default)
        assertFormAnswer(EconomicsTask.BONUS, 135786.0, inputs + ("insuranceRate2026" to "15%"))
        for (year in listOf("2023", "2024", "2025")) {
            assertFalse(fieldsFor(EconomicsTask.BONUS, inputs + ("year" to year))
                .any { it.key == "insuranceRate2026" })
        }
    }

    // Additional combinations recalculated in a copy of the workbook.
    @Test fun prepaymentRefund() {
        assertFormAnswer(EconomicsTask.REFUND, 986800.0, refund + ("asset" to "Предоплата"))
    }

    @Test fun advanceRefund() {
        assertFormAnswer(EconomicsTask.REFUND, 986800.0, refund + ("asset" to "Аванс"))
    }

    @Test fun sprintCountWithAllAdjustments() {
        assertFormAnswer(EconomicsTask.SPRINT, 9.0, combinedSprints + ("target" to "540"))
    }

    @Test fun backlogWithAllAdjustments() {
        assertFormAnswer(EconomicsTask.SPRINT, 540.0, combinedSprints + mapOf(
            "mode" to "Исходный бэклог", "target" to "9"))
    }

    @Test fun hiddenConditionDoesNotAffectCalculation() {
        val inputs = combinedSprints + mapOf(
            "mode" to "Исходный бэклог", "target" to "9", "vacationMode" to "Нет",
            "difficultMode" to "Нет", "refactorMode" to "Нет", "changeMode" to "Нет")
        assertEquals(810.0, solveEconomicsTask(EconomicsTask.SPRINT, inputs).answer, 0.0001)
    }

    @Test fun sevenSubcontractorsCanBeEntered() {
        val inputs = mapOf(
            "price" to "600000", "count" to "7",
            "expense0" to "120000", "kind1" to "Без НДС", "expense1" to "50000",
            "kind2" to "Где НДС", "expense2" to "6000",
            "kind3" to "Не облагаются", "expense3" to "10000",
            "expense4" to "24000", "kind5" to "Без НДС", "expense5" to "15000",
            "kind6" to "Где НДС", "expense6" to "1000"
        )
        val fields = fieldsFor(EconomicsTask.TAX, inputs)
        assertTrue(fields.single { it.key == "count" }.options.isEmpty())
        assertFalse(fields.single { it.key == "count" }.decimal)
        assertEquals(7, fields.count { it.key.startsWith("expense") })
        assertFormAnswer(EconomicsTask.TAX, 56000.0, inputs)
        assertFormAnswer(EconomicsTask.TAX, 67500.0, inputs + ("mode" to "Налог на прибыль"))
    }

    @Test fun sevenPertRequirementsCanBeEntered() {
        val inputs = buildMap {
            put("rate", "1000")
            put("count", "7")
            repeat(7) { index ->
                put("o$index", "1")
                put("m$index", "2")
                put("p$index", "4")
            }
        }
        val fields = fieldsFor(EconomicsTask.PERT, inputs)
        assertTrue(fields.single { it.key == "count" }.options.isEmpty())
        assertFalse(fields.single { it.key == "count" }.decimal)
        assertEquals(7, fields.count { it.key.startsWith("o") })
        assertFormAnswer(EconomicsTask.PERT, 17812.417977731253, inputs)
    }

    @Test fun invalidCountsAreSafeWhileEditingAndPreventCalculation() {
        listOf("", "8", "999999999999999", "-1", "2.5").forEach { count ->
            val taxInputs = mapOf("price" to "100000", "count" to count)
            assertFalse(fieldsFor(EconomicsTask.TAX, taxInputs).any { it.key.startsWith("expense") })
            assertThrows(IllegalArgumentException::class.java) {
                solveEconomicsTask(EconomicsTask.TAX, taxInputs)
            }
            val pertInputs = mapOf("rate" to "1000", "count" to count)
            assertFalse(fieldsFor(EconomicsTask.PERT, pertInputs).any { it.key.startsWith("o") })
            assertThrows(IllegalArgumentException::class.java) {
                solveEconomicsTask(EconomicsTask.PERT, pertInputs)
            }
        }
        assertThrows(IllegalArgumentException::class.java) {
            solveEconomicsTask(EconomicsTask.PERT, mapOf("rate" to "1000", "count" to "0"))
        }
        assertFormAnswer(EconomicsTask.TAX, 100000.0, mapOf("price" to "600000", "count" to "0"))
    }
}

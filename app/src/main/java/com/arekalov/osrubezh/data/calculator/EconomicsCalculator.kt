package com.arekalov.osrubezh.data.calculator

import com.arekalov.osrubezh.presentation.utils.NumberFormatter
import kotlin.math.roundToLong
import kotlin.math.sqrt

data class EconomicsStep(
    val label: String,
    val formula: String,
    val value: Double,
    val substitution: String? = null
)

data class EconomicsResult(
    val answer: Double,
    val details: List<EconomicsStep>,
    val unit: String = "руб."
)

enum class VatKind { INCLUDED, EXCLUDED, VAT_ONLY, EXEMPT }
data class Expense(val amount: Double, val kind: VatKind)
data class PertEstimate(val optimistic: Double, val likely: Double, val pessimistic: Double)

object EconomicsCalculator {
    private fun format(value: Double): String = NumberFormatter.format(value)

    private fun sumExpression(steps: List<EconomicsStep>): String =
        steps.joinToString(" + ") { format(it.value) }.ifEmpty { "0" }

    fun vatRate(year: Int): Double = when (year) {
        in 2004..2018 -> 0.18
        in 2019..2025 -> 0.20
        in 2026..Int.MAX_VALUE -> 0.22
        else -> error("Год должен быть не ранее 2004")
    }

    fun tax(year: Int, accredited: Boolean, profitTax: Boolean, price: Double,
            priceIncludesVat: Boolean, expenses: List<Expense>): EconomicsResult {
        val vat = vatRate(year)
        val vatPercent = format(vat * 100)
        val outputVat = if (priceIncludesVat) price * vat / (1 + vat) else price * vat
        val vatRateStep = EconomicsStep("Ставка НДС, %", "По году $year", vat * 100)
        val outputVatStep = if (priceIncludesVat) {
            EconomicsStep("НДС с реализации", "Цена × ставка / (100 + ставка)", outputVat,
                "${format(price)} × $vatPercent / (100 + $vatPercent)")
        } else {
            EconomicsStep("НДС с реализации", "Цена × ставка / 100", outputVat,
                "${format(price)} × $vatPercent / 100")
        }

        if (!profitTax) {
            val expenseSteps = expenses.mapIndexed { index, (amount, kind) ->
                val label = "НДС подрядчика ${index + 1}"
                when (kind) {
                    VatKind.INCLUDED -> EconomicsStep(label, "Сумма × ставка / (100 + ставка)",
                        amount * vat / (1 + vat), "${format(amount)} × $vatPercent / (100 + $vatPercent)")
                    VatKind.EXCLUDED -> EconomicsStep(label, "Сумма × ставка / 100",
                        amount * vat, "${format(amount)} × $vatPercent / 100")
                    VatKind.VAT_ONLY -> EconomicsStep(label, "НДС указан в условии", amount)
                    VatKind.EXEMPT -> EconomicsStep(label, "Услуги не облагаются НДС", 0.0)
                }
            }
            val inputVat = expenseSteps.sumOf { it.value }
            val answer = outputVat - inputVat
            return EconomicsResult(answer, listOf(vatRateStep, outputVatStep) + expenseSteps + listOf(
                EconomicsStep("Входной НДС", "Σ НДС подрядчиков", inputVat, sumExpression(expenseSteps)),
                EconomicsStep("НДС к уплате", "НДС с реализации − входной НДС", answer,
                    "${format(outputVat)} − ${format(inputVat)}")
            ))
        }

        val revenue = if (priceIncludesVat) price - outputVat else price
        val revenueStep = if (priceIncludesVat) {
            EconomicsStep("Доходы без НДС", "Цена − НДС с реализации", revenue,
                "${format(price)} − ${format(outputVat)}")
        } else {
            EconomicsStep("Доходы без НДС", "Цена без НДС из условия", revenue)
        }
        val expenseSteps = expenses.mapIndexed { index, (amount, kind) ->
            val label = "Расходы подрядчика ${index + 1}"
            when (kind) {
                VatKind.INCLUDED -> EconomicsStep(label, "Сумма − сумма × ставка / (100 + ставка)",
                    amount - amount * vat / (1 + vat),
                    "${format(amount)} − ${format(amount)} × $vatPercent / (100 + $vatPercent)")
                VatKind.VAT_ONLY -> EconomicsStep(label, "НДС × 100 / ставка", amount / vat,
                    "${format(amount)} × 100 / $vatPercent")
                VatKind.EXCLUDED, VatKind.EXEMPT -> EconomicsStep(label, "Сумма без НДС из условия", amount)
            }
        }
        val costs = expenseSteps.sumOf { it.value }
        val rate = if (accredited) {
            if (year > 2024) 0.05 else 0.0
        } else {
            if (year > 2024) 0.25 else 0.20
        }
        val profit = revenue - costs
        val answer = profit * rate
        val details = buildList {
            add(vatRateStep)
            if (priceIncludesVat) add(outputVatStep)
            add(revenueStep)
            addAll(expenseSteps)
            add(EconomicsStep("Расходы без НДС", "Σ расходы подрядчиков", costs, sumExpression(expenseSteps)))
            add(EconomicsStep("Прибыль", "Доходы − расходы", profit,
                "${format(revenue)} − ${format(costs)}"))
            add(EconomicsStep("Ставка налога, %", "По году $year, ${if (accredited) "IT" else "обычная компания"}",
                rate * 100))
            add(EconomicsStep("Налог на прибыль", "Прибыль × ставка / 100", answer,
                "${format(profit)} × ${format(rate * 100)} / 100"))
        }
        return EconomicsResult(answer, details)
    }

    fun pert(hourlyRate: Double, estimates: List<PertEstimate>): EconomicsResult {
        require(estimates.isNotEmpty()) { "Добавьте хотя бы одну оценку" }
        val requirementSteps = estimates.mapIndexed { index, (o, m, p) ->
            val mean = (o + 4 * m + p) / 6
            val deviation = (p - o) / 6
            val expectedStep = EconomicsStep("FR${index + 1}: E", "(O + 4 × M + P) / 6", mean,
                "(${format(o)} + 4 × ${format(m)} + ${format(p)}) / 6")
            val varianceStep = EconomicsStep("FR${index + 1}: σ²", "σ = (P − O) / 6\nσ² = ((P − O) / 6)²",
                deviation * deviation, "((${format(p)} − ${format(o)}) / 6)²")
            expectedStep to varianceStep
        }
        val expectedSteps = requirementSteps.map { it.first }
        val varianceSteps = requirementSteps.map { it.second }
        val mean = expectedSteps.sumOf { it.value }
        val variance = varianceSteps.sumOf { it.value }
        val deviation = sqrt(variance)
        val hours = mean + 2 * deviation
        val cost = hourlyRate * hours
        val answer = cost.roundToLong().toDouble()
        val details = buildList {
            requirementSteps.forEach { (expected, varianceStep) ->
                add(expected)
                add(varianceStep)
            }
            add(EconomicsStep("Ожидаемое время", "Σ E по всем требованиям", mean,
                sumExpression(expectedSteps)))
            add(EconomicsStep("Сумма дисперсий", "Σ σ²", variance, sumExpression(varianceSteps)))
            add(EconomicsStep("СКО проекта", "√(Σ σ²)", deviation, "√(${format(variance)})"))
            add(EconomicsStep("E95, чел.ч", "E + 2 × СКО", hours,
                "${format(mean)} + 2 × ${format(deviation)}"))
            add(EconomicsStep("Стоимость до округления", "E95 × стоимость чел.ч", cost,
                "${format(hours)} × ${format(hourlyRate)}"))
            add(EconomicsStep("Стоимость", "Округление до целого", answer, "round(${format(cost)})"))
        }
        return EconomicsResult(answer, details)
    }

    fun refund(contract: Double, deposit: Double, doubleDeposit: Boolean, dailyPercent: Double,
               delay: Int, deadline: Int, cap: Double, fine: Double): EconomicsResult {
        val asset = if (doubleDeposit) 2 * deposit else deposit
        val penalty = minOf(delay * contract * dailyPercent / 100, cap)
        val answer = if (delay < deadline) 0.0 else asset + penalty + fine
        val assetStep = if (doubleDeposit) {
            EconomicsStep("Актив к возврату", "2 × задаток", asset, "2 × ${format(deposit)}")
        } else {
            EconomicsStep("Актив к возврату", "Предоплата или аванс", asset)
        }
        val answerStep = if (delay < deadline) {
            EconomicsStep("Сумма возврата", "Просрочка < порога → 0", answer, "$delay < $deadline")
        } else {
            EconomicsStep("Сумма возврата", "При просрочке ≥ порога: актив + пени + штраф", answer,
                "${format(asset)} + ${format(penalty)} + ${format(fine)}")
        }
        return EconomicsResult(answer, listOf(
            assetStep,
            EconomicsStep("Начисленные пени", "min(дни × договор × пени% / 100, лимит)", penalty,
                "min($delay × ${format(contract)} × ${format(dailyPercent)} / 100, ${format(cap)})"),
            EconomicsStep("Штраф", "Штраф за случай из условия", fine),
            answerStep
        ))
    }

    fun sprint(findSprints: Boolean, target: Double, velocity: Double, individualVelocity: Double,
               vacation: Double, added: Double, difficultSprints: Double, extraPerSprint: Double,
               refactoring: Double, changeAfter: Double, newAdded: Double?,
               developerCount: Int? = null): EconomicsResult {
        val lost = vacation * individualVelocity
        val change = newAdded?.minus(added) ?: 0.0
        val extra = difficultSprints * extraPerSprint + refactoring - changeAfter * change
        val net = velocity - added - change
        require(!findSprints || net > 0) { "Скорость должна превышать добавление задач" }
        val answer = if (findSprints) (target + extra + lost) / net else target * net - extra - lost

        val velocityStep = if (developerCount != null) {
            EconomicsStep("Скорость команды", "Разработчики × SP на одного", velocity,
                "$developerCount × ${format(individualVelocity)}")
        } else {
            EconomicsStep("Скорость команды", "SP команды за спринт из условия", velocity)
        }
        val changeStep = if (newAdded == null) {
            EconomicsStep("Изменение добавления", "Ставка добавления не менялась", change)
        } else {
            EconomicsStep("Изменение добавления", "Новые SP − исходные SP", change,
                "${format(newAdded)} − ${format(added)}")
        }
        val answerStep = if (findSprints) {
            EconomicsStep("Число спринтов", "(Бэклог + доп. затраты + потери) / чистая скорость", answer,
                "(${format(target)} + (${format(extra)}) + ${format(lost)}) / ${format(net)}")
        } else {
            EconomicsStep("Исходный бэклог", "Спринты × чистая скорость − доп. затраты − потери", answer,
                "${format(target)} × ${format(net)} − (${format(extra)}) − ${format(lost)}")
        }
        return EconomicsResult(answer, listOf(
            velocityStep,
            EconomicsStep("Потери из-за отпуска", "Недели × SP разработчика за спринт", lost,
                "${format(vacation)} × ${format(individualVelocity)}"),
            changeStep,
            EconomicsStep("Постоянные доп. затраты",
                "Сложные спринты × доп. SP + рефакторинг − номер смены × изменение", extra,
                "${format(difficultSprints)} × ${format(extraPerSprint)} + ${format(refactoring)} − ${format(changeAfter)} × (${format(change)})"),
            EconomicsStep("Чистая скорость", "Скорость команды − добавление − изменение", net,
                "${format(velocity)} − ${format(added)} − (${format(change)})"),
            answerStep
        ), if (findSprints) "спринтов" else "SP")
    }

    private data class IncomeTaxBracket(val upperLimit: Double, val rate: Double)

    private fun incomeTaxBrackets(year: Int, progressive: Boolean): List<IncomeTaxBracket> =
        when {
            !progressive || year <= 2023 -> listOf(IncomeTaxBracket(Double.POSITIVE_INFINITY, 0.13))
            year == 2024 -> listOf(
                IncomeTaxBracket(5_000_000.0, 0.13),
                IncomeTaxBracket(Double.POSITIVE_INFINITY, 0.15)
            )
            else -> listOf(
                IncomeTaxBracket(2_400_000.0, 0.13),
                IncomeTaxBracket(5_000_000.0, 0.15),
                IncomeTaxBracket(20_000_000.0, 0.18),
                IncomeTaxBracket(50_000_000.0, 0.20),
                IncomeTaxBracket(Double.POSITIVE_INFINITY, 0.22)
            )
        }

    private fun grossBonusParts(year: Int, progressive: Boolean, netBonus: Double,
                                alreadyPaid: Double): List<EconomicsStep> = buildList {
        var remainingNet = netBonus
        var cumulativeGross = alreadyPaid
        for ((upperLimit, rate) in incomeTaxBrackets(year, progressive)) {
            if (remainingNet <= 0.0) break
            val availableGross = maxOf(upperLimit - cumulativeGross, 0.0)
            if (availableGross == 0.0) continue

            // The input is a net bonus. Consume the net capacity of each annual tax bracket.
            val netPart = minOf(remainingNet, availableGross * (1 - rate))
            val grossPart = netPart / (1 - rate)
            val ratePercent = format(rate * 100)
            val limit = if (upperLimit.isFinite()) format(upperLimit) else "без ограничения"
            add(EconomicsStep("Часть премии, НДФЛ $ratePercent%",
                "Лимит $limit\nЧасть на руки / (1 − ставка / 100)", grossPart,
                "${format(netPart)} / (1 − $ratePercent / 100)"))
            cumulativeGross += grossPart
            remainingNet -= netPart
        }
    }

    // Sheet 5, E16:E26, with optional progressive NDFL and a selectable 2026 insurance rate.
    fun bonus(year: Int, accredited: Boolean, netBonus: Double, alreadyPaid: Double,
              progressiveNdfl: Boolean = true, rate2026: Double = 0.151): EconomicsResult {
        val base = when (year) {
            2023 -> 1917000.0
            2024 -> 2225000.0
            2025 -> 2759000.0
            2026 -> 2979000.0
            else -> error("В таблице есть база только за 2023–2026 гг.")
        }
        require(rate2026 == 0.151 || rate2026 == 0.15) { "Выберите ставку 15,1% или 15%" }
        val bonusParts = grossBonusParts(year, progressiveNdfl, netBonus, alreadyPaid)
        val gross = bonusParts.sumOf { it.value }
        val within = minOf(gross, maxOf(base - alreadyPaid, 0.0))
        val over = gross - within
        val selectedRate = if (year == 2026) rate2026 else 0.151
        val rateWithin = if (accredited) { if (year <= 2025) 0.076 else selectedRate } else 0.30
        val rateOver = if (accredited) { if (year <= 2024) 0.0 else 0.076 } else selectedRate
        val contributionWithin = within * rateWithin
        val contributionOver = over * rateOver
        val total = gross + contributionWithin + contributionOver
        val vat = vatRate(year)
        val answer = total * (1 + vat)
        return EconomicsResult(answer, bonusParts + listOf(
            EconomicsStep("Премия с НДФЛ", "Σ частей премии до НДФЛ", gross,
                sumExpression(bonusParts)),
            EconomicsStep("НДФЛ с премии", "Премия с НДФЛ − премия на руки", gross - netBonus,
                "${format(gross)} − ${format(netBonus)}"),
            EconomicsStep("Предельная база", "База ФОТ за $year", base),
            EconomicsStep("Часть в пределах", "min(премия с НДФЛ, max(база − уже начислено, 0))", within,
                "min(${format(gross)}, max(${format(base)} − ${format(alreadyPaid)}, 0))"),
            EconomicsStep("Часть сверх базы", "Премия с НДФЛ − часть в пределах", over,
                "${format(gross)} − ${format(within)}"),
            EconomicsStep("Взносы до предела", "Часть в пределах × ставка / 100", contributionWithin,
                "${format(within)} × ${format(rateWithin * 100)} / 100"),
            EconomicsStep("Взносы сверх предела", "Часть сверх базы × ставка / 100", contributionOver,
                "(${format(over)}) × ${format(rateOver * 100)} / 100"),
            EconomicsStep("Премия со взносами", "Премия с НДФЛ + взносы до и сверх предела", total,
                "${format(gross)} + ${format(contributionWithin)} + (${format(contributionOver)})"),
            EconomicsStep("Сумма в счёте", "Премия со взносами × (100 + НДС%) / 100", answer,
                "${format(total)} × (100 + ${format(vat * 100)}) / 100")
        ))
    }
}

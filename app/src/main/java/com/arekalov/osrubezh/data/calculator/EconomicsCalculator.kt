package com.arekalov.osrubezh.data.calculator

import kotlin.math.sqrt
import kotlin.math.roundToLong

data class EconomicsResult(
    val answer: Double,
    val details: List<Pair<String, Double>>,
    val unit: String = "руб."
)

enum class VatKind { INCLUDED, EXCLUDED, VAT_ONLY, EXEMPT }
data class Expense(val amount: Double, val kind: VatKind)
data class PertEstimate(val optimistic: Double, val likely: Double, val pessimistic: Double)

object EconomicsCalculator {
    fun vatRate(year: Int): Double = when (year) {
        in 2004..2018 -> 0.18
        in 2019..2025 -> 0.20
        in 2026..Int.MAX_VALUE -> 0.22
        else -> error("Год должен быть не ранее 2004")
    }

    fun tax(year: Int, accredited: Boolean, profitTax: Boolean, price: Double,
            priceIncludesVat: Boolean, expenses: List<Expense>): EconomicsResult {
        val vat = vatRate(year)
        val outputVat = if (priceIncludesVat) price * vat / (1 + vat) else price * vat
        val inputVat = expenses.sumOf { (amount, kind) ->
            when (kind) {
                VatKind.INCLUDED -> amount * vat / (1 + vat)
                VatKind.EXCLUDED -> amount * vat
                VatKind.VAT_ONLY -> amount
                VatKind.EXEMPT -> 0.0
            }
        }
        if (!profitTax) return EconomicsResult(outputVat - inputVat, listOf(
            "НДС, %" to vat * 100, "НДС с реализации" to outputVat, "Входной НДС" to inputVat))
        val revenue = if (priceIncludesVat) price - outputVat else price
        val costs = expenses.sumOf { (amount, kind) ->
            when (kind) {
                VatKind.INCLUDED -> amount - amount * vat / (1 + vat)
                VatKind.VAT_ONLY -> amount / vat
                VatKind.EXCLUDED, VatKind.EXEMPT -> amount
            }
        }
        val rate = if (accredited) {
            if (year > 2024) 0.05 else 0.0
        } else {
            if (year > 2024) 0.25 else 0.20
        }
        val profit = revenue - costs
        return EconomicsResult(profit * rate, listOf("Доходы без НДС" to revenue,
            "Расходы без НДС" to costs, "Прибыль" to profit, "Ставка налога, %" to rate * 100))
    }

    fun pert(hourlyRate: Double, estimates: List<PertEstimate>): EconomicsResult {
        require(estimates.isNotEmpty()) { "Добавьте хотя бы одну оценку" }
        val mean = estimates.sumOf { (o, m, p) -> (o + 4 * m + p) / 6 }
        val variance = estimates.sumOf { (o, _, p) -> ((p - o) / 6).let { it * it } }
        val deviation = sqrt(variance)
        val hours = mean + 2 * deviation
        val cost = hourlyRate * hours
        return EconomicsResult(cost.roundToLong().toDouble(), listOf(
            "Ожидаемое время" to mean, "Сумма дисперсий" to variance,
            "СКО проекта" to deviation, "E95, чел.ч" to hours, "Стоимость до округления" to cost))
    }

    fun refund(contract: Double, deposit: Double, doubleDeposit: Boolean, dailyPercent: Double,
               delay: Int, deadline: Int, cap: Double, fine: Double): EconomicsResult {
        val asset = if (doubleDeposit) 2 * deposit else deposit
        val penalty = minOf(delay * contract * dailyPercent / 100, cap)
        val answer = if (delay < deadline) 0.0 else asset + penalty + fine
        return EconomicsResult(answer, listOf("Актив к возврату" to asset,
            "Начисленные пени" to penalty, "Штраф" to fine))
    }

    fun sprint(findSprints: Boolean, target: Double, velocity: Double, individualVelocity: Double,
               vacation: Double, added: Double, difficultSprints: Double, extraPerSprint: Double,
               refactoring: Double, changeAfter: Double, newAdded: Double?): EconomicsResult {
        val lost = vacation * individualVelocity
        val change = newAdded?.minus(added) ?: 0.0
        val extra = difficultSprints * extraPerSprint + refactoring - changeAfter * change
        val net = velocity - added - change
        require(!findSprints || net > 0) { "Скорость должна превышать добавление задач" }
        val answer = if (findSprints) (target + extra + lost) / net else target * net - extra - lost
        return EconomicsResult(answer, listOf("Скорость команды" to velocity,
            "Потери из-за отпуска" to lost, "Постоянные доп. затраты" to extra,
            "Чистая скорость" to net), if (findSprints) "спринтов" else "SP")
    }

    // Sheet 5, E16:E26. Preserve the spreadsheet's 13% NDFL and base formula.
    fun bonus(year: Int, accredited: Boolean, netBonus: Double, alreadyPaid: Double): EconomicsResult {
        val base = when (year) {
            2023 -> 1917000.0
            2024 -> 2225000.0
            2025 -> 2759000.0
            2026 -> 2979000.0
            else -> error("В таблице есть база только за 2023–2026 гг.")
        }
        val gross = netBonus / 0.87
        val within = maxOf(base - alreadyPaid, 0.0)
        val over = gross - within
        val rateWithin = if (accredited) { if (year <= 2025) 0.076 else 0.151 } else 0.30
        val rateOver = if (accredited) { if (year <= 2024) 0.0 else 0.076 } else 0.151
        val contributionWithin = within * rateWithin
        val contributionOver = over * rateOver
        val total = gross + contributionWithin + contributionOver
        return EconomicsResult(total * (1 + vatRate(year)), listOf("Премия с НДФЛ" to gross,
            "Предельная база" to base, "Часть в пределах" to within, "Часть сверх базы" to over,
            "Взносы до предела" to contributionWithin, "Взносы сверх предела" to contributionOver,
            "Премия со взносами" to total))
    }
}

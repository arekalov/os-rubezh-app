package com.arekalov.osrubezh.presentation.economics

import com.arekalov.osrubezh.data.calculator.*

enum class EconomicsTask(val title: String) {
    TAX("1. НДС / прибыль"), PERT("2. PERT"), REFUND("3. Задаток / пени"),
    SPRINT("4. Спринты"), BONUS("5. Премия");

    val route: String get() = "economics/$name"
}

internal data class FormField(
    val key: String, val label: String, val default: String = "",
    val options: List<String> = emptyList(), val decimal: Boolean = true,
    val checkbox: Boolean = false
)

private val subcontractorCountRange = 0..7
private val pertCountRange = 1..7

internal fun fieldsFor(task: EconomicsTask, values: Map<String, String>): List<FormField> = buildList {
    fun number(key: String, label: String, default: String = "", decimal: Boolean = true) {
        add(FormField(key, label, default, decimal = decimal))
    }
    fun choice(key: String, label: String, vararg options: String): String {
        add(FormField(key, label, options.first(), options.toList()))
        return values[key] ?: options.first()
    }
    fun count(label: String, default: String, range: IntRange): Int {
        number("count", label, default, decimal = false)
        return (values["count"] ?: default).toIntOrNull()?.takeIf { it in range } ?: 0
    }
    fun year() = number("year", "Год", "2025", false)
    fun accredited() = choice("it", "IT-регистрация", "Нет", "Есть")
    when (task) {
        EconomicsTask.TAX -> {
            val mode = choice("mode", "Что найти", "НДС к уплате", "Налог на прибыль")
            if (mode == "Налог на прибыль") accredited()
            year()
            number("price", "Цена ПО, руб.")
            choice("vat", "Цена ПО", "Включая НДС", "Без НДС")
            val count = count("Субподрядчиков (0–7)", "4", subcontractorCountRange)
            repeat(count) { i ->
                choice("kind$i", "Услуги ${i+1}", "С НДС", "Без НДС", "Где НДС", "Не облагаются")
                number("expense$i", "Сумма ${i+1}, руб.")
            }
        }
        EconomicsTask.PERT -> {
            number("rate", "Стоимость чел.ч, руб.")
            val count = count("Требований (1–7)", "3", pertCountRange)
            repeat(count) { i ->
                number("o$i", "FR${i+1}: O (оптим.)")
                number("m$i", "FR${i+1}: M (вероятн.)")
                number("p$i", "FR${i+1}: P (пессим.)")
            }
        }
        EconomicsTask.REFUND -> {
            number("contract", "Сумма договора, руб.")
            choice("asset", "Актив", "Задаток", "Предоплата", "Аванс")
            number("deposit", "Сумма актива, руб.")
            number("daily", "Пени в день, %")
            number("delay", "Просрочка, дней", decimal = false)
            number("deadline", "Порог расторжения, дней", decimal = false)
            number("cap", "Лимит пеней, руб.")
            number("fine", "Штраф за случай, руб.", "0")
        }
        EconomicsTask.SPRINT -> {
            val mode = choice("mode", "Что найти", "Спринты", "Исходный бэклог")
            number("target", if (mode == "Спринты") "Исходный бэклог, SP" else "Число спринтов")
            val velocity = choice("velocityMode", "Выработка", "На разработчика", "На команду")
            if (velocity == "На разработчика") {
                number("developers", "Разработчиков", decimal = false)
                number("individual", "SP на разработчика")
            } else number("velocity", "SP всей команды")
            number("added", "Добавляют за спринт, SP")
            if (choice("vacationMode", "Отпуск разработчика", "Нет", "Да") == "Да") {
                number("vacation", "Недель в отпуске")
            }
            if (choice("difficultMode", "Сложные первые спринты", "Нет", "Да") == "Да") {
                number("difficult", "Число сложных спринтов")
                number("extra", "Доп. SP за каждый")
            }
            if (choice("refactorMode", "Рефакторинг", "Нет", "Да") == "Да") {
                number("refactor", "Доп. затраты, SP")
            }
            if (choice("changeMode", "Изменение добавления SP", "Нет", "Да") == "Да") {
                number("after", "После спринта №")
                number("newAdded", "Новые SP за спринт")
            }
        }
        EconomicsTask.BONUS -> {
            val isIt = accredited() == "Есть"
            val selectedYear = choice("year", "Год", "2025", "2026", "2023", "2024")
            if (selectedYear == "2026") {
                choice("insuranceRate2026", if (isIt) "Взносы до базы" else "Взносы сверх базы",
                    "15,1%", "15%")
            }
            add(FormField("progressiveNdfl", "Прогрессивный НДФЛ", "true", checkbox = true))
            number("bonus", "Премия на руки, руб.")
            number("paid", "Уже начислено за год, руб. (до НДФЛ)")
        }
    }
}

internal fun solveEconomicsTask(task: EconomicsTask, inputs: Map<String, String>): EconomicsResult {
    val v = fieldsFor(task, inputs).associate { it.key to (inputs[it.key] ?: it.default) }
    fun number(key: String): Double {
        val number = v[key]?.replace(',', '.')?.toDoubleOrNull()
        require(number != null && number.isFinite() && number >= 0) { "Заполните все числовые поля" }
        return number
    }
    fun optional(key: String) = if (key in v) number(key) else 0.0
    fun integer(key: String): Int {
        val value = number(key)
        require(value <= Int.MAX_VALUE && value == value.toInt().toDouble()) { "Введите целое число" }
        return value.toInt()
    }
    fun count(range: IntRange): Int {
        val count = v["count"]?.toIntOrNull()
        require(count != null && count in range) {
            "Введите количество от ${range.first} до ${range.last}"
        }
        return count
    }
    val result = when (task) {
        EconomicsTask.TAX -> EconomicsCalculator.tax(integer("year"), v["it"] == "Есть",
            v["mode"] == "Налог на прибыль", number("price"), v["vat"] == "Включая НДС",
            List(count(subcontractorCountRange)) { i ->
                val kind = when (v["kind$i"]) {
                    "Без НДС" -> VatKind.EXCLUDED
                    "Где НДС" -> VatKind.VAT_ONLY
                    "Не облагаются" -> VatKind.EXEMPT
                    else -> VatKind.INCLUDED
                }
                Expense(number("expense$i"), kind)
            })
        EconomicsTask.PERT -> EconomicsCalculator.pert(number("rate"),
            List(count(pertCountRange)) { i ->
                PertEstimate(number("o$i"), number("m$i"), number("p$i"))
            })
        EconomicsTask.REFUND -> EconomicsCalculator.refund(number("contract"), number("deposit"),
            v["asset"] == "Задаток", number("daily"), integer("delay"), integer("deadline"),
            number("cap"), number("fine"))
        EconomicsTask.SPRINT -> {
            // Column H in sheet 4 uses the given rate for vacation losses, including a team rate.
            val rate = if ("velocity" in v) number("velocity") else number("individual")
            val developers = if ("velocity" in v) null else integer("developers")
            val teamRate = if (developers == null) rate else developers * rate
            EconomicsCalculator.sprint(v["mode"] == "Спринты", number("target"),
                teamRate, rate, optional("vacation"), number("added"), optional("difficult"),
                optional("extra"), optional("refactor"), optional("after"),
                if ("newAdded" in v) number("newAdded") else null, developers)
        }
        EconomicsTask.BONUS -> EconomicsCalculator.bonus(integer("year"), v["it"] == "Есть",
            number("bonus"), number("paid"),
            progressiveNdfl = v["progressiveNdfl"] == "true",
            rate2026 = if (v["insuranceRate2026"] == "15%") 0.15 else 0.151)
    }
    require(result.answer.isFinite()) { "Результат выходит за допустимые пределы" }
    return result
}

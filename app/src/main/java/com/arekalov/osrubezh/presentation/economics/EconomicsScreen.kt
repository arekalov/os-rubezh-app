package com.arekalov.osrubezh.presentation.economics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.ScalingLazyColumn
import androidx.wear.compose.material.Text
import com.arekalov.osrubezh.data.calculator.*
import com.arekalov.osrubezh.presentation.components.CalculatorButton
import com.arekalov.osrubezh.presentation.components.NumericInputField
import com.arekalov.osrubezh.presentation.components.ResultCard
import com.arekalov.osrubezh.presentation.utils.NumberFormatter

enum class EconomicsTask(val title: String) {
    TAX("1. НДС / прибыль"), PERT("2. PERT"), REFUND("3. Задаток / пени"),
    SPRINT("4. Спринты"), BONUS("5. Премия")
}

private data class FormField(
    val key: String, val label: String, val default: String = "",
    val options: List<String> = emptyList(), val decimal: Boolean = true
)

@Composable
fun EconomicsScreen(task: EconomicsTask) {
    var values by rememberSaveable(task) { mutableStateOf(arrayListOf<String>()) }
    val inputs = values.chunked(2).associate { it[0] to it[1] }
    val fields = fieldsFor(task, inputs)
    var result by remember(task) { mutableStateOf<EconomicsResult?>(null) }
    var error by remember(task) { mutableStateOf<String?>(null) }
    var showDetails by rememberSaveable(task) { mutableStateOf(false) }

    fun update(key: String, value: String) {
        values = ArrayList((inputs + (key to value)).flatMap { listOf(it.key, it.value) })
        result = null
        error = null
    }

    ScalingLazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        item {
            Text(task.title, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
                style = MaterialTheme.typography.title2)
        }
        fields.forEach { field ->
            item(key = field.key) {
                val value = inputs[field.key] ?: field.default
                Column {
                    Text(field.label, style = MaterialTheme.typography.caption1)
                    if (field.options.isEmpty()) {
                        NumericInputField(value, { update(field.key, it) }, "Введите число",
                            decimal = field.decimal)
                    } else {
                        Chip(
                            onClick = {
                                val next = (field.options.indexOf(value) + 1) % field.options.size
                                update(field.key, field.options[next])
                            },
                            label = { Text(value) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
        item {
            CalculatorButton("Вычислить", {
                try {
                    result = solve(task, fields.associate { it.key to (inputs[it.key] ?: it.default) })
                    error = null
                } catch (e: IllegalArgumentException) {
                    result = null
                    error = e.message ?: "Проверьте ввод"
                } catch (e: IllegalStateException) {
                    result = null
                    error = e.message ?: "Ошибка вычисления"
                }
            })
        }
        error?.let { message -> item { Text(message, color = MaterialTheme.colors.error) } }
        result?.let { answer ->
            item {
                ResultCard("Ответ", "${NumberFormatter.format(answer.answer)} ${answer.unit}")
            }
            item {
                CalculatorButton(if (showDetails) "Скрыть детали" else "Подробнее", {
                    showDetails = !showDetails
                })
            }
            if (showDetails) {
                answer.details.forEach { (label, value) ->
                    item { ResultCard(label, NumberFormatter.format(value)) }
                }
            }
        }
    }
}

private fun fieldsFor(task: EconomicsTask, values: Map<String, String>): List<FormField> = buildList {
    fun number(key: String, label: String, default: String = "", decimal: Boolean = true) {
        add(FormField(key, label, default, decimal = decimal))
    }
    fun choice(key: String, label: String, vararg options: String): String {
        add(FormField(key, label, options.first(), options.toList()))
        return values[key] ?: options.first()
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
            val count = choice("count", "Субподрядчиков", "4", "3", "2", "1", "0").toInt()
            repeat(count) { i ->
                choice("kind$i", "Услуги ${i+1}", "С НДС", "Без НДС", "Где НДС", "Не облагаются")
                number("expense$i", "Сумма ${i+1}, руб.")
            }
        }
        EconomicsTask.PERT -> {
            number("rate", "Стоимость чел.ч, руб.")
            val count = choice("count", "Требований", "3", "4", "5", "1", "2").toInt()
            repeat(count) { i ->
                number("o$i", "FR${i+1}: O (оптим.)")
                number("m$i", "FR${i+1}: M (вероятн.)")
                number("p$i", "FR${i+1}: P (пессим.)")
            }
        }
        EconomicsTask.REFUND -> {
            number("contract", "Сумма договора, руб.")
            choice("asset", "Актив", "Задаток", "Аванс")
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
                if (velocity == "На команду") number("individual", "SP отпускника за спринт")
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
            accredited()
            year()
            number("bonus", "Премия на руки, руб.")
            number("paid", "Уже выплачено за год, руб.")
        }
    }
}

private fun solve(task: EconomicsTask, v: Map<String, String>): EconomicsResult {
    fun number(key: String): Double {
        val number = v[key]?.replace(',', '.')?.toDoubleOrNull()
        require(number != null && number.isFinite() && number >= 0) { "Заполните все числовые поля" }
        return number
    }
    fun optional(key: String) = if (key in v) number(key) else 0.0
    fun integer(key: String) = number(key).toInt()
    val result = when (task) {
        EconomicsTask.TAX -> EconomicsCalculator.tax(integer("year"), v["it"] == "Есть",
            v["mode"] == "Налог на прибыль", number("price"), v["vat"] == "Включая НДС",
            List(integer("count")) { i ->
                val kind = when (v["kind$i"]) {
                    "Без НДС" -> VatKind.EXCLUDED
                    "Где НДС" -> VatKind.VAT_ONLY
                    "Не облагаются" -> VatKind.EXEMPT
                    else -> VatKind.INCLUDED
                }
                Expense(number("expense$i"), kind)
            })
        EconomicsTask.PERT -> EconomicsCalculator.pert(number("rate"),
            List(integer("count")) { i ->
                PertEstimate(number("o$i"), number("m$i"), number("p$i"))
            })
        EconomicsTask.REFUND -> EconomicsCalculator.refund(number("contract"), number("deposit"),
            v["asset"] == "Задаток", number("daily"), integer("delay"), integer("deadline"),
            number("cap"), number("fine"))
        EconomicsTask.SPRINT -> EconomicsCalculator.sprint(v["mode"] == "Спринты", number("target"),
            if ("velocity" in v) number("velocity") else number("developers") * number("individual"),
            optional("individual"), optional("vacation"), number("added"), optional("difficult"),
            optional("extra"), optional("refactor"), optional("after"),
            if ("newAdded" in v) number("newAdded") else null)
        EconomicsTask.BONUS -> EconomicsCalculator.bonus(integer("year"), v["it"] == "Есть",
            number("bonus"), number("paid"))
    }
    require(result.answer.isFinite()) { "Результат выходит за допустимые пределы" }
    return result
}

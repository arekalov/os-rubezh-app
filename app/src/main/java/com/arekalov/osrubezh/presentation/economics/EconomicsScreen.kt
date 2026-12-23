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
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.ScalingLazyColumn
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.ToggleChip
import androidx.wear.compose.material.ToggleChipDefaults
import com.arekalov.osrubezh.data.calculator.EconomicsResult
import com.arekalov.osrubezh.presentation.components.CalculatorButton
import com.arekalov.osrubezh.presentation.components.NumericInputField
import com.arekalov.osrubezh.presentation.components.ResultCard
import com.arekalov.osrubezh.presentation.utils.NumberFormatter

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
                if (field.checkbox) {
                    val checked = value == "true"
                    ToggleChip(
                        checked = checked,
                        onCheckedChange = { update(field.key, it.toString()) },
                        label = { Text(field.label) },
                        toggleControl = {
                            Icon(ToggleChipDefaults.checkboxIcon(checked), contentDescription = null)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else Column {
                    Text(field.label, style = MaterialTheme.typography.caption1)
                    if (field.options.isEmpty()) {
                        NumericInputField(value, { update(field.key, it) }, "Введите число",
                            decimal = field.decimal, groupThousands = field.key != "year")
                    } else {
                        Chip(
                            onClick = {
                                val next = (field.options.indexOf(value) + 1) % field.options.size
                                update(field.key, field.options[next])
                            },
                            label = { Text("$value  ↻") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
        item {
            CalculatorButton("Вычислить", {
                try {
                    result = solveEconomicsTask(task, inputs)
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
                ResultCard("Ответ", "${NumberFormatter.formatTwoDecimals(answer.answer)} ${answer.unit}")
            }
            item {
                CalculatorButton(if (showDetails) "Скрыть детали" else "Подробнее", {
                    showDetails = !showDetails
                })
            }
            if (showDetails) {
                answer.details.forEach { step ->
                    item {
                        val content = listOfNotNull(
                            step.formula,
                            step.substitution,
                            "= ${NumberFormatter.formatTwoDecimals(step.value)}"
                        ).joinToString("\n")
                        ResultCard(step.label, content)
                    }
                }
            }
        }
    }
}

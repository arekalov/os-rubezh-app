package com.arekalov.osrubezh.presentation.economics.reference

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.ScalingLazyColumn
import androidx.wear.compose.material.Text
import com.arekalov.osrubezh.presentation.components.ResultCard
import com.arekalov.osrubezh.presentation.utils.NumberFormatter

@Composable
fun CheatSheetScreen() {
    var year by rememberSaveable { mutableIntStateOf(taxReferenceYears.last().year) }
    var selectingYear by rememberSaveable { mutableStateOf(false) }
    val reference = taxReferenceYears.first { it.year == year }

    BackHandler(enabled = selectingYear) { selectingYear = false }

    // Reset the scroll position when opening the picker or returning to the selected year.
    key(selectingYear) {
        ScalingLazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            item {
                Text(
                    text = if (selectingYear) "Выберите год" else "Шпаргалка",
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.title2
                )
            }
            if (selectingYear) {
                taxReferenceYears.asReversed().forEach { option ->
                    item(key = option.year) {
                        Chip(
                            onClick = {
                                year = option.year
                                selectingYear = false
                            },
                            label = { Text(option.year.toString()) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else {
                item {
                    Chip(
                        onClick = { selectingYear = true },
                        label = { Text("Год $year  ▾") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item { ResultCard("НДС", "${reference.vat}%") }
                item { ResultCard("Налог на прибыль", formatRates(reference.profitTax)) }
                item { ResultCard("База ФОТ", "${NumberFormatter.format(reference.payrollBase)} руб.") }
                item { ResultCard("Страховые взносы до базы", formatRates(reference.contributionsWithin)) }
                item { ResultCard("Страховые взносы сверх базы", formatRates(reference.contributionsOver)) }
                item { ResultCard("НДФЛ", reference.incomeTax) }
            }
        }
    }
}

private fun formatRates(rates: CompanyRates): String {
    val general = "${NumberFormatter.format(rates.general)}%"
    return rates.it?.let { "IT: ${NumberFormatter.format(it)}%\nОстальные: $general" } ?: general
}

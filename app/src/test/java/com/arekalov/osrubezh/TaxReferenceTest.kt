package com.arekalov.osrubezh

import com.arekalov.osrubezh.presentation.economics.reference.CompanyRates
import com.arekalov.osrubezh.presentation.economics.reference.taxReferenceYears
import org.junit.Assert.assertEquals
import org.junit.Test

class TaxReferenceTest {
    @Test fun tableIncludesEveryYearAndPayrollBase() {
        assertEquals((2018..2026).toList(), taxReferenceYears.map { it.year })
        assertEquals(listOf(18, 20, 20, 20, 20, 20, 20, 20, 22), taxReferenceYears.map { it.vat })
        assertEquals(listOf(1292000L, 1292000L, 1292000L, 1465000L, 1565000L,
            1917000L, 2225000L, 2759000L, 2979000L), taxReferenceYears.map { it.payrollBase })
    }

    @Test fun specialItAndGeneralRatesMatchReference() {
        assertEquals(
            List(4) { CompanyRates(20.0) } + List(3) { CompanyRates(20.0, 0.0) } +
                List(2) { CompanyRates(25.0, 5.0) },
            taxReferenceYears.map { it.profitTax }
        )
        assertEquals(
            List(3) { CompanyRates(30.0) } + List(5) { CompanyRates(30.0, 7.6) } +
                listOf(CompanyRates(30.0, 15.1)),
            taxReferenceYears.map { it.contributionsWithin }
        )
        assertEquals(
            List(3) { CompanyRates(15.1) } + List(2) { CompanyRates(15.1, 7.6) } +
                List(2) { CompanyRates(15.1, 0.0) } + List(2) { CompanyRates(15.1, 7.6) },
            taxReferenceYears.map { it.contributionsOver }
        )
    }

    @Test fun incomeTaxTiersMatchReference() {
        assertEquals(List(6) { "13%" }, taxReferenceYears.take(6).map { it.incomeTax })
        assertEquals("До 5 млн: 13%\nСвыше 5 млн: 15%", taxReferenceYears.single { it.year == 2024 }.incomeTax)
        val progressive = "До 2,4 млн: 13%\nДо 5 млн: 15%\nДо 20 млн: 18%\nДо 50 млн: 20%\nСвыше 50 млн: 22%"
        assertEquals(listOf(progressive, progressive), taxReferenceYears.takeLast(2).map { it.incomeTax })
    }
}

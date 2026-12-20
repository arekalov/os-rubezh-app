package com.arekalov.osrubezh.presentation.economics.reference

internal data class CompanyRates(val general: Double, val it: Double? = null)

internal data class TaxReferenceYear(
    val year: Int,
    val vat: Int,
    val profitTax: CompanyRates,
    val payrollBase: Long,
    val contributionsWithin: CompanyRates,
    val contributionsOver: CompanyRates,
    val incomeTax: String
)

private val profitBefore2022 = CompanyRates(20.0)
private val profit2022To2024 = CompanyRates(20.0, it = 0.0)
private val profitSince2025 = CompanyRates(25.0, it = 5.0)
private val standardWithin = CompanyRates(30.0)
private val standardOver = CompanyRates(15.1)
private val itWithin = CompanyRates(30.0, it = 7.6)
private val itOver = CompanyRates(15.1, it = 7.6)
private val itOverZero = CompanyRates(15.1, it = 0.0)
private const val flatIncomeTax = "13%"
private const val incomeTax2024 = "До 5 млн: 13%\nСвыше 5 млн: 15%"
private const val progressiveIncomeTax =
    "До 2,4 млн: 13%\nДо 5 млн: 15%\nДо 20 млн: 18%\nДо 50 млн: 20%\nСвыше 50 млн: 22%"

// Values transcribed from the user's reference table, including its historical payroll bases.
internal val taxReferenceYears = listOf(
    TaxReferenceYear(2018, 18, profitBefore2022, 1_292_000, standardWithin, standardOver, flatIncomeTax),
    TaxReferenceYear(2019, 20, profitBefore2022, 1_292_000, standardWithin, standardOver, flatIncomeTax),
    TaxReferenceYear(2020, 20, profitBefore2022, 1_292_000, standardWithin, standardOver, flatIncomeTax),
    TaxReferenceYear(2021, 20, profitBefore2022, 1_465_000, itWithin, itOver, flatIncomeTax),
    TaxReferenceYear(2022, 20, profit2022To2024, 1_565_000, itWithin, itOver, flatIncomeTax),
    TaxReferenceYear(2023, 20, profit2022To2024, 1_917_000, itWithin, itOverZero, flatIncomeTax),
    TaxReferenceYear(2024, 20, profit2022To2024, 2_225_000, itWithin, itOverZero, incomeTax2024),
    TaxReferenceYear(2025, 20, profitSince2025, 2_759_000, itWithin, itOver, progressiveIncomeTax),
    TaxReferenceYear(2026, 22, profitSince2025, 2_979_000, CompanyRates(30.0, it = 15.1), itOver, progressiveIncomeTax)
)

package com.ivy.stats.domain

/**
 * What the stats chart shows for each month.
 */
enum class StatsMetric {
    Expenses,
    Income,

    /**
     * The share of the chosen currency's income still in that currency, e.g. 0.955 for 95.5%:
     * [MonthTotal.currencyCashflow] / [MonthTotal.currencyIncome], not exchanged.
     */
    Cashflow,
}

/**
 * @return the month's expenses or income, or for [StatsMetric.Cashflow] the share of the chosen
 * currency's income still in that currency, null when it had no income in that currency
 */
fun StatsMetric.valueOf(total: MonthTotal): Double? = when (this) {
    StatsMetric.Expenses -> total.expenses
    StatsMetric.Income -> total.income
    StatsMetric.Cashflow -> cashflowShare(cashflow = total.currencyCashflow, income = total.currencyIncome)
}

/**
 * @return cashflow / income, negative when more left than came in, or null without income
 */
fun cashflowShare(cashflow: Double, income: Double): Double? =
    if (income > 0.0) cashflow / income else null

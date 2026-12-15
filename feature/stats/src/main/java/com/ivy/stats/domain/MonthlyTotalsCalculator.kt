package com.ivy.stats.domain

import com.ivy.data.model.AccountId
import com.ivy.data.model.Expense
import com.ivy.data.model.Income
import com.ivy.data.model.PositiveValue
import com.ivy.data.model.Transaction
import com.ivy.data.model.Transfer
import com.ivy.data.model.primitive.AssetCode
import com.ivy.domain.usecase.exchange.CurrencyConverter
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject

data class MonthlyTotals(
    val months: List<MonthTotal>,
    /**
     * Currencies of transactions that couldn't be converted because there's no exchange rate.
     * These transactions aren't counted.
     */
    val missingRates: Set<AssetCode>,
)

data class MonthTotal(
    val month: YearMonth,
    val expenses: Double,
    val income: Double,
    /** The income of the accounts in the chosen currency, not exchanged. */
    val currencyIncome: Double,
    /**
     * How much the accounts in the chosen currency gained or lost, not exchanged:
     * income - expenses + transfers in - transfers out. Converting USD to EGP lowers the USD
     * cashflow, spending EGP doesn't change it.
     */
    val currencyCashflow: Double,
)

/**
 * Sums the settled expenses and income of each month of a period in one currency.
 * Transfers between accounts aren't counted in [MonthTotal.expenses] and [MonthTotal.income],
 * only in [MonthTotal.currencyCashflow].
 */
class MonthlyTotalsCalculator @Inject constructor() {
    @Suppress("LongParameterList")
    fun calculate(
        transactions: List<Transaction>,
        filter: StatsFilter,
        period: StatsPeriod,
        currency: AssetCode,
        converter: CurrencyConverter,
        zone: ZoneId,
    ): MonthlyTotals {
        val months = period.months()
        val expenses = months.associateWith { 0.0 }.toMutableMap()
        val income = months.associateWith { 0.0 }.toMutableMap()
        val missingRates = mutableSetOf<AssetCode>()
        transactions
            .filter { it.settled && filter.matches(it) }
            .forEach { transaction ->
                val (totals, value) = when (transaction) {
                    is Expense -> expenses to transaction.value
                    is Income -> income to transaction.value
                    else -> return@forEach
                }
                val month = YearMonth.from(transaction.time.atZone(zone))
                val total = totals[month] ?: return@forEach
                val amount = value.convert(converter, currency)
                if (amount == null) {
                    missingRates += value.asset
                } else {
                    totals[month] = total + amount
                }
            }
        val currencyFlows = currencyFlows(transactions, filter, months, currency, zone)
        return MonthlyTotals(
            months = months.map {
                MonthTotal(
                    month = it,
                    expenses = expenses.getValue(it),
                    income = income.getValue(it),
                    currencyIncome = currencyFlows.getValue(it).income,
                    currencyCashflow = currencyFlows.getValue(it).cashflow,
                )
            },
            missingRates = missingRates,
        )
    }

    /**
     * The income and cashflow of each month of the accounts in [currency], without exchange.
     * Each side of a transfer counts for its own account, so transfers between two accounts in
     * [currency] cancel out.
     */
    private fun currencyFlows(
        transactions: List<Transaction>,
        filter: StatsFilter,
        months: List<YearMonth>,
        currency: AssetCode,
        zone: ZoneId,
    ): Map<YearMonth, CurrencyFlow> {
        val flows = months.associateWith { CurrencyFlow(income = 0.0, cashflow = 0.0) }.toMutableMap()
        transactions
            .filter { it.settled && filter.matchesLabels(it) }
            .forEach { transaction ->
                val month = YearMonth.from(transaction.time.atZone(zone))
                val flow = flows[month] ?: return@forEach
                val legs = transaction.legs()
                    .filter { it.account in filter.accounts && it.value.asset == currency }
                flows[month] = CurrencyFlow(
                    income = flow.income + legs.filter { it.income }.sumOf { it.value.amount.value },
                    cashflow = flow.cashflow + legs.sumOf { it.sign * it.value.amount.value },
                )
            }
        return flows
    }

    private fun Transaction.legs(): List<Leg> = when (this) {
        is Expense -> listOf(Leg(account, value, sign = -1.0, income = false))
        is Income -> listOf(Leg(account, value, sign = 1.0, income = true))
        is Transfer -> listOf(
            Leg(fromAccount, fromValue, sign = -1.0, income = false),
            Leg(toAccount, toValue, sign = 1.0, income = false),
        )
    }

    private data class Leg(
        val account: AccountId,
        val value: PositiveValue,
        val sign: Double,
        val income: Boolean,
    )

    private data class CurrencyFlow(
        val income: Double,
        val cashflow: Double,
    )

    private fun PositiveValue.convert(converter: CurrencyConverter, currency: AssetCode): Double? =
        converter.convert(amount = amount.value, from = asset, to = currency)

    private fun StatsFilter.matches(transaction: Transaction): Boolean {
        val account = when (transaction) {
            is Expense -> transaction.account
            is Income -> transaction.account
            else -> return false
        }
        return account in accounts && matchesLabels(transaction)
    }

    private fun StatsFilter.matchesLabels(transaction: Transaction): Boolean =
        transaction.category in categories &&
            (transaction.tags.any { it in tags } || (transaction.tags.isEmpty() && null in tags))
}

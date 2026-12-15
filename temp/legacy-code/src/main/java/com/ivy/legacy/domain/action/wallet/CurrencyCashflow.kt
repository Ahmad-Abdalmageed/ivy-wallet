package com.ivy.legacy.domain.action.wallet

import androidx.compose.runtime.Immutable
import java.math.BigDecimal

/**
 * The money flow of one currency over a period, in that currency (no exchange).
 *
 * @param income the real income (transfers excluded), used for the "% of income" share
 * @param cashflow income - expenses + transfers in - transfers out, i.e. how much the holdings
 * in this currency changed; converting USD to EGP lowers the USD and raises the EGP cashflow
 */
@Immutable
data class CurrencyCashflow(
    val currency: String,
    val income: BigDecimal,
    val cashflow: BigDecimal,
)

/**
 * Sums the per-account [accountCashflows] per currency, without exchanging between currencies.
 * Transfers between accounts of the same currency cancel out.
 *
 * @return the [selectedCurrency] first (always present, 0 when nothing moved in it),
 * then the other currencies with a non-zero cashflow in alphabetical order
 */
fun cashflowsByCurrency(
    accountCashflows: List<CurrencyCashflow>,
    selectedCurrency: String,
): List<CurrencyCashflow> {
    val totals = accountCashflows
        .groupBy { it.currency }
        .mapValues { (currency, flows) ->
            CurrencyCashflow(
                currency = currency,
                income = flows.fold(BigDecimal.ZERO) { sum, flow -> sum + flow.income },
                cashflow = flows.fold(BigDecimal.ZERO) { sum, flow -> sum + flow.cashflow },
            )
        }

    val selected = totals[selectedCurrency] ?: CurrencyCashflow(
        currency = selectedCurrency,
        income = BigDecimal.ZERO,
        cashflow = BigDecimal.ZERO,
    )
    val others = totals
        .filterKeys { it != selectedCurrency }
        .filterValues { it.cashflow.signum() != 0 }
        .toSortedMap()
        .values

    return listOf(selected) + others
}

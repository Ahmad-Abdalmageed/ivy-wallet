package com.ivy.legacy.domain.action.wallet

import arrow.core.nonEmptyListOf
import com.ivy.frp.action.FPAction
import com.ivy.frp.action.thenMap
import com.ivy.legacy.datamodel.Account
import com.ivy.legacy.domain.pure.transaction.AccountValueFunctions
import com.ivy.wallet.domain.action.account.AccTrnsAct
import com.ivy.wallet.domain.pure.account.accountCurrency
import com.ivy.wallet.domain.pure.account.filterExcluded
import com.ivy.wallet.domain.pure.data.ClosedTimeRange
import com.ivy.wallet.domain.pure.transaction.foldTransactions
import javax.inject.Inject

/**
 * The cashflow of every account included in the total balance over [Input.range], in the
 * account's own currency (no exchange). Unlike CalcIncomeExpenseAct, transfers count: money
 * converted out of an account lowers its cashflow, money converted in raises it.
 */
class CalcCashflowsInOwnCurrencyAct @Inject constructor(
    private val accTrnsAct: AccTrnsAct,
) : FPAction<CalcCashflowsInOwnCurrencyAct.Input, List<CurrencyCashflow>>() {

    override suspend fun Input.compose(): suspend () -> List<CurrencyCashflow> = suspend {
        filterExcluded(accounts)
    } thenMap { acc ->
        // a transfer to the same account is returned both as "from" and "to"
        val trns = accTrnsAct(AccTrnsAct.Input(accountId = acc.id, range = range))
            .distinctBy { it.id }
        val sums = foldTransactions(
            transactions = trns,
            valueFunctions = nonEmptyListOf(
                AccountValueFunctions::income,
                AccountValueFunctions::expense,
                AccountValueFunctions::transferIncome,
                AccountValueFunctions::transferExpense,
            ),
            arg = acc.id,
        )
        val (income, expense, transferIn) = sums
        val transferOut = sums.last()
        CurrencyCashflow(
            currency = accountCurrency(acc, baseCurrency),
            income = income,
            cashflow = income - expense + transferIn - transferOut,
        )
    }

    data class Input(
        val baseCurrency: String,
        val accounts: List<Account>,
        val range: ClosedTimeRange,
    )
}

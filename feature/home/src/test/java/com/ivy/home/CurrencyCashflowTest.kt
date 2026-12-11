package com.ivy.home

import com.ivy.legacy.domain.action.wallet.CurrencyCashflow
import com.ivy.legacy.domain.action.wallet.cashflowsByCurrency
import io.kotest.matchers.shouldBe
import org.junit.Test
import java.math.BigDecimal

class CurrencyCashflowTest {
    private fun flow(currency: String, income: String, cashflow: String) =
        CurrencyCashflow(currency, BigDecimal(income), BigDecimal(cashflow))

    @Test
    fun `salary in USD, converted to EGP and spent in EGP`() {
        // Bank: +1000 salary, -300 converted out; Wallet: +15000 converted in, -12000 spent
        cashflowsByCurrency(
            accountCashflows = listOf(
                flow("USD", income = "1000", cashflow = "700"),
                flow("EGP", income = "0", cashflow = "3000"),
            ),
            selectedCurrency = "USD",
        ) shouldBe listOf(
            flow("USD", income = "1000", cashflow = "700"),
            flow("EGP", income = "0", cashflow = "3000"),
        )
    }

    @Test
    fun `sums accounts of the same currency, so transfers between them cancel out`() {
        cashflowsByCurrency(
            accountCashflows = listOf(
                flow("USD", income = "1000", cashflow = "900"),
                flow("USD", income = "0", cashflow = "100"),
                flow("EGP", income = "50", cashflow = "-20"),
            ),
            selectedCurrency = "USD",
        ) shouldBe listOf(
            flow("USD", income = "1000", cashflow = "1000"),
            flow("EGP", income = "50", cashflow = "-20"),
        )
    }

    @Test
    fun `selected currency first, others alphabetically`() {
        cashflowsByCurrency(
            accountCashflows = listOf(
                flow("USD", income = "0", cashflow = "1"),
                flow("EUR", income = "0", cashflow = "2"),
                flow("EGP", income = "0", cashflow = "3"),
            ),
            selectedCurrency = "EUR",
        ).map { it.currency } shouldBe listOf("EUR", "EGP", "USD")
    }

    @Test
    fun `selected currency shown as zero when nothing moved in it`() {
        cashflowsByCurrency(
            accountCashflows = listOf(flow("EGP", income = "0", cashflow = "-1500")),
            selectedCurrency = "USD",
        ) shouldBe listOf(
            flow("USD", income = "0", cashflow = "0"),
            flow("EGP", income = "0", cashflow = "-1500"),
        )
    }

    @Test
    fun `drops other currencies with zero cashflow`() {
        cashflowsByCurrency(
            accountCashflows = listOf(
                flow("USD", income = "10", cashflow = "10"),
                flow("EGP", income = "100", cashflow = "0"),
            ),
            selectedCurrency = "USD",
        ) shouldBe listOf(flow("USD", income = "10", cashflow = "10"))
    }
}

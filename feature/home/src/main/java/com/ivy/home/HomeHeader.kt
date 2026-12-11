package com.ivy.home

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ivy.base.model.TransactionType
import com.ivy.design.api.LocalTimeConverter
import com.ivy.design.api.LocalTimeFormatter
import com.ivy.design.api.LocalTimeProvider
import com.ivy.design.l0_system.UI
import com.ivy.design.l0_system.style
import com.ivy.design.utils.thenIf
import com.ivy.legacy.data.model.TimePeriod
import com.ivy.legacy.domain.action.wallet.CurrencyBalance
import com.ivy.legacy.domain.action.wallet.CurrencyCashflow
import com.ivy.legacy.ivyWalletCtx
import com.ivy.legacy.ui.component.transaction.TransactionsDividerLine
import com.ivy.legacy.utils.clickableNoIndication
import com.ivy.legacy.utils.drawColoredShadow
import com.ivy.legacy.utils.format
import com.ivy.legacy.utils.horizontalSwipeListener
import com.ivy.legacy.utils.isNotNullOrBlank
import com.ivy.legacy.utils.rememberInteractionSource
import com.ivy.legacy.utils.rememberSwipeListenerState
import com.ivy.legacy.utils.springBounce
import com.ivy.legacy.utils.verticalSwipeListener
import com.ivy.navigation.PieChartStatisticScreen
import com.ivy.navigation.navigation
import com.ivy.ui.R
import com.ivy.wallet.ui.theme.Gradient
import com.ivy.wallet.ui.theme.GradientGreen
import com.ivy.wallet.ui.theme.Gray
import com.ivy.wallet.ui.theme.Green
import com.ivy.wallet.ui.theme.White
import com.ivy.wallet.ui.theme.components.BalanceRow
import com.ivy.wallet.ui.theme.components.BalanceRowMedium
import com.ivy.wallet.ui.theme.components.BalanceRowMini
import com.ivy.wallet.ui.theme.components.IvyIcon
import com.ivy.wallet.ui.theme.components.IvyOutlinedButton
import com.ivy.wallet.ui.theme.wallet.AmountCurrencyB1
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlin.math.absoluteValue

@ExperimentalAnimationApi
@Composable
internal fun HomeHeader(
    expanded: Boolean,
    name: String,
    period: TimePeriod,
    currency: String,
    balance: Double,
    onShowMonthModal: () -> Unit,
    onBalanceClick: () -> Unit,
    onSelectNextMonth: () -> Unit,
    hideBalance: Boolean,
    onHiddenBalanceClick: () -> Unit,
    onSelectPreviousMonth: () -> Unit,
) {
    Column {
        val percentExpanded by animateFloatAsState(
            targetValue = if (expanded) 1f else 0f,
            animationSpec = springBounce(
                stiffness = Spring.StiffnessLow
            ),
            label = "Home Header Expand Collapse"
        )

        Spacer(Modifier.height(20.dp))

        HeaderStickyRow(
            percentExpanded = percentExpanded,
            name = name,
            period = period,
            currency = currency,
            balance = balance,
            hideBalance = hideBalance,

            onShowMonthModal = onShowMonthModal,
            onBalanceClick = onBalanceClick,
            onHiddenBalanceClick = onHiddenBalanceClick,
            onSelectNextMonth = onSelectNextMonth,
            onSelectPreviousMonth = onSelectPreviousMonth,
        )

        Spacer(Modifier.height(16.dp))

        if (percentExpanded < 0.5f) {
            TransactionsDividerLine(
                modifier = Modifier.alpha(1f - percentExpanded),
                paddingHorizontal = 0.dp
            )
        }
    }
}

@Composable
private fun HeaderStickyRow(
    percentExpanded: Float,
    name: String,
    period: TimePeriod,
    currency: String,
    balance: Double,
    onShowMonthModal: () -> Unit,
    onBalanceClick: () -> Unit,
    onSelectNextMonth: () -> Unit,
    hideBalance: Boolean,
    onHiddenBalanceClick: () -> Unit,
    onSelectPreviousMonth: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.End,
    ) {
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                modifier = Modifier
                    .alpha(percentExpanded)
                    .testTag("home_greeting_text"),
                text = if (name.isNotNullOrBlank()) {
                    stringResource(
                        R.string.hi_name,
                        name,
                    )
                } else {
                    stringResource(R.string.hi)
                },
                style = UI.typo.b1.style(
                    fontWeight = FontWeight.ExtraBold,
                    color = UI.colors.pureInverse,
                ),
                overflow = TextOverflow.Ellipsis,
                maxLines = 1,
            )

            // Balance mini row
            if (percentExpanded < 1f) {
                BalanceRowMini(
                    modifier = Modifier
                        .alpha(alpha = 1f - percentExpanded)
                        .clickableNoIndication(rememberInteractionSource()) {
                            if (hideBalance) {
                                onHiddenBalanceClick()
                            } else {
                                onBalanceClick()
                            }
                        },
                    currency = currency,
                    balance = balance,
                    shortenBigNumbers = true,
                    hiddenMode = hideBalance,
                    doubleRowDisplay = true,
                )
            }
        }

        IvyOutlinedButton(
            modifier = Modifier.horizontalSwipeListener(
                sensitivity = 75,
                state = rememberSwipeListenerState(),
                onSwipeLeft = {
                    onSelectNextMonth()
                },
                onSwipeRight = {
                    onSelectPreviousMonth()
                },
            ),
            iconStart = R.drawable.ic_calendar,
            text = period.toDisplayShort(
                startDateOfMonth = ivyWalletCtx().startDayOfMonth,
                timeConverter = LocalTimeConverter.current,
                timeProvider = LocalTimeProvider.current,
                timeFormatter = LocalTimeFormatter.current,
            ),
            minWidth = 130.dp,
        ) {
            onShowMonthModal()
        }

        Spacer(Modifier.width(12.dp))

        Spacer(Modifier.width(40.dp)) // settings menu button spacer
    }
}

@ExperimentalAnimationApi
@Composable
fun CashFlowInfo(
    currency: String,
    balance: Double,
    monthlyIncome: Double,
    monthlyExpenses: Double,
    hideBalance: Boolean,
    hideIncome: Boolean,
    onHiddenIncomeClick: () -> Unit,
    onOpenMoreMenu: () -> Unit,
    onBalanceClick: () -> Unit,
    percentExpanded: Float,
    onHiddenBalanceClick: () -> Unit,
    modifier: Modifier = Modifier,
    otherBalances: ImmutableList<CurrencyBalance> = persistentListOf(),
    cashflowByCurrency: ImmutableList<CurrencyCashflow> = persistentListOf(),
) {
    Column(
        modifier = modifier
            .verticalSwipeListener(
                sensitivity = Constants.SWIPE_DOWN_THRESHOLD_OPEN_MORE_MENU,
                state = rememberSwipeListenerState(),
                onSwipeDown = {
                    onOpenMoreMenu()
                },
            ),
    ) {
        BalanceByCurrency(
            modifier = Modifier.padding(horizontal = 20.dp),
            currency = currency,
            balance = balance,
            otherBalances = otherBalances,
            hideBalance = hideBalance,
            onBalanceClick = onBalanceClick,
            onHiddenBalanceClick = onHiddenBalanceClick,
        )

        Spacer(modifier = Modifier.height(24.dp))

        IncomeExpenses(
            percentExpanded = percentExpanded,
            currency = currency,
            monthlyIncome = monthlyIncome,
            monthlyExpenses = monthlyExpenses,
            hideIncome = hideIncome,
            onHiddenIncomeClick = onHiddenIncomeClick
        )

        if (cashflowByCurrency.size > 1) {
            MultiCurrencyCashflow(
                currency = currency,
                cashflowByCurrency = cashflowByCurrency,
                hideBalance = hideBalance,
            )
            return@Column
        }

        val cashflow = monthlyIncome - monthlyExpenses
        if (cashflow != 0.0 && !hideBalance) {
            Spacer(Modifier.height(12.dp))

            Cashflow(
                currency = currency,
                monthlyIncome = monthlyIncome,
                monthlyExpenses = monthlyExpenses,
            )

            Spacer(Modifier.height(4.dp))
        } else {
            Spacer(Modifier.height(16.dp))
        }
    }
}

/**
 * The balance in the selected [currency], with the [otherBalances] (each in its own currency,
 * not exchanged) folded behind a "+N" toggle.
 */
@Composable
private fun BalanceByCurrency(
    currency: String,
    balance: Double,
    otherBalances: ImmutableList<CurrencyBalance>,
    hideBalance: Boolean,
    onBalanceClick: () -> Unit,
    onHiddenBalanceClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var othersExpanded by rememberSaveable { mutableStateOf(false) }
    val onClick = {
        if (hideBalance) {
            onHiddenBalanceClick()
        } else {
            onBalanceClick()
        }
    }

    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BalanceRow(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .clickableNoIndication(rememberInteractionSource()) { onClick() }
                    .testTag("home_balance"),
                currency = currency,
                balance = balance,
                shortenBigNumbers = true,
                hiddenMode = hideBalance
            )

            if (otherBalances.isNotEmpty()) {
                Spacer(Modifier.width(12.dp))

                OtherCurrenciesToggle(
                    count = otherBalances.size,
                    expanded = othersExpanded,
                    onClick = { othersExpanded = !othersExpanded },
                )
            }
        }

        AnimatedVisibility(visible = othersExpanded && otherBalances.isNotEmpty()) {
            Column {
                otherBalances.forEach { other ->
                    Spacer(Modifier.height(4.dp))

                    BalanceRowMedium(
                        modifier = Modifier
                            .clickableNoIndication(rememberInteractionSource()) { onClick() }
                            .testTag("home_balance_${other.currency}"),
                        currency = other.currency,
                        balance = other.amount.toDouble(),
                        shortenBigNumbers = true,
                        hiddenMode = hideBalance,
                    )
                }
            }
        }
    }
}

@Composable
private fun OtherCurrenciesToggle(
    count: Int,
    expanded: Boolean,
    onClick: () -> Unit,
    testTag: String = "home_balance_other_currencies",
) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "Other currencies toggle"
    )

    Row(
        modifier = Modifier
            .clip(UI.shapes.rFull)
            .background(UI.colors.medium)
            .clickable(onClick = onClick)
            .padding(start = 12.dp, end = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!expanded) {
            Text(
                text = "+$count",
                style = UI.typo.b2.style(
                    color = UI.colors.pureInverse,
                    fontWeight = FontWeight.Bold,
                ),
            )
        }

        IvyIcon(
            modifier = Modifier
                .size(32.dp)
                .rotate(rotation),
            icon = R.drawable.ic_expandarrow,
        )
    }
}

/**
 * With accounts in several currencies: a hint that the Income/Expenses cards are converted, then
 * the cashflow of the selected currency (transfers / conversions count) with the other
 * currencies folded behind a "+N" toggle. Each currency stays in its own currency, not exchanged.
 * Only the selected currency shows its "% of income".
 */
@Composable
private fun ColumnScope.MultiCurrencyCashflow(
    currency: String,
    cashflowByCurrency: ImmutableList<CurrencyCashflow>,
    hideBalance: Boolean,
) {
    Spacer(Modifier.height(8.dp))
    Text(
        modifier = Modifier.padding(horizontal = 24.dp),
        text = stringResource(R.string.income_expenses_converted, currency),
        style = UI.typo.nC.style(color = Gray),
    )

    if (hideBalance || cashflowByCurrency.all { it.cashflow.signum() == 0 }) {
        Spacer(Modifier.height(16.dp))
        return
    }

    var othersExpanded by rememberSaveable { mutableStateOf(false) }
    val selected = cashflowByCurrency.first()
    val others = cashflowByCurrency.drop(1)

    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier.padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CashflowRow(
            modifier = Modifier
                .weight(1f, fill = false)
                .testTag("home_cashflow"),
            currency = selected.currency,
            cashflow = selected.cashflow.toDouble(),
            share = selected.shareOfIncome(),
            labelled = true,
            shareOnNewLine = true,
        )

        if (others.isNotEmpty()) {
            Spacer(Modifier.width(8.dp))

            OtherCurrenciesToggle(
                count = others.size,
                expanded = othersExpanded,
                onClick = { othersExpanded = !othersExpanded },
                testTag = "home_cashflow_other_currencies",
            )
        }
    }

    AnimatedVisibility(visible = othersExpanded && others.isNotEmpty()) {
        Column(modifier = Modifier.padding(horizontal = 24.dp)) {
            others.forEach { other ->
                Spacer(Modifier.height(4.dp))

                CashflowRow(
                    modifier = Modifier.testTag("home_cashflow_${other.currency}"),
                    currency = other.currency,
                    cashflow = other.cashflow.toDouble(),
                    // money in other currencies mostly arrives by conversion, which isn't
                    // income, so a share of their (tiny) income is meaningless
                    share = null,
                    labelled = false,
                    shareOnNewLine = true,
                )
            }
        }
    }
    Spacer(Modifier.height(4.dp))
}

private fun CurrencyCashflow.shareOfIncome(): Double? = cashflowShareOfIncome(
    income = income.toDouble(),
    expenses = (income - cashflow).toDouble(),
)

@Composable
private fun Cashflow(
    currency: String,
    monthlyIncome: Double,
    monthlyExpenses: Double,
    modifier: Modifier = Modifier,
) {
    CashflowRow(
        modifier = modifier.padding(horizontal = 24.dp),
        currency = currency,
        cashflow = monthlyIncome - monthlyExpenses,
        share = cashflowShareOfIncome(monthlyIncome, monthlyExpenses),
        labelled = true,
        shareOnNewLine = false,
    )
}

/**
 * @param shareOnNewLine puts the "% of income" under the amount instead of next to it, so it
 * isn't cut off when a "+N" currencies toggle sits on the same line
 */
@Composable
private fun CashflowRow(
    currency: String,
    cashflow: Double,
    share: Double?,
    labelled: Boolean,
    shareOnNewLine: Boolean,
    modifier: Modifier = Modifier,
) {
    if (shareOnNewLine) {
        Column(modifier = modifier) {
            CashflowAmount(currency = currency, cashflow = cashflow, labelled = labelled)
            share?.let { CashflowShare(share = it) }
        }
    } else {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CashflowAmount(currency = currency, cashflow = cashflow, labelled = labelled)
            share?.let {
                Spacer(Modifier.width(8.dp))
                CashflowShare(share = it)
            }
        }
    }
}

@Composable
private fun CashflowAmount(
    currency: String,
    cashflow: Double,
    labelled: Boolean,
) {
    val sign = if (cashflow > 0) "+" else ""
    Text(
        text = if (labelled) {
            stringResource(R.string.cashflow, sign, cashflow.format(currency), currency)
        } else {
            "$sign${cashflow.format(currency)} $currency"
        },
        style = UI.typo.nB2.style(
            color = if (cashflow < 0) Gray else Green,
        ),
    )
}

@Composable
private fun CashflowShare(share: Double) {
    Text(
        text = stringResource(
            R.string.cashflow_of_income,
            formatPercent(share, LocalConfiguration.current.locales[0]),
        ),
        style = UI.typo.nC.style(color = Gray),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun IncomeExpenses(
    percentExpanded: Float,
    currency: String,
    monthlyIncome: Double,
    monthlyExpenses: Double,
    hideIncome: Boolean,
    onHiddenIncomeClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(Modifier.width(16.dp))

        val nav = navigation()

        HeaderCard(
            percentVisible = percentExpanded,
            icon = R.drawable.ic_income,
            backgroundGradient = GradientGreen,
            textColor = White,
            label = stringResource(R.string.income),
            currency = currency,
            amount = monthlyIncome,
            testTag = "home_card_income"
        ) {
            if (hideIncome) {
                onHiddenIncomeClick()
            } else {
                nav.navigateTo(
                    PieChartStatisticScreen(
                        type = TransactionType.INCOME,
                    ),
                )
            }
        }

        Spacer(Modifier.width(12.dp))

        HeaderCard(
            percentVisible = percentExpanded,
            icon = R.drawable.ic_expense,
            backgroundGradient = Gradient(UI.colors.pureInverse, UI.colors.gray),
            textColor = UI.colors.pure,
            label = stringResource(R.string.expenses),
            currency = currency,
            amount = monthlyExpenses.absoluteValue,
            testTag = "home_card_expense",
        ) {
            nav.navigateTo(
                PieChartStatisticScreen(
                    type = TransactionType.EXPENSE,
                ),
            )
        }

        Spacer(Modifier.width(16.dp))
    }
}

@Composable
private fun RowScope.HeaderCard(
    @DrawableRes icon: Int,
    backgroundGradient: Gradient,
    percentVisible: Float,
    textColor: Color,
    label: String,
    currency: String,
    amount: Double,
    testTag: String,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .weight(1f)
            .thenIf(percentVisible == 1f) {
                drawColoredShadow(backgroundGradient.startColor)
            }
            .clip(UI.shapes.r4)
            .background(backgroundGradient.asHorizontalBrush())
            .testTag(testTag)
            .clickable(
                onClick = onClick,
            ),
    ) {
        Spacer(Modifier.height(12.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.width(16.dp))

            IvyIcon(
                icon = icon,
                tint = textColor,
            )

            Spacer(Modifier.width(4.dp))

            Text(
                text = label,
                style = UI.typo.c.style(
                    color = textColor,
                    fontWeight = FontWeight.ExtraBold,
                ),
            )
        }

        Spacer(Modifier.height(4.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.width(20.dp))

            AmountCurrencyB1(
                amount = amount,
                currency = currency,
                textColor = textColor,
                shortenBigNumbers = true,
            )

            Spacer(Modifier.width(4.dp))
        }

        Spacer(Modifier.height(20.dp))
    }
}

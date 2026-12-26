package com.spgrvl.kissos.main

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.navigation.AccountsScreen
import com.spgrvl.kissos.navigation.BudgetScreen
import com.spgrvl.kissos.navigation.CategoriesScreen
import com.spgrvl.kissos.navigation.LoansScreen
import com.spgrvl.kissos.navigation.Navigation
import com.spgrvl.kissos.navigation.PieChartStatisticScreen
import com.spgrvl.kissos.navigation.PlannedPaymentsScreen
import com.spgrvl.kissos.navigation.SearchScreen
import com.spgrvl.kissos.navigation.SettingsScreen
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.MenuRow
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor

/** Everything that isn't on Home, with what each page is for. */
@Composable
internal fun MoreTab(modifier: Modifier = Modifier) {
    val nav = navigation()
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        item {
            Text(
                modifier = Modifier
                    .padding(start = 24.dp, end = 24.dp, top = 32.dp, bottom = 16.dp)
                    .semantics { heading() },
                text = stringResource(R.string.more),
                style = UI.typo.h2.style(fontWeight = FontWeight.Black)
            )
        }
        item {
            SearchRow(onClick = { nav.navigateTo(SearchScreen) })
        }
        pages(nav)
        item {
            // Keeps the last row above the bottom bar and its button
            Spacer(Modifier.height(120.dp))
        }
    }
}

private fun LazyListScope.pages(nav: Navigation) {
    item {
        MenuRow(
            icon = R.drawable.ic_vue_money_wallet,
            title = stringResource(R.string.more_accounts),
            description = stringResource(R.string.more_accounts_description),
            onClick = { nav.navigateTo(AccountsScreen) },
        )
    }
    item {
        MenuRow(
            icon = R.drawable.ic_vue_main_calendar,
            title = stringResource(R.string.more_planned),
            description = stringResource(R.string.more_planned_description),
            onClick = { nav.navigateTo(PlannedPaymentsScreen) },
        )
    }
    item {
        MenuRow(
            icon = R.drawable.ic_vue_main_cup,
            title = stringResource(R.string.budgets),
            description = stringResource(R.string.more_budgets_description),
            onClick = { nav.navigateTo(BudgetScreen) },
        )
    }
    item {
        MenuRow(
            icon = R.drawable.ic_vue_chart_diagram,
            title = stringResource(R.string.more_statistics),
            description = stringResource(R.string.more_statistics_description),
            onClick = { nav.navigateTo(PieChartStatisticScreen(type = TransactionType.EXPENSE)) },
        )
    }
    item {
        MenuRow(
            icon = R.drawable.ic_vue_money_tag,
            title = stringResource(R.string.categories),
            description = stringResource(R.string.more_categories_description),
            onClick = { nav.navigateTo(CategoriesScreen) },
        )
    }
    item {
        MenuRow(
            icon = R.drawable.ic_vue_people_2persons,
            title = stringResource(R.string.more_loans),
            description = stringResource(R.string.more_loans_description),
            onClick = { nav.navigateTo(LoansScreen) },
        )
    }
    item {
        MenuRow(
            icon = R.drawable.ic_vue_media_setting,
            title = stringResource(R.string.settings),
            description = stringResource(R.string.more_settings_description),
            onClick = { nav.navigateTo(SettingsScreen) },
        )
    }
}

@Composable
private fun SearchRow(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 8.dp)
            .clip(UI.shapes.rFull)
            .background(UI.colors.medium)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            modifier = Modifier.size(32.dp),
            painter = painterResource(R.drawable.ic_search),
            contentDescription = null,
            tint = secondaryTextColor,
        )
        Text(
            text = stringResource(R.string.more_search),
            style = UI.typo.nB2.style(color = secondaryTextColor, fontWeight = FontWeight.Medium)
        )
    }
}

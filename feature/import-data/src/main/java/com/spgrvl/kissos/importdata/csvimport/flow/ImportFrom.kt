package com.spgrvl.kissos.importdata.csvimport.flow

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.legacy.domain.deprecated.logic.csv.model.ImportType
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.MenuPage
import com.spgrvl.kissos.wallet.ui.theme.components.MenuRow
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSection
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor

/** Which file the data comes from: a Kissos backup, any CSV, or one of the apps it knows. */
@Composable
internal fun ImportFrom(onOpenCsv: () -> Unit, onImportFrom: (ImportType) -> Unit) {
    MenuPage(title = stringResource(R.string.import_title), modifier = Modifier.testTag("import_from")) {
        item { PageText(stringResource(R.string.import_where_from)) }
        item {
            ImportRow(
                logo = ImportType.KISSOS.logo(),
                title = stringResource(R.string.import_kissos_backup),
                description = stringResource(R.string.import_kissos_backup_description),
                onClick = { onImportFrom(ImportType.KISSOS) },
            )
        }
        item {
            MenuRow(
                icon = R.drawable.ic_export_csv,
                title = stringResource(R.string.import_csv),
                description = stringResource(R.string.import_csv_description),
                onClick = onOpenCsv,
            )
        }
        item { MenuSection(stringResource(R.string.import_other_app)) }
        items(ImportType.entries - ImportType.KISSOS) { type ->
            ImportRow(logo = type.logo(), title = type.listName(), description = null) { onImportFrom(type) }
        }
    }
}

/** Like the other rows of a menu, with the app's own logo. */
@Composable
private fun ImportRow(@DrawableRes logo: Int, title: String, description: String?, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick)) {
        Row(
            modifier = Modifier.heightIn(min = 66.dp).padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(modifier = Modifier.size(40.dp), painter = painterResource(logo), contentDescription = null)
            Column(Modifier.weight(1f)) {
                Text(text = title, style = UI.typo.nB2.style(fontWeight = FontWeight.Bold))
                if (description != null) {
                    Text(
                        text = description,
                        style = UI.typo.nC.style(color = secondaryTextColor, fontWeight = FontWeight.Normal)
                    )
                }
            }
            Icon(
                painter = painterResource(R.drawable.ic_arrow_right),
                contentDescription = null,
                tint = secondaryTextColor,
            )
        }
        HorizontalDivider(modifier = Modifier.padding(horizontal = 24.dp), color = UI.colors.medium)
    }
}

package com.spgrvl.kissos.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import com.spgrvl.kissos.legacy.Constants
import com.spgrvl.kissos.legacy.rootScreen
import com.spgrvl.kissos.navigation.AttributionsScreen
import com.spgrvl.kissos.navigation.DisclaimerScreen
import com.spgrvl.kissos.navigation.ReleasesScreen
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.ui.component.KissosPrivacyPolicyUrl
import com.spgrvl.kissos.wallet.ui.theme.components.MenuPage
import com.spgrvl.kissos.wallet.ui.theme.components.MenuRow

/** The version, what changed, the terms and the project's pages on GitHub. */
@Composable
fun AboutScreen() {
    val nav = navigation()
    val uriHandler = LocalUriHandler.current
    val rootScreen = rootScreen()

    MenuPage(title = stringResource(R.string.about)) {
        item {
            MenuRow(
                icon = R.drawable.ic_vue_support_star,
                title = stringResource(R.string.releases),
                description = stringResource(
                    R.string.about_version,
                    rootScreen.buildVersionName,
                    rootScreen.buildVersionCode.toString(),
                ),
                onClick = { nav.navigateTo(ReleasesScreen) },
            )
        }
        item {
            MenuRow(
                icon = R.drawable.ic_vue_security_shield,
                title = stringResource(R.string.privacy_policy),
                onClick = { uriHandler.openUri(KissosPrivacyPolicyUrl) },
            )
        }
        item {
            MenuRow(
                icon = R.drawable.ic_vue_edu_note,
                title = stringResource(R.string.agreement_title),
                onClick = { nav.navigateTo(DisclaimerScreen) },
            )
        }
        item {
            MenuRow(
                icon = R.drawable.ic_vue_dev_code,
                title = stringResource(R.string.source_code),
                description = stringResource(R.string.source_code_description),
                onClick = { uriHandler.openUri(Constants.URL_KISSOS_REPO) },
            )
        }
        item {
            MenuRow(
                icon = R.drawable.ic_vue_messages_msg_text,
                title = stringResource(R.string.report_on_github),
                description = stringResource(R.string.report_on_github_description),
                onClick = { uriHandler.openUri(Constants.URL_GITHUB_NEW_ISSUE) },
            )
        }
        item {
            MenuRow(
                icon = R.drawable.ic_vue_people_people,
                title = stringResource(R.string.project_contributors),
                onClick = { uriHandler.openUri(Constants.URL_KISSOS_CREDITS) },
            )
        }
        item {
            MenuRow(
                icon = R.drawable.ic_vue_location_global,
                title = stringResource(R.string.attributions),
                onClick = { nav.navigateTo(AttributionsScreen) },
            )
        }
    }
}

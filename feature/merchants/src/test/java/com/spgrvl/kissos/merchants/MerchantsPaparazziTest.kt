package com.spgrvl.kissos.merchants

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.google.testing.junit.testparameterinjector.TestParameter
import com.google.testing.junit.testparameterinjector.TestParameterInjector
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.data.model.Account
import com.spgrvl.kissos.data.model.AccountId
import com.spgrvl.kissos.data.model.Category
import com.spgrvl.kissos.data.model.CategoryId
import com.spgrvl.kissos.data.model.primitive.AssetCode
import com.spgrvl.kissos.data.model.primitive.ColorInt
import com.spgrvl.kissos.data.model.primitive.NotBlankTrimmedString
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.ui.testing.PaparazziScreenshotTest
import com.spgrvl.kissos.ui.testing.PaparazziTheme
import kotlinx.collections.immutable.persistentListOf
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(TestParameterInjector::class)
class MerchantsPaparazziTest(
    @param:TestParameter
    private val theme: PaparazziTheme,
) : PaparazziScreenshotTest() {
    @Test
    fun shops(@TestParameter largestText: Boolean) = snapshot(largestText) {
        MerchantsUi(state = shops, opened = null, onOpen = {}, onEvent = {})
    }

    @Test
    fun `one shop`(@TestParameter largestText: Boolean) = snapshot(largestText) {
        MerchantsUi(state = shops, opened = "999000104", onOpen = {}, onEvent = {})
    }

    @Test
    fun `no shops`() = snapshot(largestText = false) {
        MerchantsUi(
            state = shops.copy(merchants = persistentListOf()),
            opened = null,
            onOpen = {},
            onEvent = {},
        )
    }

    private fun snapshot(largestText: Boolean, content: @Composable () -> Unit) {
        snapshot(theme) {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, if (largestText) 2f else density.fontScale),
            ) {
                KissosWalletPreview(if (theme == PaparazziTheme.Dark) Theme.DARK else Theme.LIGHT) {
                    content()
                }
            }
        }
    }
}

private val food = Category(
    id = CategoryId(UUID.fromString("00000000-0000-0000-0000-000000000001")),
    name = NotBlankTrimmedString.unsafe("Φαγητό έξω"),
    color = ColorInt(0),
    icon = null,
    orderNum = 0.0,
)

private val bank = Account(
    id = AccountId(UUID.fromString("00000000-0000-0000-0000-000000000002")),
    name = NotBlankTrimmedString.unsafe("Τράπεζα"),
    asset = AssetCode.unsafe("EUR"),
    color = ColorInt(0),
    icon = null,
    includeInBalance = true,
    orderNum = 0.0,
)

private val shops = MerchantsState(
    merchants = persistentListOf(
        MerchantUi(afm = "999000104", displayName = "Ψησταριά Δοκιμή", category = food.id, account = bank.id),
        MerchantUi(afm = "999000101", displayName = "Μάρκετ Δοκιμής", category = null, account = null),
    ),
    categories = persistentListOf(food),
    accounts = persistentListOf(bank),
    isLoaded = true,
)

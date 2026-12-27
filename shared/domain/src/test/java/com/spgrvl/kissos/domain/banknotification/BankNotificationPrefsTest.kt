package com.spgrvl.kissos.domain.banknotification

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.Instant

class BankNotificationPrefsTest {
    private val store = MutableStateFlow(emptyPreferences())
    private val prefs = BankNotificationPrefs(
        object : DataStore<Preferences> {
            override val data = store
            override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
                transform(store.value).also { store.value = it }
        }
    )

    private val revolut = BankApp(packageName = SupportedBankApps.REVOLUT, addedAt = 5)
    private val upHellas =
        BankApp(packageName = EmailCards.UP_HELLAS, addedAt = 20, emailApp = EmailApps.GMAIL)

    @Test
    fun `an email card's app is never read as a bank app`() = runTest {
        // when
        prefs.updateApps { listOf(revolut, upHellas) }
        prefs.setEnabled(true, Instant.ofEpochMilli(10))

        // then
        prefs.allowedPackages.first() shouldBe mapOf(SupportedBankApps.REVOLUT to 10L)
        prefs.emailSources.first() shouldBe listOf(EmailSource(EmailApps.GMAIL, EmailCards.UP_HELLAS, 20))
    }

    @Test
    fun `an email app picked as a bank app is dropped`() = runTest {
        prefs.updateApps { listOf(BankApp(packageName = EmailApps.GMAIL)) }
        prefs.setEnabled(true, Instant.ofEpochMilli(10))

        prefs.apps.first().shouldBeEmpty()
        prefs.allowedPackages.first() shouldBe emptyMap()
        prefs.emailSources.first().shouldBeEmpty()
    }

    @Test
    fun `nothing is read while it's off`() = runTest {
        prefs.updateApps { listOf(revolut, upHellas) }

        prefs.allowedPackages.first() shouldBe emptyMap()
        prefs.emailSources.first().shouldBeEmpty()
    }
}

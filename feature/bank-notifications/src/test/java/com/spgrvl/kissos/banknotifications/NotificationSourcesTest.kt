package com.spgrvl.kissos.banknotifications

import com.spgrvl.kissos.domain.banknotification.EmailApps
import com.spgrvl.kissos.domain.banknotification.EmailCards
import com.spgrvl.kissos.domain.banknotification.EmailSource
import com.spgrvl.kissos.domain.banknotification.SupportedBankApps
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import org.junit.Test

class NotificationSourcesTest {
    private val sources = NotificationSources(
        apps = mapOf(SupportedBankApps.REVOLUT to 100),
        emails = listOf(EmailSource(EmailApps.GMAIL, EmailCards.UP_HELLAS, readFrom = 200)),
    )

    private fun mustNotRead(): String? = error("Read a notification it shouldn't have")

    @Test
    fun `reads the user's bank apps, from when they were picked`() {
        sources.sourceOf(SupportedBankApps.REVOLUT, 100, ::mustNotRead) shouldBe SupportedBankApps.REVOLUT
        sources.sourceOf(SupportedBankApps.REVOLUT, 99, ::mustNotRead).shouldBeNull()
    }

    @Test
    fun `reads nothing of other apps, not even the sender`() {
        sources.sourceOf("com.example.chat", 300, ::mustNotRead).shouldBeNull()
        sources.sourceOf(EmailApps.EM_CLIENT, 300, ::mustNotRead).shouldBeNull()
        sources.sourceOf(EmailApps.GMAIL, 199, ::mustNotRead).shouldBeNull()
        NotificationSources.None.sourceOf(EmailApps.GMAIL, 300, ::mustNotRead).shouldBeNull()
    }

    @Test
    fun `an email is the card's only if it's from the card's sender`() {
        sources.sourceOf(EmailApps.GMAIL, 200) { "Up Hellas" } shouldBe EmailCards.UP_HELLAS
        sources.sourceOf(EmailApps.GMAIL, 200) { " UP HELLAS " } shouldBe EmailCards.UP_HELLAS
        listOf("Maria", "Up Hellas offers", "Maria, Up Hellas", "", null).forEach { sender ->
            sources.sourceOf(EmailApps.GMAIL, 200) { sender }.shouldBeNull()
        }
    }
}

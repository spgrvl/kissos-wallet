package com.spgrvl.kissos.banknotifications

import com.google.testing.junit.testparameterinjector.TestParameter
import com.google.testing.junit.testparameterinjector.TestParameterInjector
import com.spgrvl.kissos.ui.testing.PaparazziScreenshotTest
import com.spgrvl.kissos.ui.testing.PaparazziTheme
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(TestParameterInjector::class)
class BankPaymentsPaparazziTest(
    @param:TestParameter
    private val theme: PaparazziTheme,
) : PaparazziScreenshotTest() {
    private val dark = theme == PaparazziTheme.Dark

    @Test
    fun `one payment`() {
        snapshot(theme) { DetectedPaymentsUiTest(dark = dark, count = 3) }
    }

    @Test
    fun `maybe the same purchase`() {
        snapshot(theme) { DetectedPaymentsUiTest(dark = dark, count = 1, maybeSame = true) }
    }

    @Test
    fun `list of payments`() {
        snapshot(theme) { DetectedPaymentsUiTest(dark = dark, count = 5) }
    }

    @Test
    fun `the user's cards`() {
        snapshot(theme) { BankNotificationsUiTest(dark = dark) }
    }

    @Test
    fun `notifications that were not recognised`(@TestParameter keep: Boolean) {
        snapshot(theme) { UnrecognisedNotificationsUiTest(dark = dark, keep = keep) }
    }

    @Test
    fun `a card read from emails`() {
        snapshot(theme) { BankCardUiTest(dark = dark) }
    }

    @Test
    fun `setting up a card`(@TestParameter step: SetupStep) {
        snapshot(theme) { BankCardSetupUiTest(dark = dark, step = step) }
    }
}

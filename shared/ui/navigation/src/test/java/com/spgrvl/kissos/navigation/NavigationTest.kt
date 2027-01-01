package com.spgrvl.kissos.navigation

import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import org.junit.Test

class NavigationTest {
    private val navigation = Navigation()

    @Test
    fun `going back is the same visit`() {
        navigation.navigateTo(SettingsScreen)
        val settings = navigation.currentVisitId!!
        navigation.navigateTo(AboutScreen)

        navigation.isInBackStack(settings) shouldBe true
        navigation.back()

        navigation.currentScreen shouldBe SettingsScreen
        navigation.currentVisitId shouldBe settings
    }

    @Test
    fun `opening a page again is a new visit`() {
        navigation.navigateTo(MainScreen)
        navigation.navigateTo(SettingsScreen)
        val first = navigation.currentVisitId!!
        navigation.back()
        navigation.navigateTo(SettingsScreen)

        navigation.currentVisitId shouldNotBe first
        navigation.isInBackStack(first) shouldBe false
    }
}

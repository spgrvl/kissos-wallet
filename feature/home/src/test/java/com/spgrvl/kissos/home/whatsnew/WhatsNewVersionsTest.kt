package com.spgrvl.kissos.home.whatsnew

import io.kotest.matchers.shouldBe
import org.junit.Test

class WhatsNewVersionsTest {
    private val available = listOf(221, 223, 225)

    @Test
    fun `a fresh install shows nothing`() {
        whatsNewVersions(available, lastSeen = null, current = 225, updated = false) shouldBe emptyList()
    }

    @Test
    fun `an update from a version that didn't record what was seen shows only the latest notes`() {
        whatsNewVersions(available, lastSeen = null, current = 223, updated = true) shouldBe listOf(223)
    }

    @Test
    fun `shows every version after the last one seen, newest first`() {
        whatsNewVersions(available, lastSeen = 221, current = 225, updated = true) shouldBe listOf(225, 223)
    }

    @Test
    fun `shows nothing when the latest notes were already seen`() {
        whatsNewVersions(available, lastSeen = 225, current = 225, updated = true) shouldBe emptyList()
    }

    @Test
    fun `a version without notes of its own shows the notes the user missed`() {
        whatsNewVersions(available, lastSeen = 221, current = 224, updated = true) shouldBe listOf(223)
    }

    @Test
    fun `never shows notes of newer versions`() {
        whatsNewVersions(available, lastSeen = null, current = 222, updated = true) shouldBe listOf(221)
    }
}

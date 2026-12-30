package com.spgrvl.kissos.wallet.ui.theme.modal

import io.kotest.matchers.shouldBe
import org.junit.Test

class DragOrderTest {
    private val rows = List(4) { RowSpan(index = it, offset = it * 100, size = 100) }

    @Test
    fun `a row that hasn't reached the middle of the next one stays`() {
        passed(top = 140f, row = rows[1], others = rows) shouldBe null
        passed(top = 60f, row = rows[1], others = rows) shouldBe null
    }

    @Test
    fun `a row goes past the ones whose middle it reaches`() {
        passed(top = 160f, row = rows[1], others = rows) shouldBe 2
        passed(top = 260f, row = rows[1], others = rows) shouldBe 3
        passed(top = 40f, row = rows[1], others = rows) shouldBe 0
    }

    @Test
    fun `it doesn't jump back after passing a taller row`() {
        val low = RowSpan(index = 0, offset = 0, size = 100)
        val tall = RowSpan(index = 1, offset = 100, size = 200)
        passed(top = 101f, row = low, others = listOf(low, tall)) shouldBe 1

        val passedTall = RowSpan(index = 0, offset = 0, size = 200)
        val moved = RowSpan(index = 1, offset = 200, size = 100)
        passed(top = 101f, row = moved, others = listOf(passedTall, moved)) shouldBe null
    }
}

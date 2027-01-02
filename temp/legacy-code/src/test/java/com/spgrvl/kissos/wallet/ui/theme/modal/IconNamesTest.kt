package com.spgrvl.kissos.wallet.ui.theme.modal

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainAll
import io.kotest.matchers.shouldBe
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class IconNamesTest {
    private val resources = File("../../shared/ui/core/src/main/res")
    private val greek = groups("values-el")
    private val english = groups("values")

    @Test
    fun `both languages have the same icons, each with its own name`() {
        greek.map { group -> group.icons.map { it.icon } } shouldBe english.map { group -> group.icons.map { it.icon } }
        listOf(greek, english).forEach { groups ->
            val icons = groups.flatMap { it.icons }
            icons.map { it.icon }.duplicates().shouldBeEmpty()
            icons.map { it.name }.duplicates().shouldBeEmpty()
        }
    }

    @Test
    fun `every icon has a picture`() {
        val pictures = resources.resolve("drawable").list().orEmpty().map { it.substringBeforeLast('.') }.toSet()
        greek.flatMap { it.icons }.map { it.icon }
            .filter { it !in pictures && "ic_custom_${it}_s" !in pictures }
            .shouldBeEmpty()
    }

    @Test
    fun `every picture stays in the release build`() {
        val keep = Regex("@drawable/([a-z_]+)\\*").findAll(resources.resolve("raw/keep.xml").readText())
            .map { it.groupValues[1] }.toList()
        greek.flatMap { it.icons }.map { if (it.icon.startsWith("ic_")) it.icon else "ic_custom_${it.icon}" }
            .filter { icon -> keep.none { icon.startsWith(it) } }
            .shouldBeEmpty()
    }

    @Test
    fun `a search finds an icon without accents, by another word or by its group`() {
        greek.search("καφες").names() shouldContainAll listOf("Καφές", "Ζεστός καφές")
        greek.search("σούπερ μάρκετ").names() shouldContainAll listOf("Μπακάλικο", "Καρότσι")
        greek.search("φαγητό").names() shouldContainAll listOf("Κρασί", "Πίτσα")
        greek.search("payzy").names() shouldBe listOf("Magenta Pay")
        greek.search("δεν υπάρχει").shouldBeEmpty()
    }

    private fun List<IconGroup>.names() = flatMap { it.icons }.map { it.name }

    private fun List<String>.duplicates() = groupingBy { it }.eachCount().filterValues { it > 1 }.keys

    private fun groups(folder: String): List<IconGroup> {
        val names = resources.resolve("$folder/icons.xml")
        val xml = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(names)
        val arrays = xml.getElementsByTagName("string-array")
        return List(arrays.length) { index ->
            val items = arrays.item(index).childNodes
            iconGroup(List(items.length) { items.item(it) }.filter { it.nodeName == "item" }.map { it.textContent })
        }
    }
}

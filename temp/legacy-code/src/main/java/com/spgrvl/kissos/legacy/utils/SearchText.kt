package com.spgrvl.kissos.legacy.utils

import java.text.Normalizer

private val Accents = Regex("\\p{Mn}+")
private val Spaces = Regex("\\s+")

/** Without what people skip when they search: accents, capitals, the final sigma, € and the decimal comma. */
fun String.forSearch(): String = Normalizer.normalize(this, Normalizer.Form.NFD)
    .replace(Accents, "")
    .lowercase()
    .replace('ς', 'σ')
    .replace(',', '.')
    .replace('€', ' ')

/** The words of a search, prepared with [forSearch]. */
fun String.searchWords(): List<String> = forSearch().split(Spaces).map { it.trim('.') }.filter { it.isNotEmpty() }

/** Whether every word of [query] is in [searchable], a text already prepared with [forSearch]. */
fun matchesSearch(searchable: String, query: String): Boolean = query.searchWords().all { it in searchable }

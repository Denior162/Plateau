package com.zghonnyk.domain

import kotlin.random.Random

private val consonants = listOf('k', 'p', 't', 'm', 'n', 's', 'l', 'r', 'b', 'd', 'g', 'v', 'z')
private val vowels = listOf('a', 'i', 'o', 'u', 'e')

private val cyrillicMap = mapOf(
    'k' to 'к', 'p' to 'п', 't' to 'т', 'm' to 'м', 'n' to 'н', 's' to 'с',
    'l' to 'л', 'r' to 'р', 'b' to 'б', 'd' to 'д', 'g' to 'г', 'v' to 'в', 'z' to 'з',
    'a' to 'а', 'i' to 'и', 'o' to 'о', 'u' to 'у', 'e' to 'е'
)

private val latinMap = cyrillicMap.entries.associate { (latin, cyrillic) -> cyrillic to latin }

private fun syllable(random: Random): String =
    "${consonants.random(random)}${vowels.random(random)}"

private fun closedSyllable(random: Random): String =
    "${syllable(random)}${consonants.random(random)}"

private fun bodySyllables(random: Random, count: Int): String =
    (0 until count).joinToString("") { syllable(random) }

private fun lastSyllable(random: Random): String =
    if (random.nextBoolean()) closedSyllable(random) else "${consonants.random(random)}o"

private fun rawName(random: Random, syllableCount: Int): String =
    bodySyllables(random, syllableCount - 1) + lastSyllable(random)

private fun transliterate(raw: String, useCyrillic: Boolean): String =
    if (!useCyrillic) raw else raw.map(cyrillicMap::getValue).joinToString("")

private fun toLatin(name: String): String =
    name.lowercase().map { latinMap[it] ?: it }.joinToString("")

private fun normalizeForComparison(name: String): String =
    toLatin(name).removeSuffix("o")

private fun findUniqueRawName(random: Random, normalizedExisting: Set<String>): String? =
    generateSequence { rawName(random, random.nextInt(2, 4)) }
        .take(100)
        .firstOrNull { normalizeForComparison(it) !in normalizedExisting }

fun generatePlantName(random: Random, useCyrillic: Boolean, existingNames: Set<String>): String? =
    findUniqueRawName(random, existingNames.map(::normalizeForComparison).toSet())
        ?.let { transliterate(it, useCyrillic) }
        ?.replaceFirstChar(Char::uppercase)
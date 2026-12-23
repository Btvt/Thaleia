package com.paper.thaleia.ui

import kotlin.random.Random

private val NAME_TOKEN = Regex("\\{(prénom|name)\\}")

/**
 * Replaces the name placeholder in a pregnancy message.
 * When no name is set, vocative forms are removed and the first letter is kept capitalized.
 */
fun formatPregnancyMessage(message: String, babyName: String, fallbackName: String): String {
    val name = babyName.trim()
    if (name.isNotEmpty()) {
        return NAME_TOKEN.replace(message, name)
    }
    val leadingVocative = message.startsWith("{prénom},") || message.startsWith("{name},")
    var text = message.replace(Regex("^\\{(prénom|name)\\},\\s*"), "")
    text = text.replace(Regex(",\\s*\\{(prénom|name)\\}"), "")
    text = NAME_TOKEN.replace(text, fallbackName)
    if (leadingVocative) {
        text = text.replaceFirstChar { char ->
            if (char.isLowerCase()) char.titlecase() else char.toString()
        }
    }
    return text
}

/** Next message index in a pool, different from the current one. */
fun nextPregnancyMessageIndex(size: Int, current: Int, random: Random = Random.Default): Int {
    if (size <= 1) return 0
    val offset = 1 + random.nextInt(size - 1)
    return (current + offset) % size
}

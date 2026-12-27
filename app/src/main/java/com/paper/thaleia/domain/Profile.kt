package com.paper.thaleia.domain

import kotlin.random.Random

/** Saved local profile: a name and an avatar (pixel identicon seed or imported photo). */
data class Profile(
    val id: String,
    val name: String,
    val avatarSeed: Int = 0,
    val photoFileName: String? = null,
)

/** Id given to the first profile. Matches the Room migration default for old rows. */
const val DEFAULT_PROFILE_ID = "p1"

const val MAX_PROFILE_NAME_LENGTH = 40

fun randomAvatarSeed(): Int = Random.nextInt()

/** Safe file-system name built from the profile name. */
fun sanitizeFileName(name: String): String {
    val cleaned = name.trim()
        .map { character ->
            if (character.isLetterOrDigit() || character == '-' || character == '_') character else '_'
        }
        .joinToString("")
        .trim('_')
        .take(40)
    return cleaned.ifBlank { "profile" }
}

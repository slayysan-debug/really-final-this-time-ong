package com.akira.island.service

import java.util.Locale

internal const val SPOTIFY_PACKAGE = "com.spotify.music"

private val addIds = setOf("add_to_liked_songs", "add_to_library", "add_to_your_library", "add_to_collection", "save_to_library", "save_to_liked_songs", "save", "like")
private val removeIds = setOf("remove_from_liked_songs", "remove_from_library", "remove_from_your_library", "remove_from_collection", "unsave", "unlike")
private val addLabels = setOf("add to liked songs", "add to your library", "add to library", "add to collection", "save to your library", "save to liked songs", "save", "like",
    "сохранить", "сохранить в медиатеку", "добавить в любимые треки", "добавить в понравившиеся", "добавить в медиатеку", "добавить в мою медиатеку", "нравится", "додати до вподобаних пісень", "додати до медіатеки", "зберегти", "зберегти до медіатеки")
private val removeLabels = setOf("remove from liked songs", "remove from your library", "remove from library", "remove from collection", "unsave", "unlike",
    "удалить из понравившихся", "убрать из понравившихся",
    "удалить из любимых треков", "убрать из любимых треков", "удалить из медиатеки", "убрать из медиатеки", "убрать отметку «нравится»",
    "видалити з уподобаних пісень", "видалити з медіатеки")

/** Null when this action does not explicitly save or unsave the current item. */
internal fun spotifySavedState(id: String, label: CharSequence?): Boolean? {
    val action = id.substringAfterLast('.').trim().lowercase(Locale.ROOT)
    val name = label?.toString()?.trim()?.lowercase(Locale.ROOT)
    return when {
        action in removeIds -> true
        action in addIds -> false
        name in removeLabels -> true
        name in addLabels -> false
        else -> null
    }
}

internal fun spotifyNotificationMatches(
    notificationTitle: String,
    notificationText: String,
    title: String,
    artist: String,
    album: String?,
): Boolean {
    if (!notificationTitle.equals(title.trim(), ignoreCase = true)) return false
    val currentArtist = artist.trim()
    if (notificationText.equals(currentArtist, ignoreCase = true)) return true
    if (album.isNullOrBlank() || currentArtist.isBlank()) return false
    return listOf(" • ", " · ", " — ").any { separator ->
        notificationText.equals(currentArtist + separator + album.trim(), ignoreCase = true)
    }
}

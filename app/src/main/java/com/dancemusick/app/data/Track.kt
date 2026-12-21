package com.dancemusick.app.data

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val thumbnail: String,
    val durationSec: Int = 0,
    val views: String = ""
) {
    val durationText: String get() = formatDuration(durationSec)
}

fun formatDuration(totalSec: Int): String {
    if (totalSec <= 0) return "LIVE"
    return "%d:%02d".format(totalSec / 60, totalSec % 60)
}

/** Convert YouTube ISO-8601 durations (PT3M45S) to seconds. */
fun parseIso8601Duration(iso: String): Int {
    var seconds = 0
    var number = ""
    for (character in iso) {
        when {
            character.isDigit() -> number += character
            character == 'H' -> { seconds += (number.toIntOrNull() ?: 0) * 3600; number = "" }
            character == 'M' -> { seconds += (number.toIntOrNull() ?: 0) * 60; number = "" }
            character == 'S' -> { seconds += number.toIntOrNull() ?: 0; number = "" }
        }
    }
    return seconds
}

fun youtubeThumb(videoId: String): String = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"

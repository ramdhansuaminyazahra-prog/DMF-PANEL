package com.dancemusick.app.data

import com.dancemusick.app.data.api.YouTubeApi
import com.dancemusick.app.data.api.VideoItem
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.Locale

class MusicRepository(private val apiKey: String) {
    private val api: YouTubeApi by lazy {
        val logger = HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC }
        Retrofit.Builder()
            .baseUrl("https://www.googleapis.com/")
            .client(OkHttpClient.Builder().addInterceptor(logger).build())
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(YouTubeApi::class.java)
    }

    suspend fun search(query: String): List<Track> {
        require(apiKey.isNotBlank()) { "Tambahkan YouTube API key di Settings terlebih dahulu." }
        val response = api.search(query = query, maxResults = 20, apiKey = apiKey)
        val base = response.items.mapNotNull { item ->
            val id = item.id?.videoId?.takeIf { it.matches(Regex("[A-Za-z0-9_-]{11}")) }
                ?: return@mapNotNull null
            val snippet = item.snippet
            Track(
                id = id,
                title = snippet?.title.orEmpty().stripHtml(),
                artist = snippet?.channelTitle ?: "YouTube Music",
                thumbnail = snippet?.thumbnails?.high?.url
                    ?: snippet?.thumbnails?.medium?.url
                    ?: youtubeThumb(id)
            )
        }
        if (base.isEmpty()) return base
        return runCatching {
            val details = api.videoDetails(ids = base.joinToString(",") { it.id }, apiKey = apiKey)
                .items.associateBy { it.id }
            base.map { track ->
                val detail: VideoItem? = details[track.id]
                track.copy(
                    durationSec = parseIso8601Duration(detail?.contentDetails?.duration.orEmpty()),
                    views = compactCount(detail?.statistics?.viewCount)
                )
            }
        }.getOrDefault(base)
    }

    private fun String.stripHtml(): String =
        replace(Regex("<[^>]*>"), "").replace("&amp;", "&").replace("&#39;", "'")
            .replace("&quot;", "\"").replace("&lt;", "<").replace("&gt;", ">")

    private fun compactCount(raw: String?): String {
        val count = raw?.toLongOrNull() ?: return ""
        return when {
            count >= 1_000_000_000 -> String.format(Locale.US, "%.1fB", count / 1_000_000_000.0)
            count >= 1_000_000 -> String.format(Locale.US, "%.1fM", count / 1_000_000.0)
            count >= 1_000 -> String.format(Locale.US, "%.1fK", count / 1_000.0)
            else -> count.toString()
        }
    }
}

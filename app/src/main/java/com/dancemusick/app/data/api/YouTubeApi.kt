package com.dancemusick.app.data.api

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * YouTube Data API v3 — https://developers.google.com/youtube/v3
 *
 * Butuh API key dari Google Cloud Console (YouTube Data API v3).
 * Key diisi lewat Settings, secrets.properties, Gradle property, atau environment variable.
 */
interface YouTubeApi {

    /** Cari video musik: GET /youtube/v3/search */
    @GET("youtube/v3/search")
    suspend fun search(
        @Query("part") part: String = "snippet",
        @Query("type") type: String = "video",
        @Query("videoCategoryId") videoCategoryId: String = "10", // 10 = Music
        @Query("q") query: String,
        @Query("maxResults") maxResults: Int = 20,
        @Query("order") order: String = "relevance",
        @Query("key") apiKey: String
    ): SearchResponse

    /** Detail durasi + statistik: GET /youtube/v3/videos */
    @GET("youtube/v3/videos")
    suspend fun videoDetails(
        @Query("part") part: String = "contentDetails,statistics,snippet",
        @Query("id") ids: String,
        @Query("key") apiKey: String
    ): VideoDetailsResponse
}

// ---------- DTO search ----------
data class SearchResponse(
    @SerializedName("items") val items: List<SearchItem> = emptyList()
)

data class SearchItem(
    @SerializedName("id") val id: IdObj? = null,
    @SerializedName("snippet") val snippet: Snippet? = null
)

data class IdObj(
    @SerializedName("videoId") val videoId: String? = null
)

data class Snippet(
    @SerializedName("title") val title: String? = null,
    @SerializedName("channelTitle") val channelTitle: String? = null,
    @SerializedName("thumbnails") val thumbnails: Thumbnails? = null
)

data class Thumbnails(
    @SerializedName("high") val high: Thumb? = null,
    @SerializedName("medium") val medium: Thumb? = null,
    @SerializedName("default") val default: Thumb? = null
)

data class Thumb(
    @SerializedName("url") val url: String? = null
)

// ---------- DTO videos ----------
data class VideoDetailsResponse(
    @SerializedName("items") val items: List<VideoItem> = emptyList()
)

data class VideoItem(
    @SerializedName("id") val id: String? = null,
    @SerializedName("contentDetails") val contentDetails: ContentDetails? = null,
    @SerializedName("statistics") val statistics: Statistics? = null
)

data class ContentDetails(
    @SerializedName("duration") val duration: String? = null
)

data class Statistics(
    @SerializedName("viewCount") val viewCount: String? = null
)

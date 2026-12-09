package com.pirachest.android.core.tmdb

import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

/**
 * Transport only. Movies and TV each have their own catalogue client built on this,
 * so neither feature knows about the other.
 *
 * Defaults to the proxy the desktop app uses (no API key in the APK). To use your own key,
 * set HOST to api.themoviedb.org, and add `api_key` to the query in [get].
 */
class TmdbHttp(private val client: OkHttpClient) {

    fun get(path: String, vararg params: Pair<String, String>): JSONObject {
        val url = HttpUrl.Builder().scheme("https").host(HOST)
            .addPathSegments(PREFIX + path.trimStart('/'))
            .apply { params.forEach { (k, v) -> addQueryParameter(k, v) } }
            .build()
        val body = client.newCall(Request.Builder().url(url).header("Accept", "application/json").build())
            .execute().use { resp ->
                if (!resp.isSuccessful) error("TMDB HTTP ${resp.code}")
                resp.body?.string().orEmpty()
            }
        return JSONObject(body)
    }

    fun results(path: String, vararg params: Pair<String, String>): List<JSONObject> {
        val arr = get(path, *params).optJSONArray("results") ?: return emptyList()
        return List(arr.length()) { arr.getJSONObject(it) }
    }

    companion object {
        private const val HOST = "tmdb-proxy.justrun.workers.dev"
        private const val PREFIX = "3/"
        private const val IMG = "https://image.tmdb.org/t/p"

        fun poster(path: String?) = path?.takeIf { it.startsWith("/") }?.let { "$IMG/w342$it" }
        fun backdrop(path: String?) = path?.takeIf { it.startsWith("/") }?.let { "$IMG/w780$it" }
        fun still(path: String?) = path?.takeIf { it.startsWith("/") }?.let { "$IMG/w300$it" }
    }
}

fun JSONObject.str(key: String): String? =
    if (isNull(key)) null else optString(key).takeIf { it.isNotBlank() && it != "null" }

fun JSONArray?.names(): List<String> =
    if (this == null) emptyList() else buildList { for (i in 0 until length()) optJSONObject(i)?.str("name")?.let(::add) }

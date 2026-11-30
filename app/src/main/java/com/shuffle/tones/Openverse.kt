package com.shuffle.tones

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Free Creative Commons sounds via the Openverse API (Freesound + Wikimedia). No account needed. */
object Openverse {
    const val UA = "ToneRoulette/1.0 (Android; personal ringtone shuffler)"

    suspend fun search(query: String, page: Int = 1): List<SoundHit> = withContext(Dispatchers.IO) {
        try {
            fetch(query, page, "&source=freesound,wikimedia_audio")
        } catch (e: Exception) {
            fetch(query, page, "")
        }
    }

    private fun JSONObject.str(k: String): String = if (isNull(k)) "" else optString(k)

    private fun fetch(query: String, page: Int, extra: String): List<SoundHit> {
        val q = URLEncoder.encode(query, "UTF-8")
        val url = URL("https://api.openverse.org/v1/audio/?q=$q&page_size=20&page=$page$extra")
        val c = (url.openConnection() as HttpURLConnection).apply {
            setRequestProperty("User-Agent", UA)
            setRequestProperty("Accept", "application/json")
            connectTimeout = 15000
            readTimeout = 20000
        }
        try {
            val code = c.responseCode
            if (code !in 200..299) throw IOException("Sound library said $code")
            val body = c.inputStream.bufferedReader().use { it.readText() }
            val arr = JSONObject(body).optJSONArray("results") ?: return emptyList()
            val out = ArrayList<SoundHit>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val u = o.str("url")
                if (u.isBlank()) continue
                val dur = if (o.isNull("duration")) null else o.optLong("duration")
                if (dur != null && dur > 90_000) continue // way too long for a tone
                val lic = o.str("license").lowercase()
                val licText = if (lic == "cc0") "CC0" else if (lic == "pdm") "Public domain" else
                    ("CC " + lic.uppercase() + " " + o.str("license_version")).trim()
                out += SoundHit(
                    id = o.str("id").ifBlank { u.hashCode().toString() },
                    title = o.str("title").ifBlank { "Untitled" },
                    creator = o.str("creator").ifBlank { "Unknown" },
                    license = licText,
                    url = u,
                    durationMs = dur,
                    source = o.str("source"),
                    filetype = o.str("filetype").ifBlank { null },
                    vibe = query,
                )
            }
            return out
        } finally {
            c.disconnect()
        }
    }
}

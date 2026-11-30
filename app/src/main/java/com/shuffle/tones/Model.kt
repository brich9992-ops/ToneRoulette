package com.shuffle.tones

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

enum class Kind { RING, MSG }

/** Each sound gets a mood based on the vibe you found it with. The Mood Dial filters by these. */
enum class Mood(val label: String, val emoji: String, val vibes: List<String>) {
    CHILL("Chill", "🌊", listOf("chime", "marimba", "kalimba", "harp", "bell", "birds", "glass", "xylophone", "piano")),
    HYPE("Hype", "🔥", listOf("synth", "funk", "drum loop", "guitar riff", "laser", "bass", "brass")),
    RETRO("Retro", "👾", listOf("8-bit", "retro game", "coin", "blip", "arcade", "chiptune")),
    WILD("Wild", "🤪", listOf("boing", "bubble", "quack", "robot", "whistle", "cartoon", "pop")),
    MINE("Mine", "📁", emptyList());

    companion object {
        fun forQuery(q: String): Mood {
            val s = q.lowercase()
            return entries.firstOrNull { m -> m.vibes.any { s.contains(it) } } ?: WILD
        }
        val pickable = listOf(CHILL, HYPE, RETRO, WILD)
    }
}

data class Tone(
    val id: String,
    val title: String,
    val creator: String,
    val license: String,
    val uri: String,
    val kind: Kind,
    val source: String,
    val mood: Mood,
    val fav: Boolean = false,
)

data class SoundHit(
    val id: String,
    val title: String,
    val creator: String,
    val license: String,
    val url: String,
    val durationMs: Long?,
    val source: String,
    val filetype: String?,
    val vibe: String,
)

object Store {
    private fun p(c: Context) = c.getSharedPreferences("toneroulette", Context.MODE_PRIVATE)

    fun tones(c: Context): List<Tone> {
        val arr = try {
            JSONArray(p(c).getString("pool", "[]") ?: "[]")
        } catch (e: Exception) {
            JSONArray()
        }
        val out = ArrayList<Tone>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            try {
                out += Tone(
                    id = o.getString("id"),
                    title = o.optString("title"),
                    creator = o.optString("creator"),
                    license = o.optString("license"),
                    uri = o.getString("uri"),
                    kind = Kind.valueOf(o.getString("kind")),
                    source = o.optString("source"),
                    mood = runCatching { Mood.valueOf(o.optString("mood")) }.getOrDefault(Mood.WILD),
                    fav = o.optBoolean("fav", false),
                )
            } catch (_: Exception) {
            }
        }
        return out
    }

    private fun save(c: Context, list: List<Tone>) {
        val arr = JSONArray()
        list.forEach { t ->
            arr.put(JSONObject().apply {
                put("id", t.id); put("title", t.title); put("creator", t.creator)
                put("license", t.license); put("uri", t.uri); put("kind", t.kind.name)
                put("source", t.source); put("mood", t.mood.name); put("fav", t.fav)
            })
        }
        p(c).edit().putString("pool", arr.toString()).apply()
    }

    @Synchronized
    fun upsert(c: Context, t: Tone) {
        val list = tones(c).toMutableList()
        val i = list.indexOfFirst { it.id == t.id }
        if (i >= 0) list[i] = t else list += t
        save(c, list)
    }

    @Synchronized
    fun remove(c: Context, id: String) = save(c, tones(c).filter { it.id != id })

    fun autoOn(c: Context) = p(c).getBoolean("auto", false)
    fun setAutoOn(c: Context, v: Boolean) = p(c).edit().putBoolean("auto", v).apply()

    fun interval(c: Context) = p(c).getLong("interval", 180L)
    fun setInterval(c: Context, v: Long) = p(c).edit().putLong("interval", v).apply()

    fun nightMode(c: Context) = p(c).getBoolean("night", true)
    fun setNightMode(c: Context, v: Boolean) = p(c).edit().putBoolean("night", v).apply()

    fun mystery(c: Context) = p(c).getBoolean("mystery", false)
    fun setMystery(c: Context, v: Boolean) = p(c).edit().putBoolean("mystery", v).apply()

    fun moods(c: Context): Set<Mood> {
        val raw = p(c).getStringSet("moods", null) ?: return Mood.entries.toSet()
        return raw.mapNotNull { runCatching { Mood.valueOf(it) }.getOrNull() }.toSet()
    }
    fun setMoods(c: Context, v: Set<Mood>) = p(c).edit().putStringSet("moods", v.map { it.name }.toSet()).apply()

    fun lastId(c: Context, k: Kind): String? = p(c).getString("last_" + k.name, null)
    fun setLastId(c: Context, k: Kind, id: String) = p(c).edit().putString("last_" + k.name, id).apply()

    fun spins(c: Context) = p(c).getInt("spins", 0)
    fun bumpSpins(c: Context) = p(c).edit().putInt("spins", spins(c) + 1).apply()
}

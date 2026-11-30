package com.shuffle.tones

import android.app.Application
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

class ToneVM(app: Application) : AndroidViewModel(app) {
    private val ctx: Application get() = getApplication()

    val pool = mutableStateListOf<Tone>()
    val results = mutableStateListOf<SoundHit>()
    val installing = mutableStateListOf<String>()

    var query by mutableStateOf("chime")
    var searching by mutableStateOf(false)
    var busy by mutableStateOf<String?>(null)
    var canWrite by mutableStateOf(false)
    var autoOn by mutableStateOf(false)
    var interval by mutableStateOf(180L)
    var nightMode by mutableStateOf(true)
    var mystery by mutableStateOf(false)
    var moods by mutableStateOf(setOf<Mood>())
    var nowRing by mutableStateOf("…")
    var nowMsg by mutableStateOf("…")
    var spins by mutableStateOf(0)
    var spinning by mutableStateOf(false)
    var playingKey by mutableStateOf<String?>(null)
    var toast by mutableStateOf<String?>(null)

    private var player: MediaPlayer? = null

    init {
        autoOn = Store.autoOn(ctx)
        interval = Store.interval(ctx)
        nightMode = Store.nightMode(ctx)
        mystery = Store.mystery(ctx)
        moods = Store.moods(ctx)
        refresh()
        search("chime")
    }

    fun refresh() {
        canWrite = Settings.System.canWrite(ctx)
        pool.clear()
        pool.addAll(Store.tones(ctx))
        nowRing = Shuffler.currentTitle(ctx, Kind.RING)
        nowMsg = Shuffler.currentTitle(ctx, Kind.MSG)
        spins = Store.spins(ctx)
    }

    fun count(kind: Kind) = pool.count { it.kind == kind }
    fun has(hit: SoundHit, kind: Kind) = pool.any { it.id == "${hit.id}-${kind.name}" }

    fun search(q: String) {
        val clean = q.trim()
        if (clean.isEmpty()) return
        query = clean
        viewModelScope.launch {
            searching = true
            try {
                val r = Openverse.search(clean, 1)
                results.clear()
                results.addAll(r)
                if (r.isEmpty()) toast = "Nothing for \"$clean\". Try another vibe"
            } catch (e: Exception) {
                toast = "Couldn't reach the sound library. Check your connection"
            } finally {
                searching = false
            }
        }
    }

    fun add(hit: SoundHit, kind: Kind) {
        val key = "${hit.id}-${kind.name}"
        if (has(hit, kind) || key in installing) return
        installing.add(key)
        viewModelScope.launch {
            try {
                val t = ToneInstaller.installHit(ctx, hit, kind)
                Store.upsert(ctx, t)
                pool.add(t)
                toast = (if (kind == Kind.RING) "📞 " else "💬 ") + "Added \"${t.title.take(30)}\""
            } catch (e: Exception) {
                toast = "Couldn't grab that one: ${e.message ?: "unknown error"}"
            } finally {
                installing.remove(key)
            }
        }
    }

    fun addLocal(uri: Uri, kind: Kind) {
        viewModelScope.launch {
            busy = "Importing your sound…"
            try {
                val t = ToneInstaller.installLocal(ctx, uri, kind)
                Store.upsert(ctx, t)
                pool.add(t)
                toast = "Added \"${t.title.take(30)}\""
            } catch (e: Exception) {
                toast = "Couldn't import that file"
            } finally {
                busy = null
            }
        }
    }

    fun remove(t: Tone) {
        if (playingKey == t.id) stop()
        ToneInstaller.delete(ctx, t.uri)
        Store.remove(ctx, t.id)
        pool.removeAll { it.id == t.id }
        toast = "💀 Banished \"${t.title.take(30)}\""
    }

    fun toggleFav(t: Tone) {
        val n = t.copy(fav = !t.fav)
        Store.upsert(ctx, n)
        val i = pool.indexOfFirst { it.id == t.id }
        if (i >= 0) pool[i] = n
    }

    fun setNow(t: Tone) {
        if (!canWrite) { toast = "Give ToneRoulette permission first (Spin tab)"; return }
        if (Shuffler.apply(ctx, t)) {
            toast = "Set \"${t.title.take(30)}\" as your " + (if (t.kind == Kind.RING) "ringtone" else "message tone")
            refresh()
        } else toast = "Android wouldn't accept that one"
    }

    fun spin() {
        if (spinning) return
        if (!canWrite) { toast = "Tap \"Grant permission\" first so I can change your tones"; return }
        spinning = true
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) { Shuffler.spin(ctx) }
            kotlinx.coroutines.delay(1300) // let the wheel finish its dramatic spin
            spinning = false
            refresh()
            toast = res.note
        }
    }

    fun setAuto(on: Boolean) { autoOn = on; Store.setAutoOn(ctx, on); Scheduler.apply(ctx) }
    fun setEvery(min: Long) { interval = min; Store.setInterval(ctx, min); if (autoOn) Scheduler.apply(ctx) }
    fun setNight(on: Boolean) { nightMode = on; Store.setNightMode(ctx, on) }
    fun setMysteryMode(on: Boolean) { mystery = on; Store.setMystery(ctx, on) }
    fun toggleMood(m: Mood) {
        val n = if (m in moods) moods - m else moods + m
        moods = n
        Store.setMoods(ctx, n)
    }

    /** One tap: grab a fresh batch of sounds that fit each pool, from the moods you have switched on. */
    fun lucky() {
        if (busy != null) return
        viewModelScope.launch {
            busy = "Digging up fresh sounds…"
            var added = 0
            try {
                val active = Mood.pickable.filter { it in moods }.ifEmpty { Mood.pickable }
                val vibesAll = active.flatMap { it.vibes }
                for (kind in listOf(Kind.MSG, Kind.RING)) {
                    var got = 0
                    val vibes = (vibesAll.shuffled() + (if (kind == Kind.MSG) "notification" else "ringtone")).take(5)
                    for (v in vibes) {
                        if (got >= 4) break
                        var hits = try { Openverse.search(v, Random.nextInt(1, 4)) } catch (e: Exception) { emptyList() }
                        if (hits.isEmpty()) hits = try { Openverse.search(v, 1) } catch (e: Exception) { emptyList() }
                        val fits = hits.filter { fits(it, kind) && !has(it, kind) }.shuffled().take(2)
                        for (h in fits) {
                            if (got >= 4) break
                            busy = "Grabbing \"${h.title.take(22)}\"…"
                            try {
                                val t = ToneInstaller.installHit(ctx, h, kind)
                                Store.upsert(ctx, t)
                                pool.add(t)
                                got++; added++
                            } catch (_: Exception) {
                            }
                        }
                    }
                }
                toast = if (added > 0) "🎉 $added fresh sounds added to your pools" else "Couldn't grab sounds right now. Try again in a minute"
            } finally {
                busy = null
            }
        }
    }

    private fun fits(h: SoundHit, kind: Kind): Boolean {
        val d = h.durationMs ?: return false
        return if (kind == Kind.MSG) d in 300L..6000L else d in 4000L..60000L
    }

    fun preview(key: String, source: String) {
        if (playingKey == key) { stop(); return }
        stop()
        try {
            val mp = MediaPlayer()
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            mp.setDataSource(ctx, Uri.parse(source), mapOf("User-Agent" to Openverse.UA))
            mp.setOnPreparedListener { it.start() }
            mp.setOnCompletionListener { stop() }
            mp.setOnErrorListener { _, _, _ ->
                stop()
                toast = "Can't play that one"
                true
            }
            mp.prepareAsync()
            player = mp
            playingKey = key
        } catch (e: Exception) {
            stop()
            toast = "Can't play that one"
        }
    }

    fun stop() {
        try { player?.release() } catch (_: Exception) {}
        player = null
        playingKey = null
    }

    override fun onCleared() {
        stop()
        super.onCleared()
    }
}

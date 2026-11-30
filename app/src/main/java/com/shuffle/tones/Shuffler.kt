package com.shuffle.tones

import android.content.Context
import android.media.RingtoneManager
import android.net.Uri
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.widget.Toast
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.util.Calendar
import java.util.concurrent.TimeUnit
import kotlin.random.Random

data class SpinResult(val ring: Tone?, val msg: Tone?, val note: String)

object Shuffler {
    fun isNight(): Boolean {
        val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return h >= 22 || h < 7
    }

    fun spin(ctx: Context): SpinResult {
        if (!Settings.System.canWrite(ctx)) return SpinResult(null, null, "Give ToneRoulette permission first")
        val pool = Store.tones(ctx)
        val ring = pickAndSet(ctx, pool, Kind.RING)
        val msg = pickAndSet(ctx, pool, Kind.MSG)
        if (ring == null && msg == null) return SpinResult(null, null, "Your pools are empty. Hit Discover and add some sounds")
        Store.bumpSpins(ctx)
        val night = Store.nightMode(ctx) && isNight()
        val note = when {
            Store.mystery(ctx) -> "🤫 New tones locked in. You'll find out when it rings"
            night -> "🌙 Night Mode: kept it chill"
            else -> listOfNotNull(ring?.let { "📞 ${it.title}" }, msg?.let { "💬 ${it.title}" }).joinToString("   ")
        }
        return SpinResult(ring, msg, note)
    }

    private fun candidates(ctx: Context, pool: List<Tone>, kind: Kind): List<Tone> {
        val all = pool.filter { it.kind == kind }
        if (all.isEmpty()) return all
        if (Store.nightMode(ctx) && isNight()) {
            val calm = all.filter { it.mood == Mood.CHILL || it.mood == Mood.MINE }
            if (calm.isNotEmpty()) return calm
        }
        val moods = Store.moods(ctx)
        val byMood = all.filter { it.mood in moods }
        return byMood.ifEmpty { all }
    }

    private fun pickAndSet(ctx: Context, pool: List<Tone>, kind: Kind): Tone? {
        var list = candidates(ctx, pool, kind)
        if (list.isEmpty()) return null
        val last = Store.lastId(ctx, kind)
        if (list.size > 1) list = list.filter { it.id != last }
        // Hearted tones come up 3x as often.
        val total = list.fold(0) { acc, t -> acc + (if (t.fav) 3 else 1) }
        var r = Random.nextInt(total)
        var pick = list.last()
        for (t in list) {
            r -= if (t.fav) 3 else 1
            if (r < 0) { pick = t; break }
        }
        return if (apply(ctx, pick)) pick else null
    }

    fun apply(ctx: Context, t: Tone): Boolean = try {
        val type = if (t.kind == Kind.RING) RingtoneManager.TYPE_RINGTONE else RingtoneManager.TYPE_NOTIFICATION
        RingtoneManager.setActualDefaultRingtoneUri(ctx, type, Uri.parse(t.uri))
        Store.setLastId(ctx, t.kind, t.id)
        true
    } catch (e: Exception) {
        false
    }

    fun currentTitle(ctx: Context, kind: Kind): String = try {
        val type = if (kind == Kind.RING) RingtoneManager.TYPE_RINGTONE else RingtoneManager.TYPE_NOTIFICATION
        val u = RingtoneManager.getActualDefaultRingtoneUri(ctx, type)
        if (u == null) "Silent" else {
            val base = u.toString().substringBefore('?')
            Store.tones(ctx).firstOrNull { it.uri == base }?.title
                ?: RingtoneManager.getRingtone(ctx, u)?.getTitle(ctx)
                ?: "Phone default"
        }
    } catch (e: Exception) {
        "Phone default"
    }
}

object Scheduler {
    private const val NAME = "tone-shuffle"

    fun apply(ctx: Context) {
        val wm = WorkManager.getInstance(ctx)
        if (Store.autoOn(ctx)) {
            val req = PeriodicWorkRequestBuilder<ShuffleWorker>(Store.interval(ctx), TimeUnit.MINUTES).build()
            wm.enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE, req)
        } else {
            wm.cancelUniqueWork(NAME)
        }
    }
}

class ShuffleWorker(ctx: Context, params: WorkerParameters) : Worker(ctx, params) {
    override fun doWork(): Result {
        Shuffler.spin(applicationContext)
        return Result.success()
    }
}

/** Quick Settings tile: one tap from the notification shade = fresh tones. */
class ShuffleTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            state = Tile.STATE_ACTIVE
            label = "Spin tones"
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val res = Shuffler.spin(applicationContext)
        Toast.makeText(applicationContext, "🎰 " + res.note, Toast.LENGTH_LONG).show()
    }
}

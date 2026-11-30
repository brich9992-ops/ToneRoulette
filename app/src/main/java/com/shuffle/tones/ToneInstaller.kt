package com.shuffle.tones

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL

/** Downloads sounds and saves them into the phone's Ringtones / Notifications folders so Android can use them. */
object ToneInstaller {
    private const val MAX_BYTES = 12 * 1024 * 1024

    suspend fun installHit(ctx: Context, hit: SoundHit, kind: Kind): Tone = withContext(Dispatchers.IO) {
        val c = open(hit.url)
        try {
            val ext = extFor(c.contentType, hit.url, hit.filetype)
            val bytes = c.inputStream.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                var total = 0
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    total += n
                    if (total > MAX_BYTES) throw IOException("That sound is too big")
                    out.write(buf, 0, n)
                }
                out.toByteArray()
            }
            if (bytes.size < 512) throw IOException("Download came back empty")
            val uri = writeToStore(ctx, hit.title, ext, kind) { it.write(bytes) }
            Tone(
                id = "${hit.id}-${kind.name}",
                title = hit.title,
                creator = hit.creator,
                license = hit.license,
                uri = uri.toString(),
                kind = kind,
                source = hit.source,
                mood = Mood.forQuery(hit.vibe),
            )
        } finally {
            c.disconnect()
        }
    }

    suspend fun installLocal(ctx: Context, src: Uri, kind: Kind): Tone = withContext(Dispatchers.IO) {
        val r = ctx.contentResolver
        var name = "My sound"
        r.query(src, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cur ->
            if (cur.moveToFirst()) cur.getString(0)?.let { name = it }
        }
        val ext = extFor(r.getType(src), name, null)
        val title = name.substringBeforeLast('.').ifBlank { "My sound" }
        val uri = writeToStore(ctx, title, ext, kind) { out ->
            val input = r.openInputStream(src) ?: throw IOException("Couldn't open that file")
            input.use { it.copyTo(out) }
        }
        Tone(
            id = "local-${System.currentTimeMillis()}-${kind.name}",
            title = title,
            creator = "You",
            license = "Your file",
            uri = uri.toString(),
            kind = kind,
            source = "phone",
            mood = Mood.MINE,
        )
    }

    fun delete(ctx: Context, uri: String) {
        try {
            ctx.contentResolver.delete(Uri.parse(uri), null, null)
        } catch (_: Exception) {
        }
    }

    private fun open(url: String): HttpURLConnection {
        var u = url
        for (i in 0 until 6) {
            val c = (URL(u).openConnection() as HttpURLConnection).apply {
                setRequestProperty("User-Agent", Openverse.UA)
                connectTimeout = 15000
                readTimeout = 30000
                instanceFollowRedirects = false
            }
            val code = c.responseCode
            when {
                code in 300..399 -> {
                    val loc = c.getHeaderField("Location")
                    c.disconnect()
                    if (loc == null) throw IOException("Bad redirect")
                    u = URL(URL(u), loc).toString()
                }
                code in 200..299 -> return c
                else -> {
                    c.disconnect()
                    throw IOException("Download failed ($code)")
                }
            }
        }
        throw IOException("Too many redirects")
    }

    private fun writeToStore(ctx: Context, title: String, ext: String, kind: Kind, write: (OutputStream) -> Unit): Uri {
        val r = ctx.contentResolver
        val safe = title.replace(Regex("[^A-Za-z0-9 _-]"), "").trim().take(40).ifBlank { "tone" }
        val folder = (if (kind == Kind.RING) Environment.DIRECTORY_RINGTONES else Environment.DIRECTORY_NOTIFICATIONS) + "/ToneRoulette"
        val v = ContentValues().apply {
            put(MediaStore.Audio.Media.DISPLAY_NAME, "$safe-${System.currentTimeMillis() % 1_000_000}.$ext")
            put(MediaStore.Audio.Media.TITLE, title.take(80))
            put(MediaStore.Audio.Media.MIME_TYPE, mimeFor(ext))
            put(MediaStore.Audio.Media.RELATIVE_PATH, folder)
            put(MediaStore.Audio.Media.IS_RINGTONE, if (kind == Kind.RING) 1 else 0)
            put(MediaStore.Audio.Media.IS_NOTIFICATION, if (kind == Kind.MSG) 1 else 0)
            put(MediaStore.Audio.Media.IS_ALARM, 0)
            put(MediaStore.Audio.Media.IS_MUSIC, 0)
            put(MediaStore.Audio.Media.IS_PENDING, 1)
        }
        val collection = MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val uri = r.insert(collection, v) ?: throw IOException("Couldn't save the sound")
        try {
            val out = r.openOutputStream(uri) ?: throw IOException("Couldn't write the sound")
            out.use(write)
            val done = ContentValues().apply { put(MediaStore.Audio.Media.IS_PENDING, 0) }
            r.update(uri, done, null, null)
        } catch (e: Exception) {
            try { r.delete(uri, null, null) } catch (_: Exception) {}
            throw e
        }
        return uri
    }

    private val known = setOf("mp3", "ogg", "wav", "flac", "m4a")

    fun extFor(contentType: String?, nameOrUrl: String, filetype: String?): String {
        val ct = contentType?.lowercase().orEmpty()
        when {
            "mpeg" in ct || "mp3" in ct -> return "mp3"
            "ogg" in ct || "vorbis" in ct || "opus" in ct -> return "ogg"
            "wav" in ct -> return "wav"
            "flac" in ct -> return "flac"
            "mp4" in ct || "aac" in ct || "m4a" in ct -> return "m4a"
        }
        val tail = nameOrUrl.substringBefore('?').substringAfterLast('/').substringAfterLast('.', "").lowercase()
        val fromName = when (tail) {
            "oga", "opus" -> "ogg"
            else -> tail
        }
        if (fromName in known) return fromName
        val ft = filetype?.lowercase()
        if (ft != null && ft in known) return ft
        return "mp3"
    }

    private fun mimeFor(ext: String) = when (ext) {
        "ogg" -> "audio/ogg"
        "wav" -> "audio/x-wav"
        "flac" -> "audio/flac"
        "m4a" -> "audio/mp4"
        else -> "audio/mpeg"
    }
}

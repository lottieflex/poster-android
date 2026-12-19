// LottieFlexPoster — the poster a LottieFlex file carries: one still image of the animation (WebP), kept in the file.
//
//   Lottie JSON — metadata.lottieflex.poster.data, a "data:image/webp;base64,…" URL
//   dotLottie   — the archive entry "lottieflex/poster.webp", named by metadata.lottieflex.poster.path
//
// A file without a poster, or whose poster was dropped by a tool that re-wrote it, gives null; so does a damaged one.
// No dependencies beyond Android: java.util.zip inflates the archive, org.json reads the animation, BitmapFactory the WebP.
//
// LottieFlex — https://lottieflex.com/ · MIT License
package com.lottieflex.poster

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import org.json.JSONObject
import java.util.zip.Inflater

class LottieFlexPoster(
    /** The image file (WebP). */
    val data: ByteArray,
    val mimeType: String,
    /** The poster's frame, in the file's frame rate, and the same moment in seconds. */
    val frame: Double,
    val time: Double,
    val width: Int,
    val height: Int,
    val lossless: Boolean,
) {
    /** The poster as a bitmap (Android decodes WebP natively). */
    fun bitmap(): Bitmap? = BitmapFactory.decodeByteArray(data, 0, data.size)

    companion object {
        const val VERSION = 1
        const val ARCHIVE_PATH = "lottieflex/poster.webp"
        /** The most the poster image may inflate to (the Editor's are tens of kilobytes). */
        const val MAX_POSTER_BYTES = 16 * 1024 * 1024
        /** The most an animation entry may inflate to (a Lottie JSON with its images inside stays far below it). */
        const val MAX_ANIMATION_BYTES = 128 * 1024 * 1024
        /** The most entries an archive may list before it is refused as hostile (a dotLottie holds a handful). */
        private const val MAX_ENTRIES = 4096

        /** The poster in a Lottie JSON or dotLottie file's bytes, or null. */
        @JvmStatic
        fun read(file: ByteArray): LottieFlexPoster? =
            if (file.size > 4 && file[0] == 0x50.toByte() && file[1] == 0x4B.toByte() && file[2] == 0x03.toByte() && file[3] == 0x04.toByte()) {
                fromArchive(file)
            } else {
                try { fromAnimation(JSONObject(String(file, Charsets.UTF_8))) } catch (_: Exception) { null }
            }

        /** The poster of an animation in the app's assets (`name.json` or `name.lottie`), or null. */
        @JvmStatic
        fun fromAsset(context: Context, fileName: String): LottieFlexPoster? =
            try { context.assets.open(fileName).use { read(it.readBytes()) } } catch (_: Exception) { null }

        /** The poster in an already-parsed Lottie JSON animation, or null. */
        @JvmStatic
        fun fromAnimation(animation: JSONObject): LottieFlexPoster? {
            val meta = metadata(animation) ?: return null
            val url = meta.optString("data", "")
            if (url.length > MAX_POSTER_BYTES / 3 * 4 + 256) return null
            val comma = url.indexOf(',')
            if (!url.startsWith("data:") || comma < 0 || !url.substring(0, comma).endsWith(";base64")) return null
            val data = decodeBase64(url.substring(comma + 1)) ?: return null
            return make(meta, data)
        }

        /** Base64 without java.util.Base64 (API 26+) or android.util.Base64 (absent in plain JVM tests): API 21+. */
        private fun decodeBase64(text: String): ByteArray? {
            val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
            val out = java.io.ByteArrayOutputStream(text.length * 3 / 4)
            var buffer = 0
            var bits = 0
            for (c in text) {
                if (c == '=' || c.isWhitespace()) continue
                val value = alphabet.indexOf(c)
                if (value < 0) return null
                buffer = (buffer shl 6) or value
                bits += 6
                if (bits >= 8) {
                    bits -= 8
                    out.write((buffer shr bits) and 0xFF)
                }
            }
            return out.toByteArray()
        }

        private fun metadata(animation: JSONObject): JSONObject? {
            val poster = animation.optJSONObject("metadata")?.optJSONObject("lottieflex")?.optJSONObject("poster") ?: return null
            return if (poster.optInt("version", -1) == VERSION) poster else null
        }

        private fun make(meta: JSONObject, data: ByteArray) = LottieFlexPoster(
            data = data,
            mimeType = meta.optString("mimeType", "image/webp"),
            frame = meta.optDouble("frame", 0.0),
            time = meta.optDouble("time", 0.0),
            width = meta.optInt("width", 0),
            height = meta.optInt("height", 0),
            lossless = meta.optBoolean("lossless", false),
        )

        // ── dotLottie (a ZIP archive) ─────────────────────────────────────────────────────────────────────────────
        // A damaged or hostile archive gives null, never a crash or a flooded memory: every offset is checked against
        // the file's length before it is read, and inflating stops at the entry's limit whatever it declares.

        private class ZipEntry(val name: String, val method: Int, val compressed: Long, val size: Long, val local: Long)

        private fun u16(b: ByteArray, i: Long): Int? =
            if (i < 0 || i + 2 > b.size) null else (b[i.toInt()].toInt() and 0xFF) or ((b[i.toInt() + 1].toInt() and 0xFF) shl 8)

        private fun u32(b: ByteArray, i: Long): Long? {
            val low = u16(b, i) ?: return null
            val high = u16(b, i + 2) ?: return null
            return low.toLong() or (high.toLong() shl 16)
        }

        /** The archive's directory: every entry's name and where its data is, or null when it is not a readable ZIP. */
        private fun zipDirectory(b: ByteArray): List<ZipEntry>? {
            if (b.size < 22) return null
            var end = -1L
            var i = (b.size - 22).toLong()
            val stop = maxOf(0L, (b.size - 22 - 0xFFFF).toLong())
            while (i >= stop) {
                if (u32(b, i) == 0x06054B50L) { end = i; break }
                i--
            }
            if (end < 0) return null
            val count = u16(b, end + 10) ?: return null
            if (count > MAX_ENTRIES) return null
            var at = u32(b, end + 16) ?: return null
            val entries = ArrayList<ZipEntry>(count)
            repeat(count) {
                if (u32(b, at) != 0x02014B50L) return null
                val method = u16(b, at + 10) ?: return null
                val compressed = u32(b, at + 20) ?: return null
                val size = u32(b, at + 24) ?: return null
                val nameLength = u16(b, at + 28) ?: return null
                val extra = u16(b, at + 30) ?: return null
                val comment = u16(b, at + 32) ?: return null
                val local = u32(b, at + 42) ?: return null
                if (at + 46 + nameLength > b.size) return null
                val name = String(b, (at + 46).toInt(), nameLength, Charsets.UTF_8)
                entries.add(ZipEntry(name, method, compressed, size, local))
                at += 46L + nameLength + extra + comment
            }
            return entries
        }

        /** One entry's data, at most `limit` bytes once inflated, or null. Stored (0) and deflated (8) entries are read. */
        private fun zipData(b: ByteArray, entry: ZipEntry, limit: Int): ByteArray? {
            if (entry.size > limit || u32(b, entry.local) != 0x04034B50L) return null
            val nameLength = u16(b, entry.local + 26) ?: return null
            val extra = u16(b, entry.local + 28) ?: return null
            val start = entry.local + 30 + nameLength + extra
            if (start + entry.compressed > b.size) return null
            val data = b.copyOfRange(start.toInt(), (start + entry.compressed).toInt())
            return when (entry.method) {
                0 -> if (data.size <= limit) data else null
                8 -> inflate(data, limit)
                else -> null
            }
        }

        /** Raw DEFLATE, stopped as soon as the output would pass `limit`. */
        private fun inflate(data: ByteArray, limit: Int): ByteArray? {
            val inflater = Inflater(true)
            return try {
                inflater.setInput(data)
                val out = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(64 * 1024)
                while (!inflater.finished()) {
                    val n = inflater.inflate(buffer)
                    if (n == 0 && (inflater.needsInput() || inflater.needsDictionary())) return null
                    if (out.size() + n > limit) return null
                    out.write(buffer, 0, n)
                }
                out.toByteArray()
            } catch (_: Exception) {
                null
            } finally {
                inflater.end()
            }
        }

        /**
         * The archive's animation: the one its manifest names first (`animations/<id>.json`), else `animations/main.json`
         * (what the Editor writes), else the first animation in it — so a file another tool re-packed still reads.
         */
        private fun animationEntry(b: ByteArray, entries: List<ZipEntry>): ZipEntry? {
            fun named(name: String) = entries.firstOrNull { it.name == name }
            val manifest = named("manifest.json")
            if (manifest != null) {
                val first = try {
                    zipData(b, manifest, 1024 * 1024)?.let {
                        JSONObject(String(it, Charsets.UTF_8)).optJSONArray("animations")?.optJSONObject(0)?.optString("id", "")
                    }
                } catch (_: Exception) {
                    null
                }
                if (!first.isNullOrEmpty()) named("animations/$first.json")?.let { return it }
            }
            return named("animations/main.json")
                ?: entries.firstOrNull { it.name.startsWith("animations/") && it.name.endsWith(".json") && it.name.indexOf('/', 11) < 0 }
        }

        private fun fromArchive(file: ByteArray): LottieFlexPoster? {
            val entries = zipDirectory(file) ?: return null
            val main = animationEntry(file, entries) ?: return null
            val json = zipData(file, main, MAX_ANIMATION_BYTES) ?: return null
            val meta = try { metadata(JSONObject(String(json, Charsets.UTF_8))) } catch (_: Exception) { null } ?: return null
            val path = meta.optString("path", ARCHIVE_PATH)
            val entry = entries.firstOrNull { it.name == path } ?: return null
            val image = zipData(file, entry, MAX_POSTER_BYTES) ?: return null
            return if (image.isEmpty()) null else make(meta, image)
        }
    }
}

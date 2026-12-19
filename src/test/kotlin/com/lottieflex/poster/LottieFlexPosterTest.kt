// Reads the files in fixtures/, made by the LottieFlex Editor's own export code.
package com.lottieflex.poster

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LottieFlexPosterTest {
    private fun fixture(name: String) = File("fixtures/$name").readBytes()

    @Test fun lottieJson() {
        val poster = assertNotNullAndGet(LottieFlexPoster.read(fixture("with-poster.json")))
        assertArrayEquals(fixture("poster.webp"), poster.data)
        assertEquals(12.0, poster.frame, 0.0)
        assertEquals(0.4, poster.time, 1e-9)
    }

    @Test fun dotLottie() {
        val poster = assertNotNullAndGet(LottieFlexPoster.read(fixture("with-poster.lottie")))
        assertArrayEquals(fixture("poster.webp"), poster.data)
    }

    @Test fun noPoster() {
        assertNull(LottieFlexPoster.read(fixture("no-poster.json")))
        assertNull(LottieFlexPoster.read(fixture("no-poster.lottie")))
        assertNull(LottieFlexPoster.read("not json".toByteArray()))
    }

    @Test fun manifestNamedArchive() {
        // Deflated entries, and the animation named by the manifest, not "main".
        val poster = assertNotNullAndGet(LottieFlexPoster.read(fixture("manifest-named.lottie")))
        assertArrayEquals(fixture("poster.webp"), poster.data)
    }

    @Test fun damagedArchivesGiveNullNotACrash() {
        val file = fixture("with-poster.lottie")
        for (length in 0 until file.size step 7) LottieFlexPoster.read(file.copyOf(length))
        for (i in file.indices) {
            val bad = file.copyOf()
            bad[i] = (bad[i].toInt() xor 0xFF).toByte()
            LottieFlexPoster.read(bad)?.let { assertTrue(it.data.size <= LottieFlexPoster.MAX_POSTER_BYTES) }
        }
    }

    @Test fun zipBombIsRefused() {
        val bomb = fixture("bomb.lottie")
        assertNull(LottieFlexPoster.read(bomb))
        // The same archive whose directory lies about the poster's size: inflating still stops at the limit.
        val bytes = bomb.copyOf()
        val name = "lottieflex/poster.webp".toByteArray()
        fun u16(i: Int) = (bytes[i].toInt() and 0xFF) or ((bytes[i + 1].toInt() and 0xFF) shl 8)
        var end = bytes.size - 22
        while (!(bytes[end] == 0x50.toByte() && bytes[end + 1] == 0x4B.toByte() && bytes[end + 2] == 0x05.toByte() && bytes[end + 3] == 0x06.toByte())) end--
        var entry = u16(end + 16) or (u16(end + 18) shl 16)
        while (!bytes.copyOfRange(entry + 46, entry + 46 + name.size).contentEquals(name)) entry += 46 + u16(entry + 28) + u16(entry + 30) + u16(entry + 32)
        for (i in 24..27) bytes[entry + i] = 0
        assertNull(LottieFlexPoster.read(bytes))
    }

    @Test fun badInlinePoster() {
        fun animation(data: String) = """{"metadata":{"lottieflex":{"poster":{"version":1,"data":"$data"}}}}""".toByteArray()
        assertNull(LottieFlexPoster.read(animation("data:image/webp;base64,@@@not-base64@@@")))
        assertNull(LottieFlexPoster.read(animation("data:image/webp,plain")))
        assertNotNull(LottieFlexPoster.read(animation("data:image/webp;base64,AAAA")))
    }

    private fun <T> assertNotNullAndGet(value: T?): T { assertNotNull(value); return value!! }
}

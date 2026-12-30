package com.mystify.mobile.data

import android.content.Context
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.security.SecureRandom
import java.util.Locale
import java.util.UUID
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

/**
 * Free, unlimited DJ voice engine.
 * Tries Microsoft Edge ReadAloud neural TTS (`es-MX-DaliaNeural` / `en-US-AriaNeural`) over WSS
 * directly with standard JDK SSLSocket (no API key, no extra deps), and falls back seamlessly to
 * Android's built-in `TextToSpeech` engine if offline or blocked.
 */
class DjVoiceEngine(private val context: Context) {
    private var mediaPlayer: MediaPlayer? = null
    private var fallbackTts: TextToSpeech? = null
    private var ttsReady = false

    init {
        runCatching {
            fallbackTts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    ttsReady = true
                    fallbackTts?.language = Locale("es", "MX")
                    fallbackTts?.setSpeechRate(1.02f)
                }
            }
        }
    }

    suspend fun speak(text: String, voiceName: String = "es-MX-DaliaNeural") {
        val clean = text.replace(Regex("[*_`#]"), "").trim()
        if (clean.isEmpty()) return

        stop()
        val mp3Bytes = withContext(Dispatchers.IO) {
            runCatching { fetchEdgeTtsMp3(clean, voiceName) }.getOrNull()
        }

        if (mp3Bytes != null && mp3Bytes.size > 512) {
            val file = File(context.cacheDir, "dj_tts.mp3")
            runCatching {
                file.writeBytes(mp3Bytes)
                withContext(Dispatchers.Main) {
                    mediaPlayer = MediaPlayer().apply {
                        setDataSource(file.absolutePath)
                        setOnCompletionListener {
                            it.release()
                            if (mediaPlayer === it) mediaPlayer = null
                        }
                        prepare()
                        start()
                    }
                }
                return
            }
        }

        // Seamless fallback to local Android TTS
        withContext(Dispatchers.Main) {
            if (ttsReady) {
                fallbackTts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
            }
        }
    }

    fun stop() {
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null
            fallbackTts?.stop()
        }
    }

    fun release() {
        stop()
        runCatching { fallbackTts?.shutdown() }
    }

    private fun fetchEdgeTtsMp3(text: String, voice: String): ByteArray {
        val host = "speech.platform.bing.com"
        val path = "/consumer/speech/synthesize/readaloud/edge/v1?TrustedClientToken=6A5AA1D4EAFF4E9FB37E23D68491D6F4"
        val socket = (SSLSocketFactory.getDefault().createSocket(host, 443) as SSLSocket).apply {
            soTimeout = 12_000
        }
        try {
            val keyBytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
            val wsKey = Base64.encodeToString(keyBytes, Base64.NO_WRAP)
            val req = buildString {
                append("GET $path HTTP/1.1\r\n")
                append("Host: $host\r\n")
                append("Upgrade: websocket\r\n")
                append("Connection: Upgrade\r\n")
                append("Sec-WebSocket-Key: $wsKey\r\n")
                append("Sec-WebSocket-Version: 13\r\n")
                append("Origin: chrome-extension://jdiccldimpdaibmpdkjnbmckianbfold\r\n")
                append("User-Agent: Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Edg/131.0.0.0\r\n")
                append("\r\n")
            }
            val out = socket.outputStream
            out.write(req.toByteArray(Charsets.UTF_8))
            out.flush()

            val inp = socket.inputStream
            val header = readHttpHeader(inp)
            if (!header.contains("101")) throw IllegalStateException("WS handshake failed")

            val reqId = UUID.randomUUID().toString().replace("-", "")
            val configMsg = "Content-Type:application/json; charset=utf-8\r\nPath:speech.config\r\n\r\n" +
                """{"context":{"synthesis":{"audio":{"metadataoptions":{"sentenceBoundaryEnabled":"false","wordBoundaryEnabled":"false"},"outputFormat":"audio-24khz-48kbitrate-mono-mp3"}}}}"""
            sendWsText(out, configMsg)

            val escaped = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
            val ssml = "<speak version='1.0' xmlns='http://www.w3.org/2001/10/synthesis' xml:lang='es-MX'>" +
                "<voice name='$voice'><prosody pitch='+0Hz' rate='+0%'>$escaped</prosody></voice></speak>"
            val ssmlMsg = "X-RequestId:$reqId\r\nContent-Type:application/ssml+xml\r\nPath:ssml\r\n\r\n$ssml"
            sendWsText(out, ssmlMsg)

            val audio = ByteArrayOutputStream()
            val marker = "Path:audio\r\n".toByteArray(Charsets.UTF_8)
            while (true) {
                val (opcode, payload) = readWsFrame(inp) ?: break
                if (opcode == 0x8) break // close
                if (opcode == 0x1) {
                    val str = String(payload, Charsets.UTF_8)
                    if (str.contains("Path:turn.end")) break
                } else if (opcode == 0x2) {
                    val idx = indexOfBytes(payload, marker)
                    if (idx >= 0) {
                        val start = idx + marker.size
                        if (start < payload.size) {
                            audio.write(payload, start, payload.size - start)
                        }
                    }
                }
            }
            return audio.toByteArray()
        } finally {
            runCatching { socket.close() }
        }
    }

    private fun readHttpHeader(inp: InputStream): String {
        val buf = ByteArrayOutputStream()
        var matched = 0
        val seq = "\r\n\r\n".toByteArray()
        while (matched < seq.size) {
            val b = inp.read()
            if (b == -1) break
            buf.write(b)
            matched = if (b.toByte() == seq[matched]) matched + 1 else 0
        }
        return buf.toString(Charsets.UTF_8.name())
    }

    private fun sendWsText(out: java.io.OutputStream, text: String) {
        val data = text.toByteArray(Charsets.UTF_8)
        val mask = ByteArray(4).also { SecureRandom().nextBytes(it) }
        out.write(0x81) // FIN + text frame
        when {
            data.size <= 125 -> out.write(0x80 or data.size)
            data.size <= 65535 -> {
                out.write(0x80 or 126)
                out.write((data.size shr 8) and 0xFF)
                out.write(data.size and 0xFF)
            }
            else -> throw IllegalArgumentException("Payload too large")
        }
        out.write(mask)
        val masked = ByteArray(data.size) { i -> (data[i].toInt() xor mask[i % 4].toInt()).toByte() }
        out.write(masked)
        out.flush()
    }

    private fun readWsFrame(inp: InputStream): Pair<Int, ByteArray>? {
        val b0 = inp.read()
        if (b0 == -1) return null
        val b1 = inp.read()
        if (b1 == -1) return null
        val opcode = b0 and 0x0F
        val masked = (b1 and 0x80) != 0
        var len = (b1 and 0x7F).toLong()
        if (len == 126L) {
            val h = inp.read()
            val l = inp.read()
            if (h < 0 || l < 0) return null
            len = ((h shl 8) or l).toLong()
        } else if (len == 127L) {
            len = 0L
            repeat(8) {
                val b = inp.read()
                if (b < 0) return null
                len = (len shl 8) or b.toLong()
            }
        }
        val mask = if (masked) ByteArray(4).also { readFully(inp, it) } else null
        val payload = ByteArray(len.toInt())
        readFully(inp, payload)
        if (mask != null) {
            for (i in payload.indices) {
                payload[i] = (payload[i].toInt() xor mask[i % 4].toInt()).toByte()
            }
        }
        return opcode to payload
    }

    private fun readFully(inp: InputStream, dst: ByteArray) {
        var off = 0
        while (off < dst.size) {
            val n = inp.read(dst, off, dst.size - off)
            if (n <= 0) break
            off += n
        }
    }

    private fun indexOfBytes(haystack: ByteArray, needle: ByteArray): Int {
        if (needle.isEmpty() || haystack.size < needle.size) return -1
        for (i in 0..haystack.size - needle.size) {
            var ok = true
            for (j in needle.indices) {
                if (haystack[i + j] != needle[j]) {
                    ok = false
                    break
                }
            }
            if (ok) return i
        }
        return -1
    }
}

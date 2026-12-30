package com.meowtify.mobile.data

import android.content.Context
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

/**
 * In-memory + disk JSON cache for Spotify library & playlist/album pages.
 * Opening a playlist shows cached tracks instantaneously (0ms) while optionally refreshing.
 */
object PageCache {
    private var cacheDir: File? = null
    private val memory = ConcurrentHashMap<String, String>()

    fun init(context: Context) {
        val dir = File(context.cacheDir, "pages")
        if (!dir.exists()) dir.mkdirs()
        cacheDir = dir
    }

    fun getMemory(key: String): String? = memory[key]

    fun get(key: String): String? {
        memory[key]?.let { return it }
        val file = diskFile(key) ?: return null
        if (!file.exists() || file.length() == 0L) return null
        val text = runCatching { file.readText() }.getOrNull() ?: return null
        memory[key] = text
        return text
    }

    fun put(key: String, json: String) {
        if (json.isBlank()) return
        memory[key] = json
        diskFile(key)?.let { file ->
            runCatching { file.writeText(json) }
        }
    }

    fun diskSizeBytes(): Long {
        val dir = cacheDir ?: return 0L
        return dir.listFiles()?.sumOf { it.length() } ?: 0L
    }

    fun clear() {
        memory.clear()
        cacheDir?.listFiles()?.forEach { runCatching { it.delete() } }
    }

    private fun diskFile(key: String): File? {
        val dir = cacheDir ?: return null
        val digest = MessageDigest.getInstance("SHA-256").digest(key.toByteArray())
        val hex = digest.take(16).joinToString("") { "%02x".format(it) }
        return File(dir, "$hex.json")
    }
}

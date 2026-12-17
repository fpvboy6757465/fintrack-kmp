package com.fpvboy.fintrack

import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

actual fun platformName(): String = "Desktop JVM"

actual fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

actual object LocalStore {
    private val dir: File by lazy {
        File(System.getProperty("user.home"), ".fintrack-kmp").apply { mkdirs() }
    }

    private fun fileFor(key: String): File = File(dir, key.replace(Regex("[^A-Za-z0-9._-]"), "_"))

    actual fun get(key: String): String? {
        val file = fileFor(key)
        return if (file.isFile) runCatching { file.readText() }.getOrNull() else null
    }

    actual fun put(key: String, value: String?) {
        val file = fileFor(key)
        runCatching {
            if (value == null) file.delete() else file.writeText(value)
        }
    }
}

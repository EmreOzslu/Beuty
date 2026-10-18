package com.beuty.app.data.net

import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Bağımlılıksız küçük HTTP yardımcıları. Çağıranlar IO dispatcher'da olmalı. */
object Http {
    fun getText(url: String): String {
        val connection = open(url)
        try {
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    /** Önce `.part` dosyasına yazar, bitince yerine taşır; yarım dosya kalmaz. */
    fun download(url: String, target: File, onProgress: (Float) -> Unit = {}) {
        val connection = open(url)
        try {
            val total = connection.contentLengthLong
            val partial = File(target.parentFile, target.name + ".part")
            connection.inputStream.use { input ->
                partial.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var read = 0L
                    while (true) {
                        val n = input.read(buffer)
                        if (n < 0) break
                        output.write(buffer, 0, n)
                        read += n
                        if (total > 0) onProgress(read.toFloat() / total)
                    }
                }
            }
            if (!partial.renameTo(target)) throw IOException("Dosya taşınamadı: $target")
        } finally {
            connection.disconnect()
        }
    }

    private fun open(url: String): HttpURLConnection {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 15_000
        connection.readTimeout = 60_000
        connection.instanceFollowRedirects = true
        val code = connection.responseCode
        if (code !in 200..299) {
            connection.disconnect()
            throw IOException("HTTP $code: $url")
        }
        return connection
    }
}

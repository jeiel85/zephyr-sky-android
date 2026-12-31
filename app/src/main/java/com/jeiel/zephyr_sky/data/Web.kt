package com.jeiel.zephyr_sky.data

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

object Web {
    /** 글을 받아 온다. 200이 아니면 IOException. */
    fun get(address: String): String {
        val c = URL(address).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 10_000; c.readTimeout = 15_000
            val code = c.responseCode
            if (code != 200) throw IOException("응답 $code")
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }
}

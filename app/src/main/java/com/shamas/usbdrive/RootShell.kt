package com.shamas.usbdrive

import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

object RootShell {

    fun run(cmd: String, timeoutSec: Long = 60): String {
        return try {
            val process = ProcessBuilder("su", "-c", cmd)
                .redirectErrorStream(true)
                .start()

            val out = StringBuilder()
            val reader = BufferedReader(InputStreamReader(process.inputStream))
            val pump = Thread {
                try {
                    reader.forEachLine { out.append(it).append('\n') }
                } catch (_: Exception) {
                }
            }
            pump.start()

            if (!process.waitFor(timeoutSec, TimeUnit.SECONDS)) {
                process.destroy()
                out.append("\n[timeout after ").append(timeoutSec).append("s]\n")
            }
            pump.join(2000)
            out.toString().trim()
        } catch (e: Exception) {
            "ERROR: " + (e.message ?: e.javaClass.simpleName)
        }
    }

    fun hasRoot(): Boolean {
        val id = run("id", 20)
        return id.contains("uid=0")
    }
}

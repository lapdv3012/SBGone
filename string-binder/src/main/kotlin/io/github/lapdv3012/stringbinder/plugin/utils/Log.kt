package io.github.lapdv3012.stringbinder.plugin.utils

import java.io.File
import java.io.FileWriter
import java.io.PrintWriter
import java.text.SimpleDateFormat
import java.util.Date

object Log {
    private var isDebug: Boolean = false
    private var logFile: File? = null
    private var logWriter: PrintWriter? = null

    fun setDebug(debug: Boolean) {
        isDebug = debug
    }

    fun setLogFile(file: File) {
        logFile = file
        if (isDebug) {
            try {
                file.parentFile?.mkdirs()
                logWriter = PrintWriter(FileWriter(file, true), true)
                v("=== StringBinder Log Started at ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(Date())} ===")
            } catch (e: Exception) {
                System.err.println("Failed to create log file: ${e.message}")
            }
        }
    }

    fun v(msg: String) {
        if (isDebug) {
            val formattedMsg = "[StringBinder] $msg"
            println(formattedMsg)
            logWriter?.let {
                it.println(formattedMsg)
                it.flush()  // Force flush immediately
            }
        }
    }

    fun e(msg: String) {
        if (isDebug) {
            val formattedMsg = "[StringBinder ERROR] $msg"
            System.err.println(formattedMsg)
            logWriter?.let {
                it.println(formattedMsg)
                it.flush()  // Force flush immediately
            }
        }
    }

    fun close() {
        if (isDebug && logWriter != null) {
            v("=== StringBinder Log Ended ===")
            logWriter?.close()
            logWriter = null
        }
    }
}

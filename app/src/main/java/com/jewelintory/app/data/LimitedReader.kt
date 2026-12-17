package com.jewelintory.app.data

import java.io.Reader

/** Begrenzt einzelne JSON-Tokens bereits vor der String-Allokation durch JsonReader. */
internal class LimitedReader(private val source: Reader) : Reader() {
    private var quoted = false
    private var escaped = false
    private var length = 0

    override fun read(buffer: CharArray, offset: Int, count: Int): Int {
        val size = source.read(buffer, offset, count)
        for (index in offset until offset + size) {
            val c = buffer[index]
            when {
                escaped -> escaped = false
                quoted && c == '\\' -> escaped = true
                c == '"' -> {
                    quoted = !quoted
                    length = 0
                }
                !quoted && c in ",:[]{} \n\r\t" -> length = 0
            }
            require(++length <= 6_000_001)
        }
        return size
    }

    override fun close() = source.close()
}

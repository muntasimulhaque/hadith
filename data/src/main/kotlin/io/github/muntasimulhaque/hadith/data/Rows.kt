package io.github.muntasimulhaque.hadith.data

/** One result set, read by column position, so the repositories run on the JVM in tests as on the phone. */
interface Rows : AutoCloseable {
    fun next(): Boolean
    fun string(column: Int): String
    fun int(column: Int): Int
    fun bytes(column: Int): ByteArray
}

/** Runs one read-only statement with bound arguments. */
fun interface Query {
    fun run(sql: String, vararg args: String): Rows
}

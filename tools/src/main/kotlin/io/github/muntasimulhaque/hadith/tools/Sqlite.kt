package io.github.muntasimulhaque.hadith.tools

import java.io.File
import java.sql.Connection
import java.sql.DriverManager
import java.sql.PreparedStatement

/** The JDBC door to one SQLite file, and the few helpers the pipeline needs. */
class Sqlite(val file: File) : AutoCloseable {

    val connection: Connection = DriverManager.getConnection("jdbc:sqlite:${file.absolutePath}")

    init {
        connection.autoCommit = true
        connection.createStatement().use { statement ->
            statement.execute("PRAGMA journal_mode = OFF")
            statement.execute("PRAGMA synchronous = OFF")
            statement.execute("PRAGMA temp_store = MEMORY")
            statement.execute("PRAGMA cache_size = -200000")
        }
    }

    /**
     * Runs one SQL text that may hold several statements. The pipeline's DDL
     * carries no semicolon inside a literal, so splitting on ';' is exact.
     */
    fun exec(sql: String) {
        connection.createStatement().use { statement ->
            for (one in sql.split(';').map { it.trim() }.filter { it.isNotEmpty() }) {
                statement.execute(one)
            }
        }
    }

    fun <T> transaction(block: () -> T): T {
        connection.autoCommit = false
        try {
            val result = block()
            connection.commit()
            return result
        } catch (e: Throwable) {
            connection.rollback()
            throw e
        } finally {
            connection.autoCommit = true
        }
    }

    fun prepare(sql: String): PreparedStatement = connection.prepareStatement(sql)

    override fun close() {
        connection.close()
    }

    companion object {
        /** A fresh file: the old database and its side files are removed. */
        fun fresh(file: File): Sqlite {
            file.parentFile?.mkdirs()
            for (suffix in listOf("", "-journal", "-wal", "-shm")) {
                File(file.absolutePath + suffix).delete()
            }
            return Sqlite(file)
        }
    }
}

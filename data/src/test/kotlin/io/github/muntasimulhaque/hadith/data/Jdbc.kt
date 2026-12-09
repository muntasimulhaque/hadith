package io.github.muntasimulhaque.hadith.data

import java.io.File
import java.sql.Connection
import java.sql.DriverManager
import java.sql.PreparedStatement
import java.sql.ResultSet

/**
 * The real database on the JVM, for the tests. When the file is absent (a
 * fresh clone, CI before the content is staged) the tests skip themselves by
 * [openContent] returning null; on the owner's machine the database is
 * present and every test runs.
 */
fun openContent(): Connection? {
    val root = File(System.getProperty("user.dir") ?: ".").let { if (it.name == "data") it.parentFile else it }
    val db = File(root, "content/hadith.db")
    if (!db.isFile) return null
    return DriverManager.getConnection("jdbc:sqlite:" + db.absolutePath)
}

/**
 * True when this database is the small fixture the gates build, not the
 * owner's content. Tests that assert the real content's numbers (counts,
 * a sort deep in a book) skip themselves there; structural tests run on
 * both (owner decision, 0.3).
 */
fun Connection.isFixtureDatabase(): Boolean =
    prepareStatement("SELECT value FROM meta WHERE key = 'fixture'").use { statement ->
        statement.executeQuery().use { rows -> rows.next() && rows.getString(1) == "true" }
    }

/** A JDBC statement as [Query]. Columns are 0 based here and 1 based in JDBC. */
class JdbcQuery(private val connection: Connection) : Query {
    override fun run(sql: String, vararg args: String): Rows {
        val statement = connection.prepareStatement(sql)
        args.forEachIndexed { index, arg -> statement.setString(index + 1, arg) }
        return JdbcRows(statement, statement.executeQuery())
    }
}

class JdbcRows(private val statement: PreparedStatement, private val rows: ResultSet) : Rows {
    override fun next(): Boolean = rows.next()
    override fun string(column: Int): String = rows.getString(column + 1)
    override fun int(column: Int): Int = rows.getInt(column + 1)
    override fun bytes(column: Int): ByteArray = rows.getBytes(column + 1)
    override fun close() {
        rows.close()
        statement.close()
    }
}

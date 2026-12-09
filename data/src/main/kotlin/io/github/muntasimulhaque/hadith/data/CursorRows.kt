package io.github.muntasimulhaque.hadith.data

import android.database.Cursor

/** A Cursor as [Rows]. */
class CursorRows(private val cursor: Cursor) : Rows {
    override fun next(): Boolean = cursor.moveToNext()
    override fun string(column: Int): String = cursor.getString(column)
    override fun int(column: Int): Int = cursor.getInt(column)
    override fun bytes(column: Int): ByteArray = cursor.getBlob(column)
    override fun close() = cursor.close()
}

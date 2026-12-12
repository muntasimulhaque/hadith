package io.github.muntasimulhaque.hadith.feature.reading

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withClip
import androidx.core.graphics.withTranslation
import androidx.compose.ui.graphics.toArgb
import io.github.muntasimulhaque.hadith.core.Book
import io.github.muntasimulhaque.hadith.core.Hadith
import io.github.muntasimulhaque.hadith.core.paragraphs
import io.github.muntasimulhaque.hadith.ui.R as UiR
import io.github.muntasimulhaque.hadith.ui.theme.PaperBackground
import io.github.muntasimulhaque.hadith.ui.theme.PaperInk
import io.github.muntasimulhaque.hadith.ui.theme.PaperTeal
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.util.zip.CRC32
import java.util.zip.Deflater

/** The preview of a card: the card's own dimensions, and a bitmap of the whole card. */
data class CardPreview(val bitmap: Bitmap, val width: Int, val height: Int)

/**
 * The share card: the hadith as one page, for any hadith.
 *
 * The card is one image, never a set. Its width is 1080; its height grows with
 * the text, from a 4:5 minimum to a measured maximum, and the body type is
 * measured down to a 28 over 18 floor rather than cutting a word. The longest
 * narration in the corpus is 31,889 characters; at the default type it would be
 * a 1080 by roughly 58,000 bitmap, about 250MB, so the final PNG is drawn in
 * bands and written row by row: the app never holds the whole page in memory.
 * The text is never truncated (owner decision, 0.7; 0.6 split a set).
 *
 * The head is one rubric, the reading page's own line read at the card's
 * scale: the collection and the number, the book, and the book's own number in
 * parentheses, separated by the app's middot, `Sahih al-Bukhari 1 · Revelation
 * (Book 1, Hadith 1)`. It is centered, one line or as many as it needs, with
 * the reading's no-break middots so the citation and the locator never split
 * and no line opens with a separator. It wraps when a long book name or the
 * locator needs it and it is never cut, and it is measured, so the narration
 * begins a fixed distance under it however many lines it took. The card prints
 * no title of its own at the foot: the page is the hadith, and the app's name
 * is not evidence (owner decision, 1.4; 1.2; 1.0; 0.9 drew the grade beside
 * the short reference and the app's name at the foot).
 *
 * The card's collection name is the grade. The reading prints no grade: a
 * constant "Sahih" on every page is noise. A recipient who
 * meets the hadith out of context sees the Sahih in the name of the book, and
 * the card does not repeat it (owner decision, 1.4; 1.0; 0.6).
 */
object ShareCard {

    private const val CARD_WIDTH = 1080
    private const val MIN_HEIGHT = 1350
    private const val MAX_HEIGHT = 16_384
    private const val MARGIN = 96
    private const val HEAD_SIZE = 34f
    private const val HEAD_GAP = 64
    private const val BODY_WIDTH = CARD_WIDTH - MARGIN * 2
    private const val ARABIC_SIZE = 64f
    private const val ENGLISH_SIZE = 40f
    private const val ARABIC_LEADING = 1.75f
    private const val ENGLISH_LEADING = 1.55f
    private const val ARABIC_GAP = 38f
    private const val ENGLISH_GAP = 24f
    private const val LANGUAGE_GAP = 64f
    private const val FLOOR_SCALE = 28f / ARABIC_SIZE

    private data class Block(val text: String, val arabic: Boolean)
    internal data class Placed(val layout: StaticLayout, val top: Int)
    private data class Built(val placed: List<Placed>, val height: Int)

    /**
     * The card as the reader's own page: the rubric at the head, the Arabic
     * then the English, and air at the foot. It is prepared on IO, then
     * previewed and shared without rebuilding the text.
     */
    class Card internal constructor(
        val width: Int,
        val height: Int,
        private val placed: List<Placed>,
        private val head: StaticLayout,
        private val stem: String,
    ) {
        /**
         * The whole card, scaled to fit [maxWidthPx] by [maxHeightPx].
         *
         * The preview is the card and not its head, so any hadith is shown
         * whole and nothing is cut. The bitmap is only as large as the glass
         * it is drawn on: a 16,000 row card fitted to a 1,500 row sheet is a
         * few hundred kilobytes, not the 70MB the full card would be (owner
         * decision, 1.1; 1.0 showed the head and cut the rest).
         */
        fun preview(maxWidthPx: Int, maxHeightPx: Int): CardPreview {
            val scale = minOf(
                maxWidthPx.toFloat() / width,
                maxHeightPx.toFloat() / height,
            ).coerceIn(0.01f, 1f)
            val w = (width * scale).toInt().coerceAtLeast(1)
            val h = (height * scale).toInt().coerceAtLeast(1)
            val bitmap = createBitmap(w, h)
            val canvas = Canvas(bitmap)
            canvas.drawColor(PaperBackground.toArgb())
            canvas.scale(scale, scale)
            draw(canvas)
            return CardPreview(bitmap, width, height)
        }

        /** The one PNG file, written in bands so the app's memory stays small. */
        fun render(context: Context): File {
            val dir = File(context.cacheDir, "share").apply { mkdirs() }
            cleanShareDir(dir)
            val file = File(dir, "hadith-" + stem + "-" + System.currentTimeMillis() + ".png")
            PngWriter.write(file, width, height) { canvas -> draw(canvas) }
            return file
        }

        private fun draw(canvas: Canvas) {
            canvas.withTranslation(MARGIN.toFloat(), MARGIN.toFloat()) { head.draw(this) }
            for (page in placed) {
                canvas.withTranslation(MARGIN.toFloat(), page.top.toFloat()) {
                    page.layout.draw(this)
                }
            }
        }
    }

    /**
     * Lays the hadith out as one card. The default type is tried first; a
     * narration that would exceed the measured height is set down toward the
     * floor, never cut. The current corpus' longest narration fits at the floor.
     */
    fun prepare(context: Context, hadith: Hadith, book: Book?): Card {
        val blocks = buildList {
            for (paragraph in paragraphs(hadith.arabic)) add(Block(paragraph, true))
            if (hadith.english.isNotBlank()) {
                for (paragraph in paragraphs(hadith.english)) add(Block(paragraph, false))
            }
        }
        val head = head(context, cardRubric(context, hadith, book))
        val first = MARGIN + head.height + HEAD_GAP
        var built = build(context, blocks, 1f, first)
        if (built.height > MAX_HEIGHT) {
            var low = FLOOR_SCALE
            var high = 1f
            built = build(context, blocks, low, first)
            repeat(8) {
                val mid = (low + high) / 2f
                val candidate = build(context, blocks, mid, first)
                if (candidate.height <= MAX_HEIGHT) {
                    low = mid
                    built = candidate
                } else {
                    high = mid
                }
            }
        }
        val stem = hadith.reference.collection.id + "-" +
            hadith.reference.number.replace(Regex("[^A-Za-z0-9]+"), "_")
        return Card(
            width = CARD_WIDTH,
            height = built.height,
            placed = built.placed,
            head = head,
            stem = stem,
        )
    }

    private data class Rubric(
        val collection: String,
        val book: String?,
        val number: String,
        val locator: String,
    )

    private fun rubricParts(context: Context, hadith: Hadith, book: Book?): Rubric = Rubric(
        collection = context.getString(
            if (hadith.reference.collection.id == "muslim") R.string.collection_muslim
            else R.string.collection_bukhari
        ),
        book = book?.titleEn?.takeIf { it.isNotBlank() },
        number = hadith.reference.number,
        locator = if (hadith.bookNumber > 0) {
            context.getString(R.string.reading_in_book, hadith.bookNumber, hadith.inBookNumber)
        } else {
            context.getString(R.string.reading_introduction_narration, hadith.inBookNumber)
        },
    )

    /**
     * The card's one line: the collection and the number, the book, and the
     * book's own number, in the reading page's order and with the app's
     * middot (owner decision, 1.4). The collection's name is the grade, so
     * there is no separate grade word. The words are plain: the text share
     * gets spaces it can wrap on, and the card's own layout adds the no-break
     * rule.
     */
    fun rubric(context: Context, hadith: Hadith, book: Book?): String {
        val parts = rubricParts(context, hadith, book)
        return buildString {
            append(parts.collection).append(" ").append(parts.number)
            parts.book?.let { append(" · ").append(it) }
            if (parts.locator.isNotBlank()) append(" (").append(parts.locator).append(")")
        }
    }

    /**
     * The card's head as the reading page builds its own: the citation and the
     * locator stay whole, and a separator never opens a line (owner decision, 1.4;
     * 1.2).
     */
    private fun cardRubric(context: Context, hadith: Hadith, book: Book?): String {
        val parts = rubricParts(context, hadith, book)
        return runningHeadText(parts.collection, parts.book, parts.number, parts.locator)
    }

    private fun head(context: Context, rubric: String): StaticLayout =
        StaticLayout.Builder.obtain(
            rubric,
            0,
            rubric.length,
            textPaint(context, UiR.font.inter_variable, HEAD_SIZE, PaperTeal.toArgb(), Typeface.DEFAULT),
            BODY_WIDTH,
        )
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setIncludePad(false)
            .setTextDirection(TextDirectionHeuristics.LTR)
            .build()

    private fun build(context: Context, blocks: List<Block>, scale: Float, top: Int): Built {
        val arabicPaint = bodyPaint(context, true, scale)
        val englishPaint = bodyPaint(context, false, scale)
        val placed = ArrayList<Placed>(blocks.size)
        var y = top
        var previous: Block? = null
        for (block in blocks) {
            if (previous != null) y += gap(previous, block, scale).toInt()
            val paint = if (block.arabic) arabicPaint else englishPaint
            val layout = layout(block.text, paint, BODY_WIDTH, block.arabic)
            placed.add(Placed(layout, y))
            y += layout.height
            previous = block
        }
        val height = maxOf(MIN_HEIGHT, y + MARGIN)
        return Built(placed, height)
    }

    private fun gap(previous: Block, block: Block, scale: Float): Float {
        if (previous.arabic && !block.arabic) return LANGUAGE_GAP * scale
        return (if (block.arabic) ARABIC_GAP else ENGLISH_GAP) * scale
    }

    private fun bodyPaint(context: Context, arabic: Boolean, scale: Float): TextPaint {
        val typeface = ResourcesCompat.getFont(
            context,
            if (arabic) UiR.font.kitab_regular else UiR.font.literata_variable,
        ) ?: Typeface.DEFAULT
        return TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = (if (arabic) ARABIC_SIZE else ENGLISH_SIZE) * scale
            color = PaperInk.toArgb()
        }
    }

    private fun textPaint(context: Context, font: Int, size: Float, color: Int, fallback: Typeface): TextPaint {
        val typeface = ResourcesCompat.getFont(context, font) ?: fallback
        return TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = size
            this.color = color
        }
    }

    /** The extra leading that makes [paint]'s line box [multiple] of its size. */
    private fun leading(paint: TextPaint, multiple: Float): Float {
        val metrics = paint.fontMetrics
        val natural = metrics.descent - metrics.ascent + metrics.leading
        return paint.textSize * multiple - natural
    }

    private fun layout(text: String, paint: TextPaint, width: Int, arabic: Boolean): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setIncludePad(false)
            // The card's leading is the reading's, measured against the
            // face's own line box: Kitab's natural line is tall, so a
            // multiplier on top of it would open the page into a field of
            // gaps the reading never shows.
            .setLineSpacing(leading(paint, if (arabic) ARABIC_LEADING else ENGLISH_LEADING), 1f)
            .setTextDirection(if (arabic) TextDirectionHeuristics.RTL else TextDirectionHeuristics.LTR)
            .build()
}

private const val PNG_TILE = 512

private fun cleanShareDir(dir: File) {
    val cutoff = System.currentTimeMillis() - 24L * 60L * 60L * 1000L
    dir.listFiles()?.forEach { file ->
        if (file.isFile && file.lastModified() < cutoff) file.delete()
    }
}

/**
 * A single PNG writer that draws the card in bands: one 1080 by 512 bitmap
 * is alive at a time, the rows are fed to the deflater, and the file is still
 * one image. A 1080 by 15,700 bitmap would be about 68MB; this is a few.
 */
private object PngWriter {

    fun write(file: File, width: Int, height: Int, draw: (Canvas) -> Unit) {
        val rowsPerBand = minOf(PNG_TILE, height)
        val tile = createBitmap(width, rowsPerBand)
        val canvas = Canvas(tile)
        FileOutputStream(file).use { out ->
            writeSignature(out)
            writeIhdr(out, width, height)
            val deflater = Deflater(Deflater.BEST_COMPRESSION)
            val compressed = ByteArray(64 * 1024)
            var y = 0
            while (y < height) {
                val rows = minOf(rowsPerBand, height - y)
                tile.eraseColor(PaperBackground.toArgb())
                canvas.withClip(0f, 0f, width.toFloat(), rows.toFloat()) {
                    translate(0f, -y.toFloat())
                    draw(this)
                }
                val pixels = IntArray(width * rows)
                tile.getPixels(pixels, 0, width, 0, 0, width, rows)
                val row = ByteArray(1 + width * 3)
                for (r in 0 until rows) {
                    row[0] = 0
                    var p = 1
                    val offset = r * width
                    for (c in 0 until width) {
                        val color = pixels[offset + c]
                        row[p++] = ((color shr 16) and 0xff).toByte()
                        row[p++] = ((color shr 8) and 0xff).toByte()
                        row[p++] = (color and 0xff).toByte()
                    }
                    deflater.setInput(row)
                    while (!deflater.needsInput()) {
                        val n = deflater.deflate(compressed)
                        if (n > 0) writeChunk(out, "IDAT", compressed, n)
                    }
                }
                y += rows
            }
            deflater.finish()
            while (!deflater.finished()) {
                val n = deflater.deflate(compressed)
                if (n > 0) writeChunk(out, "IDAT", compressed, n)
            }
            deflater.end()
            writeChunk(out, "IEND", ByteArray(0), 0)
        }
        tile.recycle()
    }

    private fun writeSignature(out: OutputStream) {
        out.write(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A))
    }

    private fun writeIhdr(out: OutputStream, width: Int, height: Int) {
        val data = ByteArray(13)
        putInt(data, 0, width)
        putInt(data, 4, height)
        data[8] = 8
        data[9] = 2
        data[10] = 0
        data[11] = 0
        data[12] = 0
        writeChunk(out, "IHDR", data, data.size)
    }

    private fun writeChunk(out: OutputStream, type: String, data: ByteArray, length: Int) {
        putInt(out, length)
        val typeBytes = type.toByteArray(Charsets.US_ASCII)
        out.write(typeBytes)
        out.write(data, 0, length)
        val crc = CRC32()
        crc.update(typeBytes)
        crc.update(data, 0, length)
        putInt(out, crc.value.toInt())
    }

    private fun putInt(out: OutputStream, value: Int) {
        out.write((value ushr 24) and 0xff)
        out.write((value ushr 16) and 0xff)
        out.write((value ushr 8) and 0xff)
        out.write(value and 0xff)
    }

    private fun putInt(target: ByteArray, offset: Int, value: Int) {
        target[offset] = ((value ushr 24) and 0xff).toByte()
        target[offset + 1] = ((value ushr 16) and 0xff).toByte()
        target[offset + 2] = ((value ushr 8) and 0xff).toByte()
        target[offset + 3] = (value and 0xff).toByte()
    }
}

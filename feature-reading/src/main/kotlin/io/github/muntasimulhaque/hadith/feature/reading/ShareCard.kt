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
import androidx.core.graphics.withTranslation
import androidx.compose.ui.graphics.toArgb
import io.github.muntasimulhaque.hadith.core.Book
import io.github.muntasimulhaque.hadith.core.Hadith
import io.github.muntasimulhaque.hadith.core.paragraphs
import io.github.muntasimulhaque.hadith.ui.R as UiR
import io.github.muntasimulhaque.hadith.ui.theme.PaperBackground
import io.github.muntasimulhaque.hadith.ui.theme.PaperInk
import io.github.muntasimulhaque.hadith.ui.theme.PaperMuted
import io.github.muntasimulhaque.hadith.ui.theme.PaperTeal
import java.io.File
import java.io.FileOutputStream

/**
 * The share card: the hadith as a page, for any hadith.
 *
 * A single tall image cannot hold the longest narration without risking
 * memory, and cutting the text would edit it. The card is therefore a set:
 * 1080 by 1350, the Arabic and then the English, split at a word when the
 * page runs out. The text is never truncated; the caption carries the whole
 * hadith as text as well (owner decision, 0.6).
 *
 * The card is the one surface that prints the grade. The reading does not: a
 * constant "Sahih" on every page is noise. A recipient who meets the hadith
 * out of context needs it, and the short reference makes it meaningful
 * (owner decision, 0.6).
 */
object ShareCard {

    private const val CARD_WIDTH = 1080
    private const val CARD_HEIGHT = 1350
    private const val MARGIN = 96
    private const val HEADER = 140
    private const val FOOTER = 80
    private const val BODY_WIDTH = CARD_WIDTH - MARGIN * 2
    private const val BODY_HEIGHT = CARD_HEIGHT - MARGIN * 2 - HEADER - FOOTER
    private const val ARABIC_SIZE = 64f
    private const val ENGLISH_SIZE = 40f
    private const val ARABIC_LEADING = 1.75f
    private const val ENGLISH_LEADING = 1.55f
    private const val ARABIC_GAP = 38f
    private const val ENGLISH_GAP = 24f

    private data class Block(val text: String, val arabic: Boolean)

    /** The card files, newest set only. The caller shares them and may forget them. */
    fun render(context: Context, hadith: Hadith, book: Book?): List<File> {
        val dir = File(context.cacheDir, "share").apply { mkdirs() }
        clean(dir)
        val blocks = buildList {
            for (paragraph in paragraphs(hadith.arabic)) add(Block(paragraph, true))
            if (hadith.english.isNotBlank()) {
                for (paragraph in paragraphs(hadith.english)) add(Block(paragraph, false))
            }
        }
        val pages = paginate(context, blocks)
        if (pages.isEmpty()) return emptyList()
        val stem = "hadith-" + hadith.reference.collection.id + "-" +
            hadith.reference.number.replace(Regex("[^A-Za-z0-9]+"), "_")
        val files = ArrayList<File>(pages.size)
        for ((index, page) in pages.withIndex()) {
            val file = File(dir, stem + "-" + (index + 1) + ".png")
            draw(context, hadith, book, page, index + 1, pages.size, file)
            files.add(file)
        }
        return files
    }

    private fun paginate(context: Context, blocks: List<Block>): List<List<Block>> {
        val pages = ArrayList<List<Block>>()
        var page = ArrayList<Block>()
        var used = 0f
        for (block in blocks) {
            var remaining = block.text.trim()
            while (remaining.isNotEmpty()) {
                val paint = paint(context, block.arabic)
                val gap = if (page.isEmpty()) 0f else gap(block.arabic)
                val available = BODY_HEIGHT - used - gap
                val layout = layout(remaining, paint, BODY_WIDTH, block.arabic)
                when {
                    layout.height <= available -> {
                        page.add(Block(remaining, block.arabic))
                        used += gap + layout.height
                        remaining = ""
                    }
                    page.isNotEmpty() -> {
                        pages.add(page)
                        page = ArrayList()
                        used = 0f
                    }
                    else -> {
                        val prefix = fit(remaining, paint, block.arabic, available)
                        if (prefix.isEmpty()) {
                            val one = layout.getLineEnd(0).coerceAtLeast(1)
                            val line = remaining.substring(0, one).trimEnd()
                            page.add(Block(line, block.arabic))
                            remaining = remaining.substring(one).trimStart()
                        } else {
                            page.add(Block(prefix, block.arabic))
                            remaining = remaining.substring(prefix.length).trimStart()
                        }
                        pages.add(page)
                        page = ArrayList()
                        used = 0f
                    }
                }
            }
        }
        if (page.isNotEmpty()) pages.add(page)
        return pages
    }

    /** The longest prefix of [text] that fits [maxHeight], cut at a word. */
    private fun fit(text: String, paint: TextPaint, arabic: Boolean, maxHeight: Float): String {
        val words = text.split(' ')
        var best = ""
        var current = StringBuilder()
        for (word in words) {
            val candidate = if (current.isEmpty()) word else current.toString() + " " + word
            val height = layout(candidate, paint, BODY_WIDTH, arabic).height
            if (height > maxHeight) break
            current = StringBuilder(candidate)
            best = candidate
        }
        return best
    }

    private fun draw(
        context: Context,
        hadith: Hadith,
        book: Book?,
        page: List<Block>,
        index: Int,
        total: Int,
        file: File,
    ) {
        val bitmap = createBitmap(CARD_WIDTH, CARD_HEIGHT)
        val canvas = Canvas(bitmap)
        canvas.drawColor(PaperBackground.toArgb())
        val short = context.getString(
            if (hadith.reference.collection.id == "muslim") R.string.collection_muslim_short
            else R.string.collection_bukhari_short
        )
        val grade = hadith.gradeEn ?: context.getString(R.string.grade_sahih)
        val reference = short + " " + hadith.reference.number + " · " + grade
        canvas.drawText(reference, MARGIN.toFloat(), MARGIN + 42f, textPaint(context, UiR.font.inter_variable, 38f, PaperTeal.toArgb(), Typeface.DEFAULT))
        if (!book?.titleEn.isNullOrBlank()) {
            canvas.drawText(book?.titleEn ?: "", MARGIN.toFloat(), MARGIN + 96f, textPaint(context, UiR.font.inter_variable, 34f, PaperMuted.toArgb(), Typeface.DEFAULT))
        }
        var y = (MARGIN + HEADER).toFloat()
        for (block in page) {
            val paint = paint(context, block.arabic)
            val layout = layout(block.text, paint, BODY_WIDTH, block.arabic)
            canvas.withTranslation(MARGIN.toFloat(), y) {
                layout.draw(this)
            }
            y += layout.height + gap(block.arabic)
        }
        val mark = textPaint(context, UiR.font.inter_variable, 28f, PaperMuted.toArgb(), Typeface.DEFAULT)
        val base = CARD_HEIGHT - MARGIN + 30f
        canvas.drawText(context.getString(R.string.share_card_mark), MARGIN.toFloat(), base, mark)
        val folio = index.toString() + "/" + total
        val folioPaint = textPaint(context, UiR.font.inter_variable, 28f, PaperMuted.toArgb(), Typeface.DEFAULT)
        canvas.drawText(folio, CARD_WIDTH - MARGIN - folioPaint.measureText(folio), base, folioPaint)
        FileOutputStream(file).use { output ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
        }
        bitmap.recycle()
    }

    /** The extra leading that makes [paint]'s line box [multiple] of its size. */
    private fun leading(paint: TextPaint, multiple: Float): Float {
        val metrics = paint.fontMetrics
        val natural = metrics.descent - metrics.ascent + metrics.leading
        return paint.textSize * multiple - natural
    }

    private fun gap(arabic: Boolean): Float = if (arabic) ARABIC_GAP else ENGLISH_GAP

    private fun paint(context: Context, arabic: Boolean): TextPaint {
        val typeface = ResourcesCompat.getFont(
            context,
            if (arabic) UiR.font.kitab_regular else UiR.font.literata_variable,
        ) ?: Typeface.DEFAULT
        return TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = if (arabic) ARABIC_SIZE else ENGLISH_SIZE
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

    private fun clean(dir: File) {
        val cutoff = System.currentTimeMillis() - 24L * 60L * 60L * 1000L
        dir.listFiles()?.forEach { file ->
            if (file.isFile && file.lastModified() < cutoff) file.delete()
        }
    }
}

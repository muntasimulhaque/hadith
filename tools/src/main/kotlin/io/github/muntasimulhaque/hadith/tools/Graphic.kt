package io.github.muntasimulhaque.hadith.tools

import java.awt.Color
import java.awt.Font
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

/**
 * The store's feature graphic, drawn from the content database.
 *
 * The name on the left, a hairline, and the first hadith's chapter and opening
 * lines on the right, in the app's own faces. It is never typed: the passage
 * is read from content/hadith.db, so the graphic cannot say a thing the app
 * does not hold (owner decision, 0.1).
 */
class Graphic(private val root: File) {

    private val paper = Color(0xFBF9F4)
    private val ink = Color(0x292622)
    private val muted = Color(0x5D5A55)
    private val outline = Color(0xE7E4E0)
    private val rubric = Color(0xA63A22)

    fun run(checkOnly: Boolean): Int {
        val image = draw()
        val file = File(root, "play-store/feature-graphic-1024x500.png")
        file.parentFile.mkdirs()
        if (checkOnly) {
            if (!file.isFile) {
                println("graphic: play-store/feature-graphic-1024x500.png is missing")
                return 1
            }
            val old = ImageIO.read(file)
            if (old.width != image.width || old.height != image.height) {
                println("graphic: the file is not 1024 by 500")
                return 1
            }
            for (y in 0 until image.height) for (x in 0 until image.width) {
                if (old.getRGB(x, y) != image.getRGB(x, y)) {
                    println("graphic: the file does not match its code at " + x + "," + y)
                    return 1
                }
            }
            println("graphic: ok")
            return 0
        }
        ImageIO.write(image, "png", file)
        println("graphic: drawn")
        return 0
    }

    private fun draw(): BufferedImage {
        val image = BufferedImage(1024, 500, BufferedImage.TYPE_INT_RGB)
        val g = image.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
        g.color = paper
        g.fillRect(0, 0, 1024, 500)

        val title = font("inter_variable.ttf", Font.BOLD, 76f)
        val subtitle = font("literata_italic_variable.ttf", Font.PLAIN, 34f)
        g.color = ink
        g.font = title
        g.drawString("Hadith", 72, 210)
        g.color = Color(ink.red, ink.green, ink.blue, 210)
        g.font = subtitle
        g.drawString("The Prophet's Guidance", 72, 268)

        g.color = outline
        g.fillRect(520, 72, 1, 356)

        val hadith = firstHadith()
        val chapterEn = hadith?.first ?: ""
        val arabic = hadith?.second ?: ""
        val english = hadith?.third ?: ""

        g.font = font("inter_variable.ttf", Font.PLAIN, 17f)
        g.color = rubric
        drawWrapped(g, chapterEn, 560, 108, 392, 24)

        g.font = arabicFont(34f)
        g.color = ink
        drawArabic(g, arabic, 560, 168, 392, 52, 3)

        g.font = font("literata_variable.ttf", Font.PLAIN, 20f)
        g.color = muted
        drawWrapped(g, english, 560, 336, 392, 28, 4)
        g.dispose()
        return image
    }

    private fun firstHadith(): Triple<String, String, String>? {
        val file = File(root, "content/hadith.db")
        if (!file.isFile) return null
        Sqlite(file).use { db ->
            db.connection.createStatement().use { s ->
                s.executeQuery(
                    "SELECT c.title_en, h.arabic, h.english FROM hadith h JOIN chapter c " +
                        "ON c.collection_id = h.collection_id AND c.book_number = h.book_number AND c.chapter_id = h.chapter_id " +
                        "WHERE h.collection_id = 'bukhari' AND h.number = '1'"
                ).use { r ->
                    if (r.next()) return Triple(r.getString(1), r.getString(2), r.getString(3))
                }
            }
        }
        return null
    }

    private fun font(name: String, style: Int, size: Float): Font {
        val file = File(root, "ui/src/main/res/font/" + name)
        return if (file.isFile) Font.createFont(Font.TRUETYPE_FONT, file).deriveFont(style, size)
        else Font(Font.SERIF, style, size.toInt())
    }

    private fun arabicFont(size: Float): Font {
        val file = File(root, "ui/src/main/res/font/kitab_regular.ttf")
        return if (file.isFile) Font.createFont(Font.TRUETYPE_FONT, file).deriveFont(size)
        else Font(Font.SERIF, Font.PLAIN, size.toInt())
    }

    private fun drawWrapped(g: java.awt.Graphics2D, text: String, x: Int, y: Int, width: Int, lineHeight: Int, max: Int = 2) {
        var line = StringBuilder()
        var drawn = 0
        for (word in text.split(' ')) {
            val candidate = if (line.isEmpty()) word else line.toString() + " " + word
            if (g.fontMetrics.stringWidth(candidate) > width && line.isNotEmpty()) {
                g.drawString(line.toString(), x, y + drawn * lineHeight)
                drawn++
                if (drawn >= max) return
                line = StringBuilder(word)
            } else {
                line = StringBuilder(candidate)
            }
        }
        if (line.isNotEmpty() && drawn < max) g.drawString(line.toString(), x, y + drawn * lineHeight)
    }

    /** Right to left, one line at a time, cut at a word boundary. */
    private fun drawArabic(g: java.awt.Graphics2D, text: String, x: Int, y: Int, width: Int, lineHeight: Int, max: Int) {
        val words = text.split(' ')
        val lines = ArrayList<String>()
        var line = StringBuilder()
        for (word in words) {
            val candidate = if (line.isEmpty()) word else line.toString() + " " + word
            if (g.fontMetrics.stringWidth(candidate) > width && line.isNotEmpty()) {
                lines.add(line.toString())
                if (lines.size >= max) break
                line = StringBuilder(word)
            } else {
                line = StringBuilder(candidate)
            }
        }
        if (lines.size < max && line.isNotEmpty()) lines.add(line.toString())
        for ((index, one) in lines.withIndex()) {
            val w = g.fontMetrics.stringWidth(one)
            g.drawString(one, x + width - w, y + index * lineHeight)
        }
    }
}

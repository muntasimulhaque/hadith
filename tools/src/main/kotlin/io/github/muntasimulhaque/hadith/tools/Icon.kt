package io.github.muntasimulhaque.hadith.tools

import java.awt.BasicStroke
import java.awt.Color
import java.awt.RenderingHints
import java.awt.geom.Arc2D
import java.awt.geom.Area
import java.awt.geom.Ellipse2D
import java.awt.geom.Rectangle2D
import java.awt.geom.RoundRectangle2D
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

/**
 * The mark: the Gate.
 *
 * A pointed arch on the colour of a leather binding, with one line of the
 * rubric across it, the way a manuscript opens a chapter. Drawn once here and
 * every surface is generated from it: the store icon, the launcher's layers,
 * and the five legacy tiles. The drawing is code so no two surfaces drift
 * (owner decision, 0.1).
 */
class Icon(private val root: File) {

    private val field = Color(0x5A2A20)
    private val paper = Color(0xFBF9F4)
    private val rubric = Color(0xC8503A)
    private val ink = Color(0x292622)

    fun run(checkOnly: Boolean, candidates: Boolean = false): Int {
        if (candidates) return drawCandidates()
        val out = File(root, "play-store")
        out.mkdirs()
        val icon512 = draw(512)
        if (checkOnly) {
            val existing = File(out, "icon-512.png")
            if (!existing.isFile) {
                println("icon: play-store/icon-512.png is missing")
                return 1
            }
            val old = ImageIO.read(existing)
            if (!same(old, icon512)) {
                println("icon: play-store/icon-512.png does not match its code")
                return 1
            }
            println("icon: ok")
            return 0
        }
        ImageIO.write(icon512, "png", File(out, "icon-512.png"))
        for (size in listOf(192, 96, 48)) {
            ImageIO.write(draw(size), "png", File(out, "icon-${size}.png"))
        }
        // The launcher's foreground, drawn on the adaptive canvas with the mark
        // inside the safe circle, and the monochrome silhouette beside it.
        File(root, "app/src/main/res/drawable").mkdirs()
        File(root, "app/src/main/res/drawable/ic_launcher_foreground.xml").writeText(vector(monochrome = false))
        File(root, "app/src/main/res/drawable/ic_launcher_monochrome.xml").writeText(vector(monochrome = true))
        File(root, "app/src/main/res/values/colors.xml").writeText(
            "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<resources>\n" +
                "    <color name=\"launcher_field\">#5A2A20</color>\n</resources>\n"
        )
        File(root, "app/src/main/res/mipmap-anydpi-v26").mkdirs()
        File(root, "app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml").writeText(
            "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n" +
                "<adaptive-icon xmlns:android=\"http://schemas.android.com/apk/res/android\">\n" +
                "    <background android:drawable=\"@color/launcher_field\" />\n" +
                "    <foreground android:drawable=\"@drawable/ic_launcher_foreground\" />\n" +
                "    <monochrome android:drawable=\"@drawable/ic_launcher_monochrome\" />\n" +
                "</adaptive-icon>\n"
        )
        File(root, "app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml").writeText(
            File(root, "app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml").readText()
        )
        // The legacy tiles: the same drawing on a rounded square, at each density.
        for ((density, size) in listOf("mdpi" to 48, "hdpi" to 72, "xhdpi" to 96, "xxhdpi" to 144, "xxxhdpi" to 192)) {
            val dir = File(root, "app/src/main/res/mipmap-$density")
            dir.mkdirs()
            ImageIO.write(draw(size), "png", File(dir, "ic_launcher.png"))
            ImageIO.write(round(draw(size)), "png", File(dir, "ic_launcher_round.png"))
        }
        // The notification's mark is the same arch, one colour, 24 units.
        File(root, "app/src/main/res/drawable/ic_mark.xml").writeText(notificationMark())
        println("icon: drawn")
        return 0
    }

    /**
     * The two candidates on one sheet, labelled, at the sizes a launcher shows:
     * the Arch (the mark the app carries now) and the Chain (the isnad: every
     * narration reaches the reader through a chain of narrators).
     */
    private fun drawCandidates(): Int {
        val dir = File(root, "play-store/candidates")
        dir.mkdirs()
        for (size in listOf(512, 96, 48)) {
            ImageIO.write(draw(size), "png", File(dir, "arch-" + size + ".png"))
            ImageIO.write(drawChain(size), "png", File(dir, "chain-" + size + ".png"))
        }
        val sheet = BufferedImage(1024, 620, BufferedImage.TYPE_INT_RGB)
        val g = sheet.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
        g.color = paper
        g.fillRect(0, 0, 1024, 620)
        g.drawImage(draw(256), 96, 120, null)
        g.drawImage(drawChain(256), 576, 120, null)
        g.color = ink
        g.font = font("inter_variable.ttf", java.awt.Font.BOLD, 30f)
        g.drawString("The Arch", 96, 430)
        g.drawString("The Chain", 576, 430)
        g.color = Color(0x5D5A55)
        g.font = font("inter_variable.ttf", java.awt.Font.PLAIN, 18f)
        g.drawString("A chapter's gate, one line of rubric", 96, 470)
        g.drawString("Three links: the isnad of every narration", 576, 470)
        g.dispose()
        ImageIO.write(sheet, "png", File(dir, "compare.png"))
        println("icon: candidates drawn (play-store/candidates/compare.png)")
        return 0
    }

    private fun font(name: String, style: Int, size: Float): java.awt.Font {
        val file = File(root, "ui/src/main/res/font/" + name)
        return if (file.isFile) java.awt.Font.createFont(java.awt.Font.TRUETYPE_FONT, file).deriveFont(style, size)
        else java.awt.Font(java.awt.Font.SERIF, style, size.toInt())
    }

    /**
     * The Chain: three rings, each overlapping the next, in paper on the same
     * leather ground. The links are drawn in order, so each ring covers the one
     * before it at the crossing, the way a chain reads.
     */
    private fun drawChain(size: Int): BufferedImage {
        val image = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
        val g = image.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
        val unit = size / 108.0
        g.color = field
        g.fillRect(0, 0, size, size)
        val outer = 15.0 * unit
        val inner = 8.5 * unit
        for (y in listOf(33.0, 54.0, 75.0)) {
            val center = java.awt.geom.Point2D.Double(54 * unit, y * unit)
            val ring = java.awt.geom.Area(java.awt.geom.Ellipse2D.Double(center.x - outer, center.y - outer, outer * 2, outer * 2))
            ring.subtract(java.awt.geom.Area(java.awt.geom.Ellipse2D.Double(center.x - inner, center.y - inner, inner * 2, inner * 2)))
            g.color = paper
            g.fill(ring)
            // A hairline of the field around each ring, so two rings that meet
            // read as two links rather than one blob at 48 pixels.
            g.color = field
            g.stroke = BasicStroke((1.6 * unit).toFloat())
            g.draw(java.awt.geom.Ellipse2D.Double(center.x - outer - 0.8 * unit, center.y - outer - 0.8 * unit, (outer + 0.8 * unit) * 2, (outer + 0.8 * unit) * 2))
            g.draw(java.awt.geom.Ellipse2D.Double(center.x - inner + 0.8 * unit, center.y - inner + 0.8 * unit, (inner - 0.8 * unit) * 2, (inner - 0.8 * unit) * 2))
        }
        g.dispose()
        return image
    }

    private fun draw(size: Int): BufferedImage {
        val image = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
        val g = image.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
        val unit = size / 108.0
        g.color = field
        g.fillRect(0, 0, size, size)
        g.color = paper
        g.fill(arch(unit))
        g.color = rubric
        val bar = Rectangle2D.Double(42 * unit, 56 * unit, 24 * unit, 4 * unit)
        g.fill(RoundRectangle2D.Double(bar.x, bar.y, bar.width, bar.height, 4 * unit, 4 * unit))
        g.dispose()
        return image
    }

    private fun round(image: BufferedImage): BufferedImage {
        val out = BufferedImage(image.width, image.height, BufferedImage.TYPE_INT_ARGB)
        val g = out.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        val radius = image.width * 0.22
        g.clip = RoundRectangle2D.Double(0.0, 0.0, image.width.toDouble(), image.height.toDouble(), radius, radius)
        g.drawImage(image, 0, 0, null)
        g.dispose()
        return out
    }

    /**
     * The arch: two shoulders that meet at a point, the way a manuscript's
     * chapter gate does. One path, so the fill and the silhouette agree.
     */
    private fun arch(unit: Double): java.awt.geom.Path2D.Double {
        val path = java.awt.geom.Path2D.Double()
        path.moveTo(34 * unit, 80 * unit)
        path.lineTo(34 * unit, 48 * unit)
        path.quadTo(34 * unit, 33 * unit, 54 * unit, 27 * unit)
        path.quadTo(74 * unit, 33 * unit, 74 * unit, 48 * unit)
        path.lineTo(74 * unit, 80 * unit)
        path.closePath()
        return path
    }

    /** The adaptive foreground: the arch and its line, on a transparent field. */
    private fun vector(monochrome: Boolean): String {
        val paperColor = if (monochrome) "#FFFFFFFF" else "#FFFBF9F4"
        return """
            <?xml version="1.0" encoding="utf-8"?>
            <vector xmlns:android="http://schemas.android.com/apk/res/android"
                android:width="108dp"
                android:height="108dp"
                android:viewportWidth="108"
                android:viewportHeight="108">
                <path
                    android:fillColor="$paperColor"
                    android:pathData="M34,80 L34,46 C34,30 44,24 54,24 C64,24 74,30 74,46 L74,80 Z" />
                <path
                    android:fillColor="#FFC8503A"
                    android:pathData="M42,56 L66,56 L66,60 L42,60 Z" />
            </vector>
        """.trimIndent() + "\n"
    }

    private fun notificationMark(): String = """
        <?xml version="1.0" encoding="utf-8"?>
        <vector xmlns:android="http://schemas.android.com/apk/res/android"
            android:width="24dp"
            android:height="24dp"
            android:viewportWidth="108"
            android:viewportHeight="108">
            <path
                android:fillColor="#FFFFFFFF"
                android:pathData="M34,84 L34,46 C34,30 44,24 54,24 C64,24 74,30 74,46 L74,84 L66,84 L66,48 C66,38 61,33 54,33 C47,33 42,38 42,48 L42,84 Z" />
            <path
                android:fillColor="#FFFFFFFF"
                android:pathData="M45,52 L63,52 L63,60 L45,60 Z" />
        </vector>
    """.trimIndent() + "\n"

    private fun same(a: BufferedImage, b: BufferedImage): Boolean {
        if (a.width != b.width || a.height != b.height) return false
        for (y in 0 until a.height) for (x in 0 until a.width) if (a.getRGB(x, y) != b.getRGB(x, y)) return false
        return true
    }
}

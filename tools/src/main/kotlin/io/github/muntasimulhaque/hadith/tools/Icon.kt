package io.github.muntasimulhaque.hadith.tools

import java.awt.BasicStroke
import java.awt.Color
import java.awt.RenderingHints
import java.awt.geom.Arc2D
import java.awt.geom.Area
import java.awt.geom.Ellipse2D
import java.awt.geom.RoundRectangle2D
import java.awt.image.BufferedImage
import java.io.File
import java.util.Locale
import javax.imageio.ImageIO

/**
 * The mark: the Arch.
 *
 * A pointed arch on the verdigris of the app's own pigment: the bāb, the gate
 * a manuscript opens a chapter with, and the rule inside it the chapter's
 * rule. It says a book opened at a chapter, which is the reading, and the
 * four doors of Contents answer it. It is the app's one mark: the owner chose
 * it over the chain of links on 9 December 2026, because a hadith is a text
 * with an isnād and not a hyperlink, and the chain is gone from the tree.
 * Every surface is generated from this drawing, the store icon, the
 * launcher's adaptive layers and monochrome, the splash, the notification's
 * silhouette, and the five legacy tiles, so no two surfaces drift (owner
 * decision, 0.1; 0.6 turned the field from leather red to verdigris, so the
 * mark belongs to this app and not to the Quran's; 1.1 enlarged the mark by
 * a tenth and made the notification a solid silhouette).
 */
class Icon(private val root: File) {

    private val field = Color(0x173F3C)
    private val paper = Color(0xF6F1E6)
    private val teal = Color(0x1F5A56)
    private val ink = Color(0x211E19)

    /**
     * The adaptive canvas's window: the inner 72 of the layer's 108 units.
     *
     * A launcher masks away the outer 18 units on each side and draws only the
     * middle 72, so a mark drawn on the store icon's own grid arrives at 1.5
     * times the store's proportion: the arch filled 78 percent of the tile
     * there against 52 percent in the store, and its shoulders touched the
     * mask. Every adaptive layer is drawn at this scale about the canvas
     * center, so the launcher and the store carry one mark at one proportion,
     * and `LauncherIconTest` measures it (owner decision, 1.0). The arch is 44
     * of the store's 108 units wide and 58.3 tall, 41 and 54 percent, a tenth
     * more than the 1.0 mark and still inside the 66 unit safe circle (owner
     * decision, 1.1).
     */
    private val window = 72.0 / 108.0

    fun run(checkOnly: Boolean): Int {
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
        // The splash ground travels with the field: the night values file
        // names it too, and a base file without it is a lint error
        // (MissingDefaultResource, owner decision, 0.6).
        File(root, "app/src/main/res/values/colors.xml").writeText(
            "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<resources>\n" +
                "    <color name=\"launcher_field\">#173F3C</color>\n" +
                "    <color name=\"launch_ground\">#F6F1E6</color>\n</resources>\n"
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
        // The notification's mark is the same arch, one colour, on the
        // notification's own 24 unit grid: a solid gate, no rule, so it cannot
        // read as the letter A at the status bar's size (owner decision, 1.1).
        File(root, "app/src/main/res/drawable/ic_mark.xml").writeText(notificationMark())
        // The splash is the same arch, whole, on the page's own ground.
        File(root, "app/src/main/res/drawable-night").mkdirs()
        File(root, "app/src/main/res/drawable/ic_splash.xml").writeText(splash(night = false))
        File(root, "app/src/main/res/drawable-night/ic_splash.xml").writeText(splash(night = true))
        println("icon: drawn")
        return 0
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
        g.color = teal
        g.fill(bar(unit))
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
     * chapter gate does. One path, so the fill and the silhouette agree, and
     * [scale] shrinks it about the canvas center for the adaptive window
     * (owner decision, 1.0).
     */
    private fun arch(unit: Double, scale: Double = 1.0): java.awt.geom.Path2D.Double {
        fun x(value: Double) = (54 + (value - 54) * scale) * unit
        fun y(value: Double) = (54 + (value - 54) * scale) * unit
        val path = java.awt.geom.Path2D.Double()
        path.moveTo(x(32.0), y(82.6))
        path.lineTo(x(32.0), y(47.4))
        path.quadTo(x(32.0), y(30.9), x(54.0), y(24.3))
        path.quadTo(x(76.0), y(30.9), x(76.0), y(47.4))
        path.lineTo(x(76.0), y(82.6))
        path.closePath()
        return path
    }

    /** The chapter's rule inside the arch: a stadium, four units tall. */
    private fun bar(unit: Double, scale: Double = 1.0): RoundRectangle2D.Double {
        fun x(value: Double) = (54 + (value - 54) * scale) * unit
        fun y(value: Double) = (54 + (value - 54) * scale) * unit
        val height = 4.4 * scale * unit
        return RoundRectangle2D.Double(x(40.8), y(56.2), 26.4 * scale * unit, height, height, height)
    }

    /**
     * The adaptive foreground: the same arch and the same stadium as the store
     * icon, drawn inside the 72 unit window of the 108 unit layer. The path
     * is generated from [arch]'s and [bar]'s own numbers, so the two surfaces
     * cannot drift into two drawings (owner decision, 1.0).
     */
    private fun vector(monochrome: Boolean): String {
        val paperColor = if (monochrome) "#FFFFFFFF" else "#FFF6F1E6"
        fun point(value: Double): String = number(54 + (value - 54) * window)
        fun length(value: Double): String = number(value * window)
        val arch = "M" + point(32.0) + "," + point(82.6) +
            " L" + point(32.0) + "," + point(47.4) +
            " Q" + point(32.0) + "," + point(30.9) + " " + point(54.0) + "," + point(24.3) +
            " Q" + point(76.0) + "," + point(30.9) + " " + point(76.0) + "," + point(47.4) +
            " L" + point(76.0) + "," + point(82.6) + " Z"
        val rule = "M" + point(43.0) + "," + point(56.2) +
            " L" + point(65.0) + "," + point(56.2) +
            " A" + length(2.2) + "," + length(2.2) + " 0 0 1 " + point(65.0) + "," + point(60.6) +
            " L" + point(43.0) + "," + point(60.6) +
            " A" + length(2.2) + "," + length(2.2) + " 0 0 1 " + point(43.0) + "," + point(56.2) + " Z"
        return """
            <?xml version="1.0" encoding="utf-8"?>
            <vector xmlns:android="http://schemas.android.com/apk/res/android"
                android:width="108dp"
                android:height="108dp"
                android:viewportWidth="108"
                android:viewportHeight="108">
                <path
                    android:fillColor="$paperColor"
                    android:pathData="$arch" />
                <path
                    android:fillColor="#FF1F5A56"
                    android:pathData="$rule" />
            </vector>
        """.trimIndent() + "\n"
    }

    /** A path coordinate, at most two decimals, with no trailing zeros. */
    private fun number(value: Double): String {
        val rounded = Math.round(value * 100.0) / 100.0
        if (rounded == Math.floor(rounded)) return rounded.toInt().toString()
        return String.format(Locale.US, "%.2f", rounded).trimEnd('0').trimEnd('.')
    }

    /**
     * The notification's mark: the arch as one solid silhouette on its own 24
     * unit grid. The 1.0 mark was an outline with the chapter's rule across the
     * middle, which at the status bar's size is the letter A
     * (owner decision, 1.1). It fills the optical square: 20 of 24 wide and
     * 21.5 tall.
     */
    private fun notificationMark(): String = """
        <?xml version="1.0" encoding="utf-8"?>
        <vector xmlns:android="http://schemas.android.com/apk/res/android"
            android:width="24dp"
            android:height="24dp"
            android:viewportWidth="24"
            android:viewportHeight="24">
            <path
                android:fillColor="#FFFFFFFF"
                android:pathData="M2,23 L2,9.5 Q2,3.2 12,1.5 Q22,3.2 22,9.5 L22,23 Z" />
        </vector>
    """.trimIndent() + "\n"

    /** The splash: the arch, whole, on the page's ground; no rule at this size. */
    private fun splash(night: Boolean): String {
        val color = if (night) "#FF93C9C3" else "#FF1F5A56"
        return """
            <?xml version="1.0" encoding="utf-8"?>
            <vector xmlns:android="http://schemas.android.com/apk/res/android"
                android:width="108dp"
                android:height="108dp"
                android:viewportWidth="108"
                android:viewportHeight="108">
                <path
                    android:fillColor="$color"
                    android:pathData="M32,82.6 L32,47.4 Q32,30.9 54,24.3 Q76,30.9 76,47.4 L76,82.6 Z" />
            </vector>
        """.trimIndent() + "\n"
    }

    private fun same(a: BufferedImage, b: BufferedImage): Boolean {
        if (a.width != b.width || a.height != b.height) return false
        for (y in 0 until a.height) for (x in 0 until a.width) if (a.getRGB(x, y) != b.getRGB(x, y)) return false
        return true
    }
}

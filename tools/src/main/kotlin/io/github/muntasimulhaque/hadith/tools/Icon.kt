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
 * The mark: the Arch.
 *
 * A pointed arch on the verdigris of the app's own pigment, the way a
 * manuscript opens a chapter. It is the app's one mark: the owner chose it
 * over the chain of links on 9 December 2026, and the chain is gone from the
 * tree. Every surface is generated from this drawing, the store icon, the
 * launcher's adaptive layers and monochrome, and the five legacy tiles, so no
 * two surfaces drift (owner decision, 0.1; 0.6 turned the field from leather
 * red to verdigris, so the mark belongs to this app and not to the Quran's).
 */
class Icon(private val root: File) {

    private val field = Color(0x173F3C)
    private val paper = Color(0xF6F1E6)
    private val teal = Color(0x1F5A56)
    private val ink = Color(0x211E19)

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
        // The notification's mark is the same arch, one colour, 24 units.
        File(root, "app/src/main/res/drawable/ic_mark.xml").writeText(notificationMark())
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
        val paperColor = if (monochrome) "#FFFFFFFF" else "#FFF6F1E6"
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
                    android:fillColor="#FF1F5A56"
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

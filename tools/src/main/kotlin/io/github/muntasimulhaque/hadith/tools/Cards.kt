package io.github.muntasimulhaque.hadith.tools

import java.awt.Color
import java.awt.Font
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.min

/**
 * The eight store cards and the words they say.
 *
 * The card is the app's own page, not a mock: the raw capture keeps the whole
 * display, and the card crops the device's top bar, sets one line of the
 * app's own type above it, and keeps the app's bar at the foot. The copy is a
 * sentence a reader would say, and it is held to `play-store/listing.md` by
 * `StoreCardCopyTest`, so the card and the listing cannot drift. The cards are
 * three forms because Play asks for three, and the same eight states are on
 * each (owner decision, 1.1).
 */
object StoreCards {

    /**
     * The three form factors Play asks for, each with its own capture and
     * its own system bar. The 3-button phone carries a 48 dp bar (126 px at
     * 420 dpi) and the gesture tablets a 24 dp one (48 px at 320 dpi); the
     * card drops exactly that bar so no triangle, circle, or pill reaches the
     * store (owner decision, 1.1).
     */
    enum class Form(val folder: String, val width: Int, val height: Int, val foot: Int) {
        Phone("phone", 1080, 2280, 126),
        Tablet7("tablet7", 1200, 1920, 48),
        Tablet10("tablet10", 1800, 2560, 48),
    }

    /** The page a card is drawn on. The night card keeps the night page. */
    enum class Face { Paper, Night }

    /**
     * One card: the frame it draws, its one line, the quiet sub only the first
     * carries, the description Play shows to a reader who cannot see it, and
     * the page it is laid on.
     */
    data class Card(
        val frame: String,
        val headline: String,
        val sub: String?,
        val alt: String,
        val face: Face = Face.Paper,
    )

    val cards: List<Card> = listOf(
        Card(
            frame = "01-reading",
            headline = "Open where you left off.",
            sub = "Offline. No ads. No account.",
            alt = "A chapter's opening and its introduction, then the hadith in Arabic, with the running head, the bar at the foot, and the explanation where the source covers it.",
        ),
        Card(
            frame = "02-search",
            headline = "A word finds the hadith.",
            sub = null,
            alt = "Search results for mercy with the found word washed in the translation.",
        ),
        Card(
            frame = "03-contents",
            headline = "Two books, one reading.",
            sub = null,
            alt = "Contents with Sahih al-Bukhari, Sahih Muslim, Last Read, and Saved above the books.",
        ),
        Card(
            frame = "04-chapters",
            headline = "The author's own chapters.",
            sub = null,
            alt = "A book's chapters with the Arabic title and the hadith each begins at.",
        ),
        Card(
            frame = "05-saved",
            headline = "Keep what you read.",
            sub = null,
            alt = "Saved hadith and Last Read, newest first.",
        ),
        Card(
            frame = "06-daily",
            headline = "One hadith a day.",
            sub = null,
            alt = "The daily hadith's hour picker, 7 AM chosen, over the reading.",
        ),
        Card(
            frame = "07-night",
            headline = "A page for the night.",
            sub = null,
            alt = "The same reading on the night page, with the explanation where the source covers it.",
            face = Face.Night,
        ),
        Card(
            frame = "08-share",
            headline = "A hadith to send.",
            sub = null,
            alt = "The share sheet with the hadith's card preview and its two actions.",
        ),
    )
}

/**
 * Composes the store cards from the committed captures.
 *
 * A card is the form's own geometry: the capture's width, the capture's
 * height, the top system bar dropped, the app's bar kept at the foot, and the
 * headline in a band above the page. The capture is not retouched; the card
 * around it is the store's paper and the app's own type. A missing frame or a
 * frame of the wrong size is refused rather than scaled silently, so a card
 * can never be made from a capture the store's device did not take.
 */
class Cards(private val root: File) {

    private val paper = Color(0xF6F1E6)
    private val ink = Color(0x211E19)
    private val muted = Color(0x5F5A50)
    private val teal = Color(0x1F5A56)
    private val night = Color(0x1C1A18)
    private val nightInk = Color(0xE5E2DB)
    private val nightMuted = Color(0xC1BCB2)
    private val nightTeal = Color(0x93C9C3)

    /** The band above the page, and the paper below the app's bar. */
    private val band = 100
    private val side = 8

    fun run(checkOnly: Boolean): Int {
        val display = font("literata_variable.ttf", 52f)
        val label = font("inter_variable.ttf", 22f)
        var made = 0
        var stale = 0
        for (form in StoreCards.Form.entries) {
            for (card in StoreCards.cards) {
                val frameFile = File(root, "play-store/frames/${form.folder}/${card.frame}.png")
                if (!frameFile.isFile) {
                    println("cards: ${frameFile.path} is missing; capture the frames first")
                    return 1
                }
                val frame = ImageIO.read(frameFile)
                if (frame == null) {
                    println("cards: ${frameFile.path} is not an image this reader can read")
                    return 1
                }
                if (frame.width != form.width || frame.height != form.height) {
                    println(
                        "cards: ${frameFile.path} is ${frame.width}x${frame.height}, " +
                            "expected ${form.width}x${form.height}",
                    )
                    return 1
                }
                val image = paint(frame, card, form, display, label)
                val target = File(root, "play-store/screenshots/${form.folder}/${card.frame}.png")
                if (checkOnly) {
                    val current = if (target.isFile) ImageIO.read(target) else null
                    if (current == null) {
                        println("cards: ${target.path} is missing")
                        stale++
                    } else if (!closeEnough(image, current)) {
                        println("cards: ${target.path} is not current")
                        stale++
                    }
                } else {
                    target.parentFile?.mkdirs()
                    ImageIO.write(image, "png", target)
                    made++
                }
            }
        }
        if (checkOnly) {
            if (stale > 0) return 1
            println("cards: the committed cards are current")
            return 0
        }
        println("cards: composed $made cards")
        return 0
    }

    private fun paint(frame: BufferedImage, card: StoreCards.Card, form: StoreCards.Form, display: Font, label: Font): BufferedImage {
        val w = frame.width
        val h = frame.height
        val foot = form.foot
        val nightFace = card.face == StoreCards.Face.Night
        val out = BufferedImage(w, h, BufferedImage.TYPE_INT_RGB)
        val g = out.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
        g.color = if (nightFace) night else paper
        g.fillRect(0, 0, w, h)

        g.color = if (nightFace) nightInk else ink
        if (card.sub != null) {
            // Two lines in the band: the first card alone carries the quiet
            // line under its headline, so it sets both a little smaller.
            g.font = display.deriveFont(40f)
            g.drawString(card.headline, side + 40, band - 38)
            g.font = label.deriveFont(18f)
            g.color = if (nightFace) nightMuted else muted
            g.drawString(card.sub, side + 40, band - 8)
        } else {
            g.font = display
            val metrics = g.fontMetrics
            val baseline = (band + metrics.ascent - metrics.descent) / 2
            g.drawString(card.headline, side + 40, baseline)
        }
        g.color = if (nightFace) nightTeal else teal
        g.fillRect(side + 40, band - 3, w - (side + 40) * 2, 2)

        // The capture: the system's top bar and its bottom bar are dropped,
        // the app's own bar stays, and the page is fitted to the card's slot
        // without a crop of the app (owner decision, 1.1).
        val sourceTop = 80
        val sourceBottom = h - foot
        val slotTop = band
        val slotBottom = h - foot
        val slotW = w - side * 2
        val slotH = slotBottom - slotTop
        val scale = min(
            slotW.toDouble() / w,
            slotH.toDouble() / (sourceBottom - sourceTop),
        )
        val dw = (w * scale).toInt().coerceAtLeast(1)
        val dh = ((sourceBottom - sourceTop) * scale).toInt().coerceAtLeast(1)
        val dx = (w - dw) / 2
        val dy = slotTop + (slotH - dh) / 2
        g.drawImage(frame, dx, dy, dx + dw, dy + dh, 0, sourceTop, w, sourceBottom, null)
        g.dispose()
        return out
    }

    /** A card that differs by more than a font's edge is stale. */
    private fun closeEnough(a: BufferedImage, b: BufferedImage): Boolean {
        if (a.width != b.width || a.height != b.height) return false
        var different = 0
        var samples = 0
        for (y in 0 until a.height step 2) {
            for (x in 0 until a.width step 2) {
                samples++
                val p = a.getRGB(x, y)
                val q = b.getRGB(x, y)
                if (Math.abs((p shr 16 and 0xff) - (q shr 16 and 0xff)) > 12 ||
                    Math.abs((p shr 8 and 0xff) - (q shr 8 and 0xff)) > 12 ||
                    Math.abs((p and 0xff) - (q and 0xff)) > 12
                ) {
                    different++
                }
            }
        }
        return different.toLong() * 200 <= samples.toLong()
    }

    private fun font(name: String, size: Float): Font {
        val file = File(root, "ui/src/main/res/font/" + name)
        return if (file.isFile) {
            Font.createFont(Font.TRUETYPE_FONT, file).deriveFont(size)
        } else {
            Font(Font.SERIF, Font.PLAIN, size.toInt())
        }
    }
}

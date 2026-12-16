package dev.reginaldomorais.claudedock

import com.intellij.ui.Graphics2DDelegate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.awt.Color
import java.awt.Font
import java.awt.Graphics2D
import java.awt.Rectangle
import java.awt.RenderingHints
import java.awt.image.BufferedImage

class ClaudeEmojiGraphicsTest {

    private val emojiFont = ClaudeEmojiFont()
    private val canvas = BufferedImage(80, 80, BufferedImage.TYPE_INT_RGB)
    private val screen = TextRecorder(canvas.createGraphics())
    private val graphics = ClaudeEmojiGraphics(screen, emojiFont, ClaudeEmojiImages())

    @Test
    fun `emoji chega a tela em cores e nunca como texto`() {
        drawEmoji(graphics)

        assertTrue("emoji foi desenhado como texto", screen.texts.isEmpty())
        assertTrue("nenhum pixel colorido", coloredPixels() > 0)
    }

    @Test
    fun `emoji cai na mesma posicao que o texto ocuparia`() {
        drawEmoji(graphics)
        val asImage = inkBounds()
        clear()
        // O terminal desenha com suavização; sem ela, a borda do glifo sai diferente.
        drawEmoji(canvas.createGraphics().apply {
            setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
        })

        assertEquals(inkBounds(), asImage)
    }

    @Test
    fun `graphics derivado tambem pinta emoji como imagem`() {
        drawEmoji(graphics.create() as Graphics2D)

        assertTrue(coloredPixels() > 0)
    }

    @Test
    fun `em HiDPI o emoji ocupa proporcionalmente mais pixels`() {
        drawEmoji(graphics)
        val normal = inkBounds()
        clear()
        graphics.scale(2.0, 2.0)
        drawEmoji(graphics)
        val scaled = inkBounds()

        assertTrue("era ${normal.width}, virou ${scaled.width}", scaled.width in normal.width * 2 - 3..normal.width * 2 + 3)
    }

    @Test
    fun `texto comum continua sendo desenhado como texto`() {
        graphics.font = Font(Font.MONOSPACED, Font.PLAIN, 13)
        graphics.drawChars("xAy".toCharArray(), 1, 1, 10, 20)

        assertEquals(listOf("A"), screen.texts)
    }

    @Test
    fun `imagem do emoji e reaproveitada entre pinturas`() {
        val images = ClaudeEmojiImages()
        val font = Font(Font.MONOSPACED, Font.PLAIN, 13)

        assertSame(images.get(EMOJI, font, 1.0), images.get(EMOJI, font, 1.0))
    }

    private fun drawEmoji(target: Graphics2D) {
        val text = EMOJI.toCharArray()
        val font = emojiFont.fontFor(text, 0, text.size, 13f)
        assumeTrue("nenhuma fonte de emoji instalada", font != null)
        target.font = font
        target.drawChars(text, 0, text.size, 10, 20)
    }

    private fun clear() = canvas.createGraphics().run {
        color = Color.BLACK
        fillRect(0, 0, canvas.width, canvas.height)
        dispose()
    }

    private fun pixels() = (0 until canvas.width).flatMap { x ->
        (0 until canvas.height).map { y -> Triple(x, y, Color(canvas.getRGB(x, y))) }
    }

    private fun coloredPixels() = pixels().count { (_, _, c) ->
        maxOf(c.red, c.green, c.blue) - minOf(c.red, c.green, c.blue) > 40
    }

    private fun inkBounds(): Rectangle {
        val ink = pixels().filter { (_, _, c) -> c.rgb != Color.BLACK.rgb }
        val bounds = Rectangle(ink.first().first, ink.first().second, 0, 0)
        ink.forEach { (x, y, _) -> bounds.add(x, y) }
        return bounds
    }

    /** Anota o que foi pedido como texto: é o que o Vulkan do JBR deixaria em branco. */
    private class TextRecorder(delegate: Graphics2D) : Graphics2DDelegate(delegate) {
        val texts = mutableListOf<String>()

        override fun drawChars(data: CharArray, offset: Int, length: Int, x: Int, y: Int) {
            texts += String(data, offset, length)
            super.drawChars(data, offset, length, x, y)
        }
    }

    private companion object {
        const val EMOJI = "↩️"
    }
}

package dev.reginaldomorais.claudedock

import com.intellij.ui.Graphics2DDelegate
import java.awt.Font
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.RenderingHints
import java.awt.geom.AffineTransform
import java.awt.image.BufferedImage
import kotlin.math.ceil

/**
 * `Graphics2D` que pinta emojis como imagem, e repassa todo o resto.
 *
 * Com a aceleração Vulkan ligada (`-Dsun.java2d.vulkan=true`, usada pelo GoLand 2026.3 em Wayland),
 * o JBR não desenha glifo colorido nenhum: o espaço fica em branco, sem erro. Imagens ele desenha.
 * Por isso o emoji é pintado em memória, onde o desenho é por software, e copiado para a tela.
 */
class ClaudeEmojiGraphics(
    delegate: Graphics2D,
    private val emojiFont: ClaudeEmojiFont,
    private val images: ClaudeEmojiImages,
) : Graphics2DDelegate(delegate) {

    override fun create(): Graphics =
        ClaudeEmojiGraphics(myDelegate.create() as Graphics2D, emojiFont, images)

    override fun drawChars(data: CharArray, offset: Int, length: Int, x: Int, y: Int) {
        val font = myDelegate.font
        if (!emojiFont.owns(font)) {
            super.drawChars(data, offset, length, x, y)
            return
        }

        val image = images.get(String(data, offset, length), font, myDelegate.transform.scaleX)
        val placement = AffineTransform.getTranslateInstance(x.toDouble(), y.toDouble())
        // A imagem está em pixels do monitor: volta para pixels lógicos ao ser posicionada.
        placement.scale(1 / image.scale, 1 / image.scale)
        placement.translate(-image.originX.toDouble(), -image.originY.toDouble())
        myDelegate.drawImage(image.pixels, placement, null)
    }
}

/** Emojis já pintados. O terminal repinta a tela inteira a cada frame; só é usado na EDT. */
class ClaudeEmojiImages {

    /** [originX] e [originY] localizam, dentro de [pixels], o ponto onde o texto começa. */
    class EmojiImage(val pixels: BufferedImage, val originX: Int, val originY: Int, val scale: Double)

    private data class Key(val text: String, val size: Float, val scale: Double)

    private val cache = object : LinkedHashMap<Key, EmojiImage>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: Map.Entry<Key, EmojiImage>) = size > MAX_IMAGES
    }

    fun get(text: String, font: Font, scale: Double): EmojiImage {
        val safeScale = if (scale > 0) scale else 1.0
        return cache.getOrPut(Key(text, font.size2D, safeScale)) { paint(text, font, safeScale) }
    }

    private fun paint(text: String, font: Font, scale: Double): EmojiImage {
        // Pintar já no tamanho final evita ampliar a imagem em monitores HiDPI.
        val scaledFont = font.deriveFont((font.size2D * scale).toFloat())
        val metrics = withGraphics(BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB_PRE)) {
            it.getFontMetrics(scaledFont)
        }
        // Folga para o glifo que passa um pouco das próprias métricas.
        val margin = ceil(scaledFont.size2D / 4).toInt()
        val originY = metrics.ascent + margin
        val pixels = BufferedImage(
            metrics.stringWidth(text) + 2 * margin,
            originY + metrics.descent + margin,
            BufferedImage.TYPE_INT_ARGB_PRE,
        )

        withGraphics(pixels) {
            it.setRenderingHint(
                RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON,
            )
            it.font = scaledFont
            it.drawString(text, margin, originY)
        }
        return EmojiImage(pixels, margin, originY, scale)
    }

    private fun <T> withGraphics(image: BufferedImage, block: (Graphics2D) -> T): T {
        val graphics = image.createGraphics()
        return try {
            block(graphics)
        } finally {
            graphics.dispose()
        }
    }

    private companion object {
        const val MAX_IMAGES = 512
    }
}

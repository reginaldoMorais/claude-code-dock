package dev.reginaldomorais.claudedock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.awt.Font

class ClaudeEmojiFontTest {

    @Test
    fun `reconhece grafemas com apresentacao de emoji`() {
        val emojis = listOf(
            "❓", // ❓
            "✅", // ✅
            "📎", // 📎
            "↩️", // ↩️
            "⚠️", // ⚠️
            "1️⃣", // 1️⃣
            "🇧🇷", // 🇧🇷
            "👨‍💻", // 👨‍💻
        )

        emojis.forEach { assertTrue("deveria ser emoji: $it", isEmoji(it)) }
    }

    @Test
    fun `mantem como texto o que nao pede apresentacao de emoji`() {
        val texts = listOf("↩", "⚠", "#", "1", "A", "❓︎", "─", "")

        texts.forEach { assertFalse("deveria ser texto: $it", isEmoji(it)) }
    }

    @Test
    fun `olha apenas o intervalo pedido`() {
        val text = "A❓B️".toCharArray()

        assertFalse(ClaudeEmojiFont.isEmoji(text, 0, 1))
        assertTrue(ClaudeEmojiFont.isEmoji(text, 1, 2))
        assertFalse(ClaudeEmojiFont.isEmoji(text, 2, 3))
    }

    @Test
    fun `sem fonte de emoji instalada a escolha fica com a plataforma`() {
        val emojiFont = ClaudeEmojiFont(listOf("Fonte Que Nao Existe"))

        assertNull(emojiFont.fontFor("❓".toCharArray(), 0, 1, 13f))
    }

    @Test
    fun `usa a fonte de emoji no tamanho pedido`() {
        val family = ClaudeEmojiFont.DEFAULT_FAMILIES.firstOrNull { Font(it, Font.PLAIN, 1).family == it }
        assumeTrue("nenhuma fonte de emoji instalada", family != null)

        val emojiFont = ClaudeEmojiFont()
        val text = "❓".toCharArray()
        val font = emojiFont.fontFor(text, 0, 1, 13f)

        assertNotNull(font)
        assertEquals(family, font!!.family)
        assertEquals(13f, font.size2D)
        assertSame("mesmo tamanho deve reaproveitar a fonte", font, emojiFont.fontFor(text, 0, 1, 13f))
        assertEquals(20f, emojiFont.fontFor(text, 0, 1, 20f)!!.size2D)
        assertNull(emojiFont.fontFor("A".toCharArray(), 0, 1, 13f))
    }

    private fun isEmoji(text: String) = ClaudeEmojiFont.isEmoji(text.toCharArray(), 0, text.length)
}

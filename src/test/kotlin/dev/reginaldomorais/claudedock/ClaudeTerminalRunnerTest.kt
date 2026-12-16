package dev.reginaldomorais.claudedock

import com.intellij.terminal.JBTerminalWidget
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import com.intellij.ui.Graphics2DDelegate
import com.jediterm.core.util.TermSize
import com.jediterm.terminal.TextStyle
import org.jetbrains.plugins.terminal.ShellStartupOptions
import java.awt.image.BufferedImage

/** Garante que a sessão nasce com o painel que sabe desenhar emojis. */
class ClaudeTerminalRunnerTest : BasePlatformTestCase() {

    fun `test a sessao usa o painel com suporte a emoji`() {
        val panel = createPanel()

        assertInstanceOf(panel, ClaudeTerminalPanel::class.java)
    }

    fun `test texto comum mantem a fonte da plataforma`() {
        val panel = createPanel() as ClaudeTerminalPanel
        val font = panel.getFontToDisplay("A".toCharArray(), 0, 1, TextStyle.EMPTY)

        assertFalse(font.family in ClaudeEmojiFont.DEFAULT_FAMILIES)
    }

    fun `test emoji usa a fonte colorida quando ha uma instalada`() {
        val text = "↩️".toCharArray()
        // Sem fonte de emoji na máquina (caso possível no CI) não há o que comparar.
        val expected = ClaudeEmojiFont().fontFor(text, 0, text.size, 13f) ?: return
        val panel = createPanel() as ClaudeTerminalPanel

        assertEquals(expected.family, panel.getFontToDisplay(text, 0, text.size, TextStyle.EMPTY).family)
    }

    fun `test o painel nunca pede emoji como texto`() {
        val emoji = "\u2753"
        if (ClaudeEmojiFont().fontFor(emoji.toCharArray(), 0, 1, 13f) == null) return

        val widget = createWidget()
        widget.setSize(400, 100)
        widget.terminalPanel.setSize(400, 100)
        widget.terminal.writeCharacters("A$emoji")
        val texts = mutableListOf<String>()
        val canvas = BufferedImage(400, 100, BufferedImage.TYPE_INT_RGB)
        (widget.terminalPanel as ClaudeTerminalPanel).paintComponent(
            object : Graphics2DDelegate(canvas.createGraphics()) {
                override fun drawChars(data: CharArray, offset: Int, length: Int, x: Int, y: Int) {
                    texts += String(data, offset, length)
                }
            },
        )

        assertTrue("o painel não pintou o texto: $texts", "A" in texts)
        assertFalse("emoji pedido como texto: $texts", texts.any { emoji in it })
    }

    private fun createPanel() = createWidget().terminalPanel

    private fun createWidget() = JBTerminalWidget.asJediTermWidget(
        ClaudeTerminalRunner(project).startShellTerminalWidget(
            testRootDisposable,
            ShellStartupOptions.Builder()
                .workingDirectory(ClaudeWorkingDirectory.resolve(project.basePath))
                .initialTermSize(TermSize(80, 24))
                .build(),
            // Adia o processo até a UI aparecer, o que não acontece no teste: nenhum shell nasce.
            true,
        ),
    )!!
}

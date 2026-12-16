package dev.reginaldomorais.claudedock

import com.intellij.terminal.JBTerminalWidget
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import com.jediterm.core.util.TermSize
import com.jediterm.terminal.TextStyle
import org.jetbrains.plugins.terminal.ShellStartupOptions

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

    private fun createPanel() = JBTerminalWidget.asJediTermWidget(
        ClaudeTerminalRunner(project).startShellTerminalWidget(
            testRootDisposable,
            ShellStartupOptions.Builder()
                .workingDirectory(ClaudeWorkingDirectory.resolve(project.basePath))
                .initialTermSize(TermSize(80, 24))
                .build(),
            // Adia o processo até a UI aparecer, o que não acontece no teste: nenhum shell nasce.
            true,
        ),
    )!!.terminalPanel
}

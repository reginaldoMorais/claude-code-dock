package dev.reginaldomorais.claudedock

import com.intellij.openapi.Disposable
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Disposer
import com.intellij.terminal.JBTerminalPanel
import com.intellij.terminal.JBTerminalSystemSettingsProviderBase
import com.intellij.terminal.ui.TerminalWidget
import com.jediterm.terminal.TextStyle
import com.jediterm.terminal.model.StyleState
import com.jediterm.terminal.model.TerminalTextBuffer
import com.jediterm.terminal.ui.settings.SettingsProvider
import org.jetbrains.plugins.terminal.JBTerminalSystemSettingsProvider
import org.jetbrains.plugins.terminal.LocalTerminalDirectRunner
import org.jetbrains.plugins.terminal.ShellStartupOptions
import org.jetbrains.plugins.terminal.ShellTerminalWidget
import java.awt.Font
import java.awt.Graphics
import java.awt.Graphics2D

/**
 * Runner padrão da plataforma, trocando só o painel que desenha a sessão.
 *
 * Processo, ambiente e `LocalTerminalCustomizer` vêm todos da superclasse: é ela que
 * `LocalTerminalDirectRunner.createTerminalRunner` instancia.
 *
 * Parte do acoplamento com a API de terminal (RNF-15), junto de [ClaudeTerminalSessionFactory].
 */
class ClaudeTerminalRunner(project: Project) : LocalTerminalDirectRunner(project) {

    override fun createShellTerminalWidget(
        parent: Disposable,
        startupOptions: ShellStartupOptions,
    ): TerminalWidget = ClaudeTerminalWidget(myProject, settingsProvider, parent).asNewWidget()
}

private class ClaudeTerminalWidget(
    project: Project,
    settingsProvider: JBTerminalSystemSettingsProvider,
    parent: Disposable,
) : ShellTerminalWidget(project, settingsProvider, parent) {

    /** Chamado de dentro do construtor da superclasse: nenhum campo desta classe existe ainda. */
    override fun createTerminalPanel(
        settingsProvider: SettingsProvider,
        styleState: StyleState,
        terminalTextBuffer: TerminalTextBuffer,
    ): JBTerminalPanel {
        val panel = ClaudeTerminalPanel(
            settingsProvider as JBTerminalSystemSettingsProviderBase,
            terminalTextBuffer,
            styleState,
        )
        Disposer.register(this, panel)
        return panel
    }
}

/** Painel do terminal que desenha emojis com a fonte colorida do sistema. */
internal class ClaudeTerminalPanel(
    private val fontSettings: JBTerminalSystemSettingsProviderBase,
    textBuffer: TerminalTextBuffer,
    styleState: StyleState,
) : JBTerminalPanel(fontSettings, textBuffer, styleState) {

    public override fun getFontToDisplay(text: CharArray, start: Int, end: Int, style: TextStyle): Font =
        EMOJI_FONT.fontFor(text, start, end, fontSettings.terminalFontSize)
            ?: super.getFontToDisplay(text, start, end, style)

    /** Emoji vai para a tela como imagem; ver [ClaudeEmojiGraphics]. */
    public override fun paintComponent(g: Graphics) =
        super.paintComponent(ClaudeEmojiGraphics(g as Graphics2D, EMOJI_FONT, EMOJI_IMAGES))

    private companion object {
        /** Compartilhadas entre sessões: a fonte de emoji é do sistema, não da sessão. */
        val EMOJI_FONT = ClaudeEmojiFont()
        val EMOJI_IMAGES = ClaudeEmojiImages()
    }
}

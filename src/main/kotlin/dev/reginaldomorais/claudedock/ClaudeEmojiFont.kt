package dev.reginaldomorais.claudedock

import java.awt.Font
import java.util.Locale

/**
 * Escolhe a fonte colorida para os grafemas que o Unicode manda exibir como emoji.
 *
 * O fallback da plataforma (`ComplementaryFontsRegistry`) devolve a *primeira* fonte capaz de
 * exibir o caractere, sem olhar a apresentação pedida. Assim `❓` cai num glifo monocromático de
 * símbolos e `↩️` fica com a própria JetBrains Mono, mesmo havendo fonte de emoji instalada.
 *
 * Sem dependência do terminal, para poder ser testada sem subir o IDE.
 */
class ClaudeEmojiFont(private val families: List<String> = DEFAULT_FAMILIES) {

    /** Resolvida uma vez: consultar as fontes do sistema a cada pintura seria caro. */
    private val baseFont: Font? by lazy {
        families.asSequence()
            .map { Font(it, Font.PLAIN, 1) to it }
            // Família ausente não falha: o AWT devolve "Dialog" no lugar.
            .firstOrNull { (font, family) -> font.getFamily(Locale.ROOT).equals(family, ignoreCase = true) }
            ?.first
    }

    /** Última fonte derivada. O terminal pergunta a cada grafema, quase sempre no mesmo tamanho. */
    @Volatile
    private var sizedFont: Font? = null

    /**
     * Fonte para o grafema em `[start, end)`, ou `null` quando a escolha cabe à plataforma:
     * não é emoji, não há fonte de emoji instalada, ou ela não tem o glifo.
     */
    fun fontFor(text: CharArray, start: Int, end: Int, size: Float): Font? {
        if (!isEmoji(text, start, end)) return null

        val base = baseFont ?: return null
        if (base.canDisplayUpTo(text, start, end) != -1) return null

        return sizedFont?.takeIf { it.size2D == size }
            ?: base.deriveFont(size).also { sizedFont = it }
    }

    /** Diz se [font] é a fonte de emoji escolhida aqui, em qualquer tamanho. */
    fun owns(font: Font): Boolean = baseFont?.name == font.name

    companion object {

        /** Fontes de emoji padrão de Linux, macOS e Windows, nesta ordem. */
        val DEFAULT_FAMILIES = listOf("Noto Color Emoji", "Apple Color Emoji", "Segoe UI Emoji")

        /** VS15: pede apresentação de texto. */
        private const val TEXT_PRESENTATION = '︎'

        /** VS16: pede apresentação de emoji. */
        private const val EMOJI_PRESENTATION = '️'

        /**
         * Diz se o grafema em `[start, end)` tem apresentação de emoji.
         *
         * `↩`, `⚠`, `#` e dígitos só contam acompanhados do VS16: sozinhos são texto, e ocupam
         * uma célula só — o glifo colorido, de duas, invadiria a vizinha.
         */
        fun isEmoji(text: CharArray, start: Int, end: Int): Boolean {
            if (start >= end) return false

            for (index in start until end) {
                when (text[index]) {
                    TEXT_PRESENTATION -> return false
                    EMOJI_PRESENTATION -> return true
                }
            }

            return Character.isEmojiPresentation(Character.codePointAt(text, start, end))
        }
    }
}

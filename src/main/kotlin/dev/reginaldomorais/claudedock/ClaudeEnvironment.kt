package dev.reginaldomorais.claudedock

/**
 * Monta o ambiente extra entregue à sessão (RF-19).
 *
 * Lógica pura e sem dependência de `Project`, para poder ser testada sem subir um IDE.
 * O mapa é aditivo: a plataforma o funde com o ambiente do shell e com o que os
 * `LocalTerminalCustomizer` injetam — inclusive o `CLAUDE_CODE_SSE_PORT` do plugin oficial.
 */
object ClaudeEnvironment {

    const val CONFIG_DIR_VAR = "CLAUDE_CONFIG_DIR"

    /**
     * Traduz o diretório configurado em variáveis de ambiente.
     *
     * Valor ausente ou em branco produz mapa vazio, deixando o CLI usar o padrão dele.
     * O `~` é expandido aqui porque variável de ambiente não passa por expansão do shell.
     */
    fun build(configDir: String?): Map<String, String> {
        val trimmed = configDir?.trim().orEmpty()
        if (trimmed.isEmpty()) return emptyMap()

        return mapOf(CONFIG_DIR_VAR to expandUserHome(trimmed))
    }

    /**
     * Troca o `~` inicial pelo diretório do usuário; `~outro/…` fica como está.
     *
     * Mesma regra de `OSAgnosticPathUtil.expandUserHome`, que não dá para usar: ele não existe na
     * 252, a versão mínima suportada, e a sessão morria com `NoSuchMethodError`.
     */
    private fun expandUserHome(path: String): String {
        val startsAtHome = path == "~" || path.startsWith("~/") || path.startsWith("~\\")
        return if (startsAtHome) System.getProperty("user.home") + path.substring(1) else path
    }
}

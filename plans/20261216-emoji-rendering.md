# Emojis coloridos nas sessões do Claude Code Dock

> **Status:** concluído em 2026-12-16, para a versão 0.11.2. 197 testes verdes.
>
> - **IDE real:** emojis simples coloridos e alinhados em respostas do Claude; `↩ ⚠ # 1` seguem como texto.
> - **Limitação aceita:** bandeiras e emojis compostos (🇧🇷, 👍🏽, 👨‍💻) saem quebrados. O JediTerm reserva de 4 a 11 colunas para eles, e o Claude Code conta 2.
> - **`verifyPlugin`:** compatível de 252 a 263. A tarefa ainda reprova por uso de API interna anterior a este plano.
> - **Fora do plano:** corrigido `expandUserHome`, que não existe na 252 (`bugfix/config-dir-home-expansion`).
> - **Defeito achado depois da 0.11.2:** com Vulkan, o JBR não desenha glifo colorido. Corrigido na 0.11.3, pintando o emoji como imagem (DEF-15 no SPEC).
> - **Sem confirmação manual registrada:** seleção e cópia, zoom e split com emojis.

## Context

Emojis como ❓ e ↩️ aparecem como glifos monocromáticos na sessão. O pedido é renderizá-los como emoji.

**Causa (verificada no bytecode da linha 262 e medida no JBR):** o terminal sabe desenhar emoji colorido, mas escolhe a fonte errada. `JBTerminalPanel.getFontToDisplay` delega a `ComplementaryFontsRegistry.getFontAbleToDisplay`, que devolve a *primeira* fonte capaz de exibir o caractere e ignora a apresentação emoji.

| Caso | Fonte escolhida hoje | Resultado |
|---|---|---|
| ❓ U+2753 | `Monospaced`, que cai em Noto Sans Symbols2 | monocromático |
| ↩️ U+21A9+FE0F | JetBrains Mono (tem o glifo e aceita o FE0F) | monocromático |
| 📎 ✅ | `Monospaced`, que cai em Noto Color Emoji | já sai colorido |

Com `Noto Color Emoji` direto, todos saem coloridos, inclusive em negrito/itálico e em sequências (👨‍💻, 🇧🇷, 👍🏽, 1️⃣). O clipe da segunda imagem parece ser o 📎 do Noto, que já é cinza-claro: ele não deve mudar.

A largura não é problema: o JediTerm já reserva 2 células para todos esses casos, e o glifo mede 2 células (20px com fonte 16).

## Abordagem

Trocar só a fonte, no ponto que a plataforma já consulta por grafema. Sem mexer em buffer, largura ou pintura.

### 1. Novo `ClaudeEmojiFont.kt`: a regra, sem dependência do terminal
- `isEmoji(text: CharArray, start: Int, end: Int): Boolean`
  - contém VS15 (U+FE0E): `false`
  - contém VS16 (U+FE0F): `true`
  - senão: `Character.isEmojiPresentation(primeiro code point)` (JDK 21, o toolchain do projeto)
- `fontFor(text, start, end, size: Float): Font?`: primeira família instalada entre `Noto Color Emoji`, `Apple Color Emoji` e `Segoe UI Emoji`, aceita só se `canDisplayUpTo(...) == -1`. Devolve `null` se não houver, mantendo o comportamento atual.
- A família é resolvida uma vez (`by lazy`) e a fonte derivada é guardada por tamanho: o método roda a cada grafema pintado.
- `↩`, `⚠`, `#` e dígitos **sem** VS16 continuam como texto, como manda o Unicode. Colori-los invadiria a célula vizinha, pois ocupam 1 só.

### 2. Novo `ClaudeTerminalRunner.kt`: ligação com a plataforma
Três subclasses pequenas, pelos pontos `protected` existentes:
- `ClaudeTerminalRunner : LocalTerminalDirectRunner` sobrescreve `createShellTerminalWidget`
- `ClaudeTerminalWidget : ShellTerminalWidget` sobrescreve `createTerminalPanel` e registra o painel com `Disposer.register(this, panel)`, como o original. É chamado **dentro do construtor da superclasse**, então não pode usar campos da subclasse.
- `ClaudeTerminalPanel : JBTerminalPanel` sobrescreve `getFontToDisplay`: `ClaudeEmojiFont.fontFor(...) ?: super.getFontToDisplay(...)`

### 3. `ClaudeTerminalSessionFactory.kt`
Trocar `LocalTerminalDirectRunner.createTerminalRunner(project)` por `ClaudeTerminalRunner(project)`. O método original só faz `new LocalTerminalDirectRunner(project)`, então os `LocalTerminalCustomizer` (e o `CLAUDE_CODE_SSE_PORT`) continuam valendo por herança. Ajustar o KDoc, que hoje diz ser o único acoplamento com a API de terminal (RNF-15).

### 4. Documentação
Entrada no `CHANGELOG.md` e cópia deste plano em `plans/`, seguindo o padrão `YYYYMMDD-nome.md`.

## Trade-offs

- **API interna:** há anotação `@ApiStatus.Internal` em `JBTerminalPanel` e `AbstractTerminalRunner`. Um upgrade do IDE pode quebrar; por isso tudo fica isolado em um arquivo.
- **Alternativa descartada:** pôr Noto Color Emoji como fonte secundária nas configurações do IDE. Não resolve ↩️ (a primária vence) e afetaria todos os terminais.
- **Alcance:** só as sessões do plugin mudam; o Terminal nativo do IDE fica igual.
- **macOS e Windows:** só o Linux foi medido. Sem fonte compatível, nada muda.

## Testes

- `ClaudeEmojiFontTest`: ❓, ✅, 📎, ↩️, ⚠️, 1️⃣, 🇧🇷 e 👨‍💻 são emoji; `↩`, `⚠`, `#`, `1`, `A` e `❓`+VS15 não são; intervalo `start/end` no meio do array; sem fonte instalada devolve `null`. O teste que exige a fonte real usa `Assume`, pois o CI pode não tê-la.
- Teste de plataforma (junto de `TerminalCustomizerReachTest`): o runner cria um widget com `ClaudeTerminalPanel`, e `A` mantém a fonte da plataforma.
- `TerminalCustomizerReachTest` passa a usar `ClaudeTerminalRunner`, para provar que os customizers ainda alcançam a sessão.

## Verificação

1. `./gradlew test`
2. `./gradlew verifyPlugin`: compatibilidade binária com as versões recomendadas. Conferir se cobre a 252 (`pluginSinceBuild`), pois só a linha 262 foi inspecionada.
3. `./gradlew runIde`, abrir uma sessão e pedir ao Claude que imprima `❓ ↩️ 📎 ✅ ⚠️ ❤️ 👨‍💻 🇧🇷 1️⃣` e `↩ ⚠ # 1`. A primeira linha deve sair colorida e a segunda igual a hoje. Conferir também alinhamento do texto seguinte, negrito, seleção, zoom da fonte e split.
   - Se ↩ continuar monocromático, o CLI o está enviando sem VS16; nesse caso, decidir com você antes de ampliar a regra.

Sem `git add`/`commit`: ao final, entrego os comandos (branch `feature/emoji-rendering`).

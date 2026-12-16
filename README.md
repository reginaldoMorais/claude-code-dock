<p align="center">
  <img src="src/main/resources/icons/claudeDuck.svg" alt="Claude Code Dock" width="128">
</p>

<p align="center">
  <a href="https://github.com/reginaldoMorais/claude-code-dock/releases/latest"><img alt="Release" src="https://img.shields.io/github/v/release/reginaldoMorais/claude-code-dock?sort=semver&label=release"></a>
  <a href="https://github.com/reginaldoMorais/claude-code-dock/actions/workflows/ci.yml"><img alt="Tests" src="https://img.shields.io/github/actions/workflow/status/reginaldoMorais/claude-code-dock/ci.yml?branch=main&label=tests"></a>
  <img alt="IntelliJ Platform 252+" src="https://img.shields.io/badge/IntelliJ%20Platform-252%2B-000000?logo=jetbrains">
  <img alt="JDK 21" src="https://img.shields.io/badge/JDK-21-orange?logo=openjdk">
</p>

# Claude Code Dock - JetBrains Plugin

Plugin pessoal para JetBrains que abre uma janela separada dentro do IDE, onde possamos interagir com o Claude Code de forma mais fluida, com cópia de texto, histórico de conversas, e talvez até integração com o código do projeto.

## Requisitos

- JDK 21 (o build usa `jvmToolchain(21)`)
- [Claude Code](https://code.claude.com/docs/en/overview) instalado e no `PATH`
- IDE JetBrains build 252 ou superior (sem `until-build`)

Gradle não precisa ser instalado — use o wrapper (`./gradlew`, Gradle 9.2.0).

## Build

```bash
./gradlew buildPlugin
```

Gera `build/distributions/claude-code-dock-<versão>.zip`, instalável via
_Settings → Plugins → ⚙ → Install Plugin from Disk…_

## Rodar em uma IDE de testes

```bash
./gradlew runIde
```

Abre uma instância sandbox da IDE com o plugin carregado. O estado da sandbox fica
em `.intellijPlatform/` (ignorado pelo git).

## Testes

```bash
./gradlew test
```

JUnit 4 + `TestFrameworkType.Platform`. Relatórios em `build/reports/tests/test/index.html`.
No GitHub, o workflow `CI` roda os testes a cada push na `main` e em cada PR — é ele que alimenta
o badge "tests".

## Verificação de compatibilidade

```bash
./gradlew verifyPlugin
```

Roda o IntelliJ Plugin Verifier contra as IDEs recomendadas.

## Release

Pelo GitHub: _Actions → Release → Run workflow_, informando a versão (`0.12.0`, ou `0.12.0-rc.1`
para pré-lançamento). Dois workflows dividem o trabalho:

- `release.yml` valida a versão, roda os testes, cria a tag `v0.12.0` e dispara o próximo.
- `release-plugin.yml` confere a tag, gera o `.zip` e publica a release (rc sai como
  pré-lançamento). Também roda quando uma tag `v*` é empurrada à mão.

Regras, em `scripts/release-version.sh`:

- formato `X.Y.Z` ou `X.Y.Z-rc.N` — as tags antigas `vX.Y.Z-rc`, sem número, ficam fora da
  comparação;
- a versão precisa ser maior que a última tag, e a tag não pode existir ainda;
- versão final só sai da `main`; rc sai de qualquer branch, para testar antes do merge;
- a versão vem da tag, não do `pluginVersion` do `gradle.properties`.

```bash
scripts/release-version.test.sh
```

## Configuração do build

Parâmetros ficam em [gradle.properties](gradle.properties):

| Propriedade        | Valor                            | Descrição                         |
| ------------------ | -------------------------------- | --------------------------------- |
| `pluginGroup`      | `dev.reginaldomorais.claudedock` | groupId do artefato               |
| `pluginVersion`    | `0.11.3`                         | versão do plugin                  |
| `platformVersion`  | `2026.2`                         | IntelliJ IDEA usado na compilação |
| `pluginSinceBuild` | `252`                            | build mínima suportada            |

A partir de 2025.3 (253) a JetBrains unificou a distribuição — não há mais IC
publicada separadamente, então compilamos contra a distribuição única.

## Emojis

As sessões usam a fonte de emoji do sistema: Noto Color Emoji (Linux), Apple Color Emoji (macOS) ou
Segoe UI Emoji (Windows). Só o Linux foi testado. Sem nenhuma delas, vale a fonte que o IDE escolher.

Bandeiras e emojis compostos (`🇧🇷`, `👍🏽`, `👨‍💻`) podem sair quebrados: o terminal do IDE reserva
colunas demais para eles.

## Estrutura

```text
src/main/kotlin/dev/reginaldomorais/claudedock/
  ClaudeToolWindowFactory.kt      # tool window dedicada
  ClaudeTerminalSessionFactory.kt # criação de sessões de terminal
  ClaudeTerminalRunner.kt         # painel do terminal com suporte a emoji
  ClaudeEmojiFont.kt              # escolha da fonte de emoji do sistema
  ClaudeEmojiGraphics.kt          # pinta o emoji como imagem (Vulkan do JBR)
  ClaudeCommand.kt                # montagem do comando `claude`
  actions/                        # nova sessão, resume, abrir dock
  settings/                       # Settings → Tools → Claude Code Dock
src/main/resources/META-INF/
  plugin.xml                      # declaração base
  plugin-terminal.xml             # opcional: só carrega com o plugin de terminal
```

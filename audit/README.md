# Auditoria visual dos JARs de referência

## Cobertura e reprodução

- [Índice por família e categoria](results/index.md)
- [SPMovesets](results/spmovesets.json) com 79 diretórios de habilidades, sete agrupamentos de sistemas adicionais, referências de classes e inventário de PNGs e shaders.
- [Shine](results/shine.json) com 132 funcionalidades individuais, 34 grupos, classes sugeridas, candidatos a configuração, PNGs e shaders.
- [Alpha por PNG](results/alpha.json) com contagem de pixels transparentes, parciais e opacos por recurso. Reproduza no PowerShell do Windows com `measure-alpha.ps1`.

Para recalcular, use `node audit/inventory.mjs <spmovesets.jar> <shine.jar>` na raiz do projeto. O script lê cada classe, JSON e cabeçalho PNG diretamente dos JARs e faz a análise sem rodá-los. As fichas distinguem referências diretas, referências transitivas, candidatos encontrados pelo nome e estado da observação em jogo. Os hashes identificam os dois JARs usados nesta auditoria.

O CFR 0.152 leu 1.345 unidades de compilação do SPMovesets com quatro métodos por recuperar. No Shine, lotes menores recuperaram passes de render, emissores e interface. A execução de Vineflower produziu 524 arquivos Java locais com falhas de recuperação e de memória registradas. O bytecode permanece a fonte dos pontos afetados. O inventário contém 4.594 classes, 1.032 JSON e metadados, 82 shaders e 1.969 PNGs. Uma leitura dos pixels encontrou 407 PNGs de alpha binário e 185 graduais no SPMovesets, e 414 binários e 896 graduais no Shine. Cinco arquivos são completamente transparentes e devem ser avaliados no contexto do clipe ou da máscara.

## Padrões que entraram nas skills

| Evidência estática | Aplicação original |
|---|---|
| O receptor de domínio de Goddy reúne desenho de casca, chão, fragmentos e aura. | Compor o Campo de Ressonância em fases e camadas com âncoras próprias. |
| Nebu desenha crescente, núcleo, brilho e rastros. | Separar a leitura forte do corte de sua sobreposição e dissipação. |
| Os ramos de Nita incluem vermelho, azul, cometa e fusão. Ope tem rotinas distintas para recorte de volume e estilhaços. | Dar a cada fase uma função e evitar ocultar o contato com efeitos persistentes. |
| Sonna e Zyra têm feedback de câmera, mudança de FOV e quadros de impacto. | Tratar feedback de tela como efeito local e parametrizável, com retorno ao estado base. |
| O Shine tem orçamento para luz por chunk, variantes de clima e emissores dependentes de superfície. | Limitar varreduras, emissão e memória por cliente. Conferir com modo de partículas reduzido. |
| O Shine filtra a máscara, reduz resolução, desfoca e compõe o bloom. | Renderizar uma máscara própria com oclusão, aplicar desfoque separável e compor o bloom do Eclipse de Quartzo. |

## Instâncias e evidência de campo

Os [testes dos mods originais](../testes-originais/README.md) rodam em pastas próprias, com Java 17 para Forge e Java 25 para Fabric. As sondas abrem o Minecraft diretamente pelo Java e escrevem logs, mundos e capturas locais por versão.

O roteiro do SPMovesets usa Forge 47.4.28, Minecraft 1.20.1, Java 17, GeckoLib 4.8.6 Forge e PlayerAnimator 1.0.2-rc1+1.20. O roteiro do Shine usa Minecraft 26.2, Fabric Loader 0.19.3, Java 25, Fabric API 0.152.1+26.2 e Sodium 0.9.2. O script `prepare-originals.ps1` monta instâncias separadas no Prism Launcher com os JARs e dependências locais informados. O usuário pode manter seus saves e perfis atuais.

1. No SPMovesets, use o manual, os controles e o boneco de treino. Compare preparação, impacto e fim em cada variante, em terreno aberto e com oclusão. Registre mão, alvo, mundo e HUD em colunas separadas.
2. No Shine, use cenas fixas para chuva, água, caverna, floresta, Nether e End. Mantenha a câmera e o tempo da cena e alterne cada efeito pelo menu do mod. As 132 entradas formam o índice da rodada.
3. Registre condições de reprodução, fontes, materiais, transparência, som, custo, visibilidade e estado. Use `verificado`, `pendente` ou `bloqueado` junto de uma evidência. Capturas dos mods de referência ficam no diretório de auditoria local, fora do pacote.

O [teste de cliente do Shine](../testes-originais/shine-fabric-26.2/RESULTADO.md) confirma bloom, chuva leve e transições de dimensão. A [rodada visual do SPMovesets](../testes-originais/spmovesets-forge-1.20.1/RESULTADO.md) registra a primeira habilidade das 12 famílias. O log do cliente Forge também registrou oito peças e duas aberturas nos recursos de efeitos de reinos. A cobertura visual individual de todas as variantes permanece pendente. O laboratório NeoForge mantém sua própria suíte de testes.

[SPMovesets 2.0-SU](https://www.curseforge.com/minecraft/mc-mods/spmovesets/files/9634311) · [Shine 3.1.1 para Fabric 26.2](https://modrinth.com/mod/shine/version/RqeUTVgc) · [Catálogo Shine](https://shine-wiki.pages.dev/reference/feature-explorer)

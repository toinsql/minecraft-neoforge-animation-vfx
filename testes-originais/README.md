# Testes dos mods originais

Dois ambientes de integração com mods, configurações, saves e logs próprios. As sondas moram nas respectivas pastas e geram seus JARs em `run/client/mods`. As capturas saem diretamente em `original local folder`. A [galeria de referência](../referencias-visuais/INDEX.md) reúne imagens de estudo no C:. Os testes do laboratório NeoForge continuam em `lab-portable/`.

| Pasta | Ambiente | Roteiro |
|---|---|---|
| [SPMovesets](spmovesets-forge-1.20.1/RESULTADO.md) | Minecraft 1.20.1, Forge 47.4.28, Java 17, GeckoLib 4.8.6, PlayerAnimator 1.0.2-rc1+1.20 | Executa GameTests do JAR e envia a entrada original de 20 habilidades. A fase visual usa Criativo e Pacífico. |
| [Shine](shine-fabric-26.2/RESULTADO.md) | Minecraft 26.2, Fabric Loader 0.19.3, Java 25, Fabric API 0.152.1+26.2, Sodium 0.9.2 | Fabric Client GameTest com cenas de bloom, água, chuva leve, Nether e End. |

O PowerShell executa diretamente o Java do perfil. O script consulta as bibliotecas, metadados e assets do cache de runtime indicado por `-RuntimeCache`. O padrão é o cache já instalado no Prism, com os JDKs gerenciados de Java 17 e 25. A interface do launcher fica fora da execução. Os JARs de entrada vêm da pasta informada em `-Downloads` e são conferidos contra o SHA-256 da auditoria. As dependências dos mods usam os JARs locais de `.cache/original-deps/`.

```powershell
.\testes-originais\Run-Original.ps1 -Mod spmovesets
.\testes-originais\Read-Evidence.ps1 -Mod spmovesets
.\testes-originais\Run-Original.ps1 -Mod shine
.\testes-originais\Read-Evidence.ps1 -Mod shine
```

Use `-PrepareOnly` ao recompilar a sonda ou montar os argumentos sem abrir o Minecraft. Execute as rodadas em sequência. Cada executável tem limite de memória próprio, e as capturas saem do framebuffer do jogo. Os saves ficam em `run/`.

Para repetir só as capturas do SPMovesets, use `Run-Original.ps1 -Mod spmovesets -SpmVisualOnly`. A rodada usa `run/client-visual`. Para rodar só os GameTests, use `-SpmNativeOnly`. O parâmetro `-SpmVisualOnly` em `Read-Evidence.ps1` combina os GameTests da execução principal com as capturas da execução visual.

Use `-SpmDistant` nos dois scripts para a vista distante a cerca de 37 blocos. Os prints da vista externa vão para `SPMovesets/distante` sob `-CaptureRoot`. As demais capturas ficam em `SPMovesets/primeira-pessoa` ou `Shine/Fabric-26.2` sob a mesma raiz.

No SPMovesets, o teste nativo roda com o framework Minecraft em um servidor integrado Forge, em mundo plano com dificuldade Normal e geração natural de mobs desligada. Isso preserva alvos hostis que os próprios testes criam. A fase de captura troca para Pacífico e mantém o jogador em Criativo. Cada execução visual produz 16 amostras em torno da entrada, soltura e fases posteriores. O registro confirma a entrada enviada e o consumo de energia. As imagens mostram as camadas que chegaram ao framebuffer. No Shine, a amostra de água usa o interruptor global, e a de bloom troca somente a configuração de bloom. Chuva leve e tempestade usam o controle do próprio mod e intensidades consultadas durante a simulação.

[GameTests no Forge 1.20.x](https://docs.minecraftforge.net/en/1.20.x/misc/gametest/) · [Testes de cliente no Fabric](https://docs.fabricmc.net/develop/automatic-testing)


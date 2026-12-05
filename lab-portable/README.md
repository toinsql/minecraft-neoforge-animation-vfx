# Laboratório de VFX

Minecraft Java 1.21.1, Java 21, NeoForge 21.1.267, GeckoLib 4.9.5 e PAL 1.1.6+mc.1.21.1.

## Compilar e validar

No PowerShell, a partir de `lab`, com Java 21 e Node.js no PATH.

```powershell
node tools/validate-art.mjs
.\gradlew.bat build
.\gradlew.bat runGameTestServer
.\gradlew.bat runClient
```

O build roda os testes JUnit de ordenação, cruzamento e tolerância de atraso das pistas. O GameTestServer valida spawn e ativação do Autômato, interseção com parede no servidor, codec e elegibilidade do musgo. O JAR é criado em `build/libs/`. O PAL é usado com as versões de Netty, Gson e das bibliotecas compartilhadas já fixadas pelo Minecraft. O JAR NeoForge do PAL contém o núcleo e seus componentes empacotados.

## Roteiro no jogo

A arena local é um mundo isolado em **Criativo e Pacífico**, com PvP desligado, sem geração natural de mobs e com spawn fixo. A pista central é de quartzo. O musgo fica à esquerda e a parede de pedra fica à direita. Um Autômato persistente fica no fim da pista. O mundo e as configurações da arena ficam em `run/arena/`.

```powershell
# Primeiro terminal
.\gradlew.bat runArena
# Segundo terminal
.\gradlew.bat runArenaClient
```

O cliente entra automaticamente em `127.0.0.1:25577`. Em outro cliente com as mesmas versões e o mod, use Conexão Direta nesse endereço. A arena dá permissões de comandos aos jogadores locais para facilitar os testes. O cliente comum de desenvolvimento continua disponível em `run/client/`.

| Cena | Como reproduzir |
|---|---|
| Pulso de Quartzo | Execute `/vfxlab pulse` em terreno plano. Em terceira pessoa, a trilha usa a pose da mão. Em primeira pessoa, observe o efeito de mundo no ponto de contato. |
| Campo de Ressonância | Execute `/vfxlab field`, olhando para uma área aberta. O orbe parte no tick 6, entra em contato no 25, abre o campo até o 36 e dissipa do 43 ao 64. |
| Eclipse de Quartzo | Execute `/vfxlab eclipse` em área aberta. A conjuração lança o núcleo no tick 22. O impacto no 42 abre a íris, a onda no chão e três cortinas espirais. O efeito termina no 144. Use céu escuro para ver o halo e dê cerca de 18 blocos de espaço ao redor do impacto. |
| Autômato de Quartzo | Execute `/vfxlab automaton`. A lente tem máscara emissiva. Para ativar o autômato mais próximo, use `/execute as @e[type=vfxlab:automaton,sort=nearest,limit=1] run vfxlab automaton`. |
| Brisa de Musgo | Coloque musgo em uma área descoberta próxima. O emissor amostra blocos carregados, respeita a opção de partículas e limita instâncias. |

## Verificar em dois clientes

1. Inicie a arena local com `gradlew.bat runArena`. Revise o `server.properties` e o EULA se solicitado na primeira execução.
2. Em processos separados, execute `gradlew.bat runClient` e `gradlew.bat runObserver`. Entre com ambos no servidor e mantenha os jogadores em distância de rastreamento.
3. Execute o pulso e o campo. Compare em cada cliente a única entrada `VFX impact` pelo mesmo UUID de execução. Repita enquanto um cliente se afasta, sai ou muda de dimensão.
4. Posicione uma parede entre o ponto de impacto e a câmera. Confira oclusão, alterne para Fabulous, use partículas mínimas e recarregue os recursos. As instâncias antigas devem desaparecer.

Com a arena em `127.0.0.1:25577`, é possível executar o cenário sem cliques. A suíte espera que ambos os clientes estejam próximos, envia dois comandos pelo conjurador, encerra os clientes e valida os registros. As classes de smoke ficam no source set de desenvolvimento.

```powershell
# Primeiro terminal
.\gradlew.bat '-PqaServer=127.0.0.1:25577' -PqaSmoke runWitness
# Segundo terminal
.\gradlew.bat '-PqaServer=127.0.0.1:25577' -PqaSmoke runObserver
# Depois de ambos encerrarem
.\tools\verify-multiplayer.ps1 -ServerRun arena
```

## Medir frame time

Use `/vfxbench on` e `/vfxbench off` em passagens equivalentes. Cada comando aquece por dez segundos e mede 60 segundos dentro do mundo. O log contém p50, p95, resolução e máximos observados. Use o mesmo ângulo de câmera, qualidade gráfica, limite de FPS e sequência de ações nas duas passagens. O contador cobre tempo entre frames e a reserva de partículas ambientes, que é conservadora. `/vfxbench stop` cancela a coleta e restaura os efeitos.

```powershell
.\gradlew.bat '-PqaServer=127.0.0.1:25577' -PqaBenchmark runObserver
```

O modo programado envia `vfxlab field` a cada 80 ticks em ambas as passagens e encerra o cliente depois de registrar os resultados.

## Suíte do Eclipse de Quartzo

Use a arena de QA em `127.0.0.1:25578`. Ela tem um mundo separado, com piso plano e uma parede opaca para o teste de profundidade. O cliente automatizado executa os comandos pelo jogo e usa a API de captura do Minecraft.

```powershell
# Primeiro terminal
.\gradlew.bat runExtremeServer
# Segundo terminal
.\gradlew.bat runExtremeClient
# Depois que o cliente encerrar
.\tools\verify-extreme.ps1
```

Procure `EXTREME PASS suite` em `run/extreme-client/logs/latest.log`. Se algum teste falhar, procure `EXTREME FAIL` com o nome da etapa. As imagens ficam em `run/extreme-client/screenshots/`. A suíte verifica Fabulous, bloom no mesmo quadro, oclusão, partículas mínimas, 24 conjuradores simulados com duplicatas de execução, recarga de recursos, troca de dimensão, reconexão e redimensionamento do framebuffer.

Para repetir Pulso, Campo e Eclipse em dois clientes reais, execute `runWitness` e `runObserver` em terminais separados com `'-PqaServer=127.0.0.1:25578' -PqaEclipseSmoke`. Depois execute `tools/verify-multiplayer.ps1 -ServerRun extreme-server -Eclipse`.

## One shot da Forja de Cobre

> NeoForge 1.21.1 · `arma.chama-fita + slash.nebu + hud.arco-carga + hud.combo-pulsos + compor.proximo-longe + luz.bloom-shine`. Crie uma espada de cobre de 32 px com chama âmbar presa à lâmina e ciclo de 12 ticks. Use carga de 12 ticks, corte ciano descendente e retorno verde-água ascendente no tick 26. Dê a cada corte borda facetada, núcleo estreito branco, franja quente e faíscas no contato confirmado. Deixe a mira livre e mostre seis segmentos de carga e duas marcas de acerto junto à hotbar. Faça a silhueta sobreviver a 37 blocos. O halo usa a profundidade do mundo. Valide alcance de quatro blocos, barreira opaca e cancelamento ao trocar de item.

No laboratório, equipe `vfxlab:copper_flame` na mão principal e clique com o botão direito. O servidor dá quatro e seis pontos de dano aos contatos. Entrar na água, trocar de item ou se deslocar três blocos a partir da origem cancela a execução. As poses `copper_charge`, `copper_sweep` e `copper_return` estão no projeto editável do jogador.

Para repetir o teste automatizado, inicie `runCopperServer` e, em outros dois terminais, `runCopperWitness` e `runCopperActor`. Os clientes entram em `127.0.0.1:25579`, aguardam as câmeras assentarem, acionam o item pelo caminho normal de uso e encerram após verificar dois impactos e um cancelamento. O log de cada processo tem a linha `COPPER PASS` com o identificador da execução e a distância medida. Os PNGs saem diretamente em `F:/Minecraft/Auditoria VFX/Combo de Cobre`. Nos dois clientes, use a propriedade Gradle `-PcopperCaptures=...` para mudar a pasta de saída.

Depois que os clientes encerrarem, execute `tools/verify-copper.ps1` para cruzar as fases do servidor, os IDs dos dois clientes e os dez PNGs. Se usar outra pasta nas capturas, passe o mesmo caminho em `-Captures`.

## Coração da Tempestade

> VFX: `slash.nebu + slash.descida + cast.orbe-nita + cast.dominio-goddy + hud.combo-pulsos + compor.proximo-longe + compor.colossal-budget + luz.bloom-shine`. Forje um catalisador de pixels lilás com núcleo âmbar. Faça dois cortes cruzados e uma descida diagonal, com três pictogramas direcionais que confirmam acertos junto à hotbar. Depois conduza três veios pintados por trajetórias curvas até o cristal. Faça o cristal rachar e travar antes de abrir um anel de chão de 21 blocos, arcos facetados e um núcleo acima da arena. Reserve as cores claras ao núcleo e deixe transparência entre os arcos.

Equipe `vfxlab:storm_heart` e use o botão direito olhando para um alvo próximo. Os golpes saem nos ticks 12, 26 e 40. A compressão fixa a âncora no tick 44 e o finalizador sai no 58. O ensaio usa `runTempestServer`, `runTempestWitness` e `runTempestActor` em processos separados. Os PNGs são gravados em `F:/Minecraft/Auditoria VFX/Coracao da Tempestade`. Os registros dos clientes mostram `TEMPEST PASS` com o mesmo ID de execução.

Após as capturas, o cliente principal mede o p95 de 180 quadros em cada modo, com o domínio desligado, só emissivo e com bloom. A câmera e o quadro do domínio ficam fixos durante a medição. O resultado aparece como `TEMPEST p95` no log.
Execute `tools/verify-tempest.ps1` ao final para conferir os PNGs, as três medições e a sequência nos três logs.

Para medir em um cliente isolado, use `runTempestActor -PtempestBenchmark` com a arena padrão ativa. Esse caminho valida as pistas reais da execução e mede os três modos em Fabulous sem capturas concorrentes.

### Revisão cinematográfica

A pose `storm_combo` é contínua do preparo ao retorno. O contato e a compressão seguem as pistas do servidor. A fita de 96×24 tem fonte original do ImageGen integrado, reduzida a quatro cores e margem vazia pelo `tools/bake-storm.ps1`. A placa escura tem três etapas, cada uma com 96×32. O orbe de 32×32, o fragmento de 16×16 e o selo vazado de 128×128 foram pintados em grade e saem de `tools/create-art.mjs`. O HUD usa atlas de pictogramas 27×27, trilho texturizado e pulso de 2,5 ticks. A lâmina e os seis quadros da chama usam grid de 16×16. Veja os [prompts com referências locais](../.agents/skills/minecraft-neoforge-vfx/references/prompts-combate-minecraft.md).

O modo `-PtempestFrames` cria uma arena de revisão separada. Execute `.\tools\run-gradle.ps1 --offline -PtempestFrames -PtempestDaylight -PtempestReviewPort=25602 runTempestServer` e, em outro terminal, `.\tools\run-gradle.ps1 --offline -PtempestFrames -PtempestReviewPort=25602 runTempestActor`. O ator grava as três câmeras na mesma execução. Use `-PtempestCaptures=...` no cliente para escolher uma pasta nova no F:. Use `-PtempestLean` se precisar limitar seu consumo de memória. `-PtempestMultiClient` habilita os observadores separados para testes específicos de rede.

Os perfis de cliente do laboratório, incluindo `runClient`, já entram com a apresentação de acessibilidade concluída, o narrador desligado e a música em 0%. A categoria de efeitos sonoros continua disponível para testar os impactos. O ajuste se limita às pastas `lab/run/`.

O terceiro golpe amostra a ponta e a base da lâmina na transformação final da mão. A cauda curta usa uma textura de 64×16 com núcleo apoiado no bordo da ponta. A passagem externa e a da mão local mantêm históricos próprios. Os fragmentos de contato usam a posição confirmada pelo servidor.

Um cliente valida as batidas ao vivo e reexibe no motor as pistas recebidas em três câmeras. O replay amostra pose, HUD e VFX de 0 a 112. Nas janelas dos golpes, da compressão e da erupção, também roda nos parciais 0,25, 0,50 e 0,75. Execute `node tools/review-tempest.mjs <pasta-de-capturas> <porta-da-revisão>` para cruzar os logs e validar os PNGs e a página que alinha as vistas a 20 TPS. Execute `tools/verify-tempest-hud.ps1 -Captures <pasta-de-capturas>` para conferir nos PNGs o estado de cada símbolo em todos os frames com HUD ativo.

Para conferir o símbolo de erro, use `-PtempestHudMiss` no cliente de revisão. O cliente principal muda a mira só durante a segunda batida. O servidor continua decidindo o resultado de cada golpe. Passe `--miss-second` a `review-tempest.mjs` e `-MissSecond` aos verificadores de HUD e impacto. Use uma pasta de capturas diferente para cada cenário.

A rodada com giro também registra a diferença entre a câmera e o tronco no tick 59. O índice exige pelo menos 20 graus de desvio para validar o cenário. Use o mesmo `verify-tempest-release.ps1` para conferir se a lâmina ainda aparece ao lado da mira.

Para revisar a Tempestade com a mão esquerda, passe `-PtempestLeftHand` ao cliente. Ele sincroniza sua configuração com o servidor e valida a mão da sequência e a mão do modelo antes de gravar as três vistas. Use `--left-hand` na geração da galeria e `-LeftHand` no verificador da soltura. Atualize o JAR do servidor e dos clientes juntos, pois essa pista usa a versão 3 do canal do laboratório.

Para a mesma prova com céu claro, acrescente `-PtempestDaylight` ao comando do servidor de revisão e escreva os PNGs em outra pasta. Use `tools/verify-tempest-transition.ps1` na cena noturna para comparar o pico e a pausa do segundo golpe com a captura que mostrava a interferência.

O atlas `textures/fx/combat_particles.png` tem lasca, brasa e clarão em células de 16×16. A Tempestade e a Forja de Cobre usam tintas diferentes para as mesmas faces pintadas. O impulso dos golpes usa brilho periférico, tremor amortecido e uma abertura breve de campo de visão. A intensidade cai até 22 blocos e usa os controles de acessibilidade do cliente. O contato aciona a maça ou a explosão vanilla e uma camada de ametista a partir da pista do servidor.

Na revisão diurna, rode `tools/verify-tempest-impact.ps1 -Captures <pasta-de-capturas> -Port <porta-da-revisão>` após encerrar os três clientes. O teste mede a borda antes, durante e depois do clarão e conta os disparos do som em cada cliente.

A casca do domínio usa placas de 16×24 com uma máscara de glow alinhada. A malha revela a pintura do ápice ao chão em cascata, mantém vazios entre as placas e curva as pontas para dentro na saída. Na revisão diurna, `tools/verify-tempest-shell.ps1 -Captures <pasta-de-capturas>` mede a leitura distante em todos os ticks entre a ignição e o retorno ao neutro.

Na soltura, a arma sobe durante a compressão, cruza em diagonal na batida e fica ao lado do alvo na absorção. A mão livre recua um tick antes do disparo. Use `tools/verify-tempest-release.ps1 -Captures <pasta-de-capturas>` na revisão diurna para conferir o espaço da manga e a aresta ciano da arma em primeira pessoa.

## Arte editável

`art/automaton.bbmodel` usa GeckoLib Animated Model e inclui base e máscara emissiva. `art/player_poses.bbmodel` é um rig de edição por ossos compatíveis com os clipes de demonstração. O JSON consumido pelo PAL usa os IDs internos `pulse`, `field` e `eclipse`. Confira o viewport ao abrir cada fonte, depois valide o export e teste no jogo.

`art/moss-spore-source.png` e `art/eclipse-iris-source.png` foram criados com ImageGen nativo. Os scripts `tools/bake-spore.ps1` e `tools/bake-eclipse.ps1` geram os respectivos sprites RGBA de 32×32 e 128×128. `tools/create-art.mjs` regenera os modelos, clipes e texturas procedurais originais, incluindo a faixa periódica de 64×32 do Eclipse.

[NeoForge MDK 1.21.1](https://github.com/NeoForgeMDKs/MDK-1.21.1-ModDevGradle) · [PAL 1.21.1](https://docs.zigythebird.com/pal/gettingstarted/how_to_add_lib_to_mod/) · [GeckoLib 4](https://github.com/bernie-g/geckolib/wiki)

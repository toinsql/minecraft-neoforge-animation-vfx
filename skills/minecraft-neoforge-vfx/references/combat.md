# VFX de combate no HUD, câmera e mundo

## Contrato da habilidade

Antes do asset, preencha uma linha por fase com tick de início e fim, âncora, silhueta, material, profundidade, público e limite. Distingua as vistas do conjurador, do alvo e do observador. Inclua o caso de cancelamento e quem recebe a confirmação de impacto. Exemplo original para um arco mineral.

| Fase | Primeira pessoa do conjurador | Observador a 25–40 blocos | HUD ou câmera |
|---|---|---|---|
| Preparação 0–8 | A mão sobe e um núcleo compacto cresce junto ao pivô da arma. | Pose de antecipação e brilho contido na mão. | O pictograma contrai e a barra de carga progride. |
| Lançamento 9–15 | Faixa de borda na lâmina e risco curto que se afasta da câmera. | Um arco largo e direcional mantém o percurso legível. | Pulso breve na borda do ícone quando a ação sai. |
| Impacto 16–19 | Faíscas do lado do contato e clarão curto com centro visível. | Núcleo branco no ponto confirmado, fragmentos com escala e queda. | Marcador só no cliente relevante. Tremor curto e regulável, com retorno à câmera base. |
| Sustentação 20–36 | Velocidade visual reduzida e pose mais relaxada. | Borda sustentada com contraste moderado. | Indicação de efeito ativo ou de cooldown, se servir ao jogador. |
| Dissipação 37–49 | As últimas faíscas perdem brilho e saem do centro da tela. | O arco abre falhas e o rastro apaga de trás para frente. | A informação transitória desaparece junto com a sua função. |

O servidor determina posição, duração, aceitação, impacto e cancelamento. Use um payload de início com ID de execução, ator, dimensão, tick inicial, semente e âncoras necessárias. Envie impacto confirmado para o conjunto de observadores e para os clientes que recebem feedback pessoal. Atraso razoável avança a idade. Um evento expirado é descartado. Para efeitos persistentes, sincronize o estado e o tick inicial quando o observador começar a acompanhar o ator ou a área.

## Três rotas de render no NeoForge 1.21.1

- **HUD.** Registre uma camada no `RegisterGuiLayersEvent` do mod bus cliente. Posicione a camada com `registerAbove` ou `registerBelow` em relação a `VanillaGuiLayers.HOTBAR`, `CROSSHAIR` ou `CHAT` conforme a função. Use a largura e altura escaladas do `GuiGraphics`, e o `DeltaTracker` para interpolar. Uma barra persistente lê o estado atual. Um flash, glifo ou anel transitório lê a idade da execução. Empilhe e desempilhe a pose de interface na própria camada.
- **Câmera e mão.** Use `ViewportEvent.ComputeCameraAngles` e `ComputeFov` para deltas transitórios. Para FOV de mundo, confira `usedConfiguredFov()` e some sobre a configuração atual do usuário. `RenderHandEvent` ocorre antes das transformações vanilla de equipar, atacar e posicionar o item. Use essa matriz para efeitos de câmera, ou use a transformação final do item no seu renderer ou na integração com PAL para prender arte à lâmina. Em terceira pessoa, `translateToHand` ancora a mão. Para a ponta exata, aplique também as rotações de item na mão e o `ItemDisplayContext`. Alimente o rastro externo com pontos em mundo. Confira lateralidade, mão secundária e o retorno a delta zero.
- **Mundo e alvo.** Use a âncora do osso para arma ou corpo e coordenadas de mundo para ponto de contato persistente. Trilhas usam amostras com tick, teleporte invalida o histórico e o UV segue a distância percorrida. Malhas, projéteis e domos usam caixa de culling que inclui todo o volume. Decais e ondas no chão leem profundidade. Se necessário, escolha target compatível com Fabulous e componha o bloom depois da transparência.

Em combo, defina o índice de cada golpe, janela de encadeamento e transições por acerto, erro e cancelamento. Identifique cada impacto por `execução + índice do impacto`, com confirmação por golpe. Uma substituição encerra pose, trilha, overlay e envelope de câmera anteriores. O mesmo vale para morte, desequipar, mudança de dimensão, desconexão e recarga. Mantenha as pistas essenciais com flashes, tremor ou partículas reduzidos. Use forma e contraste além da cor para indicar alvo, aliado, inimigo e estado da conjuração.

## Composição observada no SPMovesets

- **Nita.** O Vermelho aparece em camadas de núcleo, fragmentos e anéis segmentados. A pista de carga no HUD continua legível durante a preparação. Para uma habilidade original, use uma geometria simplificada para leitura distante, uma máscara de borda próxima e feedback de carga com um "soltar" visível.
- **Nebu.** Os cortes revelam um núcleo claro, volume translúcido e trajetórias paralelas. Para um corte original, varie a largura ao longo da fita e atrase as bordas secundárias poucos ticks para comunicar direção. Confira a largura projetada a distância de combate.
- **Goddy.** A Lança do Julgamento tem concentração de glints no alvo, formas maiores em profundidades distintas e texto de impacto no HUD. Dê papéis separados a contorno distante, partículas locais e informação de confirmação. Para domos grandes, mantenha casca, chão e fragmentos com fases e materiais próprios.
- **Pyro e Sonna.** Pyro usa formas quentes perto da câmera e impacto de mundo na mesma sequência. Sonna usa notas como assinatura no espaço. Use a vista distante para decidir quais partes ficam ancoradas na arena e preserve os sinais pessoais como feedback curto.

Para criar outra identidade, mude a forma dominante, material, ritmo, paleta e nomes. A primeira leitura vem da direção do gesto e da massa no mundo. Adicione os detalhes de mão e a interface por último para conservar essa leitura.

## Peso do impacto

Use um contato confirmado como origem comum das camadas. Reserve as intensidades máximas para as batidas que precisam dominar a sequência. Um corte inicial pode usar uma lasca iluminada e um estalo. Um golpe pesado pode acrescentar o deslocamento de câmera. Um finalizador pode combinar as camadas completas com som grave e dissipação mais longa no mundo.

| Camada | Entrada e recuperação | Verificação |
|---|---|---|
| Contato no mundo | Pinte o clarão, as lascas e as brasas em sprites com silhueta própria de 16×16. Expanda o clarão em menos de um tick e recue em 2–3 ticks. Faça os fragmentos seguirem o vetor do golpe. | Aponte o primeiro texel brilhante para o contato. A vista distante mantém o centro e a direção mesmo com partículas reduzidas. |
| Luz na tela | Use uma máscara curta de borda com centro transparente. Escolha um pico, interpolado a partir do tick do acerto, com recuperação em 2–3 ticks. Multiplique pela intensidade de tela configurada pelo jogador. | Compare o quadro anterior, o pico fracionário e o retorno. Confira mira, HUD e duas intensidades de GUI. |
| Câmera | Some rotação e impulso de FOV pequenos com decaimento rápido em até cinco ticks. Limite por distância, escolha uma contribuição quando elas concorrerem e use as opções de inclinação e FOV do cliente. | Teste separadamente com opções reduzidas e com câmera distante. A posição de referência retorna sem deriva. |
| Som espacial | Coloque um ataque grave no ponto de contato e um detalhe breve que identifique o material. Varie volume e altura conforme a batida, respeite a categoria de áudio e deduplique pelo ID. | Conte um disparo por batida na execução ao vivo e ouça com volume normal. Reveja distância, cancelamento e recepção tardia. |

O clarão do mundo pode crescer sem mover sua âncora. Preserve a velocidade e a direção da parte principal da animação durante esse pico. Ao rever quadro a quadro, escolha amostras a cada quarto de tick em torno do contato para detectar clarões tardios e aumentos de escala demorados. Use o [prompt de impacto com referências de Goddy e Nita](prompts-combate-minecraft.md).

## Prova em jogo

Capture antes da entrada, vários quadros ao pressionar, imediatamente antes e depois da soltura, durante a trajetória, no contato, na sustentação e até a dissipação. Registre o tick no nome ou no índice. Se o primeiro pico durar um ou dois ticks, use amostras mais densas em torno dele. Use primeira pessoa do conjurador, vista externa lateral a 25–40 blocos e, quando houver sincronização, um segundo cliente com alvo e observador. Compare início, centro da trajetória, impacto e duração de cada camada. Uma câmera livre serve para estudar enquadramento. Um segundo cliente verifica o público dos pacotes.

Confira a menor escala da GUI, HUD completo e oculto, mira, texto, boss bar, cooldown, mão, partículas mínimas, Fabulous e uma parede intermediária. Faça uma rajada e cancele uma ação durante a preparação. Conte um impacto por ID e verifique que a câmera, a pose e a interface voltam ao estado base. Em combate colossal, mantenha a silhueta sob carga e reduza detalhes secundários antes do núcleo.

[Camadas de GUI do NeoForge 1.21.1](https://github.com/neoforged/NeoForge/blob/1.21.1/src/main/java/net/neoforged/neoforge/client/event/RegisterGuiLayersEvent.java) · [Eventos de viewport](https://github.com/neoforged/NeoForge/blob/1.21.1/src/main/java/net/neoforged/neoforge/client/event/ViewportEvent.java)


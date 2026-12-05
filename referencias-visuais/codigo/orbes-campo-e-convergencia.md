# Orbes, campo, cometa e convergência

## O que as quatro rotinas ensinam

| Referência | Cadência que vale reaproveitar | Checagem em jogo |
|---|---|---|
| Vermelho, Ab1 | Concentre o núcleo luminoso fora da mira durante o preparo. Na soltura, deixe o núcleo ganhar distância e faça aros sucessivos marcarem a direção. A batida tem seu próprio estouro, brilho periférico e saída. | Primeira pessoa para ver mão e mira. Distância para distinguir a carga na mão do ponto de contato. |
| Azul, Ab5 | Dê ao campo um ponto estável no mundo. Separe chegada, sustentação e colapso. Faça fitas, lascas e alvos visuais convergirem para a mesma íris e preserve uma moldura escura em torno do pico branco da carga. | Mostre as duas extremidades de um vínculo. Registre o raio visual do campo na sustentação e o recolhimento pouco depois do colapso. |
| Cometa, Ab6 | Antecipe o local pelo chão. Dê ao corpo celeste uma origem alta, uma curva descendente com aceleração, um rastro tangente e um final de cratera que dura mais que o pico da luz. | Use um plano que inclua céu, percurso e chão. Compare o ponto de contato com o selo visto na preparação e o resíduo depois do clarão. |
| Fusão | Preserve duas fontes reconhecíveis no início. Faça os caminhos se tocar antes de revelar a terceira cor. Dê ao feixe geometria de direção e mantenha a marca do fim no mundo por mais tempo que o feixe. | Capture duas fontes, o primeiro quadro da terceira cor e o fim do feixe. Verifique a oclusão do feixe e o retorno do HUD. |

As quatro rotinas têm tomadas novas no Forge 1.20.1, com 22 amostras em primeira pessoa e 22 à distância por efeito. O Vermelho, o Azul e o Cometa foram acionados pelo canal de entrada do mod. Para a Fusão, a sonda chamou a entrada produtiva de `FusionManager.begin` com as duas posições controladas, após conceder a Nita ao jogador de prova. As rotinas `RojoFx`, `AzulFx`, `CometaFx` e `PurpuraFx` identificam as camadas. `AzulFx` separa orbe, vínculo, colapso e fragmentos. `CometaFx` tem passes de preparo, céu, cadeia, meteoro e selo. `PurpuraFx` separa convergência, supernova, feixe e cicatriz. `FusionManager` registra orbes em voo e campo do Azul e tem caminhos de encontro e soltura. Use a rota produtiva do mod ao aferir como essas etapas aparecem. [Vermelho perto](../combate/nita-perto-02-ativo.png) · [Vermelho de longe](../combate/nita-longe-02-ativo.png) · [Cometa após a soltura](../combate/variantes/nita-ab6-pos-soltura.png) · [Cometa de longe](../combate/variantes/nita-ab6-distante.png)

## Aprendizados da comparação em jogo

- **Azul.** A carga ocupa um plano grande com centro branco e bandas de azul frio. Depois da saída, o alvo e as linhas de atração ficam legíveis no espaço do campo. O branco pode mudar de estado junto com a órbita. Use a mesma textura-base e uma máscara de pico separada. [Carga](../combate/variantes/nita-azul-carga-quente.png) · [Campo](../combate/variantes/nita-azul-campo.png) · [Colapso](../combate/variantes/nita-azul-colapso.png) · [Vista distante](../combate/variantes/nita-azul-distante.png)
- **Cometa.** Dois aros concêntricos anunciam a direção em primeira pessoa. No avanço, o efeito original leva o jogador até perto da parede da arena e a câmera acompanha. Para a variante de meteoro, mantenha o sinal no ponto marcado e separe a cauda do corpo que cai. Uma implementação com movimento real pede prova própria de posição do ator, oclusão e retorno da câmera. [Aro duplo](../combate/variantes/nita-cometa-aro-duplo.png) · [Avanço distante](../combate/variantes/nita-cometa-avanco-distante.png)
- **Fusão.** As duas fontes percorrem uma volta, alternam altura e se fecham antes de revelar a cor central. O feixe tem anéis transversais que dão profundidade de túnel. Um conjunto de três marcadores de preparo ajuda a ler chamada, cruzamento e união. Use legendas e símbolos originais. [Par](../combate/variantes/nita-fusao-duas-fontes.png) · [Núcleo](../combate/variantes/nita-fusao-nucleo.png) · [Túnel](../combate/variantes/nita-fusao-tunel.png) · [Distância](../combate/variantes/nita-fusao-distante.png) · [Resíduo](../combate/variantes/nita-fusao-residuo.png)

## Converta o pedido em briefing

- **Repulsão.** “Crie um núcleo rubi com sombra externa, centro marfim deslocado e casca pixelada em 32×32. Mantenha um anel separado para comprimir a carga. No disparo, amostre a origem da mão, marque sentido e velocidade com aros atrás da cabeça e deixe o pico de impacto no alvo.”
- **Campo.** “Crie uma íris fria em dois estados. Durante o pico, concentre branco-azulado no miolo e deixe um contorno escuro entre a fonte e o aro frio. No campo sustentado, reduza o branco para dar leitura aos vínculos. Pinte um filamento curvo para vínculos e uma faixa com intervalos vazados. Faça os filamentos irem do perímetro ao centro. No colapso, reduza o raio enquanto o brilho sobe por pouco tempo.”
- **Queda.** “Use pintura de pedra e metal quente em três planos com um extremo mais claro. Separe o corpo, a cauda e a marca do chão. Faça a cauda seguir a direção de descida e o selo ter estado de aviso, batida e resíduo.”
- **Convergência.** “Pinte dois núcleos de cores distintas e um terceiro com bordas que guardem traços dos dois. Use dois caminhos em alturas diferentes e estreite a separação até a fusão. Faça um feixe de centro fino e bordas descontínuas, com vestígio no chão e dissipação separada.”

O laboratório em `original local folder` mantém a pintura original, o bake dos materiais e os quatro clipes de jogador. `AstralMove` guarda os tempos da ação. `AstralCast` resolve alcance, âncoras e contato com o servidor. `AstralMeshes` usa a mesma geometria de material e de máscara. `AstralReview` troca a câmera em um processo e amostra preparo, batida e saída a partir dos pacotes recebidos.


### Palma e distância de conforto

A primeira rodada do Rubi empurrou o núcleo para a borda do quadro. A revisão amostra a posição após `PlayerModel.translateToHand`, lê a mão dominante de cada execução e separa armazenamentos do passe local e externo. Em primeira pessoa, reserve margem adiante da manga e aplique uma escala específica ao orbe enquanto está em carga. Ao soltar, mantenha a última origem válida enquanto o projétil passa à âncora de mundo. Ao trocar de câmera, recarregar ou reiniciar o replay, descarte a amostra anterior.

O mesmo UV pode pintar caos de movimento de maneiras distintas. Uma fita no ar pode se orientar à câmera para manter a largura. Para fissuras e rastros rasantes, oriente a largura no plano do chão para que a marca sobreviva à troca de câmera. Na variante de Cometa em NeoForge, um eco de aros e fitas corre rente ao piso enquanto o núcleo cai por outra curva. O avanço do efeito é independente da posição do jogador.

A prova NeoForge terminou com 2.335 quadros em cinco vistas. Use a mesma câmera distante com e sem bloom, o perfil das solas e os subquadros das batidas para conferir o próprio efeito. [Palma do Rubi](../laboratorio/astral-rubi-palma.png) · [Carga da Safira](../laboratorio/astral-safira-carga.png) · [Campo](../laboratorio/astral-safira-campo.png) · [Aro do Cometa](../laboratorio/astral-cometa-aro.png) · [Dois planos do Cometa](../laboratorio/astral-cometa-dois-planos.png) · [Fontes da Confluência](../laboratorio/astral-confluencia-orbitas.png) · [Feixe distante](../laboratorio/astral-confluencia-feixe-distante.png)


# VFX ambientais, mobs e itens

## Gatilho e ciclo de vida

| Efeito | Gatilho e âncora | Material e controle |
|---|---|---|
| Brisa, folhas, esporos e poeira | Fonte exposta, bioma, horário, cobertura de céu e distância. Escolha pontos em chunks carregados com amostragem local. | Partículas com paleta do lugar, escala discreta e alpha natural. Limite tentativas por tick, vagas ativas e adaptação de densidade a distância. |
| Chuva, névoa e tempestades | Dimensão, clima e transição de estado. Defina se o volume acompanha a câmera ou tem origem no mundo. | Fade de entrada e saída, redução de distância no volume e profundidade para cobertura. Aplique configuração de partículas e limpe ao sair da dimensão. |
| Água reativa e marcas | Entrada confirmada no fluido, queda de objeto ou projeção no chão. Capture altura local e normal da superfície. | Anel ou decal no plano correto, atenuação por distância e idade. Prefira máscara e fragmentos locais para pouca profundidade. |
| Olhos e peças emissivas de mob | Estado da entidade e máscara alinhada ao modelo já posado. | Pequena área fullbright, alpha ou aditivo conforme o material. Preserve o contraste dos arredores e respeite o estado de invisibilidade definido pelo mod. |
| Aura, sopro e trilha de mob | Osso ou ponto de emissão, estado de movimento ou ataque. | Emita em ticks, use a pose no render e guarde a história em coordenadas do mundo. Limpe amostras quando mob, pose, dimensão ou chunk deixar de existir. |
| Lâmina com chama | Estado do item e pontos estáveis no eixo da lâmina. | Núcleo claro perto do metal, línguas em alpha, borda quente e fagulhas esparsas. Use a mesma âncora nos contextos de item relevantes. |

Uma varredura persistente deve ter limite por chunk ou janela de ticks. Para um efeito puramente cosmético, o cliente pode decidir emissão a partir de blocos carregados e semente espacial. Use estado de servidor para condições de partida, dano ou sincronização compartilhada. Teste a saída e entrada rápida na área, atualização de bloco, mudança de clima e recarga de recursos.

## Olhos e emissivos que acompanham mob

1. No Blockbench, identifique `head`, olhos e acessórios. Gere base e máscara com o mesmo atlas. Pinte só os texels que emitem. Revise o contorno de uma a três fileiras de pixels em escala real e a leitura a distância.
2. Para entidade nativa, adicione uma `RenderLayer` no renderer compatível ou por `EntityRenderersEvent.AddLayers`. Use a pose do modelo renderizado. O material `RenderType.eyes` serve para blend aditivo. Se o brilho respeitar invisibilidade, aplique a verificação do ponto de vista explicitamente antes da camada. Para entidade GeckoLib, use a camada emissiva da versão adotada e o atlas correspondente. Confira alpha, oclusão e variante de entidade.
3. Parametrize ativação, cor e intensidade a partir de estados legíveis como ameaça, carga ou repouso. Se os olhos precisarem deixar um halo, selecione a máscara para o bloom ou desenhe um halo local discreto. Se as superfícies vizinhas precisarem clarear, projete uma contribuição local com profundidade ou use a API de luz dinâmica compatível do projeto.
4. Teste com luz diurna e de tocha, afastamento e parede, giro de cabeça, morte, invisibilidade e múltiplas entidades. Conte custo por entidade ativa, incluindo desenho e sobreposição.

## Fogo em espada ou ferramenta

- **Rig.** Marque base, meio e ponta no espaço do item. Use a transformação final do item com o `ItemDisplayContext`, incluindo rotação, escala e offset, para localizar esses pontos. Para item próprio customizado em 1.21.1, valide `RegisterClientExtensionsEvent#registerItem`, `IClientItemExtensions#getCustomRenderer` e o modelo com renderer customizado antes de usar BEWLR.
- **Chama.** Faça núcleos quentes com forma pixelada, uma ou duas fitas mais suaves subindo da lâmina e uma taxa de fagulhas baixa. Anime o deslocamento do alpha e a deformação ao longo do eixo. Em alta velocidade, arraste o contorno pelo rastro de mundo. Considere idade, movimento e condições como água para acender ou apagar.
- **Vistas.** Confira primeira pessoa direita e esquerda e a silhueta externa a distância. Se houver render na GUI, chão, moldura ou item solto, escolha a representação adequada para cada contexto. Ao desequipar, trocar de mão ou teleportar, solte os rastros da instância anterior.
- **Brilho.** Preserve a textura base iluminada de forma normal, zonas emissivas pontuais e halo onde há calor. Se o projeto pedir iluminação colorida das superfícies, confira o efeito de perto e atrás de uma parede com a técnica de luz adotada. O custo de vazar cor sobre muitos blocos deve ser medido em separado do custo do sprite.

## Matriz de teste ambiental

Use a mesma posição de câmera e a mesma hora para capturas ligadas e desligadas. Para água, inclua superfície exposta, corrente e face coberta. Para clima, inclua céu aberto, teto e transição para outra dimensão. Para mobs ou armas, inclua pessoa que carrega a peça e observador distante. Verifique oclusão, terreno diagonal, sobreposição de instâncias, modo de partículas reduzidas e Fabulous. Na medição, registre resolução, hardware, p95 e picos de instâncias. Use a diferença de pixels como evidência da cena e a comparação de camadas para atribuir o resultado.

O Shine mostra como bloom, tempo, água e bioma mudam a aparência com escolhas pequenas por camada. Faça uma cena controlada para verificar esses gatilhos em isolamento antes de repeti-los juntos. Use [Direção vanilla-like](vanilla-like.md), [Prompts](prompts.md) e [Bloom](bloom.md) conforme o tipo de arte.

Para névoa de brejo, combine tag de bioma, faixa definida de hora, superfície de água, espaço livre acima e distância local. Use `FluidTags.WATER` e a altura da superfície. Em 1.21.1, `Level.isNight()` depende do escurecimento do céu. Se a cena depender do relógio, use a faixa de horário explicitamente. Ao nascer do sol, interrompa novos spawns e deixe as instâncias existentes dissiparem.

## Vapor de contato da chuva

Traduza “vapor quente no chão” em três pistas visíveis: respingo baixo na face atingida, subida que perde velocidade e dissolução em lóbulos com bordas recortadas. Faça a mesma pluma passar pelas três silhuetas com a idade. Use creme junto ao chão e cinza frio nas bordas. Use a face do bloco para julgar o tamanho. No ensaio, o respingo fica perto de um terço de bloco e a pluma chega a cerca de meio bloco de largura. [Animação, escala e pivôs de partículas](particulas-animadas.md)

Para vapor de uma superfície quente, consulte apenas colunas de chunks carregados. Ache a face superior e valide suporte, material, espaço e chuva no ponto. Combine uma tag de fontes quentes com uma tag de blocos que só emitem quando tocam uma fonte. Controle o adensamento por posição e por vista. Interrompa novas emissões quando a chuva acabar e deixe sair as instâncias que já nasceram.

Na prova, use três faixas reconhecíveis no mesmo enquadramento: quente exposta, fria exposta e quente coberta com vidro. Compare chuva sem o VFX e a mesma chuva com o VFX. A imagem seca mostra a transição de clima. Registre emissores por faixa e os limites em partículas completas, reduzidas e mínimas. Se o vento ou a distância mudar a silhueta, repita da altura do chão e em vista ampla. [Receita do ensaio no laboratório](../../../referencias-visuais/codigo/vapor-de-chuva.md)

[Registro de client extensions no NeoForge 1.21.1](https://github.com/neoforged/NeoForge/blob/1.21.1/src/main/java/net/neoforged/neoforge/client/extensions/common/RegisterClientExtensionsEvent.java) · [Camadas de render de entidades](https://github.com/neoforged/NeoForge/blob/1.21.1/src/main/java/net/neoforged/neoforge/client/event/EntityRenderersEvent.java)


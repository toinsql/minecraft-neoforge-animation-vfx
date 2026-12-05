# Direção de arte vanilla-like

Adote Minecraft Java como referência de material, proporção e escala de pixel. Para cada criação visual, consulte primeiro a [galeria no C:](../../../referencias-visuais/INDEX.md), instalada em `../../referencias-visuais/INDEX.md`. Abra as imagens e fases relevantes antes de compor prompts, rig ou render. Em outro projeto, procure o índice na raiz dele ou na instalação original. Em uma máquina sem a galeria, use os critérios a seguir e as referências disponíveis no projeto. Faça arte original a partir da forma, temporização, profundidade e organização das camadas observadas.

## Como reconhecer a estética

- **Silhueta em blocos e hierarquia de forma.** A arma, o alvo e o conjurador têm volume cúbico com juntas claras. Em Goddy, glints e estilhaços usam faces retangulares de tamanho variado. Em Nita, os anéis têm segmentos visíveis e o núcleo ocupa uma forma compacta. Use uma massa clara, fragmentos agrupados e arcos com degraus legíveis em tamanho de uso.
- **Paleta curta e calor localizado.** Pyro concentra amarelo quase branco onde a chama nasce, laranja quente na massa e tons mais escuros no fade. Nebu usa branco frio no corte, cinza azulado nas bordas e transparência para esfriar o rastro. Escolha uma cor dominante, um valor claro para o núcleo e uma faixa de valores para a borda. Reuse essa família de cores no ícone, nas partículas e no ambiente.
- **Transparência com função.** O núcleo do corte e os fragmentos preservam pixels nítidos. O volume ao redor cai em alpha e ocupa mais espaço. No Shine, o bloom se concentra em fontes por cima de blocos que conservam a textura vanilla. Em névoa e chuva, use alpha contínuo para a atmosfera e mantenha os contornos pixelados onde há uma gota, fragmento ou luz discreta.
- **HUD com gramática de Minecraft.** SPMovesets combina moldura escura, pictograma em escala de pixel, tipografia legível e uma cor coerente com a ação. Faça carga, custo e cooldown lerem pela forma, preenchimento e contraste. Preserve áreas de mira, hotbar e texto.
- **Detalhe tem distância.** O Vermelho de Nita em primeira pessoa ocupa a mão com núcleo, arcos e partículas. A cerca de 37 blocos, a leitura de preparo é um anel compacto no conjurador. Os cortes de Nebu agrupam linhas finas numa faixa clara e larga à distância. Preserve massa, direção e ritmo na vista externa. Adicione partículas finas, sinais de HUD e sobreposição curta na vista local pertinente.
- **Atmosfera ancorada no mundo.** No Shine, chuva, água e névoa seguem superfícies, céu, dimensão e o estado da cena. Use cor local do terreno, densidade distribuída, oclusão e fades sem degraus. A base do cenário deve continuar reconhecível por sua textura e iluminação em luz clara e escura.

| Recurso | Decisões de produção |
|---|---|
| Item e bloco | Use a resolução do pack, com 16×16 como ponto de partida vanilla. Faça a silhueta ler a 1×. Agrupe pixels, use paleta curta e contraste por face. Mantenha as junções de blocos repetíveis e a iluminação compatível com a luz do jogo. |
| Entidade e modelo | No Blockbench, prefira volumes cúbicos, placas e grupos articulados com proporções de Minecraft. Modele em unidades coerentes com uma face de bloco de 16 unidades. Posicione o pivô antes do clipe e confira a silhueta vista longe. Reserve geometria adicional para o recorte que atravessa a distância. |
| Atlas de entidade | Use as dimensões UV do rig. Conserve posição, sentido e margem das ilhas. Desenhe veios e superfícies em grupos de pixels coerentes com a densidade do atlas. Confira a mão esquerda, faces espelhadas e costuras em movimento. |
| HUD | Use pictogramas reconhecíveis e contornos no grid, área legível na menor escala e estado distinguível pela forma e pelo contraste. Deixe margem e ritmo de pixels iguais entre os ícones. Use uma cor de destaque por ação e aplique opacidade na composição. |
| Partícula, arco e trilha | Faça o núcleo em clusters reconhecíveis e use alpha gradual para dissipação. Gradientes suaves funcionam bem em aura, névoa e halo. Reserve glints e fragmentos duros para as áreas de contraste. |
| Emissivo e bloom | Alinhe a máscara emissiva ao UV do modelo. Faça o halo em uma camada independente, com brilho concentrado no emissor e queda curta. Revise a exposição para preservar material e leitura de borda. |
| Efeito colossal | Construa primeiro a massa de mundo que se reconhece a 25–40 blocos, como um crescente, cúpula ou anel. Reforce com textura e detalhe para perto. Preserve uma margem de contraste quando várias instâncias se sobrepõem. |

## Conferência da arte

1. Renderize o sprite final a 1× com o tamanho real do recurso. Inspecione pixels, borda do alpha, ponto de ancoragem e a continuidade do UV. Teste fundos de pedra escura, neve e céu.
2. No Blockbench, gire a peça e confira a escala entre ossos, encaixe de faces, pivôs e forma sob rotação. Exporte no formato aceito pelo renderer. Revise a densidade de pixels de peças próximas.
3. No jogo, use uma vista próxima e outra distante. Observe quais detalhes viram ruído. Remova linhas finas repetidas da leitura distante e preserve o contorno e a hierarquia de brilho. Confira HUD em duas escalas de GUI e a arma em ambas as mãos quando suportado.
4. Use vizinho mais próximo no acabamento pixelado. Para máscara ou aura suave, preserve o alpha na redução e examine a borda por cima de fundo claro e escuro. Teste a regra de transparência do material, a ordem de desenho e o efeito de mipmaps quando o atlas os usar.

Para materiais sólidos em malha, desenhe o recorte no modelo e preencha a UV da face. No gelo de Nowy, a face de 16×16 é opaca, o decal de chão tem 77% de pixels vazios e o brilho suave de referência do Shine é quase todo alpha parcial. Escolha o alpha por função da camada. Veja [as imagens e a decomposição do material](../../../referencias-visuais/codigo/movimento-e-fratura.md).

Para produzir raster, preencha [os prompts-base](prompts.md) com paleta, tamanho final, escala de pixel, alpha, pivô e uso. Para modelar e animar, use a skill `minecraft-neoforge-animation` e leve a direção de arte junto com o guia UV.


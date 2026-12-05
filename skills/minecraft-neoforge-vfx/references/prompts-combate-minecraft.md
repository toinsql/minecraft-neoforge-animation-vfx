# Prompts de combate com referência visual local

Antes de gerar, abra as referências citadas na linha correspondente. Use a [galeria no C:](../../../referencias-visuais/INDEX.md) e o JAR local para consultar o PNG original quando disponível. Leve para a imagem nova a densidade de texels, os níveis de alpha, a separação dos passes e a leitura no jogo. Preserve desenho autoral da forma e do motivo.

O orçamento de estilo é pequeno. Item e fragmento usam escala de sprite de inventário. O núcleo tem de 1 a 3 texels de largura nas fases nítidas. Veios se formam com degraus e montes de 1 a 4 texels. A maior parte do atlas do VFX deve ficar vazia. A paleta típica tem de três a seis cores por camada, com um valor claro reservado ao núcleo. Conserve o escuro do cenário entre as partes. Iluminação suave, quando necessária, entra numa máscara e num passe próprios.

| Entrada do Atlas | Referência para abrir e o que observar |
|---|---|
| `slash.nebu + trail.lamina` | [Nebu perto](../../../referencias-visuais/combate/nebu-perto-02-ativo.png) e [a distância](../../../referencias-visuais/combate/nebu-longe-02-ativo.png). No JAR, `textures/fx/nebu/slash_edge.png` tem 6×16 e `slash_trail.png` tem 24×384. Compare linha nítida e alpha irregular. |
| `cast.orbe-nita + impact.estilhacos` | [Nita perto](../../../referencias-visuais/combate/nita-perto-02-ativo.png) e [a distância](../../../referencias-visuais/combate/nita-longe-02-ativo.png). No JAR, `orb.png` é 32×32 e `cracks.png` é 64×64. Observe centro localizado e frestas grandes entre detalhes. |
| `cast.dominio-goddy + arte.mascara-anel` | [Variante Goddy](../../../referencias-visuais/combate/variantes/goddy-ab4-distante.png). No JAR, `textures/fx/goddy/shrine_seal.png` tem 256×256 com centro e setores vazados. O raio cresce no mundo. O PNG conserva espaços abertos. |
| `hud.combo-pulsos + hud.pictograma` | [HUD de Nita](../../../referencias-visuais/combate/nita-perto-02-ativo.png) e [HUD de Sonna](../../../referencias-visuais/combate/sonna-perto-01-inicio.png). Compare as silhuetas próprias de cada ação, o recorte da moldura escura e o contraste da barra sobre blocos e clarões. |
| `luz.bloom-shine` | [Bloom ligado](../../../referencias-visuais/mundo/0001_02-bloom-on.png) e [desligado](../../../referencias-visuais/mundo/0000_01-bloom-off.png). No JAR, observe a máscara radial suave em `textures/particle/lava_spray/lava_bloom_flash.png`. |

## Prompts-base prontos para adaptar

**Corte e cauda**

> Crie um sprite RGBA horizontal no grid 96×24 para [tipo de corte]. Referência de leitura: linha central fina de Nebu e cauda com interrupções de alpha. Faça uma faixa branco-gelo de 1–2 texels, borda [cor 2] fina e dois grupos quebrados [cor 3] de 1–4 texels. Deixe pelo menos 65% do canvas sem alpha. Eixo U segue o movimento da ponta. V concentra o núcleo no centro. A textura precisa continuar clara aplicada numa fita em perspectiva. Sem pingentes, cristais grandes, metal esculpido, letras, luz pintada fora da fita ou fundo.

> Para uma cauda sem vão na lâmina, mantenha o núcleo ao longo de V=0 no grid 64×16. Esse bordo acompanha a ponta. Deixe V=1 transparente, voltado para a guarda. Faça duas linhas de borda em gelo e lavanda, uma faixa irregular de ametista e só alguns texels ciano soltos. U percorre o histórico até a pose atual. Compare o alpha recortado de Nebu e mantenha o brilho suave em outra máscara quando a cena pedir.

**Soltura que sai da arma**

> Use `slash.nebu + trail.lamina + compor.proximo-longe` em [arma e tipo de matéria]. Abra Nebu em duas distâncias e veja como o fio claro dura menos que o eco translúcido. Escolha dois texels da parte cortante no modelo original e monte a fita curta com as posições após a pose. Pinte em RGBA 64×16 um fio de 1 texel em V=0, recortes coloridos de 1–3 texels e vazio até V=1. Use outro material para a frente de mundo e reserve o brilho suave para o fio que viaja. Na batida, retenha a amostra da ponta, faça a frente alcançar [alvo ou crista] e recolha a cauda da origem para fora. Deixe a pose continuar durante a dissipação. Valide o espaço da mira e a origem nas duas mãos e confira a chegada do efeito a distância. [Poses e âncoras](../../../referencias-visuais/codigo/poses-e-ancoras.md#da-ponta-da-arma-à-frente-do-efeito).

**Orbe, ponto de impacto e fragmentos**

> Crie um orbe RGBA de 32×32 com a leitura do núcleo escalonado de Nita. Miolo [cor clara] pequeno, duas bandas [tons] de pixel duro e alfa zero na margem. A oclusão e a órbita serão feitas no jogo. Gere em outra imagem um fragmento de 16×16 com três planos grandes de cor, aresta quebrada e pelo menos cinco texels de vazio ao redor. Vista frontal sem perspectiva isométrica. Sem brilho fora da silhueta. Use a mesma densidade de pixels de uma partícula de bloco.

**Convergência material antes do finalizador**

> Combine os termos do Atlas `cast.orbe-nita + compor.proximo-longe + luz.bloom-shine` para [material e gesto]. Abra Nita em duas distâncias e o comparativo de bloom do Shine. Pinte uma fita RGBA de 96×20 com um veio de 1–2 texels, duas bordas quebradas em [valores médios], lascas desprendidas e pelo menos metade do quadro em alpha zero. U vai da origem ao núcleo. Desenhe três células de 32×32 para o núcleo. Na primeira, mostre [face de sombra e fratura]. Na segunda, abra a fratura e revele [material quente ou frio]. Na terceira, mantenha um miolo claro pequeno e mude o contorno para sugerir o travamento. Faça máscaras do mesmo tamanho só para veios e fissuras luminosos. Use curvas com alturas diferentes, frente acelerada e chegadas escalonadas. Na tela, deixe a mira visível e mantenha o clarão de impacto para a soltura. Confira a origem, o percurso e a mudança da matéria em todas as câmeras.

**Impacto com peso**

> Combine `impact.glints-goddy + hud.fotograma-impacto + hud.tremor-curto + hud.impulso-fov`. Compare [a batida de Goddy](../../../referencias-visuais/combate/goddy-perto-02-ativo.png) e [o ataque perto de Nita](../../../referencias-visuais/combate/nita-perto-02-ativo.png). Para [contato], pinte uma lasca, uma brasa e um clarão de contato em três células RGBA de 16×16. Dê bordas recortadas, face média, plano de sombra e um texel forte de brilho. Aumente o clarão em menos de um tick e recupere em 2–3 ticks. Use uma máscara RGBA de 64×64 com borda irregular e centro completamente transparente. Some um tranco curto de câmera e um som espacial com ataque grave e detalhe agudo. Defina intensidade separada para corte, golpe pesado e finalizador. Cancele a contribuição visual por distância e escale com as opções de acessibilidade.

**Selo e chão**

> Crie um selo original RGBA top-down de 128×128. Use a leitura da casca e do selo do Goddy como direção. Trace duas bordas de 1–2 texels intercaladas e oito grupos pequenos de [motivo] com espaços entre eles. Centro totalmente aberto, margem transparente e pelo menos 75% de alpha zero. Pinte até quatro cores frias e um acento. O piso de Minecraft precisa continuar visível entre os traços. Sem medalha sólida, caligrafia, pergaminho, volume, metais renderizados ou halo.

**Casca colossal com placas facetadas**

> Combine `cast.dominio-goddy + arte.mascara-anel + compor.proximo-longe + luz.bloom-shine`. Abra o selo vazado de Goddy no JAR e observe no [close de Goddy](../../../referencias-visuais/combate/variantes/goddy-ab4-pos-soltura.png) as faces claras e escuras com borda dura. Pinte uma placa de [material] em RGBA 16×24, com topo estreito, ombro largo e cauda em degraus. Use sombra fria, uma face média, uma face de luz e uma aresta clara descontínua de um texel. Deixe uma abertura interna e margem transparente para que o cenário apareça entre placas. Crie uma máscara do mesmo tamanho com brilho apenas na aresta e no detalhe gravado. Use V=0 no ápice. Abra as placas em sequência do ápice ao chão, com torção e diferenças de idade. Em seguida, recolha as pontas e revele fendas antes de apagar. Use mais espaço negativo perto da mira. Confirme de longe que a casca ainda tem faces e que as áreas vazadas continuam legíveis.

**Erupção sólida, lascas e espuma ou poeira**

> Para [recife, cristal, raízes ou rocha], abra [as placas de Nowy](../../../referencias-visuais/combate/variantes/nowy-ab1-placas.png), [a quebra](../../../referencias-visuais/combate/variantes/nowy-ab1-fratura.png) e [a vista distante](../../../referencias-visuais/combate/variantes/nowy-ab1-distante.png). Pinte uma face original de 16×16 ou 32×32, frontal, sem perspectiva ou enquadramento. Cubra a face toda com massas médias de dois valores, faixas diagonais de 1–3 texels em direção à ponta, reentrâncias escuras e borda seca de um texel. Use [paleta de bloco] com no máximo um acento. A malha recorta a silhueta e fornece espessura. Pinte separadamente uma célula de lasca com margens transparentes, outra para [espuma ou poeira] e um decal vazado para ancorar o volume no chão. A camada de brilho usa uma máscara fina de detalhe, alinhada no mesmo UV, quando a matéria pede brilho. Confira três poses da própria massa, surgindo, armada e quebrada, com sombra nas faces, pedaços em trajetórias próprias e saída do chão.

> Para [ondas antagonistas], desenhe uma faixa horizontal de 128×32 em RGBA com o eixo U ao longo da frente e V da crista até a base. Pinte uma crista marfim recortada em degraus, dois planos [cores e valores da água], fendas isoladas entre massas e vazios largos na silhueta. Guarde a espuma solta em um sprite próprio. Prescreva duas posições iniciais separadas, alturas diferentes e a colisão no tick do gesto. Deixe a mira abrir entre as duas cristas antes do cruzamento. Na dissipação, reduza a altura e faça a espuma cair e se afastar. [Receita de volume e material](../../../referencias-visuais/codigo/movimento-e-fratura.md).

**HUD**

> Use `hud.combo-pulsos + hud.pictograma + hud.arco-carga`. Abra os HUDs de Nita e Sonna. Pinte uma placa RGBA de 96×32 por estado com a densidade da hotbar. Use uma base carvão, cantos chanfrados de um texel, três cavidades escuras com arestas em dois valores e um trilho texturizado de 3 px. Desenhe um pictograma próprio de 9×9 para [primeiro gesto], [reversão] e [impacto]. Dê a cada um contorno direcional, sombra deslocada de um texel e um ponto claro. No atlas de 27×27, organize uma linha por ação e colunas para pendente, acerto e erro. No erro, use um traço interrompido ou cruz. Guarde o brilho de confirmação em um sprite separado, com três quadros que recuam em até três ticks. Use a mesma grade para carga, foco e soltura. Na mudança de fase, acenda a aresta e o trilho com a cor do material correspondente. Deixe a mira livre e verifique os texels no cliente em fundo claro e escuro.

**Item e fogo**

> Crie um item diagonal RGBA 16×16 na escala das espadas vanilla. Cabo de três valores, guarda legível com dois pixels contrastantes e lâmina com sombra e brilho em clusters. Pinte uma camada separada de 16×16 com três línguas de chama de 1–2 texels presas à lâmina e margem em alpha. Em seis quadros, alterne as pontas da chama sem mover o fio da lâmina. Sem faíscas soltas na iconografia de inventário.

**Casca de painéis com material em movimento**

> Combine `cast.dominio-goddy + arte.mascara-anel + luz.bloom-shine + compor.proximo-longe` em [matéria e gesto]. Use a abertura, a casca ativa e a dissipação de Goddy para decidir onde o cenário aparece e o par ligado/desligado do Shine para decidir o alcance do halo. Pinte três células RGBA de 32×32 de [matéria], com sombra, cor-base e aresta luminosa. Dê a cada célula um recorte e uma fissura em posição diferente, e preserve o peso visual das grandes massas. Reserve a textura auxiliar, com o mesmo UV, para só as fissuras e bordas quentes. Faça os trechos montarem por altura e pela periferia, com inclinação e atraso próprios. Durante a sustentação, ancore [motivo central] a um pivô e dê a ele um gesto diferente da casca. Frature as placas em pedaços que se afastam. Use a mesma câmera distante com e sem bloom e compare o subquadro de maior brilho. [Texturas, arquitetura e prova](../../../referencias-visuais/codigo/metal-e-pressao.md).

**Orbes, atração, cometa e fusão**

> Antes de adaptar uma referência da Nita, escolha o comportamento que define o pedido. Use aros atrás da cabeça para avanço, vínculos fechando para atração, selo antes da descida para cometa ou duas origens separadas para convergência. Para atração, separe o pico branco-azulado da carga e o campo em que os vínculos ficam legíveis. Para convergência, alterne a altura das fontes, revele a terceira cor no encontro e dê profundidade ao feixe com aros transversais estreitos. Marque quando a cauda deixa a cena. Pinte núcleo, borda, filamento e máscara como materiais distintos. [Quatro prompts e receitas de implementação](../../../referencias-visuais/codigo/orbes-campo-e-convergencia.md).

## Verificação prática

Compare base, emissivo e bloom em jogo. A profundidade do brilho deve acompanhar o material. Guarde a fonte, bake, UV e largura real no log. Coloque a imagem final perto do assunto original da galeria e compare a leitura em 1× antes de expandir o finalizador. Uma textura grande e detalhada que perde silhueta depois do bake deve ser refeita na escala de uso.


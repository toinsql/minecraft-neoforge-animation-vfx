# Prompts para texturas vanilla e VFX

Dê ao usuário os prompts que vai usar, com os campos substituídos. Quando houver vários recursos, sugira um prompt por finalidade com a mesma paleta e direção de luz. Identifique qual será um conceito, uma textura UV ou um sprite em produção. O resultado final é conferido em jogo no tamanho de uso.

## Campos que mudam o resultado

| Campo | Exemplo |
|---|---|
| Uso no jogo | Albedo de bloco, UV de mob, máscara emissiva, sprite de impacto, faixa de trilha |
| Tamanho final | Bloco 16×16, atlas do rig 64×64, partícula 32×32, faixa 64×16 |
| Paleta e material | Basalto escuro, cobre oxidado, quartzo turquesa, três valores de brilho |
| Leitura e luz | Vista ortográfica frontal, luz implícita leve de cima, silhueta legível, fundo transparente |
| Regras de integração | Tile no eixo X/Y, UV fixo, alpha binário ou suave, pivô central, direção e número de frames |

## 1. Bloco vanilla de 16×16

> Crie uma textura original de [material] para uma face de bloco no Minecraft Java. Vista ortográfica frontal, quadrado, arte em pixels; simule a grade final de 16×16. Use [paleta] com quatro a sete valores, manchas agrupadas de dois a cinco pixels e detalhes pequenos o suficiente para repetição em paredes grandes. Mantenha o contraste parecido nas quatro bordas e a textura contínua nos eixos X e Y. Iluminação implícita discreta no material. Preencha todo o quadrado de forma opaca. Sem perspectiva, moldura, contorno externo, texto, marca d’água ou fundo de cena.

**Conferir.** Bata uma grade 3×3 com a textura. Observe emendas, padrões repetidos e manchas isoladas. No bloco iluminado por sol e por tocha, preserve diferença de material e leitura do conjunto.

## 2. Textura de entidade, item ou bloco com UV no Blockbench

> Use [guia UV exportado do meu modelo original] somente como mapa de onde pintar. Crie o albedo de [objeto/material] para o atlas final [largura×altura]. Preserve o contorno, posição, tamanho e orientação das ilhas. Nas ilhas use [paleta] e clusters de pixels nítidos, com sombra coerente entre faces vizinhas e contraste nos traços principais. Use detalhes únicos na frente e nos lados indicados. Deixe o restante transparente. A imagem deve ser uma folha plana, sem projeção, render 3D, legenda, texto ou iluminação de cena.

**Conferir.** Importe o resultado como camada de referência ou pinte o atlas sobre o guia no Blockbench. Confira costuras, ilhas espelhadas, contaminação entre faces e arestas sob rotação. O PNG final deve ter as medidas do rig. Se a geração mover uma ilha, corrija a textura através do guia antes de substituir o recurso do jogo.

## 3. Máscara emissiva

> A imagem-base [textura original] define coordenadas, tamanho [L×A] e paleta. Crie apenas uma máscara RGBA para iluminar [partes exatas], mantendo esses pixels alinhados à imagem-base. Nas áreas iluminadas preserve [cor e intensidade], com borda na mesma grade de pixels. Todo o resto deve ficar transparente. Sem brilho externo, névoa, sombra ou mudança de posição.

**Conferir.** Compare máscara e base lado a lado e em sobreposição. Para uma máscara exata, derive a seleção de pixels da base no editor e preserve as dimensões. Use a máscara com o material adequado e observe, no escuro, quais pixels ficam fullbright. Qualquer halo com área própria usa outra camada ou um shader.

## 4. Sprite pixelado para impacto ou magia

> Gere um sprite original de [forma e função] no universo visual de um mod Minecraft Java. Canvas quadrado transparente, com leitura no tamanho final [32×32 ou 64×64]. Forma principal [silhueta], pivô em [centro/base], com [cor núcleo], [cor média] e [cor externa]. Use pixels agrupados, paleta curta e bordas limpas. A forma ocupa [percentual] da área. Reserve pelo menos dois pixels transparentes ao redor na escala final. Sem cenário, piso, texto, objeto que lança a magia, lens flare ou sombra projetada.

**Conferir.** Teste sobre pedra escura, neve e céu. Para cutout, preserve alpha duro. Use alpha gradual somente quando o material da partícula ou do efeito suportar o comportamento. Verifique a seleção de sprite no nascimento ou por idade.

## 5. Sprite suave para névoa, aura ou partículas

> Crie um único sprite RGBA de [névoa, aura ou mote], isolado em fundo realmente transparente. Projete para [32×32, 64×64 ou 128×128] e câmera de jogo, com densidade no [centro/rodapé], contorno irregular e queda suave de alpha até zero antes das bordas. Paleta [cor fria/quente], assinatura legível sem halos grandes. Crie em vista frontal neutra. Sem fundo preto ou branco, borda sólida, símbolo, texto ou brilho estourado.

**Conferir.** Use visualização da camada alpha e prévia em dois fundos. Verifique pixel preto indevido nas bordas causado por composição, alpha premultiplicado ou filtro de redução incompatível com o material. No jogo, observe sobreposição, recorte perto de blocos e fade por idade.

## 6. Faixa de trilha ou arco

> Crie uma faixa horizontal RGBA para uma fita de trilha de [energia/vento], com largura final [64] e altura [16]. O percurso da fita é da esquerda para a direita. Faça o núcleo contínuo e legível no centro da largura da fita, com fade suave nas bordas de cima e de baixo. Varie o pulso de energia ao longo da faixa sem deslocar o eixo. O [início/fim] deve terminar em alpha zero para dissipação. Fundo transparente, arte frontal, sem mão, arma, personagem nem perspectiva.

**Conferir.** Aplique a faixa no UV da fita e teste a direção em dois giros e duas velocidades. O eixo longo acompanha a distância no rastro. Decida entre repetição e fade de ponta antes de exportar.

## 7. Flipbook de preparação, impacto e dissipação

> Crie uma referência de [N] quadros para [efeito] em fundo transparente. Todos os quadros usam a mesma câmera ortográfica, tamanho, pivô e margem. A ordem de leitura é [linha por linha]. Nos primeiros quadros, use contração ou acúmulo para preparação. Nos quadros de voo, preserve o eixo do projétil e alterne a forma do rastro ou do pulso. No quadro [número], marque a forma mais legível de impacto. Os últimos quadros dissipam com redução de alpha. Preserve paleta e direção. Sem números, linhas de grade, intervalos irregulares, mudanças de perspectiva ou fundo de cena.

**Conferir.** Separe a folha de referência em PNGs individuais com células exatas. Compare pontos de referência quadro a quadro. No fluxo de partículas 1.21.1, o JSON lista sprites por ID para o `SpriteSet`. O código escolhe variante no nascimento ou quadro conforme a idade. Defina a duração de cada quadro explicitamente quando usar uma curva de tempo própria. Uma célula sem pixels visíveis precisa de intenção explícita. Para mudanças de escala e alpha, anime essas propriedades em código e reserve o flipbook para mudanças reais de forma.

## 8. Íris de energia ou fenda colossal em geometria de mundo

> Gere uma única textura original para [eclipse/fenda/vórtice], em vista perfeitamente frontal, quadrada e com alpha real. Projete a leitura para [128×128 ou 256×256]. Centralize [abertura/silhueta] e deixe o interior vazado. Construa a forma com [quatro a seis arcos irregulares] e veios de [material vanilla de referência], privilegiando agrupamentos que sobrevivam à redução. Use RGB [neutro ou tonalidade clara] para receber cor do material no jogo. Reserve alpha alto para núcleos pequenos, transição gradual para bordas e pelo menos [8%] de respiro transparente até o limite. Sem perspectiva, fundo, vinheta, chão, texto ou halo retangular.

**Conferir.** Em tamanho final, amostre o alpha no centro e nas bordas. Teste ao sol e à noite. Inspecione onde duas camadas se sobrepõem e ajuste exposição até os veios permanecerem legíveis. Para a cortina que rodeia o vórtice, derive uma faixa separada que repete no eixo longo e zera o alpha nas bordas da largura.

## 9. Pictograma de HUD de combate

> Gere um pictograma original de [ação], isolado em RGBA, com leitura a [16×16 ou 32×32]. Use uma silhueta em grupos de pixels alinhados à grade, moldura retangular escura de baixos detalhes, núcleo [tom claro] e uma única cor de destaque [cor]. O motivo principal tem forma legível em monocromático. Reserve [2] pixels de respiro. Faça as versões [preparo/ativo/cooldown] com a mesma moldura e âncora. A saída contém somente o pictograma e transparência, pronta para composição no HUD de Minecraft.

**Conferir.** Leia na menor escala, em pedra escura, céu e gelo. Use texto real do jogo quando a ação precisar de nome ou contagem. Componha aro de carga, brilho curto e progresso em código com o tick real.

## 10. Olhos emissivos de mob em atlas UV

> Use o atlas UV fornecido de [mob original] em [dimensões] como guia. Gere máscara RGBA com emissão só nos texels dos olhos indicados, preservando coordenadas, largura, inclinação e espaçamento. Use [cor dos olhos] com [uma a três] fileiras de pixels nítidos e centro um valor mais claro. Mantenha cada ilha alinhada e todo pixel fora do olho com alpha zero. O resultado é uma textura plana, pronta para o material emissivo do rig Minecraft.

**Conferir.** Compare máscara e base por sobreposição. Gire o osso da cabeça no Blockbench e revise frente, perfil e distância. Teste o halo no renderer como camada separada.

## 11. Chama vanilla-like presa a uma lâmina

> Crie [N] quadros de uma chama original orientada da base para a ponta de uma lâmina, todos no mesmo canvas RGBA [32×64] e com pivô no centro da base. Use massas quentes em clusters de pixels, com núcleo amarelo quase branco localizado, corpo laranja, bordas vermelhas espaçadas e pequenas fagulhas quadradas. Mantenha a base estável e desloque as línguas para cima ao longo dos quadros. Use alpha suave só na dissipação. Cada célula contém chama isolada e margem transparente igual. A leitura combina com blocos escuros e luz do Minecraft.

**Conferir.** Faça o teste a 1× e durante o giro da espada. Ajuste o fluxo da chama sobre a lâmina e deixe fagulhas no espaço do mundo. Confira a leitura mesmo com o halo reduzido.

## Fluxo de qualidade

1. Consulte o índice local de referências visuais e transforme as características relevantes em direção de arte escrita. Gere conceito original com a ferramenta de imagem do host. Inclua guia UV quando a textura precisar respeitar as ilhas de um modelo.
2. Abra a saída. Compare silhueta, paleta, alpha e UV com o pedido. Ao editar a geração, faça uma alteração por vez e confira o que deveria permanecer estável.
3. Trate o PNG final como artefato de produção. Exporte pixel art em vizinho mais próximo; para redução de arte suave use composição e filtro adequados ao alpha. Confira a textura final em 1× e ampliação sem filtro. Para oclusão e material, compare em jogo.
4. Coloque a textura no namespace do projeto com nome minúsculo, registre origem e dimensões e valide a referência no JSON. Use ImageGen para geração e edição raster. Use o editor e os exportadores para UV, corte de células e montagem de recursos.


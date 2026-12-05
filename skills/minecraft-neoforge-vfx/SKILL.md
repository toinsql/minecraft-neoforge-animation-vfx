---
name: minecraft-neoforge-vfx
description: "Projete VFX vanilla-like em NeoForge 1.21.1. Use para adaptar prompts ou criar efeitos de HUD, combate, clima, mobs, luz e arte, inclusive com tokens do Atlas VFX como slash.nebu, luz.bloom-shine e arma.chama-fita."
---

# VFX para NeoForge 1.21.1

Aceite pedidos livres, inclusive uma frase sem termos do Atlas. Extraia a entrega, o gatilho e as preferências expressas. Use as características indicadas nas referências e os termos do Atlas como insumos. A escolha explícita do usuário tem prioridade sobre os padrões da receita. Complete detalhes reversíveis com o contexto do projeto, sem exigir formulário nem termos. Use o [guia de prompts do Atlas](../../../atlas-vfx/index.html#guia-prompts) para orientar quem quiser escrever um pedido mais direcionado.

Quando o pedido for transformar, adaptar ou melhorar um prompt, use [Adaptação de prompts](references/adaptar-prompts.md) e entregue o prompt pronto para copiar. Quando o usuário também pedir a implementação, use o resultado como briefing e prossiga no mesmo pedido.

Quando o pedido pedir um efeito em uma frase curta, faça a [adaptação internamente](references/adaptar-prompts.md#briefing-interno-para-executar-uma-frase-curta) e preserve a entrada para a revisão. Escolha uma primeira prova que ataque o maior risco de leitura em jogo. Para combate com mira variável ou cancelamento, prove ambos ao vivo. Use replay sincronizado para comparar a mesma batida entre câmeras.

Para tokens `VFX: termo + termo` ou pedidos que nomeiam um efeito de referência, leia o [guia do Atlas VFX](references/atlas-guia.md) e resolva os termos no catálogo antes do desenho.

Para arte estilizada de combate, HUD próprio e animação de materiais, leia [Texturas de produção e revisão quadro a quadro](references/texturas-em-movimento.md). Trate cada passe como material com silhueta, pintura e envelope próprios. Use as provas por tick como entrada para revisar o próximo passe.

Para criar a arte, consulte [Prompts-base de combate com referências locais](references/prompts-combate-minecraft.md). Abra a referência indicada antes de escrever o prompt. Mantenha as regras de densidade, alpha, formato e paleta na entrada de geração e na validação a 1×.

Antes da primeira implementação, abra as [receitas de código e imagens](../../referencias-visuais/codigo/INDEX.md) e siga o [roteiro de primeira entrega](../../referencias-visuais/codigo/primeira-entrega.md). Use as técnicas verificadas para manter o nível de acabamento e desenhe uma identidade própria para o pedido. Se a galeria estiver fora do projeto atual, encontre-a pelo Atlas e use as referências internas abaixo para adaptar o runtime ao projeto atual.

Crie uma textura própria ou reutilize um sprite pintado que corresponda ao material de toda partícula visível. Para impactos, use a [receita de contato, tela, câmera e som](references/combat.md#peso-do-impacto). Faça a confirmação partir da mesma batida e confira os envelopes antes, no pico e durante a recuperação.

Para partículas animadas, use [quadros, escala e âncora](references/particulas-animadas.md). Defina o tamanho visível em relação ao bloco, corpo ou item que emite a partícula. Mapeie idade para sprite e capture a mesma emissão do contato à saída. Use variação entre emissões como camada adicional de arte.

1. Confirme no build Minecraft 1.21.1, NeoForge 21.1.x e Java 21. Identifique materiais, eventos cliente e bibliotecas já adotados. Use registro de partículas, camadas de entidade, render por estágio ou overlay conforme a âncora do efeito.
2. Defina a sequência antes de gerar arte. Em combate, especifique preparação, trajetória, impacto e dissipação, além das vistas do conjurador, do alvo e do observador. Para ambiente, especifique o gatilho natural, a condição de permanência e a saída. Registre âncora, duração em ticks, profundidade, público e orçamento por camada.
3. Use a [direção de arte vanilla-like](references/vanilla-like.md) em imagens, modelos, sprites, máscaras, HUD e malhas de VFX. Sugira os [prompts-base de produção](references/prompts.md) preenchidos para o pedido. Use ImageGen para arte raster original e Blockbench para geometria, pivôs, UV e animação. Confira a leitura na escala de uso, em fundos claros e escuros e dentro do jogo.
4. Mantenha simulação e ciclo de vida em ticks. Interpole no render. Limite emissões, distâncias e alocações. Teste oclusão e limpe estado por mundo, chunk e entidade. Em rede, dispare uma pista por batida confirmada e deduplique por execução e índice de impacto.
5. Entregue uma prova coerente com o efeito. Em combate, capture a primeira pessoa e uma vista externa no mesmo ponto da linha do tempo. Inclua vista distante para testar silhueta e direção. Em ambiente, compare a mesma condição com o efeito ligado e desligado. Rode os testes relevantes com `minecraft-testing`. Em efeitos colossais, compare p95 com efeito desligado, emissivo e bloom em cenas equivalentes e confira o limite de instâncias.

Para um pedido de combate em **um prompt só**, execute a criação e a revisão dentro do mesmo pedido. Use [o roteiro de primeira entrega e a régua visual](../../referencias-visuais/codigo/primeira-entrega.md#régua-visível-para-um-prompt-só). Aplique os critérios relevantes ao efeito. Se a primeira captura falhar, corrija a arte, a curva ou a integração que causou a falha e repita a prova. A leitura do movimento e o acabamento exigem conferir as imagens em jogo.

## Referências por tipo de efeito

- [Combate, HUD e câmera](references/combat.md) para habilidades de várias fases, feedback de impacto, trilhas, projéteis e leitura em primeira pessoa e à distância.
- [Ambiente, mobs e itens](references/world-effects.md) para emissores naturais, água, clima, olhos emissivos, auras e fogo em armas.
- [Receitas de runtime](references/recipes.md) para partículas, profundidade, sincronização, desempenho e limpeza. Use [Bloom e compatibilidade](references/bloom.md) para passes de tela, máscara e composição. Para um efeito de mundo que refrata a visão ao cruzar a câmera, use [Aurora de Vidro](../../referencias-visuais/codigo/aurora-de-vidro.md). Compare a imagem antes e depois da composição no mesmo frame, incluindo a saída e uma vista fora da faixa de contato.

Use `minecraft-resource-pack` e `minecraft-imagegen` do Jahrome quando instaladas. Se o efeito segue uma pose, use `minecraft-neoforge-animation` para rig, pivôs, clipes e exportação.


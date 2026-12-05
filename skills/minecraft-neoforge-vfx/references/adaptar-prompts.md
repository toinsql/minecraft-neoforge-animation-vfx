# Adaptação de prompts para VFX

Ative com pedidos como “adapte este prompt para sua skill de VFX”, “melhore este pedido para o Atlas” ou “transforme esta ideia em um prompt para NeoForge 1.21.1”. Uma frase, um rascunho, termos soltos ou uma descrição com imagens já servem de entrada.

1. Identifique a entrega. Um prompt de implementação pede a integração do efeito. Um prompt de arte pede o recurso raster, com enquadramento, escala, alpha e papel no jogo. Um prompt de animação prioriza pose, âncoras, ritmo e câmera. Inclua só o que serve à entrega solicitada.
2. Preserve as escolhas explícitas de mecânica, tema, cor, escala, câmera, referências e restrições. Quando o texto e a receita do Atlas divergirem, siga o texto. Em pedidos abertos, complete o mínimo necessário ou delegue escolhas com instruções como “ajuste a duração ao gesto”. Informe fora do prompt as suposições que mudem materialmente a proposta.
3. Traduza linguagem de sensação em sinais observáveis. Para “impacto pesado”, proponha antecipação, contato legível, reação curta e recuperação. Para “brilho como o Shine”, especifique a fonte que emite, o alcance do halo e o detalhe que deve continuar visível. Se o usuário mencionar uma referência sem dizer o que extrair, escolha o traço mais compatível e sinalize a interpretação quando ela afetar o resultado. Quando a referência estiver inacessível, preserve a menção e deixe a característica para conferência.
4. Use o [guia do Atlas](atlas-guia.md) para selecionar poucos IDs que existam no catálogo e acrescentem informação. A linha `VFX: termo + termo` é opcional. Escreva a intenção em linguagem natural para que o prompt continue compreensível sem o catálogo.
5. Entregue um único bloco copiável por padrão. Comece pela ação e pelo resultado, acrescente âncora, fases, material e prioridades de leitura quando pertinentes. Para implementação, inclua uma prova proporcional ao pedido. Ofereça versões curta e completa quando isso for solicitado. Se o usuário pediu somente a reescrita, encerre após entregar o prompt.

## Briefing interno para executar uma frase curta

Quando o pedido for fazer o efeito, preserve a frase original e use a adaptação como briefing de trabalho. Compense a falta de detalhes com decisões reversíveis. Para cada palavra que descreve uma força, defina um movimento que o jogador consiga ver. Para cada adjetivo de escala, escolha uma relação mensurável com o corpo, o chão ou o cenário. Defina uma forma dominante, uma paleta curta, o gatilho, a âncora e a primeira prova de risco. Use o repertório do Atlas para selecionar materiais, formas e ritmo. Informe as decisões inferidas na entrega.

“Gravidade” pode aparecer como detritos que deixam o chão, curvam para um centro e revertem de direção. “Absurda” pode aparecer como escala crescente em relação à silhueta do jogador e perturbação visível do terreno. “Cara de Minecraft” pede volumes facetados, áreas claras em degraus de cor, pigmento pixelado na escala de uso e recortes transparentes entre os materiais. Para ambiente, traduza a sensação em emissões ligadas às condições do mundo. Para HUD, traduza em estado que muda de forma e tempo de resposta. [Roteiro e provas de cada escopo](../../../referencias-visuais/codigo/primeira-entrega.md#primeira-prova-com-um-pedido-curto)

## Exemplo de combate

Entrada: “Faz uma espada pegando fogo com um corte pesado, mas sem tremor.”

```text
Implemente uma espada em chamas para Minecraft Java NeoForge 1.21.1. Prenda as labaredas pixeladas ao fio da lâmina e concentre o brilho no núcleo quente. No golpe, prepare a pose, faça o corte sair da lâmina e crie um impacto breve com som e partículas texturizadas. Deixe a cauda dissipar depois do contato. Mantenha a câmera estável. Confira o golpe em primeira pessoa e de longe.
VFX: arma.chama-fita + slash.nebu
```

## Exemplo de arte

Entrada: “Preciso de uma textura para olho de mob, azul, só a máscara.”

```text
Crie uma máscara emissiva azul em PNG RGBA para os olhos do mob. Use exatamente o tamanho do atlas-base e alinhe o brilho aos texels dos olhos no UV. Deixe transparência total fora deles. Concentre o azul mais claro no centro e use uma borda de valor médio para manter o contorno pixelado. Entregue somente a máscara.
```


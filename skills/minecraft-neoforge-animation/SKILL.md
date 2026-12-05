---
name: minecraft-neoforge-animation
description: "Crie rigs, modelos e animações vanilla-like de jogadores, mobs, itens e blocos para mods Minecraft Java NeoForge 1.21.1. Use Blockbench, animação nativa, GeckoLib 4 ou PAL, com poses legíveis em combate perto e a distância."
---

# Animação para NeoForge 1.21.1

Aceite descrições livres de gesto ou sensação, inclusive sem nomes de ossos, ticks ou termos do Atlas. Converta o que o usuário pede em poses, transições e câmera. Quando houver imagem ou clipe, localize o trecho indicado e extraia a característica pedida. Use o [guia de prompts do Atlas](../../../atlas-vfx/index.html#guia-prompts) para mostrar como dar direção à pose e à leitura do efeito.

Para tokens do Atlas VFX que indicam uma pose ou uma âncora, use o [guia do Atlas](../minecraft-neoforge-vfx/references/atlas-guia.md) para alinhar o clipe, os pontos do modelo e os ticks do efeito.

Para combos, animação de braços em primeira pessoa e revisão de uma habilidade existente, use [Direção de movimento e revisão por tick](references/movimento-combate.md). Abra as referências e anote as poses e a transferência de peso antes de desenhar os clipes originais.

Consulte [Poses e âncoras no código](../../referencias-visuais/codigo/poses-e-ancoras.md) junto das imagens para partir de rotas testadas no PAL, prender os efeitos ao item e verificar o enquadramento nas três câmeras.

1. Leia o build, o descriptor do mod e os renderizadores existentes. Confirme Minecraft 1.21.1, NeoForge 21.1.x e Java 21. Se o projeto já tem um sistema de animação, siga os pontos de integração dele. Use GeckoLib 4 para rigs personalizados complexos e PAL para o jogador vanilla. Uma animação nativa de poucos ossos pode usar `AnimationDefinition` e `AnimationState`.
2. Antes de editar, descreva a pose inicial, a intenção do gesto e as fases que o jogador precisa ler. Fixe a unidade de tempo e indique onde entram VFX, som e regras de jogo. Use o clipe para pistas cosméticas. O servidor conserva a autoridade sobre duração, acerto, cooldown e interrupção de gameplay.
3. Consulte a [galeria de referência](../../referencias-visuais/INDEX.md) ao criar modelos ou clipes. Use a [direção de arte vanilla-like](../minecraft-neoforge-vfx/references/vanilla-like.md) para volumes cúbicos, proporções, UV, densidade de pixels e emissivos. Abra o projeto editável no Blockbench e descubra o formato e o exportador ativos pelo MCP local. Preserve nomes de ossos, parent, pivô, dimensão de textura e referências dos clipes que o código consome.
4. Confirme o export no jogo e capture poses intermediárias além dos quadros-chave. Compare antecipação, soltura, impacto e retorno em primeira pessoa e vista externa distante. Verifique mudanças de direção, estados sobrepostos, cancelamento, reinício e retorno a idle. Para habilidades com feedback visual, use a [linha de tempo de combate](../minecraft-neoforge-vfx/references/combat.md) para alinhar pose, mundo e HUD.

Para entregar a habilidade a partir de um único prompt, marque o pé de apoio por batida e compare as solas, o arco da arma e a travagem após o contato nos quadros intermediários. Quando o golpe usar chão firme, confira o apoio em perfil e meça altura e deriva da sola. Se a ação só se entende na pose de pico, ajuste a transição e recapture o gesto nas mesmas vistas dentro do pedido. Use a [régua visual compartilhada](../../referencias-visuais/codigo/primeira-entrega.md#régua-visível-para-um-prompt-só).

Para um finalizador com erupção ou outro volume ancorado, use [volume, fratura e apoio em três câmeras](../../referencias-visuais/codigo/movimento-e-fratura.md). Repare em qual parte do corpo inicia a transferência de peso e em qual tick a empunhadura muda a direção da ponta. Use a câmera próxima para ver o pé de apoio e o alvo juntos.

Use [Blockbench e rotas de exportação](references/blockbench.md) para criar ou revisar projetos. Use [Runtime e sincronização](references/runtime.md) para implementar o consumo no Minecraft. Quando houver criação de sprites ou texturas, a skill `minecraft-neoforge-vfx` traz os prompts e os critérios de alpha, escala e UV. Para testes e estrutura de build, aproveite `minecraft-testing` e `minecraft-modding` se estiverem instaladas.


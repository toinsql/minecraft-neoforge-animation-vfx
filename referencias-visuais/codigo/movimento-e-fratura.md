# Volume, fratura e apoio em três câmeras

## O que muda ao longo do golpe de Nowy

No SPMovesets 2.0-SU, a amostra 041 mostra uma coluna fria com faixas nas faces e um pulso amplo no chão. Na 048 as placas laterais têm alturas, direções e planos de sombra distintos. A vista a cerca de 37 blocos confirma a coluna mais alta, as placas inclinadas e a faixa baixa no chão. Na 094 as placas inteiras deram lugar a lascas com textura em profundidades distintas. Na 114 a maior parte das lascas desceu e o piso reaparece. Os números são ticks da sonda. Compare a ordem de aparecimento, os volumes e a relação de escala com o jogador. [Coluna](../combate/variantes/nowy-ab1-coluna.png) · [Placas](../combate/variantes/nowy-ab1-placas.png) · [Distante](../combate/variantes/nowy-ab1-distante.png) · [Fratura](../combate/variantes/nowy-ab1-fratura.png) · [Dissipação](../combate/variantes/nowy-ab1-dissipacao.png)

A pose é um clipe de 0,9 s. As chaves em 0,15 e 0,20 s concentram uma descida do corpo, rotação da perna e movimento do braço livre. Entre 0,45 e 0,55 s há outro acento no tronco e na cabeça. Para um golpe novo, use os próprios apoios e a própria batida do mundo. A câmera lateral próxima precisa incluir os pés e o alvo para mostrar a transferência de peso. Em primeira pessoa, confira mão, item e ponta separadamente.

Nos clipes de espada do Fluid & Foolish, cada corte contém 21 instantes em 0,8333 s. Entre 0,042 e 0,083 s ambos giram o braço principal rapidamente. A maior variação de rotação do item ocorre nessa mesma janela no primeiro clipe e cerca de 0,17 s mais tarde no segundo. Em Punchy, o duplo ataque usa trilhas separadas de mão e de empunhadura, com maior variação local da rotação do item direito por volta de 0,33 s. O item pode acompanhar a mão com outro acento sem se soltar dela. Use essas relações para revisar a trajetória intermediária do punho e da ponta, evitando transportar ângulos ou poses entre rigs. [Inventário de clipes](../../audit/results/motion-clips.csv)

## Fundo, face, borda, fragmento

| Material observado | Tamanho e alpha | Decisão que orienta um efeito original |
|---|---|---|
| Face de cristal de Nowy | 16×16 e totalmente opaca | Use uma UV de face preenchida quando a malha produz a silhueta. Pinte grupos com orientação compatível com a inclinação da placa. Use valor mais escuro nas faces de sombra. |
| Geada do piso de Nowy | 64×64 e 77% de alpha zero | Escolha decal separado para mostrar onde o volume toca o chão. Preserve o desenho dos blocos entre as bordas. |
| Fissura de Nowy | 16×16 e 63% de alpha zero | Use um recorte pequeno de detalhe em um passe separado ou na pintura do material. |
| Floco de Nowy | 128×128 e 73% de alpha zero | Preserve vãos grandes para leitura em primeiro plano. Use escala e duração distintas para espuma, poeira e lascas. |
| Brilho de lava do Shine | 96×96 com 78% de alpha parcial e nenhum pixel opaco | Use o gradiente para o halo. As arestas e a textura da matéria permanecem em um passe próprio. |

O bytecode de Nowy chama o clipe `nowy_ab1_stomp` e o efeito `EffectAb1.start` da mesma ativação. No cliente, `IceCrystals` tem rotinas distintas de aglomerar, quebrar, atualizar e desenhar fragmentos. O tick consulta o terreno pela heightmap de bloqueio por movimento. O laboratório pode usar um raycast dentro de um alcance definido para firmar o decal de impacto. Para fragmentos que colidem, use uma consulta de terreno ou AABB no tick e interpole a transformação no render. Controle o número de colisões, a resposta por material e o tempo máximo de vida. [Medição dos PNGs](../../audit/results/alpha.json) · [Código de máscaras e passes](materiais-e-render.md)

## Aplicação no próximo prompt

Descreva a forma em quatro verbos e dê a cada um um material próprio. Para um recife, uma possibilidade é a maré afundar, as cristas se cruzarem, as placas emergirem e a espuma se espalhar. Na vista distante, confira se há silhuetas diferentes sob a mesma paleta. Na próxima, procure textura esticada, ausência de espessura e perda de contraste durante o bloom. Na primeira pessoa, mostre a transição da mão e a mudança de estado do HUD no contato, verificando se o ponto de impacto continua compreensível durante o gesto. [Régua de primeira entrega](primeira-entrega.md)

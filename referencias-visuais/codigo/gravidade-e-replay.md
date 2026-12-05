# Campo de gravidade, mira e replay

Entrada do ensaio: “faz uma magia de gravidade absurda, com cara de Minecraft”. A frase foi guardada inteira antes da implementação. A Ruína Orbital é a resposta do laboratório original para NeoForge 1.21.1. A paleta de obsidiana, cobre e verde oxidado, o chão como âncora, o modo de disparo e o HUD foram escolhas de direção do ensaio.

## Leia a força em três momentos

Abra a [carga](../laboratorio/gravidade-preparo.png), a [atração em primeira pessoa](../laboratorio/gravidade-atracao.png) e a [onda distante](../laboratorio/gravidade-inversao-distante.png). Nas referências de origem, confira a preparação e a mudança de escala no [campo azul da Nita](../combate/variantes/nita-azul-campo.png) e a área restrita do [halo no Shine](../mundo/0001_02-bloom-on.png). Use as imagens para decidir movimento, proporção e distribuição de luz. Pinte materiais próprios.

| Fase do ensaio | Construção reutilizável |
|---|---|
| Preparo | Deixe a semente sair da mão amostrada na pose. Mantenha a marca no mundo presa ao alvo confirmado. Reserve um vão entre a semente e a órbita em primeira pessoa e confira com a mira virada. |
| Atração | Use cubos com faces sombreadas e pixels de material, trajetórias curvas convergentes e um núcleo com valores escuros. Dê raios iniciais distintos aos destroços. Preserve a escala por comparação com a figura do jogador. |
| Inversão | Faça os fragmentos continuarem a partir da posição que tinham na contração. Inverta a rotação e aplique velocidade radial já na primeira batida. Use uma onda rasante, frentes inclinadas e caudas com comprimentos próprios. Abra o centro para a mira. |
| Saída | Derrube e disperse os fragmentos, enfraqueça a emissão e remova o HUD. Na interrupção, encerre a pista local e a emissão do mundo e confirme que a execução perdeu o direito de resolver o impacto. |

Na primeira amostra, o núcleo e a atração formavam uma massa clara de longe. O impacto quase desaparecia porque a esfera encolhia antes de uma nova silhueta tomar sua função. A correção manteve a contração, acelerou os cubos a partir do raio final, inverteu o giro e fez a pressão expandir em anéis sobrepostos. Ao desenhar um efeito igualmente grande, use a primeira prova para conferir se o pico tem uma forma visível própria nos dois enquadramentos.

## Autoridade e reprodução

Reaproveite o ID da execução, a batida, o tick inicial, o ator, a semente e o alvo confirmado da pista de servidor. Use a âncora animada da mão para os elementos ligados ao gesto e coordenadas do mundo para o campo. Um efeito pode continuar cancelável após a soltura. Nesse caso, defina a janela até o impacto e verifique a troca de item em uma segunda execução. Mantenha semente e ordem dos sorteios iguais entre vistas e modos de detalhe.

As capturas ao vivo guardam ID, tick e ângulo durante o giro e uma tomada antes e depois de interromper. As imagens de replay compartilham uma linha do tempo de ticks de servidor. O índice da galeria seleciona o último frame disponível antes do tick calculado. Em velocidade normal, divida os milissegundos transcorridos por 50. Aplique o fator de velocidade a esse resultado. Assim, um quarto de tick ocupa 12,5 ms a 1× e 50 ms a ¼×. Confira o mesmo instante em todas as câmeras. [Roteiro de testes](primeira-entrega.md#primeira-prova-com-um-pedido-curto)

Para manter a posição no contato, avalie a última posição de atração no mesmo instante em que começa a repulsão. Aplique de forma separada o raio, o ângulo e a altura. Este trecho ilustra a transição para um fragmento. O desenhista deve limitar o alcance e encerrar a geometria depois da dissipação.

```java
double closing = smoothstep(pullProgress);
double radiusAtContact = 2.05;
double angleAtContact = fragmentAngle + 2.9 + drift * 6;
double radius = reversed
        ? radiusAtContact + sinceImpact * (0.61 + drift * 2.80)
        : radiusAtContact + outerRadius * (1 - closing);
double angle = reversed
        ? angleAtContact - sinceImpact * drift * 0.48
        : fragmentAngle + closing * 2.9 + pullProgress * drift * 6;
```

Mantenha o ponto de início da órbita ligado à palma. Calcule a abertura do anel no plano de câmera em primeira pessoa para preservar o recorte do núcleo durante um giro. No mundo, mantenha a banda em torno da própria âncora espacial. Compare um quadro frontal e um de giro antes de aprovar o gesto.

O projeto do ensaio fica em `original local folder`. Abra `AstralCast.java` para autoridade, alcance e cancelamento, `client/AstralMeshes.java` para a frente radial e `client/AstralVisuals.java` para HUD e máscara. Use `art/gravidade/imagegen.txt` como exemplo de prompt de sprites e `art/gravidade/bake.py` para conferir dimensões e alinhamento da máscara. O capturador `src/smoke/java/dev/vfxlab-portable/client/AstralReview.java` e o verificador `tools/review-gravity.py` cruzam imagens e eventos.

## Profundidade da semente em primeira pessoa

A canaleta atrás da semente aparecia por cima do núcleo no [giro de 36° antes da correção](../laboratorio/gravidade-mira-translucencia.png). Em NeoForge 1.21.1, o material `entityTranslucentEmissive` do passe de partículas grava cor sem gravar profundidade. Na composição de Fabulous, a superfície da água competia com a profundidade de fundo presente naquele target.

A correção grava a base da semente no target principal, no estágio `AFTER_BLOCK_ENTITIES`, com `RenderType.entityTranslucent`. A textura continua recortando a borda e a profundidade é copiada pelo jogo para os targets de transparência. Use a mesma posição de palma e a mesma arte para desenhar depois a máscara emissiva. A órbita, os rastros e o brilho continuam no passe translúcido. [Receita de bloom e transparência](../../.agents/skills/minecraft-neoforge-vfx/references/bloom.md#núcleo-pintado-contra-água-e-vidro-em-primeira-pessoa)

Compare o [quadro corrigido](../laboratorio/gravidade-mira-profundidade.png) com o anterior. Na região interna amostrada, a faixa passou de 217 pixels azuis para zero. Os quadros equivalentes com água e sem água tiveram a mesma leitura no interior, enquanto o fundo mudou. O vidro verde à frente tingiu a semente. A parede de ardósia à frente a ocultou, incluindo o contorno luminoso. Em Fancy, o núcleo também ficou sem a faixa.

Reproduza o giro com `-PgravityReview -PgravityWaterReview` em `runReefReview`. O cliente guarda a tomada ao vivo, reenquadra no tick 14 a 36° e compara a canaleta, a cena seca, o vidro e a pedra à frente da semente, além do modo Fancy. `tools/verify-gravity-water.py` confirma a faixa na captura original e mede os controles na mesma região. Os comparativos completos ficam em `original local folder`.


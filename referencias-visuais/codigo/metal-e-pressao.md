# Casca de metal, pressão e impacto com textura

Abra em sequência as referências de [carga de Goddy](../combate/variantes/goddy-ab4-carga.png), [saída](../combate/variantes/goddy-ab4-pos-soltura.png), [dissipação](../combate/variantes/goddy-ab4-tardio.png) e [bloom do Shine](../mundo/0001_02-bloom-on.png). Compare também o [mesmo emissor sem bloom](../mundo/0000_01-bloom-off.png). Veja no Goddy como massa, matéria fina e luz têm ritmos próprios. Use o Shine para decidir quais partes do material geram halo no framebuffer.

## Calibre a arte na escala do jogo

| Camada | Pintura e implantação |
|---|---|
| Casca | Pinte face de sombra e cobre em agrupamentos de 2–5 texels. Faça 3 variações da mesma família de 32×32. Uma traz fissura diagonal, uma traz pequenos sulcos de usinagem e outra traz encaixe ou placa quebrada. Alterne por função e altura, deixando recortes entre peças e em alguns painéis. Crie a espessura na malha e use variantes de valor para bordas e faces internas. |
| Fragmentos | Planeje pelo menos três silhuetas que se leiam sozinhas a 16×16. A lasca metálica pega a luz na aresta, a pedra conserva o plano escuro e a cinza usa uma curva irregular com alpha reduzido. Garanta margens entre células, corte a franja do ImageGen pelo alpha e inspecione sobre pedra clara e escura. |
| Onda de pressão | Use faixa com eixo U na extensão da frente e V entre crista e queda. Pinte o miolo em uma linha irregular, desloque as bordas e use abas quebradas. Mostre a frente rasante no piso e uma pequena seção vertical para a câmera próxima. |
| Emissão | Use o mesmo UV da base. Restrinja a máscara a arestas e frestas. Guarde os meios-tons da pintura no passe principal. Compare a mesma câmera com e sem bloom, sobretudo no primeiro subquadro da batida, onde um pico forte pode encobrir a arte. |
| HUD | Reuse matéria e paleta do mundo na moldura em pixel art. Desenhe um glifo de contorno diferente para cada gesto. Confirme o acerto e dê ao erro um recorte próprio mesmo se a cor sumir. Mantenha os três estágios e a barra na mesma área. |

O ImageGen fornece a pintura-base. Preserve os PNGs originais, o prompt, as decisões de escala e a receita de bake. Se o recorte da fonte tiver alpha baixo contaminado por cor, limpe a franja antes do redimensionamento e confira o contorno com e sem a máscara. Use nearest-neighbor em pintura já alinhada à grade e agrupe a franja antes de reduzir uma fonte maior.

## Dê trajetórias diferentes às peças

1. Dê a cada setor uma origem e atraso, mesmo com o instante de impacto compartilhado. Uma casca que dá a volta ganha leitura por uma faixa de metal própria em cada altura. Planeje um trecho ainda aberto enquanto o outro se fecha e preserve vãos que aparecem a distância.
2. Faça o motivo principal agir durante a sustentação. Um badalo é pendular. O pivô e a massa final obedecem ao arco e o comprimento da haste acompanha os dois. Um selo pode contrair. Fragmentos de fora podem engatar e sair radialmente. Dê relógio e trajetória próprios aos elementos.
3. Na saída, use a fratura da superfície como origem das lascas. Preserve o UV ao dividir o painel e dê velocidades e giros diferentes a cada parte. Deixe a poeira e o halo sobreviverem por pouco tempo depois do material pesado.
4. Sincronize antecipação, contato e recuperação com a empunhadura. Uma arma pesada precisa mudar a silhueta entre golpes. Compare o ombro carregado, a direção da cabeça da arma e a estabilidade das solas em perfil.

```java
double localAge = phaseAge - panelDelay;
double seated = smooth(Math.clamp(localAge / assemblyTicks, 0, 1));
Vec3 upper = startUpper.lerp(seatedUpper, seated);
Vec3 lower = startLower.lerp(seatedLower, seated);
double angle = maxSwing * Math.exp(-damping * ringAge) * Math.sin(ringAge * frequency);
Vec3 suspendedMass = pivot.add(axis.scale(length * Math.sin(angle))).add(0, -length * Math.cos(angle), 0);
```

Use o mesmo gerador de quads e a mesma fase para o passe principal e a máscara. Renderize as faces recortadas com profundidade antes da emissão e preserve o estado dos alvos do renderer. Use a máscara do próprio material e compare uma placa que cobre parte da luz. A camada do HUD recebe somente os estágios da execução local. As pistas de contato guardam ID, tick, ponto, direção, semente e contagem confirmada. Use o relógio de simulação para disparar cada batida e o parcial para interpolar.

No exemplo executável do F:, leia `src/main/java/dev/vfxlab-portable/client/BellMeshes.java`, `BellHud.java`, `BellVisuals.java`, `src/main/java/dev/vfxlab-portable/BellCast.java` e `art/sino/bake.py` em `original local folder`. Os perfis de prova mantêm o ator, a semente e a arena nos mesmos lugares. Assim é possível distinguir melhora de enquadramento, textura e luz.

O Martelo do Sino de Cinza valida esta composição com 170 instantes em cinco vistas. O mesmo cliente capturou o plano distante com e sem bloom, enquanto o perfil permitiu ajustar a deriva e a altura da sola. A passagem da máscara deixa a textura de bronze visível entre os trechos luminosos. [Badalos suspensos](../laboratorio/sino-badalos.png) · [Contato](../laboratorio/sino-contato.png) · [HUD e casca](../laboratorio/sino-hud-casca.png) · [Distante com bloom](../laboratorio/sino-casca-distante.png) · [Distante sem bloom](../laboratorio/sino-casca-sem-bloom.png) · [Fratura](../laboratorio/sino-fratura.png)


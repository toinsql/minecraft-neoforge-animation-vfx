# Materiais, malhas e bloom

Combine `slash.nebu`, `impact.estilhacos`, `cast.dominio-goddy` ou `luz.bloom-shine` de acordo com a silhueta. Abra as imagens no tamanho de uso. Observe núcleo estreito e borda quebrada no corte, vazios na casca e o halo difuso depois da pintura. [Corte de Nebu](../combate/nebu-perto-02-ativo.png) · [Goddy depois da soltura](../combate/variantes/goddy-ab4-pos-soltura.png) · [Bloom do Shine ligado](../mundo/0001_02-bloom-on.png)

| Material | Arte e UV | Código de referência |
|---|---|---|
| Fita de corte | Uma direção no eixo U. Miolo nitidamente pintado e borda irregular. A frente avança e a cauda recolhe na mesma direção. | [CopperMeshes.java](../../lab-portable/src/main/java/dev/vfxlab-portable/client/CopperMeshes.java) · [StormCutTiming.java](../../lab-portable/src/main/java/dev/vfxlab-portable/client/StormCutTiming.java) |
| Partículas de contato | Atlas de lasca, brasa e glint em 16×16. Faces com três ou mais valores, margens em alpha e borda com degraus. Use uma célula por fragmento. | [combat_particles.png](../../lab-portable/src/main/resources/assets/vfxlab-portable/textures/fx/combat_particles.png) · [EffectMeshes.java](../../lab-portable/src/main/java/dev/vfxlab-portable/client/EffectMeshes.java) |
| Orbe e casca | Núcleo e chão em texturas próprias. A placa curvada usa V=0 no ápice. Revelação corta a malha e o UV juntos. A ponta recua na dissipação. | [TempestVisuals.java](../../lab-portable/src/main/java/dev/vfxlab-portable/client/TempestVisuals.java) · [StormShell.java](../../lab-portable/src/main/java/dev/vfxlab-portable/client/StormShell.java) · [Placa pintada](../../lab-portable/src/main/resources/assets/vfxlab-portable/textures/fx/storm_shell.png) |

## Convergência de energia com chegada escalonada

Quando a energia precisa ser reunida, desenhe de onde ela vem. Escolha poucos pontos de origem que formem uma silhueta ampla, crie caminhos curvos que terminem no mesmo centro e distribua as chegadas por tick. No exemplo, o selo dá escala no chão, três fitas texturizadas sobem a alturas diferentes e entram no cristal em 8, 10,2 e 12,4 ticks da fase. Mova a frente e recolha a cauda com o mesmo parâmetro usado no UV. Assim, a textura revela um trecho do percurso sem se esticar junto com ele.

Vincule as grandes batidas da chegada às mudanças de material. O cristal abre a fissura, ganha um plano de cobre e se fecha em um ponto antes da soltura. As bordas dos veios e as faces continuam na textura de cor. Só o veio aceso e as fissuras vão para o bloom. Para uma ideia diferente, desenhe uma rota, uma silhueta e um material próprios, como raízes de esmeralda no chão ou cacos de cerâmica que se encaixam. [Nita próximo](../combate/nita-perto-02-ativo.png) · [Nita distante](../combate/nita-longe-02-ativo.png) · [StormFocus.java](../../lab-portable/src/main/java/dev/vfxlab-portable/client/StormFocus.java) · [Veios pintados](../../lab-portable/src/main/resources/assets/vfxlab-portable/textures/fx/storm_focus_veins.png) · [Atlas do cristal](../../lab-portable/src/main/resources/assets/vfxlab-portable/textures/fx/storm_focus_core.png)

## Render com profundidade

Colete efeitos visíveis, limite número e alcance, use coordenadas relativas à câmera no envio dos vértices e finalize cada batch. No laboratório, a passagem do mundo roda em `AFTER_PARTICLES` e usa o target de partículas quando o Fabulous fornece um. A geometria simples usa `entityTranslucentEmissive`. A máscara de bloom utiliza a mesma transformação e um segundo asset alinhado. Confira oclusão com uma parede entre a câmera e o efeito. [TempestVisuals.java](../../lab-portable/src/main/java/dev/vfxlab-portable/client/TempestVisuals.java) · [Máscara da casca](../../lab-portable/src/main/resources/assets/vfxlab-portable/textures/fx/storm_shell_glow.png)

```java
if (EclipseBloom.prepare(scene, sourceCount)) {
    // Desenhe só a máscara dos elementos mais luminosos, com a mesma âncora e UV.
    buffers.endBatch(maskMaterial);
}
```

O bloom real copia a profundidade, desenha a máscara, aplica blur horizontal e vertical em alvos separados e soma o resultado à cena após o mundo. Restrinja fontes e brilho. Libere os alvos na recarga de recursos e na troca de mundo. A camada emissiva mantém sua leitura quando o passe de bloom estiver desativado. [EclipseBloom.java](../../lab-portable/src/main/java/dev/vfxlab-portable/client/EclipseBloom.java) · [Programas de shader](../../lab-portable/src/main/resources/assets/vfxlab-portable/shaders/program/) · [Teste de casca](../../lab-portable/tools/verify-tempest-shell.ps1)

## Prova de profundidade e redução de partículas

Use uma parede de bloco opaco e uma câmera com a parede entre o observador e o efeito. Grave a parede antes, no corte, na fratura e no retorno ao neutro. Na Foice do Recife, o mesmo replay renderiza 138 instantes por vista. A comparação dos pixels do painel com o quadro neutro não encontrou mudanças na área amostrada. O cliente também confirma que o passe de bloom executou com a fonte ativa, que as máscaras de corte e espuma tinham pixels de luz nas vistas abertas e que ambas ficaram vazias atrás da parede. Os três sinais evitam aprovar uma tela escura quando o efeito ou a captura deixou de rodar.

Em partículas mínimas, volte à mesma câmera, pose, tick e semente. Reduza apenas detalhes com função de partícula. Preserve a crista, o corte e os volumes que contam a história da habilidade. No ensaio do Recife, a menor razão entre as áreas medidas nos picos foi 83,7%. As amostras da máscara de espuma passaram de 18 para 4 na vista distante. Esses números descrevem a cena e a região escolhidas nesse teste. Para outra habilidade, declare o que deve sobreviver visualmente e compare o enquadramento correspondente.

No projeto `original local folder`, passe `-PreefStress` nos perfis `runReefServer` e `runReefReview`. O capturador mantém as três vistas de apresentação e acrescenta a vista distante com partículas mínimas e a vista de oclusão. `tools/verify-reef-frames.ps1` verifica as duas vistas extras quando presentes. [Roteiro da primeira entrega](primeira-entrega.md)

Para medir tempo de quadro, congele a câmera, a resolução, o modo gráfico e o tempo do replay. Descarte o aquecimento e alterne a ordem entre efeito desligado, emissivo e bloom. Guarde tempos brutos, tamanho da amostra e p50 junto do p95. Na Foice, `-PreefBenchmark` mede corte e fratura em Fabulous com 540 quadros válidos por fase e modo. O resultado fica em `original local folder`. Compare diferenças no contexto da variação entre cenas e rodadas antes de atribuí-las ao shader.


# Combate, impacto e HUD

Use `hud.combo-pulsos`, `hud.pictograma` e `hud.fotograma-impacto` quando o pedido envolve feedback de golpes. Compare a moldura e as ações com silhuetas individuais de Nita e Sonna. Observe como o glint de Goddy marca o ponto de contato. [HUD de Nita](../combate/nita-perto-02-ativo.png) · [HUD de Sonna](../combate/sonna-perto-01-inicio.png) · [Impacto de Goddy](../combate/goddy-perto-02-ativo.png)

## Uma batida alimenta os canais

O servidor decide acerto e contato. A pista leva execução, fase, ator, dimensão, tick, âncoras e semente. O cliente deduplica por execução e fase. A barra pode avançar com o relógio, e os pictogramas de acerto mudam só a partir de confirmação. Para payload, sequência e consumo, veja [ComboCue.java](../../lab-portable/src/main/java/dev/vfxlab-portable/ComboCue.java), [FlameCombo.java](../../lab-portable/src/main/java/dev/vfxlab-portable/FlameCombo.java) e [ComboVisuals.java](../../lab-portable/src/main/java/dev/vfxlab-portable/client/ComboVisuals.java).

```java
double age = world.getGameTime() + partialTick - start.tick();
ComboCue beat = run.cue(ComboCue.Phase.CRUSH);
if (beat != null && beat.hit()) {
    double sinceHit = age - (beat.tick() - start.tick());
    double flash = ImpactProfile.edgeFlash(sinceHit);
    double scale = ImpactProfile.scale(sinceHit);
    // Use flash na borda do HUD e scale apenas no clarão ancorado ao contato.
}
```

A expansão inicial dura menos de um tick. A recuperação do brilho dura 2–3 ticks, e o impulso de câmera decai em até cinco ticks. Um acerto confirmado aciona som espacial uma vez, com uma camada de peso e outra que dá identidade ao material. Use o controle de brilho, tremor e FOV do cliente como ganho. A câmera distante conserva o efeito de mundo. [ImpactProfile.java](../../lab-portable/src/main/java/dev/vfxlab-portable/client/ImpactProfile.java) · [ImpactFeedback.java](../../lab-portable/src/main/java/dev/vfxlab-portable/client/ImpactFeedback.java)

## Arte e render do HUD

Use três pictogramas com direções próprias para corte, reversão e descida. O atlas da Tempestade tem linhas por ação e colunas de 9×9 para pendente, acerto e erro. A moldura ocupa 96×32 em cada fase e divide a cor entre carga, foco e soltura. O trilho é um recorte animado de uma textura de três texels de altura. [Atlas de pictogramas](../../lab-portable/src/main/resources/assets/vfxlab-portable/textures/hud/storm_marks.png) · [Molduras](../../lab-portable/src/main/resources/assets/vfxlab-portable/textures/hud/storm_panel_pixels.png) · [Render](../../lab-portable/src/main/java/dev/vfxlab-portable/client/StormHud.java)

```java
int u = beat == null ? 0 : beat.hit() ? 9 : 18;
gui.blit(glyphs, slotX - 4, top + 9, u, actionIndex * 9, 9, 9, 27, 27);
```

Posicione a camada com `RegisterGuiLayersEvent` em relação à hotbar e use os tamanhos escalados do `GuiGraphics`. Ative o blend para sprites com alpha parcial, aplique o modo de mistura padrão e restaure o estado ao sair. Use o mesmo encaixe para o pulso, por trás do símbolo. Teste as silhuetas, a progressão, o alpha e a saída antes e depois de cada batida. [Verificador de HUD](../../lab-portable/tools/verify-tempest-hud.ps1) · [Verificador de impacto](../../lab-portable/tools/verify-tempest-impact.ps1)


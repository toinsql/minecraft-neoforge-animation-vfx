# Ambiente, entidades e itens

## Partícula natural com orçamento

Use `TextureSheetParticle` com `SpriteSet` registrado pelo cliente. Combine emissão pouco frequente, intervalo de entrada e saída em alpha e um limite por câmera. O exemplo de esporos consulta blocos de musgo expostos a até quatro blocos no plano, limita a fila a 24 instâncias e respeita partículas reduzidas. Amplie o efeito conforme o local e confira a identificação do material. [Chuva e densidade atmosférica](../mundo/0004_05-chuva-leve.png) · [WorldEffects.java e o emissor](../../lab-portable/src/main/java/dev/vfxlab-portable/client/WorldEffects.java) · [MossSources.java](../../lab-portable/src/main/java/dev/vfxlab-portable/MossSources.java) · [MossSpore.java](../../lab-portable/src/main/java/dev/vfxlab-portable/client/MossSpore.java)

```java
static void registerParticles(RegisterParticleProvidersEvent event) {
    event.registerSpriteSet(VfxLab.MOSS.get(), MossSpore.Provider::new);
}
```

Registre o tipo com `DeferredRegister`, ligue JSON de partícula ao sprite e teste em condição válida, ambiente vazio, redução de partículas e troca de mundo. [Registro de cliente](../../lab-portable/src/main/java/dev/vfxlab-portable/client/ClientLab.java) · [JSON do sprite](../../lab-portable/src/main/resources/assets/vfxlab-portable/particles/moss_spore.json)

## Olhos e detalhes emissivos de mob

Para GeckoLib 4, o `GeoEntityRenderer` usa `AutoGlowingGeoLayer` e uma máscara `_glowmask` com as mesmas dimensões e UVs da textura-base. Os pixels luminosos seguem os ossos da entidade. Valide a leitura em dois níveis de luz e durante a animação. [Olhos no escuro](../mundo/0008_09-olhos-escuro.png) · [Olhos com lanterna](../mundo/0009_10-olhos-lanterna.png) · [AutomatonRenderer.java](../../lab-portable/src/main/java/dev/vfxlab-portable/client/AutomatonRenderer.java) · [Textura emissiva](../../lab-portable/src/main/resources/assets/vfxlab-portable/textures/entity/automaton_glowmask.png)

## Fogo animado preso à arma

Separe lâmina opaca de uma faixa RGBA com línguas em fase. O exemplo tem seis quadros verticais e só a camada de fogo recebe luz 15 no modelo. Faça as pontas variar seguindo o fio, com núcleo claro de poucos texels e transparência irregular. Para fogo tridimensional, derive a fita dos pontos reais da arma descritos em poses e âncoras. [Pyro perto](../combate/pyro-perto-02-ativo.png) · [Modelo da Forja de Cobre](../../lab-portable/src/main/resources/assets/vfxlab-portable/models/item/copper_flame.json) · [Flipbook e tempo](../../lab-portable/src/main/resources/assets/vfxlab-portable/textures/item/copper_flame.png.mcmeta) · [Poses e âncoras](poses-e-ancoras.md)


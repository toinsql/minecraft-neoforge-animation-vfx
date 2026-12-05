# Partículas animadas, do contato à dissipação

## Direção a partir do SPMovesets

No JAR 2.0-SU, `candil_vapor.json` lista quatro sprites de 6×6. A área com alpha acima de 127 tem 4, 12, 16 e 0 texels ao longo da sequência. O último sprite mantém apenas transparência baixa. `goddy_mote.json` usa quatro sprites de 8×8. `blazing_flame.json` usa 16 sprites. O bytecode de `FlameParticle`, `ElectroSpark` e `GoddyParticle` contém atualização de sprite por idade no tick nas rotas animadas. Use esse desenho de ciclo de vida como referência para materiais originais.

## Escala e sequência

1. Escolha o que o jogador usa como régua. Uma gota no bloco de magma pode abrir um respingo de cerca de um quarto do bloco. Uma pluma leve pode chegar à largura de meio bloco e continuar legível pela cor e pela forma. Para um fragmento de ataque, use a arma, o corpo ou a área impactada como régua. Confira a vizinhança e a distância de jogo antes de aumentar o tamanho.
2. Desenhe os quadros como estados do mesmo volume. Use um pivô comum e mantenha a borda de emissão alinhada entre as células. Escolha onde a silhueta condensa, abre e perde partes. Guarde espaço transparente entre elas e valide cada sprite em 1×. Registre largura e altura totais em blocos junto aos limites da arte.
3. Faça o primeiro quadro de contato aparecer na superfície antes de o volume se desprender. Atribua um intervalo curto ao respingo e deixe a subida acompanhar a física sugerida pelo material. Fixe a origem em coordenadas de mundo.
4. Faça a idade escolher os sprites da animação. A variante aleatória escolhe uma sequência completa ou variações de deslocamento, escala e curva. Para cada variante, confira que a mesma instância percorre os quadros de abertura, corpo e saída.
5. Controle alpha e posição com curvas próprias. Uma dissipação pode apagar alguns lóbulos antes de outros. Planeje quantos sprites sobrepostos cabem no orçamento e recorte o halo para as distâncias em que ainda há leitura.

## Integração em NeoForge 1.21.1

Para `TextureSheetParticle`, liste os sprites temporais em ordem no JSON de partículas. Registre o provedor de `SpriteSet`, selecione a primeira imagem no construtor e atualize no tick da partícula. Se o contato tiver uma vida muito menor que a pluma, use um tipo curto próprio ou uma janela de quadros com duração explícita.

```java
@Override
public void tick() {
    super.tick();
    if (isAlive()) setSpriteFromAge(sprites);
}
```

Para um atlas próprio, use UV com margem de meio texel. Mapeie a idade para a célula de contato e para uma sequência de células de vapor, cada uma com duração definida. No render, interpole posição, amplitude e alpha. Use o mesmo instante para a célula e o envelope. Reaproveite o renderizador entre o ensaio isolado e a emissão normal.

```text
Pinte um flipbook de partículas para Minecraft em células RGBA de 16×16 ou
32×32. Use a mesma base para todos os quadros. Desenhe o contato rente ao
chão, a pluma densa e baixa, a subida curvada e a dissipação em dois lóbulos
separados. Use grupos de pixels visíveis na resolução final e transparência
entre eles. Deixe margem transparente. A largura perto do pico equivale
a [fração do bloco], medida da câmera de jogo sobre [superfície de referência].
```

## Teste em jogo

No mesmo cliente, capture o efeito natural e uma emissão isolada com origem e câmera fixas. Guarde quadro anterior ao contato, pico do respingo, cada troca de sprite e fim da vida. Para uma pista com menos de quatro ticks, inclua meios ticks. Escreva idade, célula e alpha no índice, e confirme nos PNGs que mudam a forma e a área, além da altura. Compare o tamanho de uma partícula com o seu bloco. Confira a leitura simultânea de várias emissões na câmera normal e o retorno ao zero. [Exemplo do vapor de chuva](../../../referencias-visuais/codigo/vapor-de-chuva.md)


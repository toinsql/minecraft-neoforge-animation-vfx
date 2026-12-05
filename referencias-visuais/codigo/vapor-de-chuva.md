# Vapor de chuva em superfícies quentes

Entrada do ensaio: “faz a chuva levantar vapor quente no chão, com cara de Minecraft”. A implementação escolhe magma exposto e pedra vulcânica aquecida junto à fonte. A chuva vanilla fornece o clima. O vapor local acrescenta contato, subida e dissipação.

## Arte, posição e ritmo

Abra o [recorte no chão](../laboratorio/vapor-chuva-chao.png), a [vista ampla](../laboratorio/vapor-chuva-visao.png) e a [vista do leito coberto](../laboratorio/vapor-chuva-teto.png). Para direção de atmosfera, compare [o respingo localizado na chuva do Shine](../mundo/0004_05-chuva-leve.png) e [a névoa sobreposta ao terreno](../mundo/0006_07-nether-com-temporal.png). Preserve no novo material a relação com a face do bloco e o contraste que deixa visível o terreno.

Crie quatro células em um atlas RGBA de 64×64 e alinhe os três quadros de vapor pela borda inferior. Use grupos de dois a cinco texels, creme quente perto da origem e cinza-prata nas bordas, com alpha em degraus. Na versão animada, o respingo da célula 2 aparece de 0 a 4 ticks e se assenta na face do bloco. A partir do tick 2, cada pluma percorre as células 0, 1 e 3. Elas mostram condensação, subida alongada e fragmentação. O contato e a condensação se sobrepõem brevemente. A vida total varia de 22 a 32 ticks.

```text
Crie um atlas RGBA 2×2 para partículas de chuva sobre basalto quente no Minecraft. Em 32×32 por célula, pinte duas plumas assimétricas de vapor, um respingo baixo com vazios e um tufo fragmentado. Use grupos quadrados de pixels, marfim no sopro mais denso e cinza frio nas pontas. Deixe margem transparente em cada célula e preserve a leitura a 1× em pedra escura e contra a chuva.
```

## Consulta de superfície e emissão

Use o heightmap `MOTION_BLOCKING` de uma coluna carregada para encontrar a candidata. Confirme a chuva no espaço acima, a face superior estável, a ausência de fluido e a exposição ao céu. Consulte o material em tags. Magma é fonte direta. Basalto ou pedra-negra herda calor somente de uma fonte no mesmo nível e em um dos quatro lados. Bloqueie a emissão sob telhados de vidro e descarte pontos fora do alcance.

```java
int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1;
var floor = new BlockPos(x, y, z);
int heat = SteamSurface.heat(level, floor);
if (heat > 0 && SteamSurface.exposed(level, floor) && level.isRainingAt(floor.above())) {
    // Enfileire um contato na face, com jitter dentro do próprio bloco.
}
```

Use uma fila por bloco com um teto global. O ensaio faz até 24 sondagens por tick e quatro emissões simultâneas de entrada. Guarda até 48 instâncias em partículas completas, 18 em reduzidas e zero em mínimas. Use idade em ticks com interpolação no render. Após parar a chuva, deixe o conteúdo da fila decair. Ao trocar de mundo, limpe as posições do mundo anterior.

Na primeira execução, a vista rente ao chão já lia os respingos e as plumas. A vista ampla perdia contraste porque o fade de distância começava perto demais. Estenda o intervalo de leitura do material e acrescente uma dissipação superior com pouca opacidade usando a mesma instância. Só aumente a quantidade de emissores quando cobertura e densidade forem de fato o problema.

Na revisão de visibilidade, a redução por distância passou a começar a 14 blocos, em vez de 10. A revisão de escala manteve esse alcance e ajustou a largura máxima da pluma de 1,10 para 0,52 bloco. O respingo chega a 0,33 bloco de largura e a pluma sobe até 0,47 bloco antes da altura de sua própria textura. A redução limpa a vista ampla e mantém no quadro a referência de tamanho do magma. Compare a [sequência capturada da mesma partícula](../laboratorio/vapor-chuva-sequencia.png) e a vista normal do leito.

## Prova em um cliente

Capture chuva com partículas vanilla e o emissor desligado, chuva com vapor na mesma câmera, uma vista sob o teto, controles de partículas e o fim da chuva. Use a faixa fria exposta e o leito quente coberto como controles independentes. Registre emissores e condições em jogo. Compare o quadro inteiro e uma região de superfície, pois a chuva vanilla também varia de quadro a quadro.

Na revisão animada, a chuva parou de disparar o efeito com 13 plumas ainda ativas. Todas desapareceram dentro da janela de 38 ticks sem novas emissões. O modo reduzido mostrou dez plumas e o mínimo zerou a fila. As 32 tomadas isoladas usam o mesmo renderizador e a mesma posição, com meios ticks nos primeiros quatro ticks. Os pixels do respingo aparecem encostados na face e a pluma deixa a região ao fim do tempo.

Para testar a função de exposição em NeoForge 1.21.1, abra a estrutura com `@GameTest(skyAccess = true)`. O teste padrão pode instalar uma tampa de barreira invisível. Verifique primeiro o bloco exposto. Coloque o teto de vidro depois e teste a mesma posição outra vez.

No projeto `original local folder`, abra `SteamSurface.java` para as condições de mundo, `client/SteamParticleMotion.java` para o mapa idade–célula, `client/RainSteam.java` para render e `src/smoke/java/dev/vfxlab-portable/client/SteamReview.java` para a sequência do ensaio. As capturas e o replay ficam em `original local folder`. Use `tools/verify-steam-animation.py` para cruzar imagem, idade e célula.


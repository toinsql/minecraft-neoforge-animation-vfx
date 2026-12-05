# Aurora de Vidro

Use esta receita para uma superfície visível que atravessa a câmera e refrata o próprio cenário. O ensaio foi feito em Minecraft Java 1.21.1, NeoForge 21.1.267 e Java 21.

![Chegada da cortina facetada na arena segura](../laboratorio/aurora-de-vidro-chegada.png)

## Faça a lente acompanhar o vidro

Ancore origem, direção de avanço e eixo lateral no mundo ao disparar. Avalie a posição da câmera na base local da cortina. Use a altura e as dobras do material visível ao calcular a distância assinada. Limite o contato pelas dimensões da peça e aplique uma curva de saída. Assim, dois observadores podem ver a mesma passagem e receber refração em instantes diferentes.

```java
double alturaLocal = cameraY - alturaDaBorda(idade, cameraX);
double desvio = profundidadeDaDobra(idade, cameraX) + alturaLocal * inclinacao - cameraZ;
double contato = envelopeDaFase * limiteLateral * limiteDeAltura
        * (1 - smoothstep(inicioDaQueda, fimDaQueda, Math.abs(desvio)));
```

Desenhe o material translúcido em `AFTER_PARTICLES`. Em Fabulous, use o alvo de partículas quando disponível. Retorne o controle com o alvo que recebeu a geometria. Para a lente, em `AFTER_LEVEL`, copie a cor do alvo principal para uma textura de tamanho equivalente. Amostre a cópia e componha no alvo principal antes de mão e GUI. Use posições originais para pixels fora da faixa óptica. Reutilize a textura até mudar a resolução, descarte-a ao trocar de mundo e restaure framebuffer, profundidade e blend. Se a composição estiver indisponível, a cortina de mundo ainda é desenhada. [Estágios no código do NeoForge 1.21.1](https://github.com/neoforged/NeoForge/blob/1.21.1/src/main/java/net/neoforged/neoforge/client/event/RenderLevelStageEvent.java)

Projete o envelope de tela como uma faixa facetada durante a travessia. Faça as quinas se moverem com deslocamento do UV. Use separação cromática mais curta que o deslocamento principal. Escolha fundo com arestas de bloco, materiais claros e escuros e espaço de céu para reconhecer o vidro e seguir o que a imagem faz.

## Prove a passagem

- Capture o alvo principal imediatamente antes e depois da composição, dentro da mesma chamada de render. Informe se o passe chegou a ser submetido. Mesmo tick em dois frames independentes ainda pode acumular diferenças de partículas, interpolação ou exposição.
- Leia o pico, a saída e uma vista longe em que a cortina ainda ocupa o quadro. Compare as duas capturas de um mesmo par. Na saída e na vista distante, igualdade RGB confirma a ausência de contribuição do passe. Para confirmar refração no pico, acompanhe a translação de uma quina ou compare uma janela antes e depois com busca de deslocamento.
- Faça uma tomada com relógio ao vivo e reposicione a câmera no mesmo cliente para o replay controlado. Na Aurora, grupos largos no atlas de 64×32 fortaleceram as facetas à distância. Ajustar a fita violeta para trás e para baixo manteve vidro e refração visíveis juntos no pico. Registre de novo os instantes alterados.

No ensaio final, a câmera a cerca de 46 blocos ainda leu a curva, com 503 pixels de extensão horizontal nas diferenças de céu a partir de 10 níveis RGB. O passe próximo em t60 modificou 155.332 pixels. Em uma janela de 16×16, o deslocamento correspondente foi de 1 pixel na horizontal e 11 na vertical. Os pares de t76, t104 e o t60 distante ficaram idênticos pixel a pixel. Esses valores descrevem a cena de ensaio. Use limites que façam sentido para o tamanho, a lente e o fundo do seu projeto. Pares e replay (original local experiment; files are not included) · Métricas (original local experiment; files are not included)

### Fontes para adaptar

- Ciclo de vida e integração dos estágios (original local experiment; files are not included)
- Malha das dobras (original local experiment; files are not included) e envelope de contato (original local experiment; files are not included)
- Cópia do framebuffer e composição (original local experiment; files are not included) e deslocamento de UV (original local experiment; files are not included)
- Capturador de um cliente (original local experiment; files are not included) e verificador de PNGs (original local experiment; files are not included)


# Brilho emissivo, bloom e compatibilidade

## Três resultados visuais

| Resultado | Técnica |
|---|---|
| Material legível no escuro | Camada fullbright ou emissiva sobre base iluminada normalmente. A máscara cobre as regiões selecionadas do UV. |
| Halo local estilizado | Sprite suave ou segunda geometria aditiva ao redor do núcleo. Mantém a profundidade do mundo e custa conforme área e sobreposição. |
| Halo óptico que se espalha na tela | Extração de fontes brilhantes para um target e cadeia de pós-processamento. O custo depende de resolução, passes e fontes visíveis. |

## Cadeia de bloom para uma implementação original

1. Vincule a implementação ao build de NeoForge 1.21.1 antes de escolher classes, formato do shader e ponto de composição. `RegisterShadersEvent` registra shaders de núcleo nessa versão. Confirme as APIs de targets e passes do Minecraft 1.21.1 para pós-processamento. A forma de pipeline em versões novas do jogo muda.
2. Renderize apenas as fontes selecionadas para uma máscara. Use profundidade de cena para superfícies e entidades oclusoras. Planeje contribuição de partículas separadamente se precisarem de um material diferente. Um limiar sobre a imagem final tende a iluminar céu e GUI junto com o efeito.
3. Reduza a resolução da máscara. Aplique blur separável horizontal e vertical, com targets distintos para entrada e saída de cada passe. Faça composição aditiva com intensidade e raio ajustáveis. Verifique degraus de cor, áreas saturadas, clamp e comportamento em chuva ou neve.
4. Reutilize targets até a janela mudar de tamanho. Libere recursos na troca de mundo, recarga e desligamento. Quando não houver fonte ativa ou o recurso falhar, deixe o brilho emissivo local como apresentação base. Evite modificações globais de estado de GL que possam vazar entre passes.
5. Faça a matriz de teste com cena escura, céu claro, fonte atrás de uma parede, várias fontes, detalhes finos, troca de resolução e Fabulous. Teste shader pack e outro renderizador só quando a versão usada for compatível. Meça p95 da cena com o passe ativo e inativo.

## Ensaio em cliente NeoForge 1.21.1

- Para a geometria translúcida em Fabulous, consulte o alvo de partículas no estágio `AFTER_PARTICLES`. Grave a máscara de bloom em um target próprio com profundidade copiada do alvo principal. Restaure o alvo anterior antes de devolver controle ao renderizador.
- Faça a composição depois da cadeia de transparências, em `AFTER_LEVEL`, antes de desenhar a mão e a interface. Compare os pixels do mesmo quadro imediatamente antes e depois dessa composição. Registre amostras emissivas com a câmera livre e atrás de uma parede opaca.
- Execute três rodadas cronometradas com câmera, resolução e rajadas idênticas. Use efeito desativado, emissivo sem pós-processamento e emissivo com bloom. Tire capturas fora da janela cronometrada. Registre p50, p95, número de quadros, resolução, limite de fps e picos de instâncias.
- Separe escala em blocos de área em tela. O Eclipse de Quartzo usa íris RGBA de 128×128, cortinas com UV periódico, 16 instâncias visíveis no máximo e quatro fontes detalhadas para o bloom. Depois do limite de detalhe, mantenha a silhueta principal. Confira a volta a zero após o fim da habilidade.

A auditoria do Shine fornece casos para estudar ordem de render, luz e pós-processamento. Os exemplos entregues pelo laboratório usam materiais e recursos próprios. [Registro de shaders no NeoForge 1.21.1](https://github.com/neoforged/NeoForge/blob/1.21.1/src/main/java/net/neoforged/neoforge/client/event/RegisterShadersEvent.java) · [Compatibilidade do Shine](https://shine-wiki.pages.dev/reference/compatibility)

## Como provar oclusão no framebuffer

Capture a mesma habilidade de uma vista livre e de uma vista com a fonte encoberta. Registre a imagem final e a máscara antes do blur nas mesmas batidas. A vista livre deve mostrar contribuição de brilho. Na vista encoberta, confirme que o passe rodou e que a máscara se manteve vazia na região oculta. Repita em Fabulous quando o render usa o alvo de partículas. [Câmeras e verificação da Foice do Recife](../../../referencias-visuais/codigo/materiais-e-render.md#prova-de-profundidade-e-redução-de-partículas)

### Núcleo pintado contra água e vidro em primeira pessoa

No renderizador padrão do Minecraft 1.21.1, Fabulous combina a camada translúcida e a de partículas usando seus buffers de profundidade. `RenderType.entityTranslucentEmissive` escreve apenas cor. Um núcleo desenhado assim pode parecer atrás de uma superfície translúcida distante, mesmo com o teste de profundidade ligado.

Se a arte tiver uma parte que deve ocluir o fundo, desenhe essa parte no target principal com um material que registre profundidade. `AFTER_BLOCK_ENTITIES` ocorre antes de o renderizador copiar a profundidade da cena para os targets de transparência. Na Ruína Orbital, a semente usa `entityTranslucent` nesse estágio e compartilha com a máscara a mesma posição, textura e pose. A órbita e o brilho suave continuam em passes translúcidos. Desenhe a base visível em um único passe. Preserve o teste de profundidade e use alpha de recorte apropriado para que a área vazia do sprite continue transparente.

Em um cliente, fixe câmera, idade e pose. Compare água atrás do núcleo, a mesma cena seca, um painel translúcido à frente e uma parede opaca à frente. A água atrás deve desaparecer na região interna do núcleo. O painel à frente deve alterar a cor da mesma região. A parede deve ocultar a forma. Compare o resultado também em Fancy para verificar a rota sem o target de partículas. [Prova da Ruína Orbital](../../../referencias-visuais/codigo/gravidade-e-replay.md#profundidade-da-semente-em-primeira-pessoa)


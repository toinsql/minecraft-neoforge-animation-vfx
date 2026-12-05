# Interpretar o vocabulário do Atlas VFX

O [catálogo textual](atlas-vfx.txt) define os termos. No projeto original, o [atlas HTML](../../../atlas-vfx/index.html) oferece busca, capturas e prompts completos. A galeria original fica em `../../referencias-visuais/INDEX.md`. Quando usar a skill em outro projeto na mesma máquina, abra `../../referencias-visuais/codigo/INDEX.md` para acessar as receitas locais. Use o catálogo textual e as referências internas quando a galeria estiver indisponível.

## Entrada

```text
VFX: slash.nebu + hud.arco-carga + luz.bloom-shine
Espada de cobre. Corte ciano, âmbar na guarda, carga de 12 ticks e alcance de 4 blocos. Implemente no mod.
```

- Reconheça IDs `categoria.nome` após `VFX:` ou no texto normal. `+` combina receitas, preservando a ordem autoral quando ela indica prioridade. Leia somente as linhas relevantes de `atlas-vfx.txt` com `rg` ou busca local equivalente. Um ID desconhecido pode ser aproximado pela descrição do usuário se a escolha for reversível.
- Aceite linguagem natural. “Slash em camadas tipo Nebu” chama `slash.nebu`. Um “slash projetado” chama `slash.meia-lua`. “Brilho forte como o Shine” chama `luz.bloom-shine`. “Olhos brilhando” chama `luz.olhos-mob`. “Espada pegando fogo” chama `arma.chama-fita`.
- Use os termos como base ajustável. A intenção explícita determina cor, geometria, mecânica, escala e tempo. Para decisões importantes sem valor explícito, escolha um valor inicial razoável e registre a escolha. As propostas derivam técnica e leitura visual das referências para produzir arte, código e nomes originais.

## Do termo à primeira entrega

1. Leia a linha do termo no formato **ID, nome, palavras de busca, visual, âncora, fases, arquitetura, arte, imagens**. Consulte a [direção visual](vanilla-like.md). Se o atlas e a galeria estiverem disponíveis, abra as imagens pertinentes antes de decidir forma e ritmo. No texto, `!` junto ao ID de imagem sinaliza cena observada. `~` sinaliza referência de composição. Uma água observada serve de referência para material e margem de um ripple projetado.
2. Faça uma ficha por camada com papel, âncora, espaço, escala, relógio, material, visibilidade, público, orçamento e saída. Use a posição e a direção antes de aumentar brilho ou partículas. Para a mesma ação, compartilhe uma linha do tempo, use um sinal dominante no impacto e distribua os acentos em torno dele. Ao combinar dois envelopes de câmera ou brilho, conserve um controle com ganho limitado.
3. Escolha as rotas compatíveis com o build real. Na galeria local, abra a [receita de código correspondente](../../../referencias-visuais/codigo/INDEX.md) para encontrar a implementação e sua prova. Consulte [combate](combat.md) para HUD, câmera, mão e sincronização, [mundo](world-effects.md) para entidades, clima e superfícies, e [bloom](bloom.md) para máscara, profundidade e composição. Para rig, associe o VFX à transformação final apropriada, com nomes de pontos, pivôs e UV explícitos.
4. Se o pedido solicitar imagem, derive o prompt de produção do campo de arte com formato, pivô, dimensões, margens, paleta e alpha. Abra a saída e valide a leitura a 1×. Use a rota procedural descrita quando a forma depender de geometria ou parâmetros. Para modelos, leve volumes e atlas ao Blockbench. Consulte os [prompts de produção](prompts.md).
5. Implemente o ponto de entrada do mod e ligue os recursos ao runtime. Quando houver rede, mantenha a regra de jogo no servidor e use payload visual com ID de execução, índice do impacto, ticks e âncoras. Teste a cena final com `minecraft-testing` quando disponível, registrando a prova que responde ao pedido. Escolha capturas de preparação, pico e dissipação. Para ambiente, repita a mesma cena em estados ligados e desligados.

## Chaves de imagem

- `nita`, `goddy`, `nebu`, `pyro`, `atsu`, `darky`, `lectro`, `nowy`, `sonna`, `vita`, `zyra` apontam para os exemplos por família na galeria. `far` indica a vista a cerca de 37 blocos.
- `goddyv`, `sonnav` e `opering` apontam para Goddy 4, Sonna 4 e Ope 2 na tabela de variantes.
- `bloomon` e `bloomoff` são o par de bloom do Shine. `water` e `wateroff` são o par de água. `nether` e `netheroff` são o par de tempestade. `rain` é chuva leve, `end` é atmosfera do End, `eyes` e `eyeslit` são olhos no escuro e com lanterna.
- `aut` indica o Autômato de Quartzo no Blockbench. `eclipse` e `eclipsem` são o par com bloom e emissivo do Eclipse de Quartzo.


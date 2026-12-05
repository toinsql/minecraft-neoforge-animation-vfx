# Receitas de runtime para NeoForge 1.21.1

## Escolher a camada pela necessidade visual

| Cena | Implementação | Conferência |
|---|---|---|
| Faíscas, poeira, névoa ou mote | Registre `ParticleType` e um provider com `RegisterParticleProvidersEvent` no mod bus cliente. Use a descrição em `particles/<id>.json` para o SpriteSet e sprites em `textures/particle/`. Escolha variante uma vez no spawn ou selecione frame por idade. | Ângulo de câmera, alpha, modo reduzido e limite por efeito. |
| Pulso ou corte preso à mão | Amostre dois pontos do item ou da mão em mundo. Construa uma fita com histórico limitado e remapeie UV pela distância acumulada. | Recomeço rápido, emenda do rastro, giros, troca de mão e primeira pessoa. |
| Anel, campo e projétil visual | Capture origem e destino no começo. Use mesh com segmentos suficientes, forma coerente e configuração de profundidade. Faça a CPU simular uma vez por tick e a GPU desenhar a forma interpolada. | Oclusão, ângulo rasante, começo e final em terreno inclinado. |
| Domos, prismas e ondas com várias camadas | Tecido de base com alpha mais baixo, borda para leitura e fragmentos com orçamento. Separe ordenação de transparência, emissivo e decal/superfície se os materiais diferirem. | Parede intermediária, interior e exterior, duas instâncias sobrepostas e Fabulous. |
| Impacto de câmera ou overlay | Use eventos de viewport/GUI no cliente físico. Use envelope curto e intensidade configurável. A câmera é feedback local, e observadores recebem o VFX de mundo. | Posição volta à origem, configurações de redução e FOV do usuário preservado. |
| Brisa, partículas perto de água e folhas | Procure fontes em chunks carregados por amostragem com raio e tentativas limitados. Use condições de bloco, fluido, céu, clima, bioma e distância necessárias ao efeito. | Chunk entrando e saindo, mundos sem fonte, pouca partícula e cancelamento na mudança de nível. |
| Água reativa, material volumétrico e iluminação global | Primeiro valide camadas locais simples e qualidade escalável. Passe de tela, reflexões e luz no terreno têm custo e compatibilidade próprios. | Renderizadores de terceiros, resolução, estado recarregado e queda de FPS. |

## Linha do tempo de habilidade

1. Escolha frames legíveis em vez de preencher todas as fases com brilho. Por exemplo, preparação 0–5, orbe 6–24, contato 25, campo 25–42 e dissipação 43–64. Use um pico de contraste no impacto e outra assinatura para o estado sustentado.
2. Separe a âncora de cada camada. A preparação segue a mão, a trajetória segue uma função com alvo fixo, o domo usa o ponto de contato e o overlay fica no cliente relevante. Calcule uma caixa envolvente que inclua o percurso onde houver culling.
3. Use ID de execução para desempatar repetições. Envie um payload S2C para os jogadores que acompanham o ator. Recepção atrasada inicia na fase restante ou ignora execução expirada. Cue de impacto é um cruzamento, com estado ancorado no tempo do mundo.
4. Registre a cadência de spawn, quantas instâncias podem coexistir, segmentos e sobreposição de transparência como orçamento inicial. Reduza densidade de fundo primeiro para preservar o sinal da habilidade. Limite scans e cacheie dados por chunk quando houver custo persistente.
5. Em desenho use interpolação, distância e profundidade. No evento `RenderLevelStageEvent` do 1.21.1, `getPartialTick()` fornece `DeltaTracker`. Confira o estágio, o target e a assinatura de vertex na versão compilada. Agrupe por material e descarregue o próprio batch.

Para efeitos de água, trate o contato e a emissão como decisões separadas. Confirme se água parada, água corrente e blocos alagados devem aceitar o efeito. Use `FluidTags.WATER`, altura local de superfície e teste de espaço acima quando precisar de água aberta. Consulte apenas chunks carregados. A política de colisão do projétil decide se o fluido intercepta o voo ou se serve somente de gatilho visual.

## Validação

- Rode cliente, servidor dedicado e um segundo observador para cenários sincronizados. Use o log de ID de execução para encontrar repetição ou falta de impacto. Troque de dimensão e recarregue recursos. Verifique a saúde do cliente depois de vários ciclos.
- Colete p50 e p95 em milissegundos, com a mesma cena, resolução, limite de FPS, qualidade e percurso. Aqueça os recursos antes da janela de 60 s. Se medir somente tempo entre frames, identifique o resultado como frame time, sem atribuí-lo diretamente à GPU.
- Teste com partículas reduzidas e gráficos Fabulous. Anote render mods e se havia shader pack. Para diagnóstico, isole uma camada por vez e compare a imagem de referência.

[Documentação de partículas](https://docs.neoforged.net/docs/1.21.1/resources/client/particles/) · [RenderLevelStageEvent](https://github.com/neoforged/NeoForge/blob/1.21.1/src/main/java/net/neoforged/neoforge/client/event/RenderLevelStageEvent.java) · [Rede no NeoForge](https://docs.neoforged.net/docs/1.21.1/networking/)


# SPMovesets 2.0-SU no Forge 1.20.1

Forge 47.4.28, Java 17, GeckoLib 4.8.6 e PlayerAnimator 1.0.2-rc1+1.20. O JAR original permaneceu com o mesmo SHA-256 da auditoria. A sonda de cliente usa o canal original do mod e a captura de framebuffer do Minecraft.

## GameTests

A rodada com terreno plano, dificuldade Normal e geração natural de mobs desativada executou 70 casos nativos no servidor integrado. Passaram 49 e falharam 21. As falhas registradas incluem algumas fusões da Nita, colocação de altar, armas e segurança do chefe. Os resultados descrevem esta configuração Forge e seus cenários.

O caso de comandos de arena foi observado à parte. Ele falhou na primeira configuração, que gerava estruturas vanilla. Na repetição em terreno plano, o servidor ficou aguardando uma leitura de estrutura dentro do `/locate` vanilla. A [pilha local](run/arena-blocked-stack.txt) documenta o ponto de espera.

## Rodadas visuais

Cada ângulo recebeu 320 capturas, com 20 habilidades e 16 amostras com tick no nome. Entraram o primeiro slot das 12 famílias e oito variantes de slots posteriores. A câmera externa ficou a cerca de 37 blocos, com HUD oculto. As amostras registram entrada, carga, quadros em torno da soltura e o desenrolar do efeito. A sonda sincronizou a energia, registrou o mínimo da execução e acionou o canal original de pressionar, ativar e soltar.

| Observação no framebuffer | Captura |
|---|---|
| A Lança do Julgamento de Goddy combina partículas quentes ao redor do alvo e formas maiores no primeiro plano. | [Goddy](../../referencias-visuais/combate/goddy-perto-02-ativo.png) |
| O Vermelho de Nita mostra núcleo, arcos concêntricos segmentados, fragmentos e pista de carga no HUD. De longe, a preparação lê como um arco compacto. | [Nita](../../referencias-visuais/combate/nita-perto-01-inicio.png) |
| Nebu desenha cortes diagonais com núcleo branco e contornos translúcidos mais largos. O conjunto produz uma silhueta clara a distância. | [Nebu perto](../../referencias-visuais/combate/nebu-perto-02-ativo.png) · [Nebu longe](../../referencias-visuais/combate/nebu-longe-02-ativo.png) |
| Pyro combina fragmentos volumosos e uma sobreposição quente perto da câmera. A vista externa preserva a massa laranja e amarela no ponto de conjuração. | [Pyro perto](../../referencias-visuais/combate/pyro-perto-02-ativo.png) · [Pyro longe](../../referencias-visuais/combate/pyro-longe-02-ativo.png) |
| Sonna exibe notas no mundo. A amostra também registra partículas de primeiro plano que ocupam parte do quadro. | [Sonna](../../referencias-visuais/combate/sonna-perto-02-ativo.png) |
| Zyra coloca uma forma geométrica ciano em primeiro plano, ocupando grande parte do quadro. | [Zyra](../../referencias-visuais/combate/zyra-perto-02-ativo.png) |

As sequências completas ficam em `original local folder` e `original local folder`. Os logs filtrados estão em [primeira pessoa](evidence-primeira-pessoa.txt) e [câmera distante](evidence-distante.txt). Os demais slots, variantes condicionais e combos continuam no inventário estático.


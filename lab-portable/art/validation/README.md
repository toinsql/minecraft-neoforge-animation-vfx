# Evidências de validação

- [Captura do Autômato no Blockbench](blockbench-automaton.png). O MCP 1.10.1 abriu o projeto GeckoLib, confirmou cinco grupos, cinco cubos e duas texturas e exportou novamente o projeto editável. O arquivo exportado preservou o identificador e os dois clipes. Os JSONs de runtime também foram carregados pelo jogo.
- [Multiplayer](multiplayer.txt). A suíte local comparou os IDs do Pulso e do Campo no servidor e em dois clientes. Cada execução teve um único impacto em cada cliente.
- [Arena segura](arena.txt). O log confirma Criativo, Pacífico e a entrada de `QuartzTester` em modo Criativo no início da pista. O cenário dedicado usa loopback, terreno plano e PvP desligado.
- [Frame time na arena](frame-time.txt). Duas passagens de 60 segundos, sem mortes, em 854×480 e modo Fancy numa AMD Radeon Graphics. O p95 medido foi 24,89 ms com os efeitos e 15,18 ms com a camada de habilidades e partículas ambientais desativada. O cliente interativo entrou durante a primeira janela. Os números descrevem essa execução no desktop compartilhado.
- Os três testes JUnit verificaram fase, tolerância de atraso e disparo único. Os cinco GameTests headless verificaram o comando do Autômato, contato do Campo e do Eclipse com parede no servidor, ida e volta do payload para as três habilidades e elegibilidade do musgo.

## Eclipse de Quartzo

- A [captura com bloom](eclipse-bloom.png) e a [captura emissiva](eclipse-emissive.png) vêm do mesmo quadro em Fabulous. A composição clareou 43.277 pixels acima do limiar do teste e escureceu zero. A amostra da máscara caiu de 6.695 pixels acesos para zero com a câmera atrás de uma parede opaca.
- A [captura em terceira pessoa](eclipse-third-person.png) registra a conjuração durante a fase sustentada. A [captura diurna](eclipse-daylight.png) usa 1024×576 após redimensionamento durante uma conjuração ativa. O Blockbench MCP 1.10.1 abriu e reexportou a fonte `player_poses.bbmodel`, com seis grupos e os clipes `pulse`, `field` e `eclipse`. O Eclipse reteve 7,2 segundos e quatro trilhas.
- A [captura de carga](eclipse-stress.png) registrou 16 instâncias com uma rajada de 24 conjuradores simulados e 24 repetições. Quatro fontes receberam geometria detalhada e contribuíram para a máscara de bloom.
- O [log da suíte](extreme.txt) confirma partículas mínimas e retomada da brisa, limpeza e recompilação do bloom na recarga de recursos, troca de dimensão, reconexão, redimensionamento e fim do efeito. O benchmark usou a mesma câmera e rajadas, 854×480, Fabulous, AMD Radeon Graphics, VSync desligado e três janelas de 12 segundos. O p95 observado foi 6,91 ms com efeitos desligados, 7,96 ms no modo emissivo e 6,74 ms com bloom. Uma rodada por modo descreve a execução e pode refletir variação do sistema.
- A [prova em dois clientes](eclipse-multiplayer.txt) cruza os UUIDs no servidor com exatamente um impacto em cada cliente para Pulso, Campo e Eclipse. A suíte aguarda a saída da tela de carregamento e estabilização da sincronização do mundo antes do primeiro disparo.

O validador de layout do Jahrome emitiu avisos sobre `template = "empty"`. Nesta versão do NeoForge, o runtime compõe o ID usando `templateNamespace` e `template` separados. Os cinco testes carregaram a estrutura `vfxlab:empty` e passaram.

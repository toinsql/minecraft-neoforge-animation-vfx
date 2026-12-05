# Primeira entrega e teste em jogo

Antes do código, defina uma frase para a intenção de movimento e escolha as imagens do mesmo efeito em mais de uma fase. Escolha as receitas de código pelo ponto de integração. Escreva o roteiro de arte, posição e arquitetura no mesmo momento. Assim, os assets já nascem com as dimensões, as âncoras e os vazios que a implementação precisa.

| Preencha antes de implementar | Saída para a primeira passagem |
|---|---|
| Forma e material | Um contorno dominante por fase, vidro ou luz em camada própria, pixel art legível a 1× e sprites adequados para cada emissão. |
| Posição e câmera | Âncora com nome e espaço definidos. Marque o que precisa ficar legível em primeira pessoa, vista lateral e à distância. |
| Ritmo e peso | Duração e curvas de preparação, trajetória, contato, recuperação e saída. Ligue o pico de mundo, tela e som à mesma batida. |
| Runtime | Loader e versão reais, lado de autoridade, chave de deduplicação, profundidade e orçamento, limpeza e caminho de integração com o rig. |
| Verificação | Especifique quais pixels, poses e eventos vão provar a entrega. Rode a cena em jogo e compare a falha concreta quando um critério reprovar. |

## Régua visível para um prompt só

Abra duas ou mais fases do mesmo efeito de referência, na escala em que o jogador o vê. Tire delas uma intenção de pose, uma de material e uma de ritmo. Converta cada uma em algo observável na nova habilidade. Feche essa comparação no mesmo pedido, da criação dos PNGs e clipes à recaptura após as correções. Planeje os testes conforme o escopo e os recursos do projeto.

| O que conferir | Como reconhecer e corrigir uma falha |
|---|---|
| Silhueta e trajetórias | Perto, indique origem, sentido e destino da matéria. De longe, verifique se ainda há massas distintas. Se tudo parecer surgir no centro, dê posição inicial e curva diferentes às partes. |
| Corpo e arma | Compare antes, durante e depois do contato. A mão conduz a arma, o pé absorve a batida e o tronco dá sequência ao gesto. Em golpes plantados, marque o pé que sustenta cada contato e confira em perfil a altura e a deriva da sola. Se o arco saltar entre poses, ajuste apoios e rotações intermediárias. |
| Arte no tamanho de uso | Compare em 1× sobre tons claros e escuros do mundo. Separe face de sombra, plano médio e acento. Mantenha vãos de alpha na silhueta, sprites distintos para emissões distintas e brilho em máscara alinhada. Se o bloom lavar a pintura, reduza sua área e confira as duas camadas isoladas. |
| Antecipação, contato e recuperação | Separe preparação, trajetória, batida e saída em ações visíveis. No acerto, compare posição do pico de mundo e batidas de HUD, câmera e áudio. No erro, observe o gesto de recuperação e a ausência de confirmação falsa. |
| HUD e escala | Compare fundo de pedra e céu. Pictogramas precisam distinguir as ações, estados precisam sobreviver à perda de cor e a mira precisa continuar livre. Observe a borda do finalizador da câmera distante e a relação entre volume, chão e jogador. |
| Transições e continuidade | Passe por um frame a cada tick e use frações nas batidas rápidas. Procure cortes de malha, textura se esticando, luz atravessando parede e efeitos que sobrevivem à saída. Na câmera próxima, inclua no quadro as âncoras que interagem. Repita a câmera e o intervalo que revelaram a falha. |

Guarde a tomada aprovada, a linha do tempo e os comandos necessários para reproduzi-la. Registre o que não pôde ser observado e o motivo. Para validar a capacidade one-shot da skill, use depois um pedido novo, sem sugerir a implementação e sem fornecer os ajustes aprendidos fora da própria skill. Peça arte, pose, mundo e HUD no enunciado apenas se forem parte da habilidade.

## Primeira prova com um pedido curto

Guarde a frase de entrada antes de implementar. Complete o briefing internamente com a força que governa o movimento, a forma dominante, o material, a âncora e como o pico aparece para quem joga e para quem observa. Marque as escolhas que você inferiu. Use os recursos de teste já disponíveis no projeto.

Isole a passagem com maior risco visual antes de finalizar a sequência. Para um finalizador colossal, comece com o intervalo imediatamente antes e depois do pico em primeira pessoa e de longe. Inclua o material representativo, o gesto que dispara a ação e uma amostra de HUD somente se ele fizer parte do efeito. Se as duas vistas sugerirem forças diferentes ou o clímax preencher a mira sem transmitir direção, ajuste o movimento ou a composição antes de gravar todo o replay.

Use um cliente para capturar várias perspectivas da mesma execução. Marque as capturas ao vivo com execução, tick e ângulo. Gire a mira com a pista já ativa e confira se os elementos locais acompanham a mão enquanto o alvo confirmado permanece no mundo. Faça uma segunda execução, interrompa na última janela permitida e confira o encerramento de mão, mundo e HUD, além da ausência de um novo impacto. Separe no relatório as amostras de replay dos controles feitos ao vivo.

Na galeria, use o tick real como relógio. A velocidade 1× avança 20 ticks por segundo e a velocidade ¼× avança cinco. Sincronize todas as vistas pelo mesmo instante. Um quarto de tick tem um quarto da duração de um tick inteiro. Ofereça pausa, avanço manual e atalhos para as batidas principais.

## Pedidos independentes de prova

| Escopo | Entrada curta | Critérios em jogo |
|---|---|---|
| Combate | “Faz uma magia de gravidade absurda, com cara de Minecraft.” | Fluxo de forças visível em duas distâncias, pico reconhecível, oclusão, uma confirmação por execução, mira em movimento e cancelamento. |
| Ambiente | “Faz a chuva levantar vapor quente no chão.” | Emissão ancorada na superfície útil, ausência em áreas cobertas, entrada e saída suaves, limite de partículas e comparação ligado/desligado na mesma cena. |
| HUD | “Quero sentir a hora certa de soltar um golpe carregado.” | Estado identificável por forma no claro e no escuro, confirmação sincronizada, mira legível em diferentes escalas de GUI, saída em cancelamento e expiração. |

Execute cada prova separadamente quando a validação cobrir os três escopos. Ajuste a régua ao efeito solicitado e às condições disponíveis no jogo.

## Use o que cada ensaio prova

Na Foice do Recife, o corte no mundo passou no build e apareceu nas três vistas já na primeira execução. A revisão quadro a quadro mostrou que a empunhadura atravessava a região do cruzamento durante a recuperação. A correção alterou o ombro, o punho e a posição da mão no intervalo do corte. Compare as duas rodadas em câmeras e tempos equivalentes. Na resolução do ensaio, a amostra de pixels coral da arma no centro caiu de 433 para 46 no pico. Use cores e regiões específicas da arma em teste, conforme a sua cena.

Distribua os alvos pelos raios de gameplay que deseja testar. No Recife, um alvo interno prova a erupção. Alvos laterais provam o alcance do corte. Cruze as confirmações com as fases recebidas antes de gravar. Para testar bloom, guarde uma amostra do target de máscara e faça a captura com profundidade e o mesmo UV da arte. Confirme a massa distante e um HUD que apareça, avance e desapareça. O relatório da Foice mostra 138 instantes alinhados por câmera, com quartos de tick nas batidas. [Receita de movimento e materiais](movimento-e-fratura.md)

O verificador deste ensaio está no projeto `original local folder`. Use `tools/revisar-reef.mjs` para cruzar PNGs, tempo e logs e `tools/verify-reef-frames.ps1` para medir HUD, silhueta distante e retorno. Adapte a região, as amostras e os limites a cada habilidade. A galeria final fica em `original local folder`.

## Reproduza a cena equivalente

Use a skill `minecraft-testing`. Antes do cliente, gere e valide a arte e compile o mod. No laboratório do F:, inicie `runTempestServer` e `runTempestActor` com `-PtempestFrames` na mesma porta. Um cliente recebe a sequência do servidor e reproduz os mesmos ticks em primeira pessoa, enquadramento próximo e vista distante. Use um diretório de capturas no F:. Para testar sincronização real entre receptores diferentes, use o ensaio de rede separado. [Comandos e opções completos](../../lab-portable/README.md)

```powershell
node tools/validate-art.mjs
.\tools\run-gradle.ps1 --offline build runGameTestServer
node tools/review-tempest.mjs '<pasta-capturas>' 25581
.\tools\verify-tempest-hud.ps1 -Captures '<pasta-capturas>'
```

Use um frame por tick do início à pose neutra e subquadros nas janelas mais rápidas. O relatório deve mostrar estado de rede, imagem, tempo e câmera juntos. Para comparar bloom, meça a mesma fase com o efeito desligado, apenas emissivo e com bloom. Inclua oclusão, cancelamento e troca de mundo quando afetarem o pedido. A prova confirma a execução e a leitura. As decisões de forma e acabamento continuam ligadas ao contexto visual do projeto. [Script de revisão](../../lab-portable/tools/review-tempest.mjs) · [Automação de cliente](../../lab-portable/src/smoke/java/dev/vfxlab-portable/client/TempestSmoke.java)

Quando um elemento de primeira pessoa se sobrepuser a água ou vidro, compare primeiro o seu interior e o fundo com câmera e pose fixas. Depois, ponha vidro e pedra à frente. Essas duas posições distinguem uma falha na profundidade do efeito de uma camada que aparece por cima de tudo. [Prova por pixels da semente da Ruína Orbital](gravidade-e-replay.md#profundidade-da-semente-em-primeira-pessoa)

Em NeoForge 1.21.1, o capturador usa `Minecraft#setCameraEntity` para trocar a perspectiva no mesmo processo. A câmera externa tem posição, ângulos da entidade e ângulo da cabeça definidos antes do primeiro quadro. A sequência volta ao tick zero em cada vista. A prova exige a trilha renderizada e a máscara de brilho em todas elas, além dos PNGs. Ao terminar, devolve a câmera ao jogador. [Capturador e câmeras](../../lab-portable/src/smoke/java/dev/vfxlab-portable/client/TempestSmoke.java)


# Direção de movimento e revisão por tick

## Estudo das referências

| Referência local | Decisão que orienta |
|---|---|
| SPMovesets `nebu_ab2_flurry`, 2,2 s | Estude a relação entre braços, torso, cabeça e pernas. Use uma sequência contínua, com a saída de um corte preparando o próximo. |
| SPMovesets `goddy_ab2_dive` e `goddy_ab2_impact` | Estude a transição de uma silhueta alongada para uma absorção baixa. A recuperação pode ser mais comprida que a batida. |
| SPMovesets `nita_ab1_charge` e `nita_ab1_fire` | Coloque o olhar e a linha das duas mãos em torno do foco. Na saída, preserve o eixo que comunica a direção. |
| Punchy 3.2b e Punchy Moves 1.0.9b | Separe o caminho de render em primeira pessoa do controlador de ataque. Inspecione a composição de transforms e a passagem entre animações, inclusive os pontos de integração com combate. |
| Fluid & Foolish 1.0.1, `actions-tool-sword.animation.json` | Compare dois cortes de 0,8333 s com tracks de cintura, cabeça, membros e `right_item`. O objeto tem intenção própria, coordenada com o corpo. Traduza o comportamento para os ossos e APIs realmente suportados pelo rig do projeto. |

Use as capturas de SPMovesets da [galeria](../../../referencias-visuais/INDEX.md) para conferir silhueta, duração aparente e contraste. Leia os dados de pose da referência local para encontrar a passagem que explica o que se vê. Crie poses originais e derive regras de movimento em vez de transferir valores inteiros de keyframes.

## Desenho e integração

- Faça uma folha de poses com vista lateral e de frente. Marque pé de apoio, quadril, contrarrotação do torso, cabeça, mão principal e mão de equilíbrio. Trace a ponta da arma entre as poses. Um corte conduzido pelo punho sem rotação ou transferência de peso precisa de nova encenação.
- Use pelo menos um intermediário de preparação, um contato e um de follow-through por golpe. Planeje como a recuperação de cada golpe já arma o próximo. Use pontos próximos para passagem rápida pelo contato e tempo suficiente para ler preparação e recuperação. Confira giro no caminho mais curto e curvas sem extrapolação acidental.
- Faça um teste com a apresentação de primeira pessoa real. PAL pode renderizar o modelo animado com visibilidade de braços e item por ataque. Punchy tem caminho de primeira pessoa próprio. Em projetos com suporte aos dois, escolhe-se um proprietário por mão e por fase. Compare a arma junto do punho e o contato no mundo. Desenhe uma variante específica de câmera se a pose comum sair do campo de visão.
- Em NeoForge 1.21.1 use uma pista de rede que inicie o clipe com tick e ID. Os acertos seguintes avançam o HUD e o VFX. O clipe contínuo conserva a pose intermediária. Insira transição ou blend quando for intencional trocar de clipe.
- Para uma cauda de corte presa à arma, amostre ponta e base depois da pose do braço, da transformação de empunhadura e do `ItemDisplayContext`. Defina esses pontos no modelo ou na grade da textura. Use histórico em coordenadas do mundo na vista externa e na própria passagem das mãos quando o PAL desenhar a mão local. Reinicie o histórico em cortes de câmera, troca de item, teleporte e cancelamento. Confira canhotos e o último segmento em subquadros.
- Valide a ordem numérica das chaves no JSON final. Ao gerar com JavaScript, uma chave como `"2"` aparece antes de `"1.75"` ao serializar um objeto. Prefira chaves decimais consistentes, como `"2.00"`, para manter as curvas em ordem. Confira sobretudo as transições que cruzam segundos inteiros.

### Soltura de um finalizador com arma

1. Marque três silhuetas. Na compressão, a mão livre protege o foco enquanto a arma se arma. Uma batida antes do disparo, a mão livre recua e abre a linha de visão. No contato, a arma termina em diagonal para o lado da mão dominante e o tórax absorve o peso.
2. Modele rotação e deslocamento da mão separadamente. Nos ataques de Punchy, ambas as trilhas participam do enquadramento. Use rotações com passos pequenos e deslocamentos de poucos texels na janela rápida. Garanta que a empunhadura siga a pose do braço e examine o arco da ponta. Em Fluid & Foolish, a arma tem uma trilha própria que serve de referência para a coordenação desse arco.
3. Coloque a maior virada do tronco e da arma na janela da batida. Use o ritmo de carga e disparo de Nita para estudar o contraste entre contenção, acento e recuperação. Faça a cabeça manter o alvo durante a virada e seguir a subida do núcleo depois. Um pé sustenta a inclinação enquanto o outro pousa e recebe o peso. Deixe uma pose de apoio visível depois do clarão.
4. Em primeira pessoa, compare a área ocupada pelas mangas nos dois lados da mira do último quadro da carga até o follow-through. A mão livre deve liberar o alvo no momento em que a pista de impacto entra. Em vista externa, a mesma passagem deve mostrar silhuetas distintas de arma, mão livre e tronco. Use subquadros para conferir a transferência entre as duas poses.

### Transferência de peso em rigs rígidos

Nos dois clipes de espada de Fluid & Foolish, a primeira chave de deslocamento das pernas muda antes da maior virada de cintura e braço. No segundo corte, o maior giro entre chaves da arma acontece mais tarde, entre 0,208 e 0,250 s. Em Punchy, no `attack_combo_double_1`, a maior mudança entre chaves da posição do braço se concentra entre 0,317 e 0,333 s e a rotação de empunhadura tem trilha própria. No `goddy_ab2_impact` de SPMovesets, o corpo e os membros se deslocam na primeira janela de 50 ms. O giro do torso continua na janela seguinte, entre 0,200 e 0,450 s. Use o escalonamento dessas mudanças para desenhar a sua própria pose. Em clipes de comprimentos diferentes, compare a ordem dos eventos e o contato em vez de reaproveitar os mesmos tempos.

1. Antes de animar, marque para cada batida qual pé recebe o peso, onde a sola toca o mundo e por qual arco o outro pé passa. Aponte a trajetória da empunhadura e deixe a ponta completar o arco depois do plantio. Na recuperação, devolva o pé livre, transfira o peso e dê ao punho uma saída própria. Trave o ponto de apoio nos quadros seguintes ao acerto.
2. Em um rig PAL de pernas inteiras, a rotação da raiz desloca as duas solas. Use altura da raiz para corrigir a parte comum, rotação de cada perna para dar passada e pequenas translações no pivô para o ajuste residual. Confira o encaixe da perna no quadril após compensar. Escolha ângulo e profundidade laterais em que ambas as solas e o piso possam ser lidos.
3. Valide a sola transformada no mundo, sobre piso plano. Meça o ponto mais baixo dos quatro cantos e a deriva do centro de cada pé em X/Z durante o apoio. Separe a altura da perna livre da altura do pé firme. Tome o quadro neutro como referência da escala. Se o modelo tiver bota ou peça que desça abaixo do cubo base, use os limites do modelo realmente desenhado.
4. Julgue imagem e medida juntas. Apoio com Y perto do chão ainda pode arrastar, cruzar a perna livre ou esconder o quadril. Em intervalos sem troca, acompanhe o deslocamento horizontal da sola. Faça um replay que inclua transição, freada e retorno. Declare salto, esquiva aérea ou terreno irregular na verificação e ajuste o teste à ação.

### Sequência com arma pesada

Para um combo de arma pesada, faça leituras diferentes entre os contatos. No martelo, use uma primeira batida curta, a reversão sobe a cabeça de bronze e o golpe alto leva o tronco ao apoio. O braço guia reequilibra e libera o centro da mira. Dê ao peso do item um arco que continue depois da pista de acerto. No fim, recupere a perna livre e mantenha a arma em guarda por alguns ticks antes de voltar ao idle.

Faça duas medições separadas em perfil. Primeiro corrija a deriva horizontal da perna de apoio por janelas. Depois capture de novo para recalibrar a altura da raiz. Num rig rígido inclinado, mexer no X/Z local também muda a altura da sola no mundo. Observe o pior subquadro e a diferença entre a sola mais baixa e a outra. [Código e exemplos do martelo](../../../referencias-visuais/codigo/metal-e-pressao.md).

Para orbes astrais, separe o gesto em mão de foco, mão livre e finalidade. No preparo de projétil, mantenha a palma e o núcleo legíveis ao lado da mira. No campo, o corpo solta o ponto e a íris permanece no mundo. No cometa, o gesto invade o alto antes de descer com o contato. Na fusão, mantenha as duas origens reconhecíveis até o fecho dos braços. [Ritmo de quatro técnicas](../../../referencias-visuais/codigo/orbes-campo-e-convergencia.md).

## Portão de revisão

Capture pelo menos um frame para cada tick lógico do início ao retorno ao idle, com primeira pessoa, vista externa próxima do corpo inteiro e vista de jogo distante. Em janelas de máxima velocidade, capture também parciais como 0,25, 0,50 e 0,75 com replay determinístico. Registre a taxa de simulação, idade e parcial. Uma sequência com lacuna deve falhar. Compare os mesmos ticks lado a lado e passe em velocidade normal e lenta.

Neste laboratório, faça a revisão visual em um cliente, trocando a câmera sobre as mesmas pistas recebidas do servidor. Execute o cliente, o build e as capturas em `original local folder`. As imagens e receitas de estudo ficam na biblioteca do C:. Use clientes adicionais só quando a evidência necessária for o estado simultâneo de receptores distintos e o ambiente de teste permitir.

Inspecione apoio e deslizamento dos pés, estalos na cintura, arco da ponta, mãos além da empunhadura, interseção com câmera, continuidade entre os golpes, sincronismo do contato e retorno à pose base. Cada defeito ganha tick, ângulo e hipótese. Corrija um grupo coerente de defeitos e gere uma nova rodada completa. Remova capturas descartáveis de rodadas substituídas após a nova prova aceita. Preserve o registro das correções e as referências de origem.


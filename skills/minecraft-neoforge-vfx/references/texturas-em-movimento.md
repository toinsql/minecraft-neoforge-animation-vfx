# Texturas de produção e revisão quadro a quadro

## Da referência para o material

- Separe SPMovesets em fontes legíveis como trilha colorida, miolo de contato, glint, fragmentos e casca. Inspecione PNG e canal alpha sobre claro e escuro, a 1× e ampliado. Associe o material à etapa onde aparece. Veja Nebu para núcleo e ecos, Nita para foco e convergência e Goddy para anel de base, casca e saída.
- Use o par de bloom do Shine para decidir a máscara e o limite de halo. Em cenas fortes, pinte a textura de base com valores e detalhes próprios. Separe a máscara dos pixels que devem participar do bloom, para a silhueta continuar legível e a fumaça conservar volume.
- Para HUD, desenhe placa, cavidades, símbolos e preenchimento em camadas. Alinhe estado vazio, confirmação, erro e recuperação ao mesmo pivô. Teste a composição na GUI real, sobre noite, céu claro e fundo com partículas. Conserve contraste do conteúdo e espaço da mira.
- Toda partícula visível precisa de sprite próprio ou de uma célula de atlas apropriada ao material. Para faíscas, desenhe em 8×8 ou 16×16 conforme a distância aparente. Use pelo menos uma forma de lasca, uma brasa irregular e um brilho de contato quando o efeito pedir essas funções. Pinte o relevo com três ou mais valores, margens transparentes e quinas recortadas. Varie a rotação e o tamanho dentro de limites. Verifique em jogo a escala de uso, a leitura de costas e a borda da célula.

### Prompts de produção

```text
Fita luminosa RGB+A para [habilidade]. Tira horizontal ortográfica que ocupa o
comprimento inteiro. Núcleo [cor] estreito e quebrado, veios [cor secundária],
clusters angulados e vazios de alpha reais nas duas bordas. Escala de pixels
equivalente a [largura × altura] no destino. Sem cena, letras, contorno preto
externo ou halo pintado. Declare o eixo UV e o sentido do fluxo antes de gerar.
```

```text
Placa de HUD para [habilidade], vista frontal, RGBA. Pedra [tom], cobre patinado
com borda de dois valores e [N] cavidades vazias a distâncias iguais. Deixe o
trilho de carga vazio. Proporção [largura × altura] no destino, borda externa
recortada, contraste alto em fundo claro e escuro. Sem texto nem conteúdo nos
encaixes. Pivô central para posicionamento relativo à hotbar.
```

Use esses prompts com o ImageGen integrado ou prepare pintura original em editor raster. Faça bake determinístico com tamanho, margem, alpha e orientação documentados. Teste texel sólido, vazios intencionais, degrau entre células, costura no UV, bleeding entre quadros do flipbook e leitura em miniatura. Valide a saída consumida pelo jogo.

## Animação dos efeitos

Defina para cada estágio silhueta, âncora, curva de expansão, faixa de brilho, fluxo UV e dispersão. Durante preparação deixe movimento ocupar menos área. No contato, diferencie o movimento da onda, do núcleo e dos fragmentos. Durante a dissipação dissolva partes em ordem e desloque fragmentos pelo volume; desligue o emissor ao fim da fase. Anime coordenadas UV, frames de sprite e geometria conforme o tipo de material. Limite brilho e emissão por distância, preserve a silhueta com partículas reduzidas e mantenha o ciclo de vida sincronizado em ticks.

Para um finalizador de domínio, desenhe três caminhos em uma folha de tempo. Um núcleo sai do ponto de compressão e alcança uma altura definida. A frente de choque percorre o solo em outro ritmo. Os gomos desenrolam do topo em cascata enquanto fragmentos passam por órbita, escape e queda. Dê ao feixe e à casca tempos de extinção diferentes. Compare quatro quadros como silhuetas. Se descrever todos eles apenas como pequeno, médio e grande, redesenhe as trajetórias antes de ajustar cor ou bloom.

Em uma casca segmentada, use a curva de abertura para revelar a malha e seu UV no mesmo ponto. O motivo pintado deve ficar preso à face enquanto a frente avança. Dê às placas largura suficiente para mostrar face de sombra, aresta e vazios à distância. Faça a saída mudar a curvatura e recuar a ponta antes de reduzir o alpha. Reutilize a transformação exata na máscara de glow e use apenas áreas luminosas da pintura nessa máscara. Compare o espaço preenchido na vista distante e a leitura do alvo sob os vazios na vista próxima. Veja o [prompt para casca facetada](prompts-combate-minecraft.md#casca-colossal-com-placas-facetadas).

Em golpes encadeados, dê janela e função à esteira, ao núcleo e à máscara de bloom. Para uma reversão, a frente avança enquanto a cauda ainda nasce. Quando a frente chega ao fim, a cauda recolhe na mesma direção. Faça a pintura, o emissivo e a máscara seguirem essa saída. Confirme que a cor e a forma continuam legíveis no pico e que a área da próxima pose fica limpa durante a preparação. No caso de uma regressão, use a mesma câmera e os mesmos ticks e meça a região encoberta nos PNGs. Use uma segunda região ou janela para provar que a esteira ainda aparece quando deve.

Para dar peso ao contato, use uma batida de menos de um tick para o pico da forma, seguida de recuperação rápida. Some uma máscara de borda vazada na tela, um tremor amortecido e som espacial curto com ataque grave e detalhe agudo. A visão central, a mira e o HUD mantêm legibilidade. Reduza o feedback da tela e da câmera com distância e respeite as opções de acessibilidade. Dispare o áudio uma vez por confirmação de rede. Os sons de preparação, golpe fraco e finalizador precisam ter volumes, timbres e caudas diferentes.

## Prova e revisão

Use `minecraft-testing` mais o capturador direto do cliente. Tire um frame por tick de toda a sequência, incluindo retorno ao neutro, e subquadros nos contatos rápidos quando houver replay determinístico. Produza vistas alinhadas de primeira pessoa com HUD, externa próxima e externa distante. Conte lacunas e duplicatas. Inspecione a sequência em velocidade normal e os frames lado a lado. Marque recepção, ordenação, coincidência de pose e efeito, profundidade, legibilidade, separação de material e saída. Compare referências de escala e comportamento sem misturar observação em jogo com inferência a partir de recursos. Depois de corrigir, refaça toda a captura de revisão e mantenha apenas as rodadas aceitas quando o pedido autorizar o descarte. No laboratório, use a saída de capturas no F:.


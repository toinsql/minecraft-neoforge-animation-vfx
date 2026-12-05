# Blockbench e rotas de exportação

## Escolha pelo objeto e pelo formato

| Objeto | Rota | Artefatos |
|---|---|---|
| Entidade ou bloco pequeno com movimento simples | Modelo Java ou rig nativo do projeto | Arquivo editável, código de modelo e clipe nativo quando necessário |
| Mob, item, armadura ou bloco com muitos ossos | Formato GeckoLib Animated Model e APIs GeckoLib 4 | `.bbmodel`, `.geo.json`, `.animation.json` e textura base |
| Jogador Minecraft vanilla | Rig PAL ou template de emote compatível com o loader do projeto | `.bbmodel` e JSON na pasta `player_animations` |
| Bloco ou item estático | Formato Java Block/Item | `.bbmodel`, modelo Java JSON, textura, e blockstate quando necessário |

A organização da hierarquia é parte do contrato. Nomeie ossos pela função, crie pivôs no eixo real da junta e mantenha um ponto de referência visual quando o runtime consumir a mão ou a ponta de um item. Confira o sentido dos eixos no formato escolhido. Um salto de 90° ou uma mão espelhada pede conferência do espaço de coordenadas antes de editar a animação inteira.

## Operar pelo MCP

- Descubra ferramentas da sessão antes de chamar. Confirme projeto atual, formato, modo, seleção e destino de exportação. A disponibilidade muda com a janela e o formato. Use operações de projeto, grupos, elementos, UV, animação e exportação próprias do plugin. Este fluxo funciona com ferramentas específicas do MCP.
- Mantenha o servidor do Blockbench em loopback. Reutilize a conexão existente. Se a ferramenta do formato não estiver exposta, abra o projeto local no editor, use o exportador do plugin, reabra o arquivo e confira um screenshot de uma pose. Registre o que foi verificado pelo editor e o que foi validado no jogo.
- Duplique a fonte antes de converter um projeto com rig. Compare contagem de grupos, parent, nomes, UV, textura, canais e clipes entre fonte e export. Use PNGs relativos ou embutidos na fonte editável para manter o pacote portátil.
- No formato GeckoLib Animated Model, confira o tipo Entity/Block/Item e defina o identificador de modelo. Exporte a geometria e as animações pelas ações do GeckoLib. Reimporte no editor e compare posições, valores de canais e pivôs em coordenadas do mesmo formato. Em arquivos gerados por código, a exportação Bedrock inverte X de pivô e posição, X/Y da rotação e converte a origem do cubo a partir de `from` e tamanho. Prefira conferir uma junta assimétrica de cada tipo.
- Mantenha a máscara emissiva como textura editável com o mesmo tamanho da base. Use a textura base nas faces do modelo e confira a máscara separadamente. Exporte ambas com nome e caminho que o renderer espera.

## Poses e entrega

- A pose neutra deve funcionar sem efeito. Dê destaque ao gesto no momento de intenção, preserve um quadro de leitura no impacto e suavize retorno sem arrastar a ação. Examine silhueta para câmera próxima e à distância.
- Verifique direita, esquerda, espelhamento, mão principal e secundária, variações Steve/Alex e espaço necessário para acessórios. Para rigs com IK ou constraints, exporte canais consumíveis e inspecione o resultado reimportado.
- Compare clipes em segundos com pistas e simulação em ticks. A equivalência usual é 20 ticks por segundo. Interpole para render e dispare eventos em cruzamentos de tick.
- Guarde a fonte e os exports do laboratório juntos em lugares diferentes do projeto. Valide os JSONs finais no namespace do mod e carregue em uma sessão de desenvolvimento.

Referências do fluxo no editor. [Blockbench MCP](https://github.com/jasonjgardner/blockbench-mcp-plugin) · [GeckoLib 4](https://github.com/bernie-g/geckolib/wiki) · [Criação de emotes no Blockbench](https://docs.zigythebird.com/emotecraft/creatingemotes/blockbench/)


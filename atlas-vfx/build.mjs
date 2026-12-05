import { readFile, access, writeFile } from 'node:fs/promises';

const references = {
  nebu: ['combate/nebu-perto-02-ativo.png', 'SPMovesets · Nebu de perto', 'Riscos diagonais e suas bordas translúcidas.'],
  nebufar: ['combate/nebu-longe-02-ativo.png', 'SPMovesets · Nebu a cerca de 37 blocos', 'As bordas convergem numa massa que ainda indica movimento.'],
  nita: ['combate/nita-perto-01-inicio.png', 'SPMovesets · carga da Nita', 'Núcleo, órbita segmentada, HUD e espaço da mira.'],
  nitafar: ['combate/nita-longe-02-ativo.png', 'SPMovesets · Nita de longe', 'A forma central continua legível na vista externa.'],
  goddy: ['combate/goddy-perto-02-ativo.png', 'SPMovesets · impacto de Goddy', 'Glints de diferentes escalas em profundidade e confirmação local.'],
  goddyfar: ['combate/goddy-longe-02-ativo.png', 'SPMovesets · Goddy de longe', 'Glints densos perto do ponto de contato.'],
  goddyv: ['combate/variantes/goddy-ab4-pos-soltura.png', 'SPMovesets · Goddy, slot 4', 'Estudo da disposição de luz em torno do efeito.'],
  pyro: ['combate/pyro-perto-02-ativo.png', 'SPMovesets · Pyro de perto', 'Faixas de calor e fragmentos retangulares perto da câmera.'],
  pyrofar: ['combate/pyro-longe-02-ativo.png', 'SPMovesets · Pyro de longe', 'Núcleo amarelo e massa laranja permanecem em mundo.'],
  atsu: ['combate/atsu-perto-02-ativo.png', 'SPMovesets · Atsu', 'Estudo de raio, posição do alvo e direção da força.'],
  lectro: ['combate/lectro-perto-02-ativo.png', 'SPMovesets · Lectro', 'Estudo de contraste e fragmentos na vista do conjurador.'],
  darky: ['combate/darky-perto-02-ativo.png', 'SPMovesets · Darky', 'Estudo de massas escuras e distância ao observador.'],
  zyra: ['combate/zyra-perto-02-ativo.png', 'SPMovesets · Zyra', 'Volumes cúbicos e grande presença no primeiro plano.'],
  vita: ['combate/vita-perto-02-ativo.png', 'SPMovesets · Vita', 'Paleta verde e distribuição de elementos em torno da ação.'],
  nowy: ['combate/nowy-perto-02-ativo.png', 'SPMovesets · Nowy', 'Material frio e contraste na vista de combate.'],
  sonna: ['combate/sonna-perto-02-ativo.png', 'SPMovesets · Sonna', 'Pequenas formas musicais reconhecíveis dentro da cena.'],
  sonnav: ['combate/variantes/sonna-ab4-distante.png', 'SPMovesets · Sonna, slot 4 distante', 'Estudo da assinatura do efeito como forma de mundo.'],
  opering: ['combate/variantes/ope-ab2-pos-soltura.png', 'SPMovesets · Ope, slot 2', 'Estudo de borda, profundidade e volume.'],
  bloomoff: ['mundo/0000_01-bloom-off.png', 'Shine · bloom desligado', 'Cena de controle, material de pedra e painel opaco.'],
  bloomon: ['mundo/0001_02-bloom-on.png', 'Shine · bloom ligado', 'Mesma cena com halo localizado em fontes expostas.'],
  water: ['mundo/0003_04-agua-shine-on.png', 'Shine · água com efeitos', 'Material da água, margem e camadas locais na cena.'],
  wateroff: ['mundo/0002_03-agua-shine-off.png', 'Shine · água de controle', 'Mesma posição com o controle global do Shine desligado.'],
  rain: ['mundo/0004_05-chuva-leve.png', 'Shine · chuva leve', 'Densidade, transparência e distribuição em profundidade.'],
  nether: ['mundo/0006_07-nether-com-temporal.png', 'Shine · Nether com temporal', 'Paleta quente e densidade no fundo.'],
  netheroff: ['mundo/0005_06-nether-sem-temporal.png', 'Shine · Nether antes do temporal', 'Cenário de controle antes da tempestade.'],
  end: ['mundo/0007_08-end.png', 'Shine · atmosfera do End', 'Contraste baixo entre névoa e horizonte.'],
  eyes: ['mundo/0008_09-olhos-escuro.png', 'Shine · Enderman no escuro', 'Olhos de poucos pixels com emissão local.'],
  eyeslit: ['mundo/0009_10-olhos-lanterna.png', 'Shine · Enderman com lanterna', 'Leitura do emissivo sob outra iluminação do cenário.'],
  aut: ['laboratorio/blockbench-automaton.png', 'Laboratório · autômato no Blockbench', 'Volumes cúbicos, UV e máscara no modelo editável.'],
  eclipse: ['laboratorio/eclipse-bloom.png', 'Laboratório · Eclipse com bloom', 'Íris, espirais, massa e brilho no mesmo quadro.'],
  eclipsem: ['laboratorio/eclipse-emissive.png', 'Laboratório · Eclipse emissivo', 'Mesmo quadro antes da composição de bloom.']
};

const source = process.argv.includes('--staged')
  ? '../.cache/skill-source/minecraft-neoforge-vfx/references/atlas-vfx.txt'
  : '../.agents/skills/minecraft-neoforge-vfx/references/atlas-vfx.txt';
const content = await readFile(new URL(source, import.meta.url), 'utf8');
const entries = [];
const ids = new Set();
const categories = [];
let category;
for (const [index, raw] of content.split(/\r?\n/).entries()) {
  const line = raw.trim();
  if (!line || line.startsWith('#')) continue;
  if (line.startsWith('@')) {
    category = line.slice(1);
    categories.push(category);
    continue;
  }
  const fields = line.split('|').map(value => value.trim());
  if (fields.length !== 9 || fields.some(value => !value) || !category) {
    throw new Error(`Linha inválida ${index + 1}`);
  }
  const [id, title, tags, visual, anchor, timing, runtime, asset, refs] = fields;
  if (!/^[a-z]+\.[a-z0-9-]+$/.test(id) || ids.has(id)) throw new Error(`ID inválido ou repetido: ${id}`);
  ids.add(id);
  const images = refs.split(',').map(ref => {
    const match = /^([a-z]+)([!~])$/.exec(ref.trim());
    if (!match || !references[match[1]]) throw new Error(`Referência inválida: ${ref} em ${id}`);
    const [path, label, caption] = references[match[1]];
    return { path: `../referencias-visuais/${path}`, label, caption, kind: match[2] === '!' ? 'Cena observada' : 'Referência de composição' };
  });
  entries.push({ id, title, tags, category, visual, anchor, timing, runtime, asset, images });
}

await Promise.all(Object.values(references).map(([path]) => access(new URL(`../referencias-visuais/${path}`, import.meta.url))));
if (entries.length < 100) throw new Error('Catálogo incompleto');
await writeFile(new URL('catalog.js', import.meta.url), `// Gerado por build.mjs a partir da referência instalada.\nwindow.atlasData = ${JSON.stringify({ categories, entries })};\n`);
console.log(`${entries.length} termos em ${categories.length} categorias. ${Object.keys(references).length} imagens locais verificadas.`);

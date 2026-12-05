import { createHash } from 'node:crypto'
import { mkdir, writeFile } from 'node:fs/promises'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'
import { deflateSync } from 'node:zlib'

const root = fileURLToPath(new URL('../', import.meta.url))
const resources = 'src/main/resources/assets/vfxlab'

async function save(path, body) {
  const target = join(root, path)
  await mkdir(dirname(target), { recursive: true })
  await writeFile(target, body)
}
const json = (path, document) => save(path, JSON.stringify(document, null, 2) + '\n')
const uuid = (label) => createHash('sha256').update(`vfxlab:${label}`).digest('hex').slice(0, 32)
  .replace(/^(.{8})(.{4})(.{4})(.{4})(.{12})$/, '$1-$2-$3-$4-$5')

function crc32(data) {
  let crc = 0xffffffff
  for (const value of data) {
    crc ^= value
    for (let bit = 0; bit < 8; bit++) crc = (crc >>> 1) ^ ((crc & 1) ? 0xedb88320 : 0)
  }
  return (crc ^ 0xffffffff) >>> 0
}

function png(width, height, pixel) {
  const header = Buffer.alloc(13)
  header.writeUInt32BE(width, 0)
  header.writeUInt32BE(height, 4)
  header[8] = 8
  header[9] = 6
  const rows = Buffer.alloc((width * 4 + 1) * height)
  for (let y = 0; y < height; y++) {
    for (let x = 0; x < width; x++) rows.set(pixel(x, y), y * (width * 4 + 1) + 1 + x * 4)
  }
  const chunk = (name, bytes = Buffer.alloc(0)) => {
    const value = Buffer.concat([Buffer.from(name), bytes])
    const result = Buffer.alloc(value.length + 8)
    result.writeUInt32BE(bytes.length)
    value.copy(result, 4)
    result.writeUInt32BE(crc32(value), result.length - 4)
    return result
  }
  return Buffer.concat([Buffer.from('89504e470d0a1a0a', 'hex'), chunk('IHDR', header),
    chunk('IDAT', deflateSync(rows)), chunk('IEND')])
}

const box = (origin, size, uv) => ({ origin, size, uv })
const bone = (name, pivot, parent, cubes = []) => ({ name, pivot, ...(parent ? { parent } : {}), cubes })
const automaton = [
  bone('root', [0, 0, 0], '', [box([-5, 1, -4], [10, 3, 8], [0, 22])]),
  bone('carapace', [0, 12, 0], 'root', [box([-5, 5, -3], [10, 11, 6], [0, 0])]),
  bone('lens', [0, 12, -4], 'carapace', [box([-2, 10, -5], [4, 4, 2], [37, 21])]),
  bone('fin_l', [5, 12, 0], 'carapace', [box([5, 9, -2], [2, 7, 4], [37, 0])]),
  bone('fin_r', [-5, 12, 0], 'carapace', [box([-7, 9, -2], [2, 7, 4], [50, 0])])
]

function boxFaces({ uv: [u, v], size: [w, h, d] }) {
  return {
    north: [u + d, v + d, w, h], east: [u, v + d, d, h],
    south: [u + w + 2*d, v + d, w, h], west: [u + w + d, v + d, d, h],
    up: [u + d, v, w, d], down: [u + d + w, v, w, d]
  }
}

const atlas = new Map()
for (const b of automaton) for (const cube of b.cubes) {
  for (const [face, [u, v, w, h]] of Object.entries(boxFaces(cube))) {
    for (let y = 0; y < h; y++) for (let x = 0; x < w; x++) {
      const dark = ((x * 7 + y * 11 + (x ^ y) * 3) % 13) < 4
      const edge = x === 0 || y === 0 || x === w - 1 || y === h - 1
      const color = b.name === 'lens' ? (edge ? [35, 94, 102] : [172, 253, 220])
        : b.name.startsWith('fin') ? (edge ? [84, 60, 48] : dark ? [154, 110, 68] : [217, 167, 103])
        : edge ? [41, 62, 67] : dark ? [101, 132, 128] : face === 'up' ? [176, 203, 183] : [134, 165, 153]
      atlas.set((v + y) * 64 + u + x, { color: [...color, 255], glow: b.name === 'lens' && !edge })
    }
  }
}
const texture = png(64, 64, (x, y) => atlas.get(y * 64 + x)?.color ?? [0, 0, 0, 0])
const mask = png(64, 64, (x, y) => {
  const texel = atlas.get(y * 64 + x)
  return texel?.glow ? texel.color : [0, 0, 0, 0]
})
const light = png(8, 8, () => [255, 255, 255, 255])
const transparent = [0, 0, 0, 0]
// One engraved crystal panel. The same painted ridge defines its emissive mask.
const shellRows = [
  '.......K', '......LK', '.....LIKH', '....DLIKH',
  '...DDLIKKH', '..DDBLIKKH', '..DBBLIKKHH', '.DDBBLI.KHH',
  '.DBBLLI..KHH', 'DDBBLI...KKHH', 'DDBBLI.S..KKHH', 'DBBLLISSS.KKHH',
  'DBBLIISSS.KHH', '.DBBLI.S.KKHH', '.DBBLI..KKHH', '..DBBLI.KKHH',
  '..DBBLIKKHH', '...DDBLIKKH', '....DDBLKKH', '.....DBLKHH',
  '......DBLKH', '.......DLKH', '........LKH', '.........H',
]
const shellColors = {
  D: [63, 43, 101, 147], B: [108, 92, 157, 194], L: [169, 161, 217, 207],
  K: [131, 114, 190, 190], H: [76, 65, 119, 151], I: [216, 237, 251, 245], S: [241, 249, 255, 253],
}
const stormShell = png(16, 24, (x, y) => shellColors[shellRows[y][x]] ?? transparent)
const stormShellGlow = png(16, 24, (x, y) => {
  const ink = shellRows[y][x]
  if (ink === 'S') return [203, 222, 252, 223]
  if (ink === 'I' && (y < 9 || y >= 16)) return [153, 203, 251, 150]
  return transparent
})
function bladePixel(x, y) {
  const along = x + 31 - y
  const across = x + y - 31
  const width = Math.abs(across)
  if (along >= 20 && along <= 53 && width <= Math.min(4, 54 - along)) {
    if (width >= 4 || along === 53) return [89, 45, 36, 255]
    if (across <= -2) return [253, 190, 127, 255]
    if (across >= 2) return [169, 67, 42, 255]
    return (along % 9 <= 2 ? [238, 144, 82, 255] : [202, 103, 58, 255])
  }
  if (along >= 16 && along <= 20 && width <= 7) {
    if (width < 2 && along > 16 && along < 20) return [92, 234, 217, 255]
    return (width === 7 || along === 16) ? [78, 42, 42, 255] : [231, 144, 85, 255]
  }
  if (along >= 5 && along < 16 && width <= 2) {
    if (along < 8) return [184, 88, 60, 255]
    return along % 4 === 0 ? [118, 79, 56, 255] : [64, 43, 39, 255]
  }
  return transparent
}
const copperSword = png(32, 32, bladePixel)
const stormBlade = png(16, 16, (x, y) => {
  const [r, g, b, alpha] = bladePixel(x * 2 + 1, y * 2)
  if (g > r) return [252, 190, 106, alpha]
  return [Math.round(r * 0.56), Math.round(g * 0.65), Math.min(255, Math.round(b * 1.1 + r * 0.42)), alpha]
})

function flamePixel(x, row) {
  const frame = Math.floor(row / 32)
  const y = row % 32
  const blade = x + 31 - y
  const edge = 31 - x - y
  const lick = (Math.floor((blade + 2 * frame) / 2) % 7 + 7) % 7
  if (blade < 22 || blade > 58 || edge < 2) return transparent
  const tip = Math.min(13, Math.floor((blade - 15) / 2), Math.max(2, 60 - blade))
  const height = Math.min(tip, 4 + (lick <= 3 ? 3 * lick : 8 - lick))
  if (edge > height) {
    return edge === height + 2 && lick === 3 && blade >= 33 ? [255, 132, 42, 230] : transparent
  }
  if (edge <= 3 || edge < height - 5) return [255, 228, 127, 255]
  return edge < height ? [255, 147, 46, 255] : [245, 83, 32, 215]
}
const copperFlame = png(32, 192, flamePixel)
const stormFlame = png(16, 96, (x, y) => {
  const [r, g, b, alpha] = flamePixel(x * 2 + 1, y * 2)
  return [Math.round(b * 0.4 + 95), Math.min(255, g + 28), r, alpha]
})

const copperRibbon = png(64, 16, (x, y) => {
  const cut = (Math.floor(x / 2) * 7 + Math.floor(x / 11) * 5) % 9
  const borders = 2 + (cut < 3 ? 1 : 0)
  const dist = Math.min(y, 15 - y)
  if (dist === 0 && cut < 5) return [255, 255, 255, 0]
  const ribs = ((Math.floor(x / 3) + y * 2) % 11 === 0 && dist < 6) ? 0.74 : 1
  const alpha = Math.round(255 * Math.min(1, (1 + dist) / borders) * ribs)
  return [255, 255, 255, alpha]
})

const hudMetals = [
  { rim: [137, 117, 161, 255], face: [78, 62, 103, 255], accent: [86, 126, 138, 255] },
  { rim: [217, 179, 255, 255], face: [111, 76, 157, 255], accent: [201, 128, 230, 255] },
  { rim: [250, 210, 149, 255], face: [154, 107, 82, 255], accent: [255, 227, 181, 255] },
]
const stormHud = png(96, 96, (x, row) => {
  const y = row % 32
  const metal = hudMetals[Math.floor(row / 32)]
  const side = Math.min(x, 95 - x)
  const vertical = Math.min(y - 3, 29 - y)
  if (side < 4 || vertical < 0 || side + vertical < 8) return transparent
  if (side === 4 || vertical === 0 || side + vertical === 8) return [15, 12, 23, 255]
  if (y === 4 || side + vertical === 9 && x < 48) return metal.rim
  if (y === 28 || x === 90) return [36, 25, 49, 255]
  if ((x === 9 || x === 86) && y >= 13 && y <= 17) return metal.accent
  if (side <= 10 && vertical >= 5) return (y % 7 === 1 || side === 10) ? [50, 38, 65, 255] : metal.face
  if (y >= 24 && y <= 28 && x >= 17 && x <= 79) {
    return (y === 24 || x === 17 || x === 79) ? metal.face : [22, 16, 31, 255]
  }
  const nearest = Math.min(...[25, 48, 71].map(center => Math.abs(x - center)))
  const slotY = Math.abs(y - 13)
  if (nearest <= 7 && slotY <= 7 && nearest + slotY <= 12) {
    if (slotY === 7 || nearest === 7 || nearest + slotY === 12) return y < 13 ? metal.face : [27, 21, 36, 255]
    return (x + y) % 16 === 0 ? [34, 27, 44, 255] : [24, 19, 32, 255]
  }
  if (y < 6 || y > 26) return metal.face
  const fleck = (Math.floor(x / 3) * 17 + (y ^ x) * 5) % 29
  return fleck < 3 ? [64, 53, 79, 255] : [44, 35, 56, 255]
})

const hudGlyphs = [
  ['......hc.', '.....hcd.', '....hcd..', '...hcd...', '..hdWd...', '.hcd.....', '.cd......', 'd.....d..', '.........'],
  ['.hhh.....', '....hc...', '.....hcd.', '......hcd', '....Whhcd', '.....hcd.', '..hccd...', '.cdd.....', '.........'],
  ['...hc....', '...hcd...', '...hcd...', '...hcd...', '...hWd...', '...hcd...', '..hhcdd..', '.cd.d.dd.', 'd...d...d'],
]
const glyphIdle = { h: [137, 124, 160, 255], c: [94, 80, 115, 255], W: [164, 148, 182, 255], d: [63, 51, 79, 255] }
const glyphHit = [
  { h: [182, 255, 253, 255], c: [75, 204, 235, 255], d: [40, 108, 151, 255] },
  { h: [193, 255, 217, 255], c: [79, 212, 160, 255], d: [49, 124, 103, 255] },
  { h: [233, 203, 255, 255], c: [181, 126, 243, 255], d: [95, 64, 160, 255] },
]
const glyphMiss = ['.........', '.h.....h.', '..c...c..', '...h.c...', '....W....', '...c.h...', '..c...c..', '.d.....d.', '.........']
const missPalette = { h: [225, 170, 140, 255], c: [175, 109, 98, 255], W: [242, 181, 161, 255], d: [119, 70, 76, 255] }
const glyphs = png(27, 27, (x, y) => {
  const action = Math.floor(y / 9)
  const ink = (x >= 18 ? glyphMiss : hudGlyphs[action])[y % 9][x % 9]
  if (x < 9) return glyphIdle[ink] ?? transparent
  if (x < 18) return ink === 'W' ? [243, 255, 255, 255] : glyphHit[action][ink] ?? transparent
  return missPalette[ink] ?? transparent
})

const hudProgress = png(61, 9, (x, y) => {
  const metal = hudMetals[Math.floor(y / 3)]
  const row = y % 3
  if (x % 10 === 9) return row === 1 ? metal.face : [35, 24, 44, 255]
  return row === 0 ? metal.rim : row === 1 ? metal.accent : metal.face
})

const hudPulse = png(45, 15, (x, y) => {
  const frame = Math.floor(x / 15)
  const dx = Math.abs(x % 15 - 7)
  const dy = Math.abs(y - 7)
  const edge = 5 + (frame === 0 ? 0 : 1)
  if (dx + dy !== edge + 3 || Math.max(dx, dy) > edge) return transparent
  return [202, 241, 250, [230, 179, 100][frame]]
})

const stormOrb = png(32, 32, (x, y) => {
  const cx = x - 15.5, cy = y - 15.5
  const edge = Math.max(Math.abs(cx), Math.abs(cy)) + 0.39 * Math.min(Math.abs(cx), Math.abs(cy))
  if (edge >= 11.55) {
    return edge < 13.2 && (x + y * 7) % 17 < 2 ? [180, 140, 235, 135] : transparent
  }
  const light = Math.abs(cx + 1.5) + Math.abs(cy + 1.75)
  if (light < 3.6 || (light < 6 && (Math.abs(cx + 1.5) < 0.65 || Math.abs(cy + 1.75) < 0.65))) {
    return [246, 248, 255, 255]
  }
  if (edge < 5.95) return [194, 177, 250, 255]
  if (edge < 8.75) return [148, 104, 212, 250]
  if (edge < 10.6) return [96, 61, 157, 203]
  return [58, 37, 99, 138]
})

const stormShard = [
  '................', '................', '........h.......', '.......hhc......',
  '......hccc......', '.....hcccd......', '.....hccdd......', '....hccdd.......',
  '....hcdd........', '...hcdd.........', '...hcd..........', '....d...........',
  '................', '................', '................', '................'
]
const stormShardSprite = png(16, 16, (x, y) => ({
  h: [214, 200, 252, 255], c: [147, 105, 218, 240], d: [74, 52, 138, 213]
})[stormShard[y][x]] ?? transparent)

// Each cell follows the same UV in the painted and bloom atlases.
const focusPalette = {
  obsidian: [42, 27, 73, 241], violet: [89, 56, 148, 237], amethyst: [153, 103, 210, 247],
  lilac: [201, 165, 237, 255], ice: [203, 241, 245, 255], ivory: [254, 241, 213, 255],
  copper: [233, 158, 106, 252], pink: [224, 142, 173, 243]
}

function focusVein(x, y, mask) {
  const cell = Math.floor(x / 4)
  const spine = [11, 10, 10, 9, 10, 12, 12, 11, 9, 8, 8, 9, 10, 10, 9, 7, 7, 8, 10, 11, 11, 9, 8, 8][cell]
  const d = y - spine
  const edge = [2, 3, 4, 4, 5, 3, 3, 4, 6, 5, 5, 4, 3, 5, 4, 3, 4, 5, 6, 5, 4, 3, 3, 2][cell]
  const bright = d === 0 || (d === -1 && x % 12 > 6) || (d === 1 && cell % 4 === 0)
  if (mask) return bright && x % 16 > 3 ? [205, 172, 246, 201] : transparent
  if (bright) return focusPalette[cell % 6 >= 4 ? 'ivory' : 'ice']
  if (Math.abs(d) < edge) {
    if (d < -1 && x % 11 >= 7 && (x + y) % 4 !== 1) return focusPalette[cell % 3 === 1 ? 'pink' : 'lilac']
    if (d > 1 && cell % 7 >= 3) return focusPalette[d > edge - 2 ? 'obsidian' : 'amethyst']
    return focusPalette[d < 0 ? 'amethyst' : 'violet']
  }
  if ((d === -edge - 2 && cell % 5 === 1 && x % 4 >= 2) ||
      (d === edge + 1 && x % 13 >= 11)) return focusPalette[cell % 3 === 0 ? 'copper' : 'amethyst']
  return transparent
}

const focusVeins = png(96, 20, (x, y) => focusVein(x, y, false))
const focusEmbers = png(96, 20, (x, y) => focusVein(x, y, true))

function focusCrystal(x, y, mask) {
  const stage = Math.floor(x / 32)
  const dx = x % 32 - 15
  const dy = y - 16
  const edge = Math.max(Math.abs(dx), Math.abs(dy)) + 0.48 * Math.min(Math.abs(dx), Math.abs(dy))
  const rim = [11.4, 12.7, 9.0][stage]
  const fault = Math.floor(dx * 0.55) + (dx >= 1 && dx <= 5 ? -2 : 1)
  const fork = -Math.floor(dx * 0.74) - 1
  const axis = Math.abs(dx) + Math.abs(dy)
  const spark = axis < [2, 4, 5][stage]
    || (edge < rim - 1 && Math.abs(dy - fault) < (stage === 0 ? 1 : 2) && dx < 8)
    || (stage > 0 && edge < rim - 2 && dy === fork && dx < 5)
  if (mask) return spark ? [221, 194, 250, stage === 2 ? 240 : 162] : transparent
  if (spark) return focusPalette[dx > 0 && stage > 0 ? 'ivory' : 'ice']
  if (edge >= rim) {
    const chip = stage === 2 && Math.abs(dx) < 13 && dy === -Math.floor(dx / 2)
      || stage === 1 && edge < rim + 2.5 && (dx * 7 + dy * 11 + 96) % 13 === 0
    return chip ? focusPalette[dx > 0 ? 'copper' : 'lilac'] : transparent
  }
  if (edge >= rim - 1.2) return focusPalette[dy < -2 && dx < 5 ? 'amethyst' : 'obsidian']
  if (dy <= fault - 1 && dy < fork + 2) return focusPalette[edge > rim - 4.2 ? 'lilac' : 'amethyst']
  if (dx > 3 && dy < fault + 1) return focusPalette[stage > 0 ? 'copper' : 'violet']
  if (dy === fault + 1 || (stage > 0 && dy === fork + 1)) return focusPalette[dx > 1 ? 'pink' : 'lilac']
  return focusPalette[dy > 3 && dx < 4 ? 'obsidian' : 'violet']
}

const focusCore = png(96, 32, (x, y) => focusCrystal(x, y, false))
const focusGlow = png(96, 32, (x, y) => focusCrystal(x, y, true))

const stormSeal = png(128, 128, (x, y) => {
  const dx = x - 63.5, dy = y - 63.5
  const r = Math.hypot(dx, dy)
  const t = (Math.atan2(dy, dx) + Math.PI) / (Math.PI / 4)
  const sector = Math.floor(t)
  const u = t - sector
  if (r > 58 || r < 39) return transparent
  if (r > 55 && r < 57 && u > 0.045 && u < 0.91) return [174, 135, 231, 206]
  if (r > 50 && r < 51.3 && u > 0.15 && u < 0.83) return [111, 83, 174, 196]
  const cross = Math.abs(u - 0.49)
  if (r < 54 && cross < 0.043) return [216, 176, 139, 229]
  if (r >= 44 && r <= 45.4 && cross < 0.15) return [130, 202, 190, 213]
  if (r >= 48 && r <= 49.5 && Math.abs(cross - 0.22) < 0.075) return [131, 97, 205, 185]
  if (r <= 41 && cross < 0.07 && sector % 2 === 0) return [202, 182, 245, 176]
  return transparent
})

const descentWake = png(64, 16, (x, y) => {
  const vein = Math.floor(x / 3) % 9
  if (y === 0) return [209, 242, 255, 219]
  if (y === 1) return [180, 203, 253, 248]
  if (y === 2) return [146, 139, 231, 224]
  if (y <= 4 && vein !== 7) return [126, 93, 200, 178]
  if (y <= 7 && (y - 5) <= (vein % 4) && vein < 5) return [98, 65, 154, 111]
  if (y < 12 && (x + y * 5) % 29 === 0) return [151, 213, 236, 138]
  return transparent
})

// Neutral contrast values are tinted by the skill. Empty cells preserve the stepped silhouette.
const combatSpritePalette = {
  h: [255, 251, 239, 255], m: [221, 211, 198, 250],
  f: [158, 149, 141, 238], s: [97, 87, 88, 222],
  e: [140, 129, 125, 147]
}
const combatSprites = [
  [
    '................', '................', '........h.......', '.......hm.......',
    '.......hmf......', '......hmmf......', '......hmsf......', '.....hmmse......',
    '.....mmssf......', '.....mfssf......', '.....fssf.......', '......sse.......',
    '......e.........', '................', '................', '................'
  ],
  [
    '................', '................', '................', '.........h......',
    '........hhf.....', '.......hmfs.....', '......hmffs.....', '.....hmffse.....',
    '....hmmfsse.....', '....mffssf......', '.....fssf.......', '.....e..........',
    '................', '................', '................', '................'
  ],
  [
    '................', '................', '........h.......', '........m.......',
    '.......hmf......', '.......hmf......', '......hmmf......', '....hhhhhms.....',
    '..emmmmmmmmfse..', '.....efmfse.....', '.......mse......', '.......fe.......',
    '........e.......', '................', '................', '................'
  ]
]
if (combatSprites.some(sprite => sprite.length !== 16 || sprite.some(row => row.length !== 16))) {
  throw new Error('Cada partícula do atlas deve ter 16 × 16 texels.')
}
const combatParticles = png(48, 16, (x, y) => combatSpritePalette[combatSprites[Math.floor(x / 16)][y][x % 16]]
  ?? transparent)

const impactEdge = png(64, 64, (x, y) => {
  const edge = Math.min(x, y, 63 - x, 63 - y);
  if (edge >= 10) return transparent;
  const breakup = ((Math.floor(x / 3) * 3 + Math.floor(y / 3) * 7) % 11) / 11;
  const rim = Math.max(0, 1 - (edge + 0.95 * breakup) / 10);
  return [241, 228, 255, Math.round(238 * rim * rim)];
})
const eclipseVeil = png(64, 32, (x, y) => {
  const u = x / 64 * Math.PI * 2
  const v = y / 31
  const crest = 0.48 + 0.10 * Math.sin(u) + 0.035 * Math.sin(u * 3 + 0.6)
  const envelope = Math.sin(v * Math.PI) ** 2
  const ribs = 0.49 + 0.22 * Math.sin(u * 4 + v * 5) + 0.13 * Math.sin(u * 7 - v * 2)
  const bright = Math.exp(-((v - crest) ** 2) / 0.015)
  return [207, 249, 255, Math.round(255 * envelope * bright * ribs)]
})
// Decimal keys keep their insertion order in JavaScript even at whole-second marks.
// PAL consumes those JSON entries as the authored keyframe sequence.
const key = (...frames) => Object.fromEntries(frames.map(([time, x, y, z]) => [
  Number.isInteger(time) ? `${time}.0` : String(time), [x, y, z]
]))
const ticks = (...frames) => Object.fromEntries(frames.map(([tick, ...xyz]) => [(tick / 20).toFixed(2), xyz]))
const stormPose = {
  loop: false, animation_length: 4.95, bones: {
    body: {
      position: ticks([0,0,0,0],[9,-0.75,-2,0.6],[14,1,-1,-1.6],[23,0.8,-1.3,0.7],
        [28,-0.8,-1,-1.7],[34,0.3,-0.5,0.5],[40,0,-3,-2],[46,0,-2.2,-0.5],[54,0,-2.7,0.8],
        [56,-0.35,-2.5,1.15],[57,-0.40,-2.3,0.6],[58,0.36,-1.8,-0.8],[60,0.66,-2.15,-1.1],
        [64,0.55,-1.30,-0.80],[72,0.20,-0.7,-0.30],[81,0,0,0],[99,0,0,0]),
      rotation: ticks([0,0,0,0],[9,8,-35,-7],[12,5,-19,-7],[14,-4,42,12],[19,3,21,8],
        [24,5,33,8],[28,5,-43,-10],[33,2,-21,-5],[37,-12,-12,3],[40,21,8,2],
        [43,17,4,1],[49,4,-14,4],[54,10,-16,2],[56,4,-26,-4],[57,0,-23,-5],
        [58,7,9,5],[60,14,20,9],[64,8,14,6],[71,3,5,2],[81,0,0,0],[99,0,0,0])
    },
    head: { rotation: ticks([0,0,0,0],[9,-3,21,3],[14,7,-28,-6],[24,-1,-18,-3],
      [28,1,28,6],[37,1,8,-1],[40,-16,-6,-1],[54,-8,10,0],[57,-5,16,2],
      [58,-8,-7,-3],[61,-22,-15,-4],[66,-16,-9,-4],[74,-4,-2,-1],[81,0,0,0],[99,0,0,0]) },
    right_arm: {
      position: ticks([0,0,0,0],[53,0,0,0],[56,-0.15,0.1,0.10],[59,0.6,-0.9,-0.45],
        [63,0.5,-0.6,-0.25],[72,0.18,-0.25,0],[81,0,0,0],[99,0,0,0]),
      rotation: ticks([0,0,0,0],[5,-33,4,20],[9,-72,28,55],[12,-78,14,49],
        [14,-79,-47,-27],[18,-68,-58,-31],[24,-82,-49,-33],[26,-88,-30,-24],[28,-72,33,49],
        [32,-59,24,49],[35,-151,14,26],[37,-165,6,13],[38,-138,2,13],[39,-101,-8,14],
        [40,-64,-12,21],[42,-58,-14,25],[44,-66,-19,25],[47,-89,-20,24],[54,-93,-26,30],
        [56,-114,-17,29],[57,-110,-6,23],[58,-82,13,31],[59,-66,26,42],[60,-61,31,48],
        [63,-69,24,44],[68,-63,10,35],[73,-44,1,23],[81,-14,0,7],[99,0,0,0])
    },
    left_arm: {
      position: ticks([0,0,0,0],[53,0,0,0],[57,0,0,0],[59,-0.55,-0.75,0.3],
        [66,-0.30,-0.50,0.2],[77,0,0,0],[99,0,0,0]),
      rotation: ticks([0,0,0,0],[9,-45,11,-15],[14,-21,-12,-28],[24,-54,-18,-22],
        [28,-18,7,-32],[37,-50,-11,-31],[42,-48,12,-19],[47,-85,22,-24],[54,-92,28,-28],
        [56,-72,23,-22],[57,-49,12,-17],[58,-32,1,-15],[60,-22,-10,-24],[64,-26,-8,-27],
        [70,-31,-2,-22],[81,-11,0,-8],[99,0,0,0])
    },
    right_leg: { position: ticks([0,0,0,0],[8,-.5,0,1.25],[14,-.85,0,-.95],[24,-.85,0,-.5],
      [32,-.65,0,1.3],[40,-.85,0,-1.4],[47,-1,0,-1.55],[56,-1,0,-1.55],[60,-1.4,0,-1.9],
      [69,-1.4,0,-1.9],[79,-.35,0,-.35],[99,0,0,0]),
      rotation: ticks([0,0,0,0],[9,-17,-9,7],[14,-30,14,11],[24,-11,12,10],[28,14,-9,5],
      [37,-8,-6,5],[42,-32,6,10],[54,-23,-4,8],[57,-18,-4,8],[60,-29,7,13],
      [65,-20,8,10],[76,-5,3,4],[99,0,0,0]) },
    left_leg: { position: ticks([0,0,0,0],[8,.5,0,-.5],[14,.65,0,1],[24,.65,0,1.2],
      [32,.8,0,-1],[40,.85,0,1],[48,1,0,.9],[56,1,.20,.9],[58,1.15,.55,1.7],[60,1.2,0,1.6],
      [70,1.2,0,1.6],[79,.3,0,.4],[99,0,0,0]),
      rotation: ticks([0,0,0,0],[9,17,12,-9],[14,12,-13,-7],[24,6,-11,-11],[28,-26,-12,-10],
      [37,11,2,-6],[42,13,-5,-10],[54,10,4,-8],[57,17,1,-8],[60,13,-9,-10],
      [65,8,-7,-7],[76,2,-2,-2],[99,0,0,0]) }
  }
}
const rigClips = {
  'animation.automaton.idle': {
    loop: true, animation_length: 2.4, bones: {
      carapace: { position: key([0,0,0,0],[1.2,0,0.48,0],[2.4,0,0,0]) },
      fin_l: { rotation: key([0,0,0,0],[1.2,0,0,-9],[2.4,0,0,0]) },
      fin_r: { rotation: key([0,0,0,0],[1.2,0,0,9],[2.4,0,0,0]) }
    }
  },
  'animation.automaton.activate': {
    loop: false, animation_length: 1.4, bones: {
      carapace: {
        position: key([0,0,0,0],[0.25,0,-0.5,0],[0.45,0,2.5,0],[0.85,0,1.4,0],[1.4,0,0,0]),
        rotation: key([0,0,0,0],[0.25,0,-10,0],[0.45,-12,0,0],[0.85,0,10,0],[1.4,0,0,0])
      },
      lens: { scale: key([0,1,1,1],[0.45,1.25,1.25,1.1],[0.85,1.1,1.1,1],[1.4,1,1,1]) },
      fin_l: { rotation: key([0,0,0,0],[0.25,0,0,10],[0.45,0,0,-75],[0.85,0,0,-32],[1.4,0,0,0]) },
      fin_r: { rotation: key([0,0,0,0],[0.25,0,0,-10],[0.45,0,0,75],[0.85,0,0,32],[1.4,0,0,0]) }
    }
  }
}

const playerClips = {
  storm_combo: stormPose,
  pulse: {
    loop: false, animation_length: 1, bones: {
      body: { rotation: key([0,0,0,0],[0.25,0,-24,0],[0.4,0,22,0],[0.66,0,10,0],[1,0,0,0]) },
      right_arm: { rotation: key([0,0,0,0],[0.25,-38,18,58],[0.4,-84,-42,-12],[0.66,-35,-28,-12],[1,0,0,0]) },
      left_arm: { rotation: key([0,0,0,0],[0.25,-25,-13,-12],[0.4,-33,10,18],[1,0,0,0]) }
    }
  },
  field: {
    loop: false, animation_length: 1.35, bones: {
      right_arm: { rotation: key([0,0,0,0],[0.15,-38,0,21],[0.3,-95,0,18],[0.6,-80,-18,15],[1.35,0,0,0]) },
      left_arm: { rotation: key([0,0,0,0],[0.15,-38,0,-21],[0.3,-75,0,-20],[0.6,-45,10,-14],[1.35,0,0,0]) }
    }
  },
  copper_charge: {
    loop: false, animation_length: 0.65, bones: {
      body: { rotation: key([0,0,0,0],[0.28,5,-21,-3],[0.65,4,-32,-7]) },
      right_arm: { rotation: key([0,0,0,0],[0.28,-45,6,49],[0.65,-75,18,64]) },
      left_arm: { rotation: key([0,0,0,0],[0.6,-21,-12,-13]) }
    }
  },
  copper_sweep: {
    loop: false, animation_length: 0.7, bones: {
      body: { rotation: key([0,4,-29,-7],[0.15,-9,40,9],[0.43,-3,29,4],[0.7,3,11,0]) },
      right_arm: { rotation: key([0,-75,18,64],[0.15,-80,-70,-28],[0.42,-44,-49,-16],[0.7,-48,-32,5]) },
      left_arm: { rotation: key([0,-21,-12,-13],[0.15,-25,31,18],[0.7,-14,9,0]) }
    }
  },
  copper_return: {
    loop: false, animation_length: 0.68, bones: {
      body: { rotation: key([0,3,11,0],[0.13,-14,-35,-10],[0.32,-5,-22,-6],[0.68,0,0,0]) },
      right_arm: { rotation: key([0,-48,-32,5],[0.14,-115,31,57],[0.37,-54,18,29],[0.68,0,0,0]) },
      left_arm: { rotation: key([0,-14,9,0],[0.15,-30,14,-15],[0.68,0,0,0]) }
    }
  },
  eclipse: {
    loop: false, animation_length: 7.2, bones: {
      body: { rotation: key([0,0,0,0],[0.55,13,0,0],[1.1,-12,-18,0],[2.1,-6,18,0],[3.6,-3,10,0],[5.25,0,0,0],[7.2,0,0,0]) },
      head: { rotation: key([0,0,0,0],[0.55,12,0,0],[1.1,-14,-7,0],[2.1,-23,0,0],[4.1,-14,0,0],[5.25,0,0,0],[7.2,0,0,0]) },
      right_arm: { rotation: key([0,0,0,0],[0.55,-24,12,40],[1.1,-132,-18,24],[2.1,-76,-16,42],[3.6,-54,-8,25],[5.25,0,0,0],[7.2,0,0,0]) },
      left_arm: { rotation: key([0,0,0,0],[0.55,-24,-12,-40],[1.1,-132,18,-24],[2.1,-103,26,-38],[3.6,-48,8,-32],[5.25,0,0,0],[7.2,0,0,0]) }
    }
  }
}
const humanoid = [
  bone('body', [0, 12, 0], '', [box([-4, 12, -2], [8, 12, 4], [0, 16])]),
  bone('head', [0, 24, 0], 'body', [box([-4, 24, -4], [8, 8, 8], [0, 0])]),
  bone('right_arm', [5, 22, 0], 'body', [box([4, 12, -2], [4, 12, 4], [24, 16])]),
  bone('left_arm', [-5, 22, 0], 'body', [box([-8, 12, -2], [4, 12, 4], [40, 16])]),
  bone('right_leg', [2, 12, 0], '', [box([0, 0, -2], [4, 12, 4], [0, 32])]),
  bone('left_leg', [-2, 12, 0], '', [box([-4, 0, -2], [4, 12, 4], [16, 32])])
]

function blockbench(name, bones, clips, embedded) {
  const groups = []
  const elements = []
  const nodes = new Map()
  const textures = (embedded ?? []).map(([file, image], i) => ({
    name: file, id: String(i), uuid: uuid(name + ':' + file),
    width: 64, height: 64, uv_width: 64, uv_height: 64, mode: 'bitmap', saved: true,
    source: 'data:image/png;base64,' + image.toString('base64')
  }))
  for (const [index, b] of bones.entries()) {
    const groupId = uuid(name + b.name)
    const editorPivot = [-b.pivot[0], b.pivot[1], b.pivot[2]]
    const group = { uuid: groupId, name: b.name, origin: editorPivot, rotation: [0,0,0],
      children: [], export: true, visibility: true, isOpen: true, locked: false, autouv: 0, color: index % 8 }
    const node = { uuid: groupId, isOpen: true, children: [] }
    groups.push(group)
    nodes.set(b.name, node)
    for (const [i, cube] of b.cubes.entries()) {
      const id = uuid(name + b.name + i)
      const faces = Object.fromEntries(Object.entries(boxFaces(cube)).map(([face, [u,v,w,h]]) => [
        face, { uv: [u,v,u+w,v+h], texture: embedded ? 0 : null }
      ]))
      const from = [-cube.origin[0] - cube.size[0], cube.origin[1], cube.origin[2]]
      elements.push({ uuid: id, name: b.name + '_' + i, type: 'cube',
        from, to: from.map((v, axis) => v + cube.size[axis]), origin: editorPivot,
        rotation: [0,0,0], box_uv: true, uv_offset: cube.uv, autouv: 0, color: index % 8,
        export: true, visibility: true, locked: false, faces })
      node.children.push(id)
    }
  }
  for (const b of bones) if (b.parent) nodes.get(b.parent).children.push(nodes.get(b.name))
  const animations = Object.entries(clips).map(([clip, spec]) => ({
    uuid: uuid(name + clip), name: clip, loop: spec.loop ? 'loop' : 'once',
    override: false, length: spec.animation_length, snapping: 20,
    animators: Object.fromEntries(Object.entries(spec.bones).map(([b, track]) => [
      uuid(name + b), { name: b, type: 'bone',
        keyframes: Object.entries(track).flatMap(([channel, frames]) => Object.entries(frames).map(([time, [x,y,z]]) => ({
          uuid: uuid([name, clip, b, channel, time].join(':')), channel, time: Number(time),
          data_points: [{ x: String(channel === 'scale' ? x : -x), y: String(channel === 'rotation' ? -y : y),
            z: String(z) }], interpolation: 'linear'
        })))
      }
    ]))
  }))
  return { meta: { format_version: '5.0', model_format: 'geckolib_model', box_uv: true },
    name, model_identifier: 'vfxlab.' + name, geckolib_modid: 'vfxlab', geckolib_model_type: 'Entity',
    resolution: { width: 64, height: 64 }, elements,
    groups, outliner: bones.filter((b) => !b.parent).map((b) => nodes.get(b.name)), textures, animations }
}

await Promise.all([
  save(`${resources}/textures/entity/automaton.png`, texture),
  save(`${resources}/textures/entity/automaton_glowmask.png`, mask),
  save(`${resources}/textures/fx/light.png`, light),
  save(`${resources}/textures/fx/eclipse_veil.png`, eclipseVeil),
  save(`${resources}/textures/fx/copper_ribbon.png`, copperRibbon),
  save(`${resources}/textures/item/copper_blade.png`, copperSword),
  save(`${resources}/textures/item/copper_flame.png`, copperFlame),
  save(`${resources}/textures/item/storm_blade.png`, stormBlade),
  save(`${resources}/textures/item/storm_flame.png`, stormFlame),
  save(`${resources}/textures/hud/storm_panel_pixels.png`, stormHud),
  save(`${resources}/textures/hud/storm_marks.png`, glyphs),
  save(`${resources}/textures/hud/storm_progress.png`, hudProgress),
  save(`${resources}/textures/hud/storm_slot_pulse.png`, hudPulse),
  save(`${resources}/textures/fx/storm_orb.png`, stormOrb),
  save(`${resources}/textures/fx/storm_shard.png`, stormShardSprite),
  save(`${resources}/textures/fx/storm_shell.png`, stormShell),
  save(`${resources}/textures/fx/storm_shell_glow.png`, stormShellGlow),
  save(`${resources}/textures/fx/storm_seal_pixels.png`, stormSeal),
  save(`${resources}/textures/fx/storm_focus_veins.png`, focusVeins),
  save(`${resources}/textures/fx/storm_focus_embers.png`, focusEmbers),
  save(`${resources}/textures/fx/storm_focus_core.png`, focusCore),
  save(`${resources}/textures/fx/storm_focus_core_glow.png`, focusGlow),
  save(`${resources}/textures/fx/storm_descent_wake.png`, descentWake),
  save(`${resources}/textures/fx/combat_particles.png`, combatParticles),
  save(`${resources}/textures/hud/impact_edge.png`, impactEdge),
  json(`${resources}/textures/item/copper_flame.png.mcmeta`, {
    animation: { width: 32, height: 32, frametime: 2, frames: [0, 1, 2, 3, 4, 5] }
  }),
  json(`${resources}/models/item/copper_flame.json`, {
    parent: 'minecraft:item/handheld',
    loader: 'neoforge:item_layers',
    textures: { layer0: 'vfxlab:item/copper_blade', layer1: 'vfxlab:item/copper_flame' },
    render_types: { 'minecraft:cutout': [0], 'vfxlab:copper_unlit': [1] },
    neoforge_data: { layers: { '1': { block_light: 15, sky_light: 15, ambient_occlusion: false } } },
    overrides: [{ predicate: { 'vfxlab:quenched': 1 }, model: 'vfxlab:item/copper_blade' }]
  }),
  json(`${resources}/models/item/copper_blade.json`, {
    parent: 'minecraft:item/handheld',
    textures: { layer0: 'vfxlab:item/copper_blade' }
  }),
  json(`${resources}/textures/item/storm_flame.png.mcmeta`, {
    animation: { width: 16, height: 16, frametime: 2, frames: [0, 1, 2, 3, 4, 5] }
  }),
  json(`${resources}/models/item/storm_heart.json`, {
    parent: 'minecraft:item/handheld',
    loader: 'neoforge:item_layers',
    textures: { layer0: 'vfxlab:item/storm_blade', layer1: 'vfxlab:item/storm_flame' },
    render_types: { 'minecraft:cutout': [0], 'vfxlab:copper_unlit': [1] },
    neoforge_data: { layers: { '1': { block_light: 15, sky_light: 15, ambient_occlusion: false } } },
    overrides: [{ predicate: { 'vfxlab:quenched': 1 }, model: 'vfxlab:item/storm_blade' }]
  }),
  json(`${resources}/models/item/storm_blade.json`, {
    parent: 'minecraft:item/handheld', textures: { layer0: 'vfxlab:item/storm_blade' }
  }),
  json(`${resources}/geo/automaton.geo.json`, { format_version: '1.12.0', 'minecraft:geometry': [{
    description: { identifier: 'geometry.vfxlab.automaton', texture_width: 64, texture_height: 64,
      visible_bounds_width: 2.5, visible_bounds_height: 2.5, visible_bounds_offset: [0, 0.8, 0] },
    bones: automaton
  }] }),
  json(`${resources}/animations/automaton.animation.json`, { format_version: '1.8.0', animations: rigClips }),
  json(`${resources}/player_animations/abilities.json`, { format_version: '1.8.0', animations: playerClips }),
  json(`${resources}/particles/moss_spore.json`, { textures: ['vfxlab:moss_spore'] }),
  json(`${resources}/lang/pt_br.json`, {
    'item.vfxlab.copper_flame': 'Espada da Forja de Cobre',
    'item.vfxlab.storm_heart': 'Coração da Tempestade',
    'entity.vfxlab.automaton': 'Autômato de Quartzo',
    'commands.vfxlab.automaton': 'Autômato criado. Execute vfxlab automaton como ele para ativá-lo.'
  }),
  json(`${resources}/lang/en_us.json`, {
    'item.vfxlab.copper_flame': 'Copperforge Sword',
    'item.vfxlab.storm_heart': 'Stormheart',
    'entity.vfxlab.automaton': 'Quartz Automaton',
    'commands.vfxlab.automaton': 'Automaton spawned. Run vfxlab automaton as it to activate it.'
  }),
  json('art/automaton.bbmodel', blockbench('automaton', automaton, rigClips,
    [['automaton.png', texture], ['automaton_glowmask.png', mask]])),
  json('art/player_poses.bbmodel', blockbench('player_poses', humanoid, playerClips, null))
])

import { createHash } from 'node:crypto'
import { mkdir, readFile, writeFile } from 'node:fs/promises'
import { basename, join } from 'node:path'
import { inflateRawSync } from 'node:zlib'
import { fileURLToPath } from 'node:url'

const [spPath, shinePath] = process.argv.slice(2)
if (!spPath || !shinePath) {
  throw new Error('Uso: node audit/inventory.mjs <spmovesets.jar> <shine.jar>')
}

const leaf = (name) => name.split('/').at(-1)
const words = (name) => name
  .replace(/([a-z0-9])([A-Z])/g, '$1 $2')
  .toLowerCase().split(/[^a-z0-9]+/).filter(Boolean)
const compact = (name) => words(name).join('')
const unique = (items) => [...new Set(items)]

async function openJar(path) {
  const data = await readFile(path)
  const entries = new Map()
  let eocd = data.length - 22
  const limit = Math.max(0, data.length - 65_557)
  while (eocd >= limit && data.readUInt32LE(eocd) !== 0x06054b50) eocd--
  if (eocd < limit) throw new Error(`ZIP inválido: ${path}`)
  let offset = data.readUInt32LE(eocd + 16)
  const entryCount = data.readUInt16LE(eocd + 10)
  for (let i = 0; i < entryCount; i++) {
    if (data.readUInt32LE(offset) !== 0x02014b50) throw new Error('Diretório ZIP inválido')
    const length = data.readUInt16LE(offset + 28)
    const name = data.toString('utf8', offset + 46, offset + 46 + length)
    if (!name.endsWith('/')) {
      entries.set(name, {
        method: data.readUInt16LE(offset + 10),
        packed: data.readUInt32LE(offset + 20),
        size: data.readUInt32LE(offset + 24),
        local: data.readUInt32LE(offset + 42)
      })
    }
    offset += 46 + length + data.readUInt16LE(offset + 30) + data.readUInt16LE(offset + 32)
  }
  const read = (name) => {
    const { local, packed, size, method } = entries.get(name)
    const start = local + 30 + data.readUInt16LE(local + 26) + data.readUInt16LE(local + 28)
    const compressed = data.subarray(start, start + packed)
    const value = method === 0 ? compressed : method === 8 ? inflateRawSync(compressed) : null
    if (!value || value.length !== size) throw new Error(`Entrada inválida: ${name}`)
    return value
  }
  return { file: basename(path), sha256: createHash('sha256').update(data).digest('hex'), entries, read }
}

function readClass(data) {
  if (data.readUInt32BE(0) !== 0xcafebabe) throw new Error('Classe inválida')
  const pool = []
  const size = data.readUInt16BE(8)
  let pos = 10
  const u2 = () => { const v = data.readUInt16BE(pos); pos += 2; return v }
  for (let i = 1; i < size; i++) {
    const tag = data[pos++]
    if (tag === 1) {
      const length = u2()
      pool[i] = [tag, data.toString('utf8', pos, pos + length)]
      pos += length
    } else if ([7, 8, 16, 19, 20].includes(tag)) {
      pool[i] = [tag, u2()]
    } else if ([9, 10, 11, 12, 17, 18].includes(tag)) {
      pool[i] = [tag, u2(), u2()]
    } else if (tag === 15) {
      pool[i] = [tag, data[pos++], u2()]
    } else if (tag === 5 || tag === 6) {
      pos += 8
      i++
    } else if (tag === 3 || tag === 4) {
      pos += 4
    } else {
      throw new Error(`Constante desconhecida: ${tag}`)
    }
  }
  const utf8 = (id) => pool[id]?.[1]
  const className = (id) => utf8(utf8(id))
  u2()
  const name = className(u2())
  u2()
  const interfaces = u2()
  pos += interfaces * 2
  const members = (count) => {
    const result = []
    for (let i = 0; i < count; i++) {
      u2()
      result.push(utf8(u2()))
      u2()
      const attributes = u2()
      for (let j = 0; j < attributes; j++) {
        u2()
        pos += 4 + data.readUInt32BE(pos)
      }
    }
    return result
  }
  const fields = members(u2())
  const methods = members(u2())
  const refs = []
  const types = new Set()
  const literals = []
  for (const entry of pool) {
    if (!entry) continue
    const [tag, index, detail] = entry
    if (tag === 7) types.add(utf8(index))
    if (tag === 8) literals.push(utf8(index))
    if (tag >= 9 && tag <= 11) {
      refs.push({ owner: className(index), name: utf8(utf8(detail)), field: tag === 9 })
    }
  }
  return { name, fields, methods, refs, types: [...types], literals: unique(literals) }
}

function index(jar) {
  const classes = new Map()
  const json = new Map()
  const textures = []
  const shaders = []
  const counts = {}
  for (const [path, entry] of jar.entries) {
    const extension = path.split('.').at(-1)
    counts[extension] = (counts[extension] ?? 0) + 1
    if (extension === 'class') {
      const info = readClass(jar.read(path))
      classes.set(info.name, info)
    }
    if (['json', 'mcmeta'].includes(extension)) {
      json.set(path, JSON.parse(jar.read(path).toString('utf8').replace(/^\uFEFF/, '')))
    }
    if (extension === 'png') {
      const bytes = jar.read(path)
      if (bytes.readUInt32BE() !== 0x89504e47) throw new Error(`PNG inválido: ${path}`)
      textures.push({
        path, width: bytes.readUInt32BE(16), height: bytes.readUInt32BE(20),
        bitDepth: bytes[24], colorType: bytes[25], packedBytes: entry.packed
      })
    }
    if (['vsh', 'fsh'].includes(extension)) {
      const source = jar.read(path).toString('utf8')
      shaders.push({
        path, glsl: source.match(/#version\s+(\d+)/)?.[1],
        samplers: [...source.matchAll(/\buniform\s+[ui]?sampler\w+\s+(\w+)/g)].map((m) => m[1])
      })
    }
  }
  return { classes, json, textures, shaders, counts }
}

const originalSp = await openJar(spPath)
const originalShine = await openJar(shinePath)
const sp = index(originalSp)
const shine = index(originalShine)
const spRoot = 'spmovesets/spmovesets/'
const elements = `${spRoot}movesets/Elementos/`
const visualPath = /\/fx\/|\/client\/|AnimationPacket|ScreenShake|SoundEvent|Particle|Renderer|Trail/
const hints = {
  Atsu: 'Gravidade, marcas, voo, singularidade e fases de cúpula.',
  Darky: 'Invocação, gancho, armadilha, transformação, morcegos e sombras.',
  Goddy: 'Lanças, descida, arsenal, asas, coro e domínio em camadas.',
  Lectro: 'Descargas, eletricidade em arcos, avanço, orbe e golpe rápido.',
  Nebu: 'Cortes em crescente, névoa, ecos, avanços e rastros.',
  Nita: 'Orbes, campo, contra-ataque, cometa e fusão.',
  Nowy: 'Espinhos, deslizamento, avalanche, muralhas, granizo e tempestade.',
  Ope: 'Volume, teleporte, estilhaços, planos de corte e imobilidade visual.',
  Pyro: 'Brasa, ondas, cortes, combo, roda e criatura de fogo.',
  Sonna: 'Contra-ataque, corrente, tambor, efeitos rítmicos e feedback de câmera.',
  Vita: 'Invocação, pétalas, raízes, esporos, bambu e transformação.',
  Zyra: 'Ondas de choque, avanço, chutes, rajada, FOV e quadros de impacto.'
}

function evidence(classes, roots, ownPrefix) {
  const initial = new Set(roots.flatMap((c) => c.refs.map((r) => r.owner)))
  const routed = [...initial].filter((n) => n.startsWith(ownPrefix) && visualPath.test(n))
  const second = routed.flatMap((n) => (classes.get(n)?.refs ?? []).map((r) => r.owner))
  const visual = unique([...routed, ...second].filter((n) =>
    n.startsWith(ownPrefix) && visualPath.test(n) && !n.includes('$')))
  const symbols = unique(roots.flatMap((c) => c.refs.filter((r) =>
    r.field && /Packet\$|ParticleTypes|SoundEvents/.test(r.owner))
    .map((r) => `${leaf(r.owner)}.${r.name}`)))
  const dispatchCalls = unique(roots.flatMap((c) => c.refs.filter((r) => !r.field
    && r.owner.startsWith(ownPrefix) && r.owner !== c.name && visualPath.test(r.owner)
    && (r.name !== '<init>' || /Packet/.test(r.owner)))
    .map((r) => `${leaf(r.owner)}.${r.name}`))).sort()
  return { direct: routed.filter((n) => !n.includes('$')).sort(), viaReference: visual.sort(), dispatchCalls, symbols }
}

function localResources(jar, classes) {
  const matched = new Set()
  for (const c of classes) {
    for (const literal of c.literals) {
      const [ns, path] = literal.includes(':') ? literal.split(':', 2) : ['spmovesets', literal]
      const options = []
      if (/^(textures|geo|animations|shaders|fx)\/.+\.(png|json|fsh|vsh)$/.test(path)) options.push(path)
      if (/^[a-z0-9_/-]{6,96}$/.test(path)) {
        options.push(`player_animation/${path}.json`, `particles/${path}.json`)
      }
      for (const option of options) {
        const resource = `assets/${ns}/${option}`
        if (jar.entries.has(resource)) matched.add(resource)
      }
    }
  }
  return [...matched].sort()
}

const combat = new Map()
for (const c of sp.classes.values()) {
  const match = c.name.startsWith(elements) && c.name.slice(elements.length).match(/^([^/]+)\/(Ab\d[^/]*)\//)
  if (!match) continue
  const key = `${match[1]}/${match[2]}`
  if (!combat.has(key)) combat.set(key, [])
  combat.get(key).push(c)
}
const byAbility = [...combat].map(([id, classes]) => {
  const [family] = id.split('/')
  const trace = evidence(sp.classes, classes, spRoot)
  const packetKinds = trace.symbols.filter((s) => !s.includes('ParticleTypes') && !s.includes('SoundEvents'))
  const ctx = [...classes, ...trace.direct.map((p) => sp.classes.get(p)).filter(Boolean)]
  const phases = unique(packetKinds.map((kind) => kind.split('.').at(-1)))
  return {
    id, family, familyContext: hints[family],
    entryClasses: classes.map((c) => c.name).filter((n) => !n.includes('$')),
    candidates: trace, literalResources: localResources(originalSp, ctx),
    eventKindsFound: phases,
    cameraReferences: trace.viaReference.filter((n) => /Camera|Shake|Overlay/.test(n)),
    audioReferences: trace.symbols.filter((n) => n.includes('SoundEvents')),
    checkInGame: 'Preparação, ação, impacto e fim conforme a regra de entrada da habilidade. Observar mão, alvo, mundo e HUD em primeira e terceira pessoa.',
    runtime: 'Pendente de observação individual'
  }
}).sort((a, b) => a.id.localeCompare(b.id, 'pt-BR', { numeric: true }))

const systemMatchers = {
  reacoes: /\/reactions\//, armas: /\/golpes\/|WeaponTrail|\/artifacts\//,
  passivasEAtivacao: /ActivacionFx|CargaFx|DespertarFx|Passive|Pasiva|EnergyCharge/,
  chefes: /\/entities\/client\/|\/arena\/|Boss.*Fx|\/Boss/,
  portaisEReinos: /\/realm\/|Portal/, altar: /\/Gacha\//,
  cameraEHud: /ScreenShake|\/ultclash\/|\/hud\/|\/client\/.*(?:Overlay|Hud|UI)/i
}
const extraSystems = Object.entries(systemMatchers).map(([id, pattern]) => {
  const classes = [...sp.classes.values()].filter((c) => pattern.test(c.name) && !c.name.includes('$'))
  const trace = evidence(sp.classes, classes, spRoot)
  return { id, classes: classes.map((c) => c.name), trace, resources: localResources(originalSp, classes), runtime: 'Pendente' }
})

const gloss = {
  core: 'Ordem de render, ciclo de recursos e configuração cliente.',
  lighting: 'Máscara fullbright e iluminação por instância. Bloom global em guia avançado.',
  particles: 'SpriteSet, variante no spawn, quadros por idade, limite e descarte.',
  world: 'Filtro por bioma, bloco, fluido e chunk carregado. Amostragem por tick.',
  interaction: 'Detectar transição, emitir na superfície e limitar repetições.',
  weather: 'Gatilho por chuva, céu visível, dimensão e superfície. Ajustar por distância.',
  camera: 'Eventos de câmera e GUI do cliente, intensidade reduzível e reset.',
  sound: 'Som local com atenuação e cooldown; sincronizar só quando gameplay exigir.',
  custom: 'Recursos com IDs estáveis, configuração com limites e recarga cliente.'
}
const featureCatalog = shine.json.get('assets/shine/api/feature_catalog.json').features
const catalogLeaves = featureCatalog.filter((f) => !f.group)
const classNames = [...shine.classes.values()].filter((c) => !c.name.includes('$'))
  .map((c) => ({ code: compact(leaf(c.name)), metadata: c }))
const shineResources = [...originalShine.entries.keys()].filter((n) =>
  n.startsWith('assets/') && /\/particles\/|\/shaders\/|\/textures\/|\/sounds\//.test(n))
const shineModuleLinks = [
  [/^color_grading$|afterimage|heat_haze/, /ExperimentalPostProcessor|ExperimentalHeatDistortion|PsychedelicHallucinationSound/],
  [/^shine_effects_other$/, /ShineRenderBackend|ExperimentalPostProcessor|PostProcessingSupport/],
  [/^general_interaction$/, /WaterContactDetector|SurfaceImprintRenderer|InteractiveGroundLitterSpawner/],
  [/^(petal_litter|branch_litter|pebbles|shells)$/, /GroundDecorationPopulation|InteractiveGroundLitterSpawner|FlowerLitterSpawner/],
  [/^lily_pads$/, /LilyPadLitterSpawner|LilyPadLitterParticle/],
  [/^boat_side_waves$/, /BoatSideWaveTrailRenderer|BoatWakeBehavior/],
  [/^water_splash_impact$/, /WaterSplashDropletParticle|EntityWaterSplashMixin|WaterContactDetector/],
  [/^water_trailer_splash$/, /TrailerSplashController|TrailerSplashBandParticle|ReactiveWaterRenderer/],
  [/^bloom_masks$/, /BloomMaskAtlas|BloomPostProcessor|BloomEntityMaskTextures/],
  [/^colored_lighting$/, /ColoredLightRenderer|ColoredLightConfig/],
  [/^(leaf_gusts|nature_light_rays|wind_gusts|fireflies)$/, /WorldAmbienceEffectsSpawner|WorldAmbienceParticle/],
  [/^xp_orb_trails$/, /\/xptrails\//],
  [/^wall_torch_particles$/, /\/lanterntorch\//],
  [/^end_portal_(light_rays|fireflies)$/, /EndPortalLightRayRenderer|EndPortalGlowDustRenderer|EndPortalEffectsRenderer/],
  [/^lava_(embers|big_pop|small_pop)$/, /\/lavaparticles\//],
  [/^birds$/, /BirdHingedWingRenderer|BirdCallSoundController|WorldAmbienceEffectsSpawner/],
  [/^vultures$/, /VultureRenderer|WorldAmbienceEffectsSpawner/],
  [/^butterflies$/, /ButterflyHingedWingRenderer|WorldAmbienceEffectsSpawner/],
  [/^geese$/, /GooseHingedWingRenderer|GooseFlockSoundController/],
  [/^grass_wind_sounds$/, /GrassBladeSoundController|FoliageSwaySoundController/],
  [/^deep_dark_sounds$/, /DeepDarkAmbientSoundController/],
  [/^firefly_sounds$|^cicada_sounds$/, /CicadaAmbientSoundHandler|WorldAmbienceEffectsSpawner/],
  [/^(wet_weather|rain_biome_visuals|thunder_biome_visuals|nether_storm_biome_visuals|light_rain_biome_visuals)$/, /CustomRainSpawner|ShineRainRenderer|LightRainController|LightningSkyFlashController|NetherStormController/],
  [/^weather_(snow|dust)_particles$/, /WeatherParticleSpawner|WeatherParticle/],
  [/^aurora$|^haze$/, /\/(?:render|experimental\/render)\/[^/]*(?:Aurora|Haze|Sky)/],
  [/^biome_visuals$|^biome_fog$/, /ExperimentalBiomeColorResolver|FogFxProfileResolver|SkyFogColorSmoother/],
  [/^underwater_polish$/, /ExperimentalWaterCloudiness|ReactiveWaterRenderer|WaterReflectionRenderer/],
  [/^(shooting_stars|vanilla_stars|day_stars|custom_stars)$/, /ShineStarRenderer|ShineShootingStarTypes/],
  [/^cloud_(main|second|third)_layer$/, /ShineCloudController|ShineCloudMeshState|ProceduralCloudVeilRenderer/],
  [/^end_sky_noise$/, /ShineNightSkyNoiseRenderer|\/[^/]*EndSky[^/]*$/]
]

function relevance(phrase, value) {
  const joined = compact(phrase)
  const normalized = compact(value)
  if (joined === normalized) return 100
  if (joined.length >= 5 && normalized.includes(joined)) return 75 + Math.min(joined.length, 18)
  const tokens = words(phrase).filter((w) => w.length > 3 && !['shine', 'enabled', 'custom'].includes(w))
  const present = tokens.filter((w) => normalized.includes(w))
  return present.length > 1 && present.length === tokens.length ? 55 + present.length : 0
}

const shineFeatures = catalogLeaves.map((feature) => {
  const id = feature.id?.split(':').at(-1) ?? feature.name
  const terms = unique([id, feature.name, ...(feature.aliases ?? []).map((a) => a.split(':').at(-1))]).filter(Boolean)
  const ranked = (items, label, limit) => items.map((item) => ({
    item, score: Math.max(...terms.map((term) => relevance(term, label(item))))
  })).filter((v) => v.score > 0).sort((a, b) => b.score - a.score).slice(0, limit).map((v) => v.item)
  const candidates = ranked(classNames, (c) => c.code, 6)
  const modulePatterns = shineModuleLinks.filter(([effect]) => effect.test(id)).map(([, pattern]) => pattern)
  const knownModules = classNames.filter(({ metadata }) => modulePatterns.some((pattern) => pattern.test(metadata.name)))
    .slice(0, 8)
  const config = [...shine.json].filter(([n]) => n.includes('/defaults/')).flatMap(([path, data]) =>
    ranked(Object.keys(data), (k) => k, 4).map((key) => ({ path, key })))
  const resources = ranked(shineResources, (n) => n.split('/').slice(3).join('/').replace(/\.[^.]+$/, ''), 8)
  return {
    id: feature.id, name: feature.name, category: feature.category,
    parents: feature.parents, optionsByName: config,
    classesByName: candidates.map(({ metadata }) => ({
      class: metadata.name,
      callbacks: metadata.methods.filter((m) => /tick|render|spawn|draw|reload|register|reset/i.test(m)).slice(0, 10)
    })),
    modulesToTrace: knownModules.map(({ metadata }) => metadata.name),
    resourcesByName: resources,
    implementationDirection: gloss[feature.category] ?? gloss.core,
    evidence: 'Catálogo do JAR. Os vínculos por nome e por módulo são pontos de partida para rastrear o runtime.',
    runtime: 'Pendente de observação individual'
  }
})

const target = fileURLToPath(new URL('./results/', import.meta.url))
await mkdir(target, { recursive: true })
const writeJson = (name, value) => writeFile(join(target, name), `${JSON.stringify(value, null, 2)}\n`)
const packageInfo = (jar, source) => ({
  file: jar.file, sha256: jar.sha256, counts: source.counts,
  textures: source.textures, shaders: source.shaders
})
await Promise.all([
  writeJson('spmovesets.json', { ...packageInfo(originalSp, sp), abilities: byAbility, extraSystems }),
  writeJson('shine.json', { ...packageInfo(originalShine, shine), features: shineFeatures,
    groups: featureCatalog.filter((f) => f.group) }),
  writeFile(join(target, 'index.md'), [
    '# Índice da auditoria estática',
    '',
    `SPMovesets · ${byAbility.length} diretórios de habilidades e ${extraSystems.length} sistemas adicionais.`,
    `Shine · ${shineFeatures.length} funcionalidades individuais e ${featureCatalog.length - shineFeatures.length} grupos.`,
    '',
    'Os JSONs registram referências do bytecode e candidatos por nome. O estado de observação em jogo está discriminado em cada ficha.',
    '',
    '## Habilidades do SPMovesets',
    '',
    ...Object.keys(hints).map((name) => `- **${name}** · ${byAbility.filter((a) => a.family === name).map((a) => a.id.split('/')[1]).join(', ')}. ${hints[name]}`),
    '',
    '## Funcionalidades do Shine',
    '',
    ...Object.keys(gloss).map((category) => 
      `- **${category}** · ${shineFeatures.filter((f) => f.category === category).length}. ${gloss[category]}`),
    ''
  ].join('\n'))
])
console.log(`Auditoria estática exportada · ${byAbility.length} grupos de habilidade e ${shineFeatures.length} funcionalidades.`)

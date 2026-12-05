import { readdir, readFile } from 'node:fs/promises'
import { basename, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const lab = fileURLToPath(new URL('../', import.meta.url))
const assetRoot = join(lab, 'src/main/resources/assets/vfxlab')
const expect = (condition, message) => { if (!condition) throw new Error(message) }
const readJson = async (name, root = assetRoot) => JSON.parse(await readFile(join(root, name), 'utf8'))
const validId = /^[a-z0-9_.-]+:[a-z0-9_./-]+$/

async function dimensions(path) {
  const data = await readFile(path)
  expect(data.subarray(0, 8).toString('hex') === '89504e470d0a1a0a', `PNG inválido: ${path}`)
  expect(data.length > 32 && data.toString('ascii', 12, 16) === 'IHDR', `Cabeçalho PNG inválido: ${path}`)
  return { w: data.readUInt32BE(16), h: data.readUInt32BE(20), rgba: data[25] === 6 }
}

const base = await dimensions(join(assetRoot, 'textures/entity/automaton.png'))
const mask = await dimensions(join(assetRoot, 'textures/entity/automaton_glowmask.png'))
expect(base.w === mask.w && base.h === mask.h && mask.rgba, 'Máscara incompatível com a textura')
await dimensions(join(assetRoot, 'textures/fx/light.png'))
const iris = await dimensions(join(assetRoot, 'textures/fx/eclipse_iris.png'))
const veil = await dimensions(join(assetRoot, 'textures/fx/eclipse_veil.png'))
expect(iris.w === 128 && iris.h === 128 && iris.rgba, 'Íris deve ser RGBA 128×128')
expect(veil.w === 64 && veil.h === 32 && veil.rgba, 'Cortina deve ser RGBA 64×32')
const ribbon = await dimensions(join(assetRoot, 'textures/fx/copper_ribbon.png'))
expect(ribbon.w === 64 && ribbon.h === 16 && ribbon.rgba, 'Faixa de cobre deve ser RGBA 64×16')
const sword = await readJson('models/item/copper_flame.json')
const swordLayers = await Promise.all(['layer0', 'layer1'].map((layer) => {
  const id = sword.textures[layer]
  expect(validId.test(id) && id.startsWith('vfxlab:item/') && !id.includes('..'), `Textura inválida: ${layer}`)
  return dimensions(join(assetRoot, 'textures', id.split(':')[1] + '.png'))
}))
const [blade, flame] = swordLayers
const { animation } = await readJson('textures/item/copper_flame.png.mcmeta')
expect(blade.rgba && flame.rgba && blade.w === animation.width && blade.h === animation.height
  && flame.w === blade.w && flame.h === blade.h * 6, 'Textura ou UV da lâmina e chama incompatíveis')
expect(animation.frametime === 2 && animation.frames.join(',') === '0,1,2,3,4,5',
  'Sequência de seis quadros da chama incompleta')
expect(sword.neoforge_data.layers['1'].block_light === 15, 'Camada emissiva da chama ausente')
const quenched = await readJson('models/item/copper_blade.json')
expect(sword.overrides[0].model === 'vfxlab:item/copper_blade' && quenched.textures.layer0 === sword.textures.layer0,
  'Modelo de lâmina apagada não corresponde à base')
const storm = await readJson('models/item/storm_heart.json')
for (const [key, height] of [['layer0', 16], ['layer1', 96]]) {
  const id = storm.textures[key]
  expect(validId.test(id) && id.startsWith('vfxlab:item/') && !id.includes('..'), `Textura inválida do Coração: ${key}`)
  const image = await dimensions(join(assetRoot, 'textures', id.split(':')[1] + '.png'))
  expect(image.rgba && image.w === 16 && image.h === height, `Atlas de camada inválido: ${id}`)
}
const stormAnimation = (await readJson('textures/item/storm_flame.png.mcmeta')).animation
expect(stormAnimation.width === 16 && stormAnimation.height === 16 && stormAnimation.frametime === 2
  && stormAnimation.frames.join(',') === '0,1,2,3,4,5', 'Quadros do Coração da Tempestade inválidos')
for (const [name, w, h] of [['fx/storm_streak.png', 96, 24], ['fx/storm_seal_pixels.png', 128, 128],
    ['fx/storm_orb.png', 32, 32], ['fx/storm_shard.png', 16, 16], ['fx/storm_descent_wake.png', 64, 16],
    ['fx/storm_focus_veins.png', 96, 20], ['fx/storm_focus_embers.png', 96, 20],
    ['fx/storm_focus_core.png', 96, 32], ['fx/storm_focus_core_glow.png', 96, 32],
    ['fx/storm_shell.png', 16, 24], ['fx/storm_shell_glow.png', 16, 24],
    ['fx/combat_particles.png', 48, 16], ['hud/impact_edge.png', 64, 64],
    ['hud/storm_panel_pixels.png', 96, 96], ['hud/storm_marks.png', 27, 27],
    ['hud/storm_progress.png', 61, 9], ['hud/storm_slot_pulse.png', 45, 15]]) {
  const image = await dimensions(join(assetRoot, 'textures', name))
  expect(image.w === w && image.h === h && image.rgba, `Material da Tempestade incompatível: ${name}`)
}
for (const pass of ['eclipse_blur', 'eclipse_composite']) {
  const shader = await readJson(`shaders/program/${pass}.json`)
  expect(shader.samplers.some((sampler) => sampler.name === 'DiffuseSampler'), `Sampler ausente: ${pass}`)
  for (const [stage, extension] of [['vertex', 'vsh'], ['fragment', 'fsh']]) {
    expect(validId.test(shader[stage]), `Shader inválido: ${pass} ${stage}`)
    const [namespace, path] = shader[stage].split(':')
    await readFile(join(assetRoot, '..', namespace, 'shaders/program', `${path}.${extension}`))
  }
}

const geometry = (await readJson('geo/automaton.geo.json'))['minecraft:geometry'][0]
expect(geometry.description.texture_width === base.w && geometry.description.texture_height === base.h,
  'UV do modelo usa dimensões diferentes da textura publicada')
const geomBones = new Set(geometry.bones.map((bone) => bone.name))
expect(geomBones.size === geometry.bones.length, 'Nomes de ossos duplicados')
for (const { name, parent, cubes } of geometry.bones) {
  expect(!parent || (parent !== name && geomBones.has(parent)), `Parent ausente: ${name}`)
  for (const cube of cubes ?? []) {
    const [w, h, d] = cube.size
    const [u, v] = cube.uv
    expect([u, v, w, h, d].every(Number.isFinite) && u >= 0 && v >= 0
      && u + 2 * (w + d) <= base.w && v + h + d <= base.h, `UV fora do atlas: ${name}`)
  }
}

async function assertSource(name, clips, expectedBones) {
  const model = await readJson(name, join(lab, 'art'))
  const groups = new Map(model.groups.map((group) => [group.uuid, group.name]))
  const cubes = new Set(model.elements.map((element) => element.uuid))
  const walk = (nodes) => {
    for (const node of nodes) {
      if (typeof node === 'string') expect(cubes.has(node), `Elemento de outliner ausente em ${name}`)
      else {
        expect(groups.has(node.uuid), `Grupo de outliner ausente em ${name}`)
        walk(node.children)
      }
    }
  }
  walk(model.outliner)
  const names = new Set(groups.values())
  for (const bone of expectedBones) expect(names.has(bone), `Osso ${bone} ausente em ${name}`)
  for (const [id, clip] of Object.entries(clips)) {
    const source = model.animations.find((animation) => animation.name === id)
    expect(source && Math.abs(source.length - clip.animation_length) < 0.001, `Duração inválida: ${id}`)
    for (const [bone, tracks] of Object.entries(clip.bones)) {
      expect(names.has(bone), `Animação referencia osso ausente: ${bone}`)
      const animator = Object.values(source.animators).find((candidate) => candidate.name === bone)
      expect(animator, `Animador ausente: ${bone}`)
      for (const [channel, frames] of Object.entries(tracks)) for (const time of Object.keys(frames)) {
        const tick = Number(time)
        expect(tick >= 0 && tick <= source.length, `Quadro fora do clipe: ${id} ${time}`)
        const frame = animator.keyframes.find((candidate) => candidate.channel === channel && Math.abs(candidate.time - tick) < 0.001)
        expect(frame, `Quadro ausente da fonte: ${id} ${bone} ${channel} ${time}`)
        const { x, y, z } = frame.data_points[0]
        const normalized = [Number(x) * (channel === 'scale' ? 1 : -1),
          Number(y) * (channel === 'rotation' ? -1 : 1), Number(z)]
        expect(normalized.every((value, i) => Math.abs(value - frames[time][i]) < 0.001),
          `Valores do quadro não correspondem ao export: ${id} ${bone} ${channel} ${time}`)
      }
    }
  }
  return model
}

const source = await assertSource('automaton.bbmodel', (await readJson('animations/automaton.animation.json')).animations, geomBones)
expect(source.textures.some((texture) => texture.name === 'automaton_glowmask.png'), 'Máscara ausente no projeto editável')
for (const bone of geometry.bones) {
  const group = source.groups.find((candidate) => candidate.name === bone.name)
  const [x, y, z] = group.origin
  expect([-x, y, z].every((value, i) => value === bone.pivot[i]), `Pivô não corresponde ao export: ${bone.name}`)
}
const playerClips = (await readJson('player_animations/abilities.json')).animations
await assertSource('player_poses.bbmodel', playerClips,
  ['body', 'head', 'right_arm', 'left_arm', 'right_leg', 'left_leg'])
for (const [clip, spec] of Object.entries(playerClips)) {
  for (const [bone, channels] of Object.entries(spec.bones)) {
    for (const [channel, track] of Object.entries(channels)) {
      const seconds = Object.keys(track).map(Number)
      expect(seconds.every((time, i) => Number.isFinite(time) && (i === 0 || time > seconds[i - 1])),
        `Chaves fora de ordem cronológica no arquivo consumido pelo PAL: ${clip}/${bone}/${channel}`)
    }
  }
}
const pose = playerClips.storm_combo
for (const bone of ['body', 'head', 'left_arm', 'right_arm', 'left_leg', 'right_leg']) {
  const rotations = pose.bones[bone].rotation
  expect(rotations['0.00'].every(value => value === 0) && rotations['4.95'].every(value => value === 0),
    `A pose precisa entrar e sair neutra: ${bone}`)
  expect(Object.keys(rotations).length >= 10, `A pose precisa articular as batidas: ${bone}`)
}

for (const file of await readdir(join(assetRoot, 'particles'))) {
  const particle = await readJson(`particles/${file}`)
  expect(Array.isArray(particle.textures) && particle.textures.length > 0, `Sem frames: ${file}`)
  const sprites = [];
  for (const id of particle.textures) {
    expect(validId.test(id) && !id.includes('..'), `ID inválido: ${id}`)
    const [namespace, path] = id.split(':')
    const target = join(assetRoot, '..', namespace, 'textures/particle', path + '.png')
    sprites.push(await dimensions(target))
  }
  expect(sprites.every((sprite) => sprite.w === sprites[0].w && sprite.h === sprites[0].h),
    `Frames com dimensões incompatíveis: ${basename(file)}`)
}
const moss = await dimensions(join(assetRoot, 'textures/particle/moss_spore.png'))
expect(moss.w === 32 && moss.h === 32 && moss.rgba, 'Sprite da brisa deve ser RGBA 32×32')

console.log('Recursos válidos: rig, pivôs referenciados, clipes, UV no atlas, máscaras e sprites.')

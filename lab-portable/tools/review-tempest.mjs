import { readFile, readdir, writeFile } from 'node:fs/promises'
import { join } from 'node:path'

const root = process.argv[2]
if (!root) throw Error('Informe a pasta de capturas.')
const port = process.argv[3]
const missSecond = process.argv.slice(4).includes('--miss-second')
const leftHand = process.argv.slice(4).includes('--left-hand')
const views = ['primeira-pessoa', 'pose', 'distante']
const last = 112
const ticks = Array.from({ length: last + 1 }, (_, tick) => String(tick).padStart(3, '0'))
const fast = [[10, 15], [24, 29], [37, 65]]
const canSubstep = tick => fast.some(([from, to]) => tick >= from && tick <= to)
const subframes = ticks.filter(tick => canSubstep(Number(tick)))
  .flatMap(tick => [25, 50, 75].map(part => `${tick}-p${part}`))
const names = [...ticks, ...subframes].map(tick => tick + '.png').sort()
let execution
const wake = []
let descent
let aimReturn
let singleClient = false
if (port) {
  if (!/^\d{5}$/.test(port)) throw Error('Porta esperada com cinco dígitos.')
  const run = role => new URL(`../run/tempest-review-${port}-${role}/logs/latest.log`, import.meta.url)
  const roles = [['actor', 'TempestActor'], ['pose', 'TempestPose'], ['witness', 'TempestWitness']]
  const actorLog = await readFile(run('actor'), 'utf8')
  const replay = actorLog.match(/TEMPEST single-client execution=([a-f0-9-]{36}) views=3/)
  singleClient = Boolean(replay)
  if (singleClient) execution = replay[1]
  for (const [role, camera] of roles) {
    const text = singleClient || role === 'actor' ? actorLog : await readFile(run(role), 'utf8')
    const entry = new RegExp(`TEMPEST REPLAY PASS role=${camera} execution=([a-f0-9-]{36}) distance=[\\d.]+ shots=${names.length} mask=([1-9]\\d*)`)
    const matched = text.match(entry)
    if (!matched || text.includes('TEMPEST FAIL') || (execution && execution !== matched[1])) {
      throw Error(`Execução ou replay divergente na câmera ${camera}.`)
    }
    execution = matched[1]
    if (leftHand && !text.includes(`TEMPEST handedness execution=${execution} leftHanded=true`)) {
      throw Error(`O servidor não confirmou a mão esquerda para ${camera}.`)
    }
    if (role === 'actor' && missSecond) {
      const pose = text.match(new RegExp(`TEMPEST release framing execution=${execution} age=59\\.0 viewYaw=(-?[\\d.]+) bodyYaw=(-?[\\d.]+) offset=(-?[\\d.]+)`))
      const offset = Number(pose?.[3])
      if (!Number.isFinite(offset) || Math.abs(offset) < 20) throw Error('O giro não produziu um desvio de tronco suficiente para a prova.')
      aimReturn = { view: Number(pose[1]), body: Number(pose[2]), offset }
    }
    const track = text.match(new RegExp(`TEMPEST blade role=${camera} execution=${execution} joinedFrames=(\\d+)`))
    if (track) {
      const count = Number(track[1])
      if (count < 18) throw Error(`Trilha da lâmina incompleta em ${camera}: ${count} quadros.`)
      wake.push(count)
    }
    if (role === 'pose') {
      const tip = [...text.matchAll(new RegExp(`TEMPEST tip execution=${execution} age=([\\d.]+) y=(-?[\\d.]+)`, 'g'))]
        .map(([, age, height]) => [Number(age), Number(height)])
      if (tip.length > 0) {
        const samples = [36, ...Array.from({ length: 25 }, (_, i) => 37 + i / 4)]
        if (tip.map(([age]) => age).join() !== samples.join()) throw Error('Faltam medições da ponta da lâmina.')
        const peak = tip.filter(([age]) => age < 40).reduce((a, b) => a[1] > b[1] ? a : b)
        const impact = tip.find(([age]) => age === 40)
        const drop = peak[1] - impact[1]
        if (peak[0] < 37 || peak[0] > 39 || drop < 0.65) throw Error('A descida da lâmina não coincide com o terceiro golpe.')
        descent = { peak: peak[0], drop }
      }
    }
  }
  if (wake.length > 0 && wake.length !== roles.length) throw Error('Faltam medições da trilha da lâmina.')
  const server = (await readFile(run('server'), 'utf8')).split(/\r?\n/)
    .filter(line => line.includes(`execution=${execution}`) && line.includes('COPPER server'))
  const beats = server.map(line => line.match(/phase=(\w+) tick=(\d+) hit=(true|false)/)?.slice(1))
  const base = Number(beats[0]?.[1])
  const expected = ['TEMPEST:0:false', 'SWEEP:12:true', `RETURN:26:${!missSecond}`, 'CRUSH:40:true', 'FOCUS:44:false', 'FINALE:58:true']
  if (beats.map(([phase, tick, hit]) => `${phase}:${Number(tick) - base}:${hit}`).join() !== expected.join()) {
    throw Error('Pistas do servidor divergentes.')
  }
}
for (const view of views) {
  const files = (await readdir(join(root, view))).filter(name => name.endsWith('.png')).sort()
  if (files.join() !== names.join()) throw Error(`Cobertura de ticks e parciais incompleta em ${view}.`)
  for (const name of files) {
    const data = await readFile(join(root, view, name))
    if (data.length < 10000 || data.subarray(0, 8).toString('hex') !== '89504e470d0a1a0a'
        || data.readUInt32BE(16) !== 854 || data.readUInt32BE(20) !== 480) {
      throw Error(`PNG incompatível: ${view}/${name}`)
    }
  }
}

await writeFile(join(root, 'revisao.html'), `<!doctype html>
<html lang="pt-BR"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Coração da Tempestade · Revisão por tick</title>
<style>
body{background:#11101b;color:#f0ebfb;font:16px system-ui;max-width:1580px;margin:auto;padding:24px}
header,.inputs{display:flex;align-items:center;gap:12px;flex-wrap:wrap}h1{font-size:clamp(1.4rem,3vw,2.3rem);margin:.2em 0}
input{flex:1;min-width:140px;accent-color:#a68ee8}button{background:#302648;border:1px solid #9a7cc8;color:inherit;padding:8px;border-radius:5px}
button:focus-visible,input:focus-visible{outline:2px solid #91f6df}
main{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,320px),1fr));gap:12px;margin-top:20px}
figure{margin:0;background:#1a1629;border:1px solid #4a3964}figcaption{padding:10px}img{width:100%;display:block;aspect-ratio:854/480}
</style>
<header><h1>Coração da Tempestade</h1></header>
<p>${ticks.length} ticks e ${subframes.length} parciais por câmera. Use as setas ou escolha uma batida. O replay no motor usa os eventos recebidos durante a execução no servidor.</p>
${execution ? `<p>Execução comum às três câmeras <code>${execution}</code></p>` : ''}
${singleClient ? '<p>As três câmeras foram capturadas por um único cliente na mesma execução do servidor.</p>' : ''}
${leftHand ? '<p>A mão esquerda é dominante nesta rodada. A pose e os cortes laterais seguem o mesmo lado nas três câmeras.</p>' : ''}
${missSecond ? '<p>A reversão erra o alvo nesta rodada. O segundo encaixe registra o erro.</p>' : ''}
${aimReturn ? `<p>No tick 59, a mira estava a ${aimReturn.view}° e o tronco a ${aimReturn.body}°. O enquadramento da lâmina foi revisado com desvio de ${Math.abs(aimReturn.offset)}°.</p>` : ''}
${wake.length === views.length ? `<p>Trilha renderizada na janela da descida em ${wake.join(', ')} quadros nas três vistas, na ordem abaixo.</p>` : ''}
${descent ? `<p>Ponto mais alto da lâmina no tick ${descent.peak}. Queda de ${descent.drop.toFixed(2).replace('.', ',')} bloco até o contato no tick 40.</p>` : ''}
<div class="inputs">
<button id="play">Reproduzir a 20 TPS</button>
<input id="seek" type="range" min="0" max="112" value="0" aria-label="Tick da sequência">
<select id="partial" aria-label="Fração do tick"><option value="0">Tick inteiro</option><option>25</option><option>50</option><option>75</option></select>
<output id="out"></output>
</div>
<p>
<button data-tick="0">Repouso</button> <button data-tick="12">Corte</button> <button data-tick="26">Reversão</button>
<button data-tick="40">Descida</button> <button data-tick="44">Compressão</button> <button data-tick="51">Veios em espiral</button>
<button data-tick="56">Antecipação</button> <button data-tick="58">Soltura</button>
<button data-tick="60">Absorção</button> <button data-tick="68">Abertura da casca</button>
<button data-tick="75">Domínio</button> <button data-tick="99">Dissipação</button>
<button data-tick="112">Retorno ao neutro</button>
</p>
<main>
<figure><img id="primeira-pessoa" alt="Vista com HUD"><figcaption>Primeira pessoa</figcaption></figure>
<figure><img id="pose" alt="Pose do corpo e arma"><figcaption>Vista externa próxima</figcaption></figure>
<figure><img id="distante" alt="Efeito visto de longe"><figcaption>Vista distante</figcaption></figure>
</main><script>
const seek = document.querySelector('#seek')
const play = document.querySelector('#play')
const out = document.querySelector('#out')
const partial = document.querySelector('#partial')
const views = ['primeira-pessoa','pose','distante']
const fast = ${JSON.stringify(fast)}
let timer
function step(value) {
  seek.value = Math.max(0,Math.min(112,value))
  partial.disabled = !fast.some(([a,b]) => Number(seek.value) >= a && Number(seek.value) <= b)
  if(partial.disabled) partial.value = '0'
  const suffix = partial.value === '0' ? '' : '-p' + partial.value
  out.value = 'Tick ' + seek.value + (suffix ? ',' + partial.value : '') + ' / 112'
  const file = seek.value.padStart(3,'0') + suffix + '.png'
  for(const view of views) document.getElementById(view).src = view + '/' + file
}
seek.addEventListener('input', () => step(+seek.value))
partial.addEventListener('change', () => step(+seek.value))
for(const button of document.querySelectorAll('[data-tick]')) button.addEventListener('click', () => step(+button.dataset.tick))
play.addEventListener('click', () => {
  if(timer) {clearInterval(timer);timer = undefined;play.textContent = 'Reproduzir a 20 TPS';return}
  play.textContent = 'Pausar'
  timer = setInterval(() => step((+seek.value + 1) % 113), 50)
})
addEventListener('keydown', event => {
  if(event.target === seek || !['ArrowLeft','ArrowRight'].includes(event.key)) return
  event.preventDefault()
  step(+seek.value + (event.key === 'ArrowRight' ? 1 : -1))
})
step(75)
</script></html>`)
console.log(`Cobertura verificada: ${names.length * views.length} PNGs de 854 × 480, ${ticks.length} ticks, ${subframes.length} parciais e três câmeras.`)
if (descent) console.log(`Descida verificada: queda de ${descent.drop.toFixed(2)} bloco do tick ${descent.peak} até o acerto no 40.`)

(() => {
  const { categories, entries } = window.atlasData;
  const lookup = new Map(entries.map(entry => [entry.id, entry]));
  const el = id => document.getElementById(id);
  const node = (tag, value) => {
    const element = document.createElement(tag);
    if (value !== undefined) element.textContent = value;
    return element;
  };
  const normalize = value => value.toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g, '');
  let active = lookup.get('slash.nebu');
  let selected = [];
  let statusTimer;

  const presets = {
    sword: {
      terms: ['slash.nebu', 'arma.chama-fita', 'hud.arco-carga', 'hud.combo-pulsos', 'compor.proximo-longe'],
      intent: 'Implemente um combo original de dois golpes para uma espada de cobre. A chama é âmbar e o corte ciano. Carga de 12 ticks, alcance de 4 blocos e cancelamento ao desequipar. Preserve a mira em primeira pessoa e mantenha o corte legível para um observador a 37 blocos.'
    },
    marsh: {
      terms: ['ambiente.nevoa-brejo', 'agua.anel-reativo', 'ambiente.vagalumes'],
      intent: 'Implemente bolsões de névoa baixa no brejo à noite, sobre água exposta. Use azul-petróleo e pequenos vaga-lumes âmbar. A neblina para de nascer no amanhecer e um passo na água deixa uma ondulação breve.'
    },
    eyes: {
      terms: ['mob.pecas-animadas', 'luz.olhos-mob', 'mob.olhar-carga', 'arte.mascara-uv'],
      intent: 'Crie uma sentinela original de quartzo com modelo cúbico editável, juntas grossas e olhos ciano. Acenda os olhos na preparação do ataque e verifique giro de cabeça, distância e parede. Limite o halo à região dos olhos.'
    },
    eclipse: {
      terms: ['cast.eclipse', 'luz.bloom-shine', 'compor.massa-nucleo-borda', 'compor.colossal-budget'],
      intent: 'Crie um eclipse original de quartzo com íris a nove blocos do chão, 18 blocos de diâmetro e halo ciano. A onda no chão se expande a partir do ponto confirmado. Preserve a silhueta no modo emissivo e faça um ensaio de sobreposição.'
    }
  };

  function useReferences(entry) {
    return entry.images.map(image => `${image.label} (${image.kind.toLowerCase()})`).join(', ');
  }

  function acceptance(terms) {
    const groups = new Set(terms.map(term => term.id.split('.')[0]));
    const checks = [];
    if (['slash', 'trail', 'cast', 'impact', 'hud', 'compor', 'arma'].some(group => groups.has(group))) {
      checks.push('Capture antes, preparo, pico e dissipação em primeira pessoa e de longe. Compare oclusão e ordem das camadas. Para combate sincronizado, confirme cada golpe em dois clientes e verifique cancelamento.');
    }
    if (['clima', 'ambiente', 'agua', 'luz', 'mob'].some(group => groups.has(group))) {
      checks.push('Compare a mesma cena com o efeito ligado e desligado. Confira condição de entrada/saída, parede, ângulos relevantes e queda de densidade à distância.');
    }
    if (groups.has('arte')) checks.push('Confira a arte a 1×, alpha, UV, pivô, dimensões e formato consumido pelo jogo.');
    if (terms.some(term => /bloom|colossal|reflexo|refratado/.test(term.id))) {
      checks.push('Teste Fabulous e fallback sem pós-processamento. Meça p95 em cenas equivalentes e verifique recarga de recursos.');
    }
    return checks.join('\n');
  }

  function compilePrompt(terms, intent) {
    const pieces = [
      terms.length ? `VFX: ${terms.map(term => term.id).join(' + ')}` : 'VFX:',
      'Crie e integre o efeito no projeto Minecraft Java NeoForge 1.21.1 com as skills minecraft-neoforge-vfx e, quando houver rig ou clipe, minecraft-neoforge-animation.',
      intent,
      'Direção de arte. Use materiais legíveis na escala de Minecraft, formas em blocos, pixels agrupados e uma paleta curta. Faça arte original. Consulte a galeria local e derive composição, ritmo e contraste dos exemplos.',
      'Abra C:/Projetos/criador de skills/referencias-visuais/codigo/INDEX.md e a receita que corresponde aos termos. Use o contrato de arte, a rota do runtime e a prova da receita para compor a primeira entrega. Crie forma, paleta e ritmo adequados à proposta.',
      terms.map(term => [
        `[${term.id}] ${term.title}`,
        `Visual — ${term.visual}`,
        `Âncora — ${term.anchor}`,
        `Fases — ${term.timing}`,
        `Arquitetura — ${term.runtime}`,
        `Recurso — ${term.asset}`,
        `Referências — ${useReferences(term)}.`
      ].join('\n')).join('\n\n'),
      'Para combinar termos, use o pedido como direção final. Compartilhe um relógio para a mesma ação, confirme uma âncora por camada, preserve o sinal principal e explicite valores inferidos. Separar lógica autoritativa, simulação visual e desenho facilita render, sincronização e limpeza.',
      'Entregue código e recursos ligados ao ponto de entrada real do mod. Gere o modelo editável ou a textura final pertinente e valide no jogo com minecraft-testing quando disponível.',
      acceptance(terms)
    ];
    return pieces.filter(Boolean).join('\n\n');
  }

  function artPrompt(entry) {
    return [
      `Crie arte original para “${entry.title}” em Minecraft Java.`,
      `Formato e produção — ${entry.asset}.`,
      `Leitura visual — ${entry.visual}.`,
      `Enquadramento e pivô — ${entry.anchor}.`,
      'Use textura de baixa resolução legível a 1×, clusters de pixels e uma paleta curta. Preserve as margens e o canal alpha onde o material exigir. Entregue apenas o recurso plano ou modelo editável pedido, com medidas compatíveis com o runtime.'
    ].join('\n');
  }

  function renderList() {
    const query = normalize(el('search').value.trim()).split(/\s+/).filter(Boolean);
    const cat = el('category').value;
    const visible = entries.filter(entry => {
      const haystack = normalize([entry.id, entry.title, entry.tags, entry.visual, entry.category].join(' '));
      return (!cat || entry.category === cat) && query.every(word => haystack.includes(word));
    });
    el('resultCount').textContent = visible.length ? `${visible.length} de ${entries.length} termos` : 'Nenhum termo encontrado.';
    el('termList').replaceChildren(...visible.map(entry => {
      const item = node('li');
      const link = node('a');
      link.href = `#${entry.id}`;
      link.dataset.id = entry.id;
      if (entry === active) link.setAttribute('aria-current', 'true');
      link.append(node('code', entry.id), node('span', entry.title));
      item.append(link);
      return item;
    }));
  }

  function showTerm(entry) {
    active = entry;
    el('termCode').textContent = entry.id;
    el('termTitle').textContent = entry.title;
    el('termVisual').textContent = entry.visual;
    el('termSpecs').replaceChildren(...[
      ['Posicionamento', entry.anchor], ['Fases', entry.timing], ['Arquitetura', entry.runtime], ['Arte e formato', entry.asset]
    ].flatMap(([label, value]) => [node('dt', label), node('dd', value)]));
    el('termImages').replaceChildren(...entry.images.map(image => {
      const figure = node('figure');
      const link = node('a');
      link.href = image.path;
      link.target = '_blank';
      link.rel = 'noopener';
      const img = node('img');
      img.src = image.path;
      img.alt = `${image.label}. ${image.caption}`;
      link.append(img);
      const caption = node('figcaption');
      caption.append(node('b', image.label), node('span', image.caption), node('small', image.kind));
      figure.append(link, caption);
      return figure;
    }));
    el('basePrompt').textContent = compilePrompt([entry], '');
    el('artPrompt').textContent = artPrompt(entry);
    for (const link of el('termList').querySelectorAll('a')) {
      if (link.dataset.id === entry.id) link.setAttribute('aria-current', 'true');
      else link.removeAttribute('aria-current');
    }
    syncAdd();
  }

  function syncAdd() {
    const included = selected.includes(active.id);
    el('addTerm').textContent = included ? 'Remover do briefing' : 'Adicionar ao briefing';
    el('addTerm').setAttribute('aria-pressed', String(included));
  }

  function renderBriefing() {
    el('cartCount').textContent = selected.length;
    const chips = selected.map(id => {
      const item = node('li');
      const button = node('button', `${id} ×`);
      button.type = 'button';
      button.setAttribute('aria-label', `Remover ${id}`);
      button.addEventListener('click', () => {
        selected = selected.filter(value => value !== id);
        renderBriefing();
      });
      item.append(button);
      return item;
    });
    el('selectedTerms').replaceChildren(...chips);
    const intent = el('intent').value.trim();
    el('combinedPrompt').textContent = selected.length || intent
      ? compilePrompt(selected.map(id => lookup.get(id)), intent)
      : 'Adicione termos do vocabulário ou escolha um exemplo.';
    syncAdd();
  }

  async function copyText(id) {
    const value = el(id).textContent;
    let copied = false;
    try {
      await navigator.clipboard.writeText(value);
      copied = true;
    } catch {
      const range = document.createRange();
      range.selectNodeContents(el(id));
      const selection = window.getSelection();
      selection.removeAllRanges();
      selection.addRange(range);
      try { copied = document.execCommand('copy'); } catch { /* Selection remains for manual copy. */ }
      if (copied) selection.removeAllRanges();
    }
    el('status').textContent = copied ? 'Prompt copiado.' : 'Texto selecionado. Pressione Ctrl+C para copiar.';
    el('status').hidden = false;
    clearTimeout(statusTimer);
    statusTimer = setTimeout(() => { el('status').hidden = true; }, 2300);
  }

  const termFromHash = () => lookup.get(location.hash.slice(1));
  for (const category of categories) {
    const option = node('option', category);
    option.value = category;
    el('category').append(option);
  }
  el('total').textContent = `${entries.length} palavras-chave`;
  el('search').addEventListener('input', renderList);
  el('category').addEventListener('change', renderList);
  el('termList').addEventListener('click', event => {
    const link = event.target.closest('a[data-id]');
    if (!link || event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
    event.preventDefault();
    history.pushState(null, '', link.hash);
    showTerm(lookup.get(link.dataset.id));
    if (matchMedia('(max-width: 635px)').matches) el('detail').scrollIntoView();
  });
  window.addEventListener('hashchange', () => {
    const fromHash = termFromHash();
    if (fromHash) {
      showTerm(fromHash);
      el('detail').scrollIntoView();
    }
  });
  el('addTerm').addEventListener('click', () => {
    if (selected.includes(active.id)) selected = selected.filter(id => id !== active.id);
    else selected.push(active.id);
    renderBriefing();
  });
  el('intent').addEventListener('input', renderBriefing);
  el('clearTerms').addEventListener('click', () => { selected = []; renderBriefing(); });
  document.querySelectorAll('[data-preset]').forEach(button => {
    button.addEventListener('click', () => {
      const preset = presets[button.dataset.preset];
      selected = [...preset.terms];
      el('intent').value = preset.intent;
      renderBriefing();
    });
  });
  document.querySelectorAll('[data-copy]').forEach(button => {
    button.addEventListener('click', () => copyText(button.dataset.copy));
  });

  const fromHash = termFromHash();
  renderList();
  showTerm(fromHash || active);
  renderBriefing();
  if (fromHash) requestAnimationFrame(() => el('detail').scrollIntoView());
})();

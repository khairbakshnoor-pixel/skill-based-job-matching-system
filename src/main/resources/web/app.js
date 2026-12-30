const state = {
  candidates: [],
  jobs: [],
  matches: [],
  graph: { nodes: [], edges: [] },
  network: null,
  nodeSet: null,
  edgeSet: null,
  algorithm: null,
  stepIndex: 0,
  autoPlayTimer: null
};
const staticDemo = window.SKILLBRIDGE_STATIC_DEMO === true;
const PAKISTAN_DATASET_CITATION =
  "Pakistan's Job Market v1 · Kaggle · Zeeshan-ul-hassan Usmani · https://www.kaggle.com/datasets/zusmani/pakistans-job-market · Data files © Original Authors";
const toast = document.querySelector('#toast');
let toastTimer;
if (staticDemo) {
  document.querySelector('#demo-mode-notice').hidden = false;
  document.querySelectorAll('#candidate-dataset-form input, #candidate-dataset-form select, #candidate-dataset-form button')
    .forEach(control => { control.disabled = true; });
}

async function request(path, options = {}) {
  const response = await fetch(path, {
    headers: { 'Content-Type': 'application/json' },
    ...options
  });
  const payload = await response.json();
  if (!response.ok) throw new Error(payload.error || `Request failed (${response.status}).`);
  return payload;
}

function showToast(message, isError = false) {
  toast.textContent = message;
  toast.classList.toggle('error', isError);
  toast.classList.add('visible');
  window.clearTimeout(toastTimer);
  toastTimer = window.setTimeout(() => toast.classList.remove('visible'), 3200);
}

function makeElement(tag, className, text) {
  const element = document.createElement(tag);
  if (className) element.className = className;
  if (text !== undefined) element.textContent = text;
  return element;
}

function renderSkills(container, skills) {
  const wrapper = makeElement('div', 'skill-tags');
  for (const skill of skills) wrapper.append(makeElement('span', 'skill-tag', skill));
  container.append(wrapper);
}

function renderCandidates() {
  const container = document.querySelector('#candidate-list');
  container.replaceChildren();
  document.querySelector('#candidate-list-count').textContent = state.candidates.length;
  document.querySelector('#candidate-count').textContent = state.candidates.length;
  if (!state.candidates.length) {
    container.append(makeElement('div', 'empty-state', 'No candidates yet. Add a profile to get started.'));
    return;
  }
  for (const candidate of state.candidates) {
    const card = makeElement('article', 'record-card');
    const details = makeElement('div');
    details.append(makeElement('h3', '', candidate.name));
    const category = candidate.category || 'Not specified';
    const sourceHint = candidate.source && candidate.source !== 'User-entered' ? ' · Local CSV' : '';
    details.append(makeElement('div', 'record-meta',
      `${category} · ${candidate.education} · ${candidate.experience}${sourceHint}`));
    renderSkills(details, candidate.skills);
    const remove = makeElement('button', 'delete-button', 'Remove');
    remove.type = 'button';
    remove.dataset.entity = 'candidate';
    remove.dataset.id = candidate.id;
    remove.setAttribute('aria-label', `Remove candidate ${candidate.name}`);
    card.append(details, remove);
    container.append(card);
  }
}

function renderJobs() {
  const container = document.querySelector('#job-list');
  container.replaceChildren();
  document.querySelector('#job-list-count').textContent = state.jobs.length;
  document.querySelector('#job-count').textContent = state.jobs.length;
  if (!state.jobs.length) {
    container.append(makeElement('div', 'empty-state', 'No jobs yet. Add an opportunity to compare skills.'));
    return;
  }
  for (const job of state.jobs) {
    const card = makeElement('article', 'record-card');
    const details = makeElement('div');
    details.append(makeElement('h3', '', job.title));
      details.append(makeElement('div', 'record-meta', `${job.company} · ${job.experienceRequirements} · ${job.source}`));
    renderSkills(details, job.requiredSkills);
    const remove = makeElement('button', 'delete-button', 'Remove');
    remove.type = 'button';
    remove.dataset.entity = 'job';
    remove.dataset.id = job.id;
    remove.setAttribute('aria-label', `Remove job ${job.title}`);
    card.append(details, remove);
    container.append(card);
  }
}

function fillCandidateSelect(select, placeholder, selectedValue, chooseFirst = false) {
  select.replaceChildren(new Option(placeholder, ''));
  for (const candidate of state.candidates) {
    select.add(new Option(candidate.name, candidate.id));
  }
  if (state.candidates.some(candidate => candidate.id === selectedValue)) {
    select.value = selectedValue;
  } else if (chooseFirst && state.candidates.length) {
    select.value = state.candidates[0].id;
  }
}

function renderCandidateFilters() {
  const matchFilter = document.querySelector('#candidate-filter');
  const algorithmFilter = document.querySelector('#algorithm-candidate');
  const matchSelected = matchFilter.value;
  const algorithmSelected = algorithmFilter.value;
  fillCandidateSelect(matchFilter, 'All candidates', matchSelected);
  fillCandidateSelect(algorithmFilter, 'Select a candidate', algorithmSelected, true);
}

function renderMatches() {
  const body = document.querySelector('#match-table');
  const graphBody = document.querySelector('#graph-table');
  const filter = document.querySelector('#candidate-filter').value;
  const matches = filter ? state.matches.filter(match => match.candidateId === filter) : state.matches;
  document.querySelector('#match-count').textContent = state.graph.edges.length;
  body.replaceChildren();
  graphBody.replaceChildren();

  if (!matches.length) {
    const row = body.insertRow();
    const cell = row.insertCell();
    cell.colSpan = 5;
    cell.className = 'table-empty';
    cell.textContent = state.candidates.length && state.jobs.length
      ? 'No shared skills for this selection yet.'
      : 'Add candidate and job skills to see recommendations.';
  }
  for (const match of matches) {
    const row = body.insertRow();
    row.insertCell().textContent = match.candidateName;
    row.insertCell().textContent = `${match.jobTitle} · ${match.company}`;
    row.insertCell().append(makeElement('span', 'match-percent', `${match.weight}%`));
    row.insertCell().className = 'skill-cell';
    row.cells[3].textContent = match.matchedSkills.join(', ');
    row.insertCell().className = 'skill-cell';
    row.cells[4].textContent = match.missingSkills.length ? match.missingSkills.join(', ') : 'None';
  }

  if (!state.graph.edges.length) {
    const row = graphBody.insertRow();
    const cell = row.insertCell();
    cell.colSpan = 3;
    cell.className = 'table-empty';
    cell.textContent = 'No matching edges yet.';
  }
  for (const edge of state.graph.edges) {
    const from = state.graph.nodes.find(node => node.id === edge.from);
    const to = state.graph.nodes.find(node => node.id === edge.to);
    const row = graphBody.insertRow();
    row.insertCell().textContent = from ? from.label : 'Candidate';
    row.insertCell().textContent = to ? to.label : 'Job';
    row.insertCell().textContent = edge.label;
  }
}

function renderNetwork() {
  const message = document.querySelector('#network-message');
  const container = document.querySelector('#network');
  document.querySelector('#graph-candidate-count').textContent =
    state.graph.nodes.filter(node => node.type === 'candidate').length;
  document.querySelector('#graph-job-count').textContent =
    state.graph.nodes.filter(node => node.type === 'job').length;
  document.querySelector('#graph-edge-count').textContent = state.graph.edges.length;
  if (!window.vis || !window.vis.Network || !window.vis.DataSet) {
    message.textContent = 'Graph renderer could not load. Check the internet connection used for the Vis.js Network CDN.';
    return;
  }
  const candidates = state.graph.nodes.filter(node => node.type === 'candidate');
  const jobs = state.graph.nodes.filter(node => node.type === 'job');
  const nodes = [];
  candidates.forEach((node, index) => {
    nodes.push({
      ...node,
      x: -250,
      y: (index - (candidates.length - 1) / 2) * 76,
      fixed: { x: true, y: true },
      shape: 'dot',
      size: 23,
      color: { background: '#6e99f2', border: '#a9c2ff', highlight: { background: '#6e99f2', border: '#d3e0ff' } },
      font: { color: '#ffffff', size: 12, face: 'Arial' },
      borderWidth: 2
    });
  });
  jobs.forEach((node, index) => {
    nodes.push({
      ...node,
      x: 250,
      y: (index - (jobs.length - 1) / 2) * 76,
      fixed: { x: true, y: true },
      shape: 'box',
      margin: 11,
      color: { background: '#edae3b', border: '#ffd37f', highlight: { background: '#edae3b', border: '#ffe8b7' } },
      font: { color: '#ffffff', size: 11, face: 'Arial' },
      borderWidth: 2
    });
  });
  const edges = state.graph.edges.map(edge => ({
    ...edge,
    id: `${edge.from}|${edge.to}`,
    color: { color: '#59677b', highlight: '#38c98b' },
    width: Math.max(1, Number(edge.weight) / 35),
    font: { color: '#c4cedc', size: 10, background: '#151e2d', strokeWidth: 0 }
  }));
  state.nodeSet = new vis.DataSet(nodes);
  state.edgeSet = new vis.DataSet(edges);
  const data = { nodes: state.nodeSet, edges: state.edgeSet };
  const options = {
    physics: { enabled: false },
    interaction: { hover: true, dragNodes: false, zoomView: true },
    edges: { smooth: false, selectionWidth: 2 },
    nodes: { shadow: { enabled: true, color: '#00000066', size: 5, x: 0, y: 2 } }
  };
  if (!state.network) {
    state.network = new vis.Network(container, data, options);
    state.network.on('selectNode', params => {
      const selected = state.graph.nodes.find(node => node.id === params.nodes[0]);
      if (selected && selected.type === 'candidate') {
        document.querySelector('#algorithm-candidate').value = selected.entityId;
      }
    });
  } else {
    state.network.setData(data);
  }
  state.network.fit({ animation: { duration: 250, easingFunction: 'easeInOutQuad' } });
  message.textContent = 'Select a candidate node to set it as the traversal start. Pan/zoom is available.';
  if (state.algorithm) showAlgorithmStep();
}

function clearAlgorithm() {
  stopAutoPlay();
  state.algorithm = null;
  state.stepIndex = 0;
  document.querySelector('#algorithm-step').replaceChildren(
    makeElement('strong', '', 'Ready to explore'),
    makeElement('span', '', 'Select a candidate and choose an algorithm to see its steps.')
  );
  document.querySelector('#algorithm-summary').textContent = '';
  document.querySelector('#step-count').textContent = 'No algorithm run yet';
  document.querySelector('#previous-step').disabled = true;
  document.querySelector('#next-step').disabled = true;
  document.querySelector('#reset-steps').disabled = true;
  renderAssignmentTable(null);
  highlightNetwork(null);
}

function stopAutoPlay() {
  if (state.autoPlayTimer !== null) {
    window.clearInterval(state.autoPlayTimer);
    state.autoPlayTimer = null;
  }
  const button = document.querySelector('#auto-play');
  if (button) {
    button.textContent = 'Auto play';
    button.setAttribute('aria-pressed', 'false');
  }
}

function toggleAutoPlay() {
  if (state.autoPlayTimer !== null) {
    stopAutoPlay();
    return;
  }
  if (!state.algorithm || state.algorithm.result.steps.length < 2) return;
  if (state.stepIndex >= state.algorithm.result.steps.length - 1) state.stepIndex = 0;
  state.autoPlayTimer = window.setInterval(() => {
    if (!state.algorithm || state.stepIndex >= state.algorithm.result.steps.length - 1) {
      stopAutoPlay();
      showAlgorithmStep();
      return;
    }
    state.stepIndex++;
    showAlgorithmStep();
  }, 900);
  showAlgorithmStep();
}

function currentAlgorithmStep() {
  return state.algorithm && state.algorithm.result.steps[state.stepIndex];
}

function showAlgorithmStep() {
  if (!state.algorithm) return;
  const { type, result } = state.algorithm;
  const step = currentAlgorithmStep();
  const stepCount = result.steps.length;
  if (state.autoPlayTimer !== null && state.stepIndex >= stepCount - 1) stopAutoPlay();
  document.querySelector('#run-bfs').classList.toggle('algorithm-active', type === 'BFS');
  document.querySelector('#run-dfs').classList.toggle('algorithm-active', type === 'DFS');
  document.querySelector('#run-matching').classList.toggle('algorithm-active', type === 'Kuhn maximum matching');
  const stepBox = document.querySelector('#algorithm-step');
  const stepNumber = step ? step.stepNumber : 0;
  stepBox.replaceChildren();
  stepBox.append(makeElement('strong', '', step
    ? `${type} · Step ${stepNumber} of ${stepCount}`
    : `${type} · No steps`));
  stepBox.append(makeElement('span', '', step ? step.description : 'There are no graph operations to display.'));
  if (step) {
    const currentId = step.currentNode ? step.currentNode.id
      : step.currentCandidateId ? `candidate:${step.currentCandidateId}` : null;
    const current = state.graph.nodes.find(node => node.id === currentId);
    if (current) stepBox.append(makeElement('span', 'step-detail', `Current node: ${current.label}`));
    if (step.selectedEdge) {
      const from = state.graph.nodes.find(node => node.id === step.selectedEdge.from);
      const to = state.graph.nodes.find(node => node.id === step.selectedEdge.to);
      if (from && to) stepBox.append(makeElement('span', 'step-detail', `Selected edge: ${from.label} — ${to.label}`));
    }
  }

  if (type === 'BFS' || type === 'DFS') {
    const visited = step ? step.visitedNodes : result.visitedNodes;
    const visitedLabels = visited.map(id => {
      const node = state.graph.nodes.find(item => item.id === id);
      return node ? node.label : id;
    });
    const queueLabels = step && step.queue ? step.queue.map(id => {
      const node = state.graph.nodes.find(item => item.id === id);
      return node ? node.label : id;
    }) : [];
    document.querySelector('#algorithm-summary').textContent =
      `Traversal order: ${result.traversalOrder.map(id => {
        const node = state.graph.nodes.find(item => item.id === id);
        return node ? node.label : id;
      }).join(' → ')} · Visited so far: ${visitedLabels.join(', ') || 'none'}`
      + (type === 'BFS' ? ` · Queue: ${queueLabels.join(', ') || 'empty'}` : '');
    renderAssignmentTable(null);
  } else {
    const matches = step ? step.matching : result.assignments;
    document.querySelector('#algorithm-summary').textContent =
      `Maximum cardinality: ${result.maximumAssignments} assignment(s) · Showing ${matches.length} assignment(s) at this step.`;
    renderAssignmentTable(result);
  }
  document.querySelector('#step-count').textContent = step
    ? `Step ${stepNumber} / ${stepCount}`
    : 'No steps to display';
  document.querySelector('#previous-step').disabled = !step || state.stepIndex === 0;
  document.querySelector('#next-step').disabled = !step || state.stepIndex >= stepCount - 1;
  const autoPlayButton = document.querySelector('#auto-play');
  autoPlayButton.disabled = !step || stepCount < 2;
  autoPlayButton.textContent = state.autoPlayTimer === null ? 'Auto play' : 'Pause';
  autoPlayButton.setAttribute('aria-pressed', String(state.autoPlayTimer !== null));
  document.querySelector('#reset-steps').disabled = !step || state.stepIndex === 0;
  highlightNetwork(step);
}

function renderAssignmentTable(result) {
  const body = document.querySelector('#assignment-table');
  body.replaceChildren();
  if (!result) {
    const row = body.insertRow();
    const cell = row.insertCell();
    cell.colSpan = 4;
    cell.className = 'table-empty';
    cell.textContent = 'Run maximum matching to calculate assignments.';
    return;
  }
  const step = currentAlgorithmStep();
  const assignments = step ? step.matching : result.assignments;
  if (!assignments.length) {
    const row = body.insertRow();
    const cell = row.insertCell();
    cell.colSpan = 4;
    cell.className = 'table-empty';
    cell.textContent = 'No assignments are available at this step.';
    return;
  }
  for (const assignment of assignments) {
    const row = body.insertRow();
    row.className = 'assignment-row';
    row.insertCell().textContent = assignment.candidateName;
    row.insertCell().textContent = `${assignment.jobTitle} · ${assignment.company}`;
    row.insertCell().textContent = `${assignment.weight}%`;
    row.insertCell().textContent = assignment.matchedSkills.join(', ');
  }
}

function highlightNetwork(step) {
  if (!state.nodeSet || !state.edgeSet) return;
  const visited = new Set(step && step.visitedNodes ? step.visitedNodes : []);
  const currentNode = step && step.currentNode ? step.currentNode.id
    : step && step.currentCandidateId ? `candidate:${step.currentCandidateId}` : null;
  const matching = step && step.matching
    ? step.matching
    : step && step.assignments ? step.assignments : [];
  const matchedEdges = new Set(matching.map(item => `candidate:${item.candidateId}|job:${item.jobId}`));
  const selected = step && step.selectedEdge;
  const selectedEdgeId = selected ? `${selected.from}|${selected.to}` : null;
  for (const node of state.graph.nodes) {
    const isCurrent = node.id === currentNode;
    const isVisited = visited.has(node.id);
    let background = node.type === 'candidate' ? '#6e99f2' : '#edae3b';
    let border = node.type === 'candidate' ? '#a9c2ff' : '#ffd37f';
    if (isVisited) {
      background = '#38c98b';
      border = '#a1f0cc';
    }
    if (isCurrent) {
      background = '#f5b941';
      border = '#ffe3a1';
    }
    state.nodeSet.update({
      id: node.id,
      color: { background, border, highlight: { background, border } },
      borderWidth: isCurrent ? 4 : 2
    });
  }
  for (const edge of state.graph.edges) {
    const id = `${edge.from}|${edge.to}`;
    const isSelected = id === selectedEdgeId;
    const isMatched = matchedEdges.has(id);
    state.edgeSet.update({
      id,
      color: { color: isSelected || isMatched ? '#38c98b' : '#59677b' },
      width: isSelected ? 4 : isMatched ? 3 : Math.max(1, Number(edge.weight) / 35)
    });
  }
}

async function runTraversal(kind) {
  stopAutoPlay();
  const candidateId = document.querySelector('#algorithm-candidate').value;
  if (!candidateId) {
    showToast('Add or select a candidate to start the traversal.', true);
    return;
  }
  try {
    const result = staticDemo
      ? await request('/api/algorithm', {
        method: 'POST',
        body: JSON.stringify({
          algorithm: kind.toLowerCase(),
          candidateId,
          candidates: state.candidates,
          jobs: state.jobs
        })
      })
      : await request(`/api/algorithms/${kind.toLowerCase()}?candidateId=${encodeURIComponent(candidateId)}`);
    state.algorithm = { type: kind, result };
    state.stepIndex = 0;
    showAlgorithmStep();
    showToast(`${kind} traversal is ready. Use Next to step through it.`);
  } catch (error) {
    showToast(error.message, true);
  }
}

async function runMatching() {
  stopAutoPlay();
  try {
    const result = staticDemo
      ? await request('/api/algorithm', {
        method: 'POST',
        body: JSON.stringify({
          algorithm: 'matching',
          candidates: state.candidates,
          jobs: state.jobs
        })
      })
      : await request('/api/matching');
    state.algorithm = { type: 'Kuhn maximum matching', result };
    state.stepIndex = 0;
    showAlgorithmStep();
    showToast(`Matching calculated: ${result.maximumAssignments} assignment(s).`);
  } catch (error) {
    showToast(error.message, true);
  }
}

async function refresh() {
  let candidates;
  let jobs;
  let matches;
  let graph;
  let stats;
  if (staticDemo) {
    candidates = readLocalRecords('skillbridge-candidates');
    jobs = readLocalRecords('skillbridge-jobs');
    const derived = await request('/api/graph', {
      method: 'POST',
      body: JSON.stringify({ candidates, jobs })
    });
    matches = derived.matches;
    graph = derived.graph;
    stats = derived.stats;
  } else {
    [candidates, jobs, matches, graph, stats] = await Promise.all([
      request('/api/candidates'),
      request('/api/jobs'),
      request('/api/matches'),
      request('/api/graph'),
      request('/api/stats')
    ]);
  }
  state.candidates = candidates;
  state.jobs = jobs;
  state.matches = matches;
  state.graph = graph;
  document.querySelector('#candidate-count').textContent = stats.totalCandidates;
  document.querySelector('#job-count').textContent = stats.totalJobs;
  document.querySelector('#match-count').textContent = stats.totalMatchingConnections;
  document.querySelector('#assignment-count').textContent = stats.totalSuccessfulAssignments;
  renderCandidates();
  renderJobs();
  renderCandidateFilters();
  renderMatches();
  renderNetwork();
}

function readSkills(value) {
  return value.split(',').map(skill => skill.trim()).filter(Boolean);
}

function convertCandidateDatasetCsv(text, limit) {
  const rows = parseCsvRows(text);
  const first = rows.next();
  if (first.done) throw new Error('The candidate CSV is empty.');
  const headers = first.value.map(value => value.trim().toLowerCase());
  const columns = {
    category: headers.indexOf('category'),
    skills: headers.indexOf('skills'),
    education: headers.indexOf('education'),
    experience: headers.indexOf('experience')
  };
  if (Object.values(columns).some(index => index < 0)) {
    throw new Error('CSV headers must include category, skills, education, and experience.');
  }

  const candidates = [];
  let eligibleCount = 0;
  let rowsWithoutSkills = 0;
  let rowNumber = 0;
  for (const row of rows) {
    rowNumber++;
    const skills = [...new Set((row[columns.skills] || '')
      .split(/[,;|]/)
      .map(skill => skill.trim().slice(0, 100))
      .filter(Boolean))];
    if (!skills.length) {
      rowsWithoutSkills++;
      continue;
    }
    eligibleCount++;
    if (candidates.length >= limit) continue;

    candidates.push({
      name: `Dataset Candidate ${rowNumber}`,
      category: (row[columns.category] || '').trim().slice(0, 100) || 'Not specified',
      education: (row[columns.education] || '').trim().slice(0, 120) || 'Not provided by dataset',
      experience: (row[columns.experience] || '').trim().slice(0, 80) || 'Not provided by dataset',
      skills
    });
  }
  if (!eligibleCount) throw new Error('No candidate rows contain skills in the expected CSV columns.');
  return { candidates, eligibleCount, rowsWithoutSkills };
}

function readLocalRecords(key) {
  const saved = localStorage.getItem(key);
  if (saved === null) return [];
  const records = JSON.parse(saved);
  if (!Array.isArray(records)) throw new Error(`Saved browser data for ${key} is invalid.`);
  return records;
}

function writeLocalRecords(key, records) {
  localStorage.setItem(key, JSON.stringify(records));
}

function createLocalId() {
  if (!crypto.randomUUID) throw new Error('This browser does not support secure record IDs.');
  return crypto.randomUUID();
}

function* parseCsvRows(text) {
  let row = [];
  let field = '';
  let quoted = false;
  const content = text.replace(/^\uFEFF/, '');
  for (let index = 0; index < content.length; index++) {
    const character = content[index];
    if (quoted) {
      if (character === '"' && content[index + 1] === '"') {
        field += '"';
        index++;
      } else if (character === '"') {
        quoted = false;
      } else {
        field += character;
      }
    } else if (character === '"' && field.length === 0) {
      quoted = true;
    } else if (character === ',') {
      row.push(field);
      field = '';
    } else if (character === '\n' || character === '\r') {
      row.push(field);
      if (row.some(value => value.trim())) yield row;
      row = [];
      field = '';
      if (character === '\r' && content[index + 1] === '\n') index++;
    } else {
      field += character;
    }
  }
  if (quoted) throw new Error('The CSV has an unfinished quoted field.');
  row.push(field);
  if (row.some(value => value.trim())) yield row;
}

function parseCsv(text) {
  return [...parseCsvRows(text)];
}

const PAKISTAN_JOB_SKILLS = [
  { name: 'C#', pattern: /(^|[^a-z0-9])c\s*#([^a-z0-9]|$)/i },
  { name: 'C++', pattern: /(^|[^a-z0-9])c\+\+([^a-z0-9]|$)/i },
  { name: '.NET', pattern: /(^|[^a-z0-9])\.net([^a-z0-9]|$)/i },
  { name: 'ASP.NET', pattern: /\basp\.net\b/i },
  { name: 'JavaScript', pattern: /\bjavascript\b/i },
  { name: 'TypeScript', pattern: /\btypescript\b/i },
  { name: 'Java', pattern: /\bjava\b/i },
  { name: 'Python', pattern: /\bpython\b/i },
  { name: 'PHP', pattern: /\bphp\b/i },
  { name: 'Ruby on Rails', pattern: /\bruby on rails\b|\brails\b/i },
  { name: 'SQL', pattern: /\bsql\b|\bmysql\b|\bpostgresql\b|\bsql server\b/i },
  { name: 'MySQL', pattern: /\bmysql\b/i },
  { name: 'PostgreSQL', pattern: /\bpostgresql\b|\bpostgres\b/i },
  { name: 'MongoDB', pattern: /\bmongodb\b/i },
  { name: 'HTML', pattern: /\bhtml5?\b/i },
  { name: 'CSS', pattern: /\bcss3?\b/i },
  { name: 'jQuery', pattern: /\bjquery\b/i },
  { name: 'React Native', pattern: /\breact native\b/i },
  { name: 'React', pattern: /\breact(?:\.js)?\b/i },
  { name: 'Angular', pattern: /\bangular(?:js)?\b/i },
  { name: 'Vue.js', pattern: /\bvue(?:\.js)?\b/i },
  { name: 'Node.js', pattern: /\bnode(?:\.js)?\b/i },
  { name: 'Laravel', pattern: /\blaravel\b/i },
  { name: 'WordPress', pattern: /\bwordpress\b/i },
  { name: 'Shopify', pattern: /\bshopify\b/i },
  { name: 'Flutter', pattern: /\bflutter\b/i },
  { name: 'Dart', pattern: /\bdart\b/i },
  { name: 'Android', pattern: /\bandroid\b/i },
  { name: 'iOS', pattern: /\bios\b/i },
  { name: 'Swift', pattern: /\bswift\b/i },
  { name: 'Kotlin', pattern: /\bkotlin\b/i },
  { name: 'Git', pattern: /\bgit\b/i },
  { name: 'Linux', pattern: /\blinux\b|\bubuntu\b/i },
  { name: 'Docker', pattern: /\bdocker\b/i },
  { name: 'AWS', pattern: /\baws\b|\bamazon web services\b/i },
  { name: 'Azure', pattern: /\bazure\b/i },
  { name: 'REST API', pattern: /\brest(?:ful)? apis?\b/i },
  { name: 'Selenium', pattern: /\bselenium\b/i },
  { name: 'Excel', pattern: /\bexcel\b/i },
  { name: 'Microsoft Office', pattern: /\bms office\b|\bmicrosoft office\b/i },
  { name: 'Data Entry', pattern: /\bdata entry\b/i },
  { name: 'Data Analysis', pattern: /\bdata analys(?:is|t)\b/i },
  { name: 'Power BI', pattern: /\bpower bi\b/i },
  { name: 'Tableau', pattern: /\btableau\b/i },
  { name: 'AutoCAD', pattern: /\bautocad\b/i },
  { name: 'Photoshop', pattern: /\bphotoshop\b/i },
  { name: 'Illustrator', pattern: /\billustrator\b/i },
  { name: 'Graphic Design', pattern: /\bgraphic design(?:er)?\b/i },
  { name: 'SEO', pattern: /\bseo\b/i },
  { name: 'Digital Marketing', pattern: /\bdigital marketing\b/i },
  { name: 'Social Media Marketing', pattern: /\bsocial media marketing\b/i },
  { name: 'Content Writing', pattern: /\bcontent writ(?:ing|er)\b/i },
  { name: 'Sales', pattern: /\bsales?\b|\bselling\b/i },
  { name: 'Customer Service', pattern: /\bcustomer service\b|\bcustomer support\b/i },
  { name: 'Communication', pattern: /\bcommunication skills?\b/i },
  { name: 'Accounting', pattern: /\baccount(?:ing|ant|ancy)\b/i },
  { name: 'QuickBooks', pattern: /\bquickbooks\b/i },
  { name: 'Human Resources', pattern: /\bhuman resources?\b|\bhr\b/i },
  { name: 'Recruitment', pattern: /\brecruit(?:ment|er|ing)\b/i },
  { name: 'Project Management', pattern: /\bproject management\b/i },
  { name: 'Networking', pattern: /\bnetworking\b/i },
  { name: 'CCNA', pattern: /\bccna\b/i },
  { name: 'English', pattern: /\benglish\b/i },
  { name: 'Urdu', pattern: /\burdu\b/i }
];

function extractPakistanJobSkills(text) {
  return PAKISTAN_JOB_SKILLS
    .filter(skill => skill.pattern.test(text))
    .map(skill => skill.name);
}

function convertPakistanJobsCsv(text, limit) {
  const rows = parseCsv(text);
  if (rows.length < 2) throw new Error('The Pakistan jobs CSV must contain a header and job rows.');
  const headers = rows[0].map(value => value.trim().toLowerCase());
  const columns = {
    title: headers.indexOf('job name'),
    company: headers.indexOf('company name'),
    experience: headers.indexOf('experience required'),
    department: headers.indexOf('department'),
    description: headers.indexOf('jd'),
    city: headers.indexOf('city'),
    postedDate: headers.indexOf('date posted')
  };
  if (columns.title < 0 || columns.description < 0) {
    throw new Error('CSV headers must include Job Name and JD, as in the Pakistan job dataset.');
  }

  const seen = new Set();
  const eligibleJobs = [];
  let rowsWithoutSkills = 0;
  let duplicateRows = 0;
  for (const row of rows.slice(1)) {
    const title = (row[columns.title] || '').trim();
    const description = row[columns.description] || '';
    const department = columns.department < 0 ? '' : (row[columns.department] || '').trim();
    const requiredSkills = extractPakistanJobSkills(`${title} ${description}`);
    if (!title || !requiredSkills.length) {
      rowsWithoutSkills++;
      continue;
    }

    const company = columns.company < 0
      ? 'Company not provided'
      : (row[columns.company] || '').trim() || 'Company not provided';
    const duplicateKey = `${company.toLocaleLowerCase()}|${title.toLocaleLowerCase()}`;
    if (seen.has(duplicateKey)) {
      duplicateRows++;
      continue;
    }
    seen.add(duplicateKey);
    eligibleJobs.push({
      company,
      title,
      requiredSkills,
      experienceRequirements: columns.experience < 0
        ? 'Not specified' : (row[columns.experience] || '').trim() || 'Not specified',
      department,
      city: columns.city < 0 ? '' : (row[columns.city] || '').trim(),
      postedDate: columns.postedDate < 0 ? '' : (row[columns.postedDate] || '').trim()
    });
  }
  if (!eligibleJobs.length) {
    throw new Error('No job rows contained a skill keyword recognized by the importer.');
  }
  return {
    jobs: eligibleJobs.slice(0, limit),
    eligibleCount: eligibleJobs.length,
    rowsWithoutSkills,
    duplicateRows
  };
}

function convertEscoCsv(text) {
  const rows = parseCsv(text);
  if (rows.length < 2) throw new Error('The CSV must include a header and at least one occupation.');
  const headers = rows[0].map(value => value.trim().toLowerCase());
  const occupationColumn = headers.indexOf('occupation');
  const skillsColumn = headers.indexOf('skills');
  if (occupationColumn < 0 || skillsColumn < 0) {
    throw new Error('CSV headers must include occupation and skills.');
  }
  const occupations = rows.slice(1).map((row, index) => {
    const occupation = (row[occupationColumn] || '').trim();
    const skills = (row[skillsColumn] || '').split('|').map(skill => skill.trim()).filter(Boolean);
    if (!occupation || skills.length === 0) {
      throw new Error(`CSV row ${index + 2} needs an occupation name and at least one skill.`);
    }
    return { occupation, skills };
  });
  if (occupations.length > 250) throw new Error('Import a maximum of 250 occupation rows at a time.');
  return occupations;
}

document.querySelector('#dataset-form').addEventListener('submit', async event => {
  event.preventDefault();
  const form = event.currentTarget;
  const fields = new FormData(form);
  const file = fields.get('datasetFile');
  try {
    if (!file || file.size === 0) throw new Error('Choose a prepared CSV file.');
    if (file.size > 2_000_000) throw new Error('The CSV file must be smaller than 2 MB.');
    const occupations = convertEscoCsv(await file.text());
    let importedCount;
    if (staticDemo) {
      const release = String(fields.get('release')).trim();
      const sourceUrl = new URL(String(fields.get('sourceUrl')));
      if (sourceUrl.protocol !== 'https:') throw new Error('Use the official HTTPS ESCO download URL.');
      const importedJobs = occupations.map(occupation => ({
        id: createLocalId(),
        company: 'ESCO',
        title: occupation.occupation,
        requiredSkills: occupation.skills,
        experienceRequirements: 'Not specified by ESCO',
        source: `ESCO ${release} · European Commission · ${sourceUrl.href}`
      }));
      const existingTitles = new Set(state.jobs
        .filter(job => job.company.toLocaleLowerCase() === 'esco')
        .map(job => job.title.toLocaleLowerCase()));
      for (const importedJob of importedJobs) {
        const key = importedJob.title.toLocaleLowerCase();
        if (existingTitles.has(key)) throw new Error(`ESCO occupation already exists: ${importedJob.title}`);
        existingTitles.add(key);
      }
      writeLocalRecords('skillbridge-jobs', [...state.jobs, ...importedJobs]);
      importedCount = importedJobs.length;
    } else {
      const result = await request('/api/dataset/esco/import', {
        method: 'POST',
        body: JSON.stringify({
          release: fields.get('release'),
          sourceUrl: fields.get('sourceUrl'),
          occupations
        })
      });
      importedCount = result.importedCount;
    }
    form.reset();
    clearAlgorithm();
    await refresh();
    showToast(`Imported ${importedCount} ESCO occupation(s).`);
  } catch (error) {
    showToast(error.message, true);
  }
});

document.querySelector('#pakistan-jobs-form').addEventListener('submit', async event => {
  event.preventDefault();
  const form = event.currentTarget;
  const fields = new FormData(form);
  try {
    const file = fields.get('pakistanFile');
    const limit = Number(fields.get('limit'));
    if (!file || file.size === 0) throw new Error('Choose the Pakistan job dataset CSV.');
    if (file.size > 5_000_000) throw new Error('The dataset CSV must be smaller than 5 MB.');
    if (!Number.isInteger(limit) || limit < 1 || limit > 100) {
      throw new Error('Choose an import limit between 1 and 100 jobs.');
    }

    const converted = convertPakistanJobsCsv(await file.text(), limit);
    let importedCount;
    let duplicateCount;
    if (staticDemo) {
      const availableSlots = 100 - state.jobs.length;
      if (availableSlots <= 0) throw new Error('The public demo already has 100 jobs; remove some before importing.');
      const existing = new Set(state.jobs.map(job =>
        `${job.company.toLocaleLowerCase()}|${job.title.toLocaleLowerCase()}`));
      const importedJobs = [];
      duplicateCount = converted.duplicateRows;
      for (const job of converted.jobs) {
        const key = `${job.company.toLocaleLowerCase()}|${job.title.toLocaleLowerCase()}`;
        if (existing.has(key)) {
          duplicateCount++;
          continue;
        }
        if (importedJobs.length >= availableSlots) break;
        existing.add(key);
        importedJobs.push({
          ...job,
          id: createLocalId(),
          source: `${PAKISTAN_DATASET_CITATION} · Department: ${job.department || 'Not specified'} · City: ${job.city || 'Not specified'} · Posted: ${job.postedDate || 'Not specified'}`
        });
      }
      writeLocalRecords('skillbridge-jobs', [...state.jobs, ...importedJobs]);
      importedCount = importedJobs.length;
    } else {
      const result = await request('/api/dataset/pakistan/import', {
        method: 'POST',
        body: JSON.stringify({ jobs: converted.jobs })
      });
      importedCount = result.importedCount;
      duplicateCount = converted.duplicateRows + result.duplicateCount;
    }

    form.reset();
    clearAlgorithm();
    await refresh();
    const rowsOutsideBatch = Math.max(0, converted.eligibleCount - converted.jobs.length);
    const batchNotice = rowsOutsideBatch
      ? ` ${rowsOutsideBatch} more eligible rows were outside this batch.`
      : '';
    showToast(`Imported ${importedCount} jobs; skipped ${duplicateCount} duplicates and ${converted.rowsWithoutSkills} rows without recognized skill keywords.${batchNotice}`);
  } catch (error) {
    showToast(error.message, true);
  }
});

document.querySelector('#candidate-dataset-form').addEventListener('submit', async event => {
  event.preventDefault();
  const form = event.currentTarget;
  const fields = new FormData(form);
  try {
    if (staticDemo) {
      throw new Error('Candidate dataset import is available only in the local Java app for privacy.');
    }
    const file = fields.get('candidateFile');
    const limit = Number(fields.get('limit'));
    if (!file || file.size === 0) throw new Error('Choose the candidate dataset CSV.');
    if (file.size > 60_000_000) throw new Error('The candidate CSV must be smaller than 60 MB.');
    if (!Number.isInteger(limit) || limit < 1 || limit > 100) {
      throw new Error('Choose an import limit between 1 and 100 profiles.');
    }

    const converted = convertCandidateDatasetCsv(await file.text(), limit);
    const result = await request('/api/dataset/candidates/import', {
      method: 'POST',
      body: JSON.stringify({ candidates: converted.candidates })
    });
    form.reset();
    clearAlgorithm();
    await refresh();
    showToast(`Imported ${result.importedCount} of ${converted.eligibleCount} skill-bearing profiles; skipped ${result.duplicateCount} duplicates and ${converted.rowsWithoutSkills} rows without skills.`);
  } catch (error) {
    showToast(error.message, true);
  }
});

document.querySelector('#candidate-form').addEventListener('submit', async event => {
  event.preventDefault();
  const form = event.currentTarget;
  const fields = new FormData(form);
  try {
    const candidate = {
      id: staticDemo ? createLocalId() : undefined,
      name: String(fields.get('name')).trim(),
      category: String(fields.get('category') || '').trim() || 'Not specified',
      education: String(fields.get('education')).trim(),
      experience: String(fields.get('experience')).trim(),
      skills: readSkills(String(fields.get('skills')))
    };
    if (staticDemo) {
      if (!candidate.skills.length) throw new Error('Enter at least one candidate skill.');
      if (state.candidates.length >= 100) throw new Error('The public demo supports up to 100 candidates.');
      if (state.candidates.some(item =>
        item.name.toLocaleLowerCase() === candidate.name.toLocaleLowerCase())) {
        throw new Error('A candidate with that name already exists in this browser.');
      }
      writeLocalRecords('skillbridge-candidates', [...state.candidates, candidate]);
    } else {
      await request('/api/candidates', { method: 'POST', body: JSON.stringify(candidate) });
    }
    form.reset();
    clearAlgorithm();
    await refresh();
    showToast('Candidate added.');
  } catch (error) {
    showToast(error.message, true);
  }
});

document.querySelector('#job-form').addEventListener('submit', async event => {
  event.preventDefault();
  const form = event.currentTarget;
  const fields = new FormData(form);
  try {
    const job = {
      id: staticDemo ? createLocalId() : undefined,
      company: String(fields.get('company')).trim(),
      title: String(fields.get('title')).trim(),
      requiredSkills: readSkills(String(fields.get('requiredSkills'))),
      experienceRequirements: String(fields.get('experienceRequirements')).trim(),
      source: 'User-entered'
    };
    if (staticDemo) {
      if (!job.requiredSkills.length) throw new Error('Enter at least one required job skill.');
      if (state.jobs.length >= 100) throw new Error('The public demo supports up to 100 jobs.');
      const duplicate = state.jobs.some(item =>
        item.company.toLocaleLowerCase() === job.company.toLocaleLowerCase()
          && item.title.toLocaleLowerCase() === job.title.toLocaleLowerCase());
      if (duplicate) throw new Error('That job title already exists for this company in this browser.');
      writeLocalRecords('skillbridge-jobs', [...state.jobs, job]);
    } else {
      await request('/api/jobs', { method: 'POST', body: JSON.stringify(job) });
    }
    form.reset();
    clearAlgorithm();
    await refresh();
    showToast('Job added.');
  } catch (error) {
    showToast(error.message, true);
  }
});

document.addEventListener('click', async event => {
  const button = event.target.closest('.delete-button');
  if (!button) return;
  if (!window.confirm(`Remove this ${button.dataset.entity}?`)) return;
  const label = button.dataset.entity === 'candidate' ? 'candidate' : 'job';
  try {
    if (staticDemo) {
      const key = button.dataset.entity === 'candidate' ? 'skillbridge-candidates' : 'skillbridge-jobs';
      writeLocalRecords(key, readLocalRecords(key).filter(item => item.id !== button.dataset.id));
    } else {
      await request(`/api/${button.dataset.entity}s/${encodeURIComponent(button.dataset.id)}`, { method: 'DELETE' });
    }
    clearAlgorithm();
    await refresh();
    showToast(`${label[0].toUpperCase()}${label.slice(1)} removed.`);
  } catch (error) {
    showToast(error.message, true);
  }
});

document.querySelector('#candidate-filter').addEventListener('change', renderMatches);
document.querySelector('#run-bfs').addEventListener('click', () => runTraversal('BFS'));
document.querySelector('#run-dfs').addEventListener('click', () => runTraversal('DFS'));
document.querySelector('#run-matching').addEventListener('click', runMatching);
document.querySelector('#previous-step').addEventListener('click', () => {
  stopAutoPlay();
  if (state.algorithm && state.stepIndex > 0) {
    state.stepIndex--;
    showAlgorithmStep();
  }
});
document.querySelector('#next-step').addEventListener('click', () => {
  stopAutoPlay();
  if (state.algorithm && state.stepIndex < state.algorithm.result.steps.length - 1) {
    state.stepIndex++;
    showAlgorithmStep();
  }
});
document.querySelector('#auto-play').addEventListener('click', toggleAutoPlay);
document.querySelector('#reset-steps').addEventListener('click', () => {
  stopAutoPlay();
  if (state.algorithm) {
    state.stepIndex = 0;
    showAlgorithmStep();
  }
});

refresh().catch(error => {
  showToast(`Could not connect to the local server: ${error.message}`, true);
});

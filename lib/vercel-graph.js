export class ValidationError extends Error {}

function requireText(value, label) {
  if (typeof value !== 'string' || value.trim() === '') {
    throw new ValidationError(`${label} is required.`);
  }
  return value.trim();
}

function normalizeSkills(values, label) {
  if (!Array.isArray(values) || values.length === 0) {
    throw new ValidationError(`${label} must contain at least one skill.`);
  }
  if (values.length > 40) throw new ValidationError(`${label} supports at most 40 skills.`);
  const skills = [];
  const seen = new Set();
  for (const value of values) {
    const skill = requireText(value, label);
    const key = skill.toLocaleLowerCase('en-US');
    if (!seen.has(key)) {
      seen.add(key);
      skills.push(skill);
    }
  }
  return skills;
}

export function validateRecords(candidates, jobs) {
  if (!Array.isArray(candidates) || !Array.isArray(jobs)) {
    throw new ValidationError('Candidates and jobs must be arrays.');
  }
  if (candidates.length > 100 || jobs.length > 100) {
    throw new ValidationError('The public demo supports up to 100 candidates and 100 jobs per request.');
  }
  const cleanCandidates = candidates.map(candidate => ({
    id: requireText(candidate?.id, 'Candidate id'),
    name: requireText(candidate?.name, 'Candidate name'),
    education: requireText(candidate?.education, 'Education'),
    experience: requireText(candidate?.experience, 'Experience'),
    skills: normalizeSkills(candidate?.skills, 'Candidate skills')
  }));
  const cleanJobs = jobs.map(job => ({
    id: requireText(job?.id, 'Job id'),
    company: requireText(job?.company, 'Company name'),
    title: requireText(job?.title, 'Job title'),
    requiredSkills: normalizeSkills(job?.requiredSkills, 'Required skills'),
    experienceRequirements: requireText(job?.experienceRequirements, 'Experience requirements'),
    source: typeof job?.source === 'string' ? job.source : 'User-entered'
  }));
  if (new Set(cleanCandidates.map(candidate => candidate.id)).size !== cleanCandidates.length) {
    throw new ValidationError('Candidate ids must be unique.');
  }
  if (new Set(cleanJobs.map(job => job.id)).size !== cleanJobs.length) {
    throw new ValidationError('Job ids must be unique.');
  }
  return { candidates: cleanCandidates, jobs: cleanJobs };
}

function normalizedSkills(skills) {
  return new Set(skills.map(skill => skill.trim().toLocaleLowerCase('en-US')));
}

export function buildGraph(candidates, jobs) {
  const { candidates: cleanCandidates, jobs: cleanJobs } = validateRecords(candidates, jobs);
  const edges = [];
  for (const candidate of cleanCandidates) {
    const candidateSkills = normalizedSkills(candidate.skills);
    for (const job of cleanJobs) {
      const matchedSkills = [];
      const missingSkills = [];
      for (const required of job.requiredSkills) {
        if (candidateSkills.has(required.toLocaleLowerCase('en-US'))) matchedSkills.push(required);
        else missingSkills.push(required);
      }
      if (matchedSkills.length === 0) continue;
      const percentage = Math.round((matchedSkills.length * 1000) / job.requiredSkills.length) / 10;
      edges.push({
        candidateId: candidate.id,
        jobId: job.id,
        weight: percentage,
        matchedSkills,
        missingSkills
      });
    }
  }

  const nodes = [
    ...cleanCandidates.map(candidate => ({
      id: `candidate:${candidate.id}`,
      entityId: candidate.id,
      type: 'candidate',
      label: candidate.name
    })),
    ...cleanJobs.map(job => ({
      id: `job:${job.id}`,
      entityId: job.id,
      type: 'job',
      label: `${job.title} @ ${job.company}`,
      source: job.source
    }))
  ];
  const graphEdges = edges.map(edge => ({
    from: `candidate:${edge.candidateId}`,
    to: `job:${edge.jobId}`,
    weight: edge.weight,
    label: `${edge.weight}%`
  }));
  const matches = edges.map(edge => {
    const candidate = cleanCandidates.find(item => item.id === edge.candidateId);
    const job = cleanJobs.find(item => item.id === edge.jobId);
    return {
      ...edge,
      candidateName: candidate.name,
      jobTitle: job.title,
      company: job.company,
      source: job.source
    };
  }).sort((left, right) => right.weight - left.weight);

  return {
    candidates: cleanCandidates,
    jobs: cleanJobs,
    edges,
    graph: { nodes, edges: graphEdges },
    matches
  };
}

function createAdjacency(model) {
  const nodes = new Map(model.graph.nodes.map(node => [node.id, node]));
  const adjacency = new Map(model.graph.nodes.map(node => [node.id, []]));
  const edgeByPair = new Map();
  for (const edge of model.edges) {
    const candidateNode = `candidate:${edge.candidateId}`;
    const jobNode = `job:${edge.jobId}`;
    adjacency.get(candidateNode).push(jobNode);
    adjacency.get(jobNode).push(candidateNode);
    edgeByPair.set(`${candidateNode}|${jobNode}`, edge);
  }
  return { nodes, adjacency, edgeByPair };
}

function graphEdge(first, second, edgeByPair) {
  const candidateNode = first.startsWith('candidate:') ? first : second;
  const jobNode = first.startsWith('job:') ? first : second;
  const edge = edgeByPair.get(`${candidateNode}|${jobNode}`);
  return {
    from: candidateNode,
    to: jobNode,
    candidateId: edge.candidateId,
    jobId: edge.jobId,
    weight: edge.weight
  };
}

export function breadthFirstSearch(model, candidateId) {
  const { nodes, adjacency, edgeByPair } = createAdjacency(model);
  const start = `candidate:${requireText(candidateId, 'Candidate id')}`;
  if (!nodes.has(start)) throw new ValidationError('Select an existing candidate to start BFS.');
  const visited = new Set([start]);
  const order = [start];
  const queue = [start];
  let queueHead = 0;
  const steps = [];
  const addStep = (current, selectedEdge, description) => {
    steps.push({
      stepNumber: steps.length + 1,
      currentNode: nodes.get(current),
      visitedNodes: [...visited],
      selectedEdge,
      queue: queue.slice(queueHead),
      description
    });
  };
  addStep(start, null, `Start at ${nodes.get(start).label} and add it to the queue.`);
  while (queueHead < queue.length) {
    const current = queue[queueHead++];
    for (const neighbor of adjacency.get(current)) {
      const selectedEdge = graphEdge(current, neighbor, edgeByPair);
      if (visited.has(neighbor)) {
        addStep(current, selectedEdge, `${nodes.get(neighbor).label} is already visited; skip it.`);
      } else {
        visited.add(neighbor);
        order.push(neighbor);
        queue.push(neighbor);
        addStep(current, selectedEdge, `Visit ${nodes.get(neighbor).label} and enqueue it.`);
      }
    }
  }
  return {
    algorithm: 'Breadth-First Search',
    startNode: nodes.get(start),
    traversalOrder: order,
    visitedNodes: [...visited],
    steps
  };
}

export function depthFirstSearch(model, candidateId) {
  const { nodes, adjacency, edgeByPair } = createAdjacency(model);
  const start = `candidate:${requireText(candidateId, 'Candidate id')}`;
  if (!nodes.has(start)) throw new ValidationError('Select an existing candidate to start DFS.');
  const visited = new Set();
  const order = [];
  const steps = [];
  const addStep = (current, selectedEdge, description) => {
    steps.push({
      stepNumber: steps.length + 1,
      currentNode: nodes.get(current),
      visitedNodes: [...visited],
      selectedEdge,
      queue: [],
      description
    });
  };
  const visit = (current, incomingEdge = null) => {
    visited.add(current);
    order.push(current);
    addStep(current, incomingEdge, `Visit ${nodes.get(current).label}.`);
    for (const neighbor of adjacency.get(current)) {
      const selectedEdge = graphEdge(current, neighbor, edgeByPair);
      if (visited.has(neighbor)) {
        addStep(current, selectedEdge, `${nodes.get(neighbor).label} is already visited; backtrack.`);
        continue;
      }
      addStep(current, selectedEdge, `Follow the edge to ${nodes.get(neighbor).label}.`);
      visit(neighbor, selectedEdge);
      addStep(current, selectedEdge,
        `Return to ${nodes.get(current).label} after exploring ${nodes.get(neighbor).label}.`);
    }
  };
  visit(start);
  return {
    algorithm: 'Depth-First Search',
    startNode: nodes.get(start),
    traversalOrder: order,
    visitedNodes: [...visited],
    steps
  };
}

export function maximumMatching(model, includeSteps = true) {
  const { candidates, jobs, edges } = model;
  const jobsByCandidate = new Map(candidates.map(candidate => [candidate.id, []]));
  const edgeByPair = new Map();
  for (const edge of edges) {
    jobsByCandidate.get(edge.candidateId).push(edge.jobId);
    edgeByPair.set(`${edge.candidateId}|${edge.jobId}`, edge);
  }
  const candidateByJob = new Map();
  const steps = [];
  const assignmentRows = () => [...candidateByJob.entries()].map(([jobId, candidateId]) => {
    const candidate = candidates.find(item => item.id === candidateId);
    const job = jobs.find(item => item.id === jobId);
    const edge = edgeByPair.get(`${candidateId}|${jobId}`);
    return {
      candidateId,
      candidateName: candidate.name,
      jobId,
      jobTitle: job.title,
      company: job.company,
      weight: edge.weight,
      matchedSkills: edge.matchedSkills
    };
  }).sort((left, right) => left.jobTitle.localeCompare(right.jobTitle));
  const addStep = (kind, candidateId, jobId, description) => {
    if (!includeSteps) return;
    const selectedEdge = jobId === null ? null : {
      from: `candidate:${candidateId}`,
      to: `job:${jobId}`,
      weight: edgeByPair.get(`${candidateId}|${jobId}`).weight
    };
    steps.push({
      stepNumber: steps.length + 1,
      kind,
      currentCandidateId: candidateId,
      description,
      selectedEdge,
      matching: assignmentRows()
    });
  };
  const tryAugment = (candidateId, visitedJobs) => {
    for (const jobId of jobsByCandidate.get(candidateId)) {
      if (visitedJobs.has(jobId)) continue;
      visitedJobs.add(jobId);
      const currentOwner = candidateByJob.get(jobId);
      const score = `${edgeByPair.get(`${candidateId}|${jobId}`).weight}%`;
      if (currentOwner === undefined) {
        candidateByJob.set(jobId, candidateId);
        addStep('assign', candidateId, jobId,
          `${candidates.find(item => item.id === candidateId).name} gets ${jobs.find(item => item.id === jobId).title} (${score}); the job was free.`);
        return true;
      }
      addStep('occupied', candidateId, jobId,
        `${jobs.find(item => item.id === jobId).title} is assigned to ${candidates.find(item => item.id === currentOwner).name}; search for another job.`);
      candidateByJob.delete(jobId);
      addStep('search', currentOwner, jobId,
        `Temporarily free ${jobs.find(item => item.id === jobId).title} while searching for an alternate.`);
      if (tryAugment(currentOwner, visitedJobs)) {
        candidateByJob.set(jobId, candidateId);
        addStep('reassign', candidateId, jobId,
          `Augmenting path found: assign ${jobs.find(item => item.id === jobId).title} to ${candidates.find(item => item.id === candidateId).name} (${score}).`);
        return true;
      }
      candidateByJob.set(jobId, currentOwner);
      addStep('blocked', candidateId, jobId, 'No alternate job was found; keep the current assignment.');
    }
    return false;
  };

  for (const candidate of candidates) {
    addStep('candidate', candidate.id, null, `Try to assign ${candidate.name} to one available job.`);
    if (!tryAugment(candidate.id, new Set())) {
      addStep('unmatched', candidate.id, null, `No augmenting path is available; ${candidate.name} remains unassigned.`);
    }
  }
  const assignments = assignmentRows();
  const assignedCandidates = new Set(candidateByJob.values());
  return {
    algorithm: 'Kuhn augmenting-path maximum-cardinality matching',
    maximumAssignments: assignments.length,
    totalCandidates: candidates.length,
    totalJobs: jobs.length,
    assignments,
    unmatchedCandidates: candidates
      .filter(candidate => !assignedCandidates.has(candidate.id))
      .map(candidate => ({ id: candidate.id, name: candidate.name })),
    steps,
    explanation: "Kuhn's algorithm maximizes the number of assignments. Match percentages describe eligible edges; they are not optimized as total weight."
  };
}

export function graphSummary(candidates, jobs) {
  const model = buildGraph(candidates, jobs);
  const result = maximumMatching(model, false);
  return {
    ...model,
    stats: {
      totalCandidates: model.candidates.length,
      totalJobs: model.jobs.length,
      totalMatchingConnections: model.edges.length,
      totalSuccessfulAssignments: result.maximumAssignments
    }
  };
}

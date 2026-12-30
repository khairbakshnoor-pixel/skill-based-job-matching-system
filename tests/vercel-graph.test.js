import assert from 'node:assert/strict';
import test from 'node:test';
import {
  breadthFirstSearch,
  buildGraph,
  depthFirstSearch,
  graphSummary,
  maximumMatching
} from '../lib/vercel-graph.js';

const candidates = [
  { id: 'c1', name: 'Asha', education: 'BSc', experience: '1 year', skills: ['Java', 'SQL'] },
  { id: 'c2', name: 'Ben', education: 'BSc', experience: 'Entry level', skills: ['Java'] },
  { id: 'c3', name: 'Chen', education: 'BSc', experience: 'Entry level', skills: ['Go'] }
];
const jobs = [
  { id: 'j1', company: 'Example', title: 'Developer', requiredSkills: ['Java'], experienceRequirements: 'Entry level' },
  { id: 'j2', company: 'Example', title: 'Data Assistant', requiredSkills: ['SQL'], experienceRequirements: 'Entry level' }
];

test('builds only eligible weighted edges and reports live stats', () => {
  const result = graphSummary(candidates, jobs);
  assert.equal(result.edges.length, 3);
  assert.equal(result.stats.totalSuccessfulAssignments, 2);
  assert.equal(result.matches.length, 3);
});

test('BFS and DFS traverse the undirected bipartite graph in their expected orders', () => {
  const model = buildGraph(candidates, jobs);
  assert.deepEqual(breadthFirstSearch(model, 'c1').traversalOrder,
    ['candidate:c1', 'job:j1', 'job:j2', 'candidate:c2']);
  assert.deepEqual(depthFirstSearch(model, 'c1').traversalOrder,
    ['candidate:c1', 'job:j1', 'candidate:c2', 'job:j2']);
});

test('Kuhn finds an augmenting path and never duplicates candidates or jobs', () => {
  const result = maximumMatching(buildGraph(candidates, jobs));
  assert.equal(result.maximumAssignments, 2);
  assert.ok(result.steps.some(step => step.kind === 'reassign'));
  assert.equal(new Set(result.assignments.map(row => row.candidateId)).size, 2);
  assert.equal(new Set(result.assignments.map(row => row.jobId)).size, 2);
  assert.equal(result.unmatchedCandidates.length, 1);
});

test('no common skills means no edge and no assignment', () => {
  const result = graphSummary([candidates[2]], jobs);
  assert.equal(result.edges.length, 0);
  assert.equal(result.stats.totalSuccessfulAssignments, 0);
});

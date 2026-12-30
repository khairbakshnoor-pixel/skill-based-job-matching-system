import {
  breadthFirstSearch,
  buildGraph,
  depthFirstSearch,
  maximumMatching,
  ValidationError
} from '../lib/vercel-graph.js';

export default function handler(request, response) {
  response.setHeader('Cache-Control', 'no-store');
  if (request.method !== 'POST') {
    response.setHeader('Allow', 'POST');
    return response.status(405).json({ error: 'Use POST with an algorithm and graph records.' });
  }
  try {
    const { algorithm, candidateId, candidates, jobs } = request.body ?? {};
    const model = buildGraph(candidates, jobs);
    if (algorithm === 'bfs') {
      return response.status(200).json(breadthFirstSearch(model, candidateId));
    }
    if (algorithm === 'dfs') {
      return response.status(200).json(depthFirstSearch(model, candidateId));
    }
    if (algorithm === 'matching') {
      return response.status(200).json(maximumMatching(model));
    }
    throw new ValidationError('Choose bfs, dfs, or matching.');
  } catch (error) {
    if (error instanceof ValidationError) {
      return response.status(400).json({ error: error.message });
    }
    console.error('Algorithm request failed:', error);
    return response.status(500).json({ error: 'Unable to run the requested graph algorithm.' });
  }
}

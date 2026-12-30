import { graphSummary, ValidationError } from '../lib/vercel-graph.js';

export default function handler(request, response) {
  response.setHeader('Cache-Control', 'no-store');
  if (request.method !== 'POST') {
    response.setHeader('Allow', 'POST');
    return response.status(405).json({ error: 'Use POST with candidates and jobs.' });
  }
  try {
    const { candidates, jobs } = request.body ?? {};
    const result = graphSummary(candidates, jobs);
    return response.status(200).json({
      graph: result.graph,
      matches: result.matches,
      stats: result.stats
    });
  } catch (error) {
    if (error instanceof ValidationError) {
      return response.status(400).json({ error: error.message });
    }
    console.error('Graph request failed:', error);
    return response.status(500).json({ error: 'Unable to calculate graph data.' });
  }
}

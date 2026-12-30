package jobmatching;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class GraphAlgorithms {
    private final Map<String, Map<String, Object>> nodes = new LinkedHashMap<>();
    private final Map<String, List<String>> adjacency = new LinkedHashMap<>();
    private final Map<String, Map<String, Object>> edgesByPair = new LinkedHashMap<>();

    public GraphAlgorithms(Graph graph) {
        Map<String, Object> graphData = graph.toMap();
        for (Object value : (List<?>) graphData.get("nodes")) {
            Map<String, Object> node = asStringKeyMap(value);
            String id = (String) node.get("id");
            nodes.put(id, node);
            adjacency.put(id, new ArrayList<>());
        }
        for (Map<String, Object> edge : graph.getEdges()) {
            String candidateNode = candidateNode((String) edge.get("candidateId"));
            String jobNode = jobNode((String) edge.get("jobId"));
            adjacency.get(candidateNode).add(jobNode);
            adjacency.get(jobNode).add(candidateNode);
            edgesByPair.put(pairKey(candidateNode, jobNode), edge);
        }
    }

    public Map<String, Object> breadthFirstSearch(String candidateId) {
        String start = requireCandidate(candidateId);
        List<Map<String, Object>> steps = new ArrayList<>();
        List<String> order = new ArrayList<>();
        Set<String> visited = new LinkedHashSet<>();
        ArrayDeque<String> queue = new ArrayDeque<>();

        visited.add(start);
        order.add(start);
        queue.add(start);
        addStep(steps, start, null, visited, queue,
                "Start at " + label(start) + " and add it to the queue.");

        while (!queue.isEmpty()) {
            String current = queue.removeFirst();
            for (String neighbor : adjacency.get(current)) {
                Map<String, Object> selectedEdge = publicEdge(current, neighbor);
                if (visited.add(neighbor)) {
                    order.add(neighbor);
                    queue.addLast(neighbor);
                    addStep(steps, current, selectedEdge, visited, queue,
                            "Visit " + label(neighbor) + " and enqueue it.");
                } else {
                    addStep(steps, current, selectedEdge, visited, queue,
                            label(neighbor) + " is already visited; skip it.");
                }
            }
        }
        return traversalResult("Breadth-First Search", start, order, visited, steps);
    }

    public Map<String, Object> depthFirstSearch(String candidateId) {
        String start = requireCandidate(candidateId);
        List<Map<String, Object>> steps = new ArrayList<>();
        List<String> order = new ArrayList<>();
        Set<String> visited = new LinkedHashSet<>();
        visitDepthFirst(start, null, visited, order, steps);
        return traversalResult("Depth-First Search", start, order, visited, steps);
    }

    private void visitDepthFirst(String current, Map<String, Object> incomingEdge,
                                 Set<String> visited, List<String> order,
                                 List<Map<String, Object>> steps) {
        visited.add(current);
        order.add(current);
        addStep(steps, current, incomingEdge, visited, null,
                "Visit " + label(current) + ".");

        for (String neighbor : adjacency.get(current)) {
            Map<String, Object> edge = publicEdge(current, neighbor);
            if (visited.contains(neighbor)) {
                addStep(steps, current, edge, visited, null,
                        label(neighbor) + " is already visited; backtrack.");
                continue;
            }
            addStep(steps, current, edge, visited, null,
                    "Follow the edge to " + label(neighbor) + ".");
            visitDepthFirst(neighbor, edge, visited, order, steps);
            addStep(steps, current, edge, visited, null,
                    "Return to " + label(current) + " after exploring " + label(neighbor) + ".");
        }
    }

    private void addStep(List<Map<String, Object>> steps, String current,
                         Map<String, Object> selectedEdge, Set<String> visited,
                         ArrayDeque<String> queue, String description) {
        Map<String, Object> step = new LinkedHashMap<>();
        step.put("stepNumber", steps.size() + 1);
        step.put("currentNode", nodes.get(current));
        step.put("visitedNodes", new ArrayList<>(visited));
        step.put("selectedEdge", selectedEdge);
        step.put("queue", queue == null ? List.of() : new ArrayList<>(queue));
        step.put("description", description);
        steps.add(step);
    }

    private Map<String, Object> traversalResult(String algorithm, String start,
                                                List<String> order, Set<String> visited,
                                                List<Map<String, Object>> steps) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("algorithm", algorithm);
        result.put("startNode", nodes.get(start));
        result.put("traversalOrder", order);
        result.put("visitedNodes", new ArrayList<>(visited));
        result.put("steps", steps);
        return result;
    }

    private Map<String, Object> publicEdge(String first, String second) {
        String candidate = first.startsWith("candidate:") ? first : second;
        String job = first.startsWith("job:") ? first : second;
        Map<String, Object> original = edgesByPair.get(pairKey(candidate, job));
        Map<String, Object> edge = new LinkedHashMap<>();
        edge.put("from", candidate);
        edge.put("to", job);
        edge.put("candidateId", original.get("candidateId"));
        edge.put("jobId", original.get("jobId"));
        edge.put("weight", original.get("weight"));
        return edge;
    }

    private String requireCandidate(String candidateId) {
        String id = candidateNode(candidateId);
        Map<String, Object> node = nodes.get(id);
        if (node == null) throw new IllegalArgumentException("Select an existing candidate to start the traversal.");
        return id;
    }

    private String label(String nodeId) {
        return String.valueOf(nodes.get(nodeId).get("label"));
    }

    static String candidateNode(String id) { return "candidate:" + id; }
    static String jobNode(String id) { return "job:" + id; }

    static String pairKey(String candidateNode, String jobNode) {
        return candidateNode + "|" + jobNode;
    }

    private static Map<String, Object> asStringKeyMap(Object value) {
        if (!(value instanceof Map<?, ?> source)) {
            throw new IllegalArgumentException("Graph node data is invalid.");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : source.entrySet()) {
            if (!(entry.getKey() instanceof String key)) {
                throw new IllegalArgumentException("Graph node data has an invalid field name.");
            }
            result.put(key, entry.getValue());
        }
        return result;
    }
}

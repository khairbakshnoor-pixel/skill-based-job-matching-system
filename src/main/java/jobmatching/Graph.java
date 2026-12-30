package jobmatching;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class Graph {
    private final List<Candidate> candidates;
    private final List<Job> jobs;
    private final List<Map<String, Object>> edges = new ArrayList<>();

    public Graph(List<Candidate> candidates, List<Job> jobs) {
        this.candidates = List.copyOf(candidates);
        this.jobs = List.copyOf(jobs);
        buildEdges();
    }

    private void buildEdges() {
        for (Candidate candidate : candidates) {
            Set<String> candidateSkills = normalized(candidate.getSkills());
            for (Job job : jobs) {
                List<String> matched = new ArrayList<>();
                List<String> missing = new ArrayList<>();
                for (String required : job.getRequiredSkills()) {
                    if (candidateSkills.contains(DataManager.normalizeSkill(required))) {
                        matched.add(required);
                    } else {
                        missing.add(required);
                    }
                }
                if (!matched.isEmpty()) {
                    double percentage = matched.size() * 100.0 / job.getRequiredSkills().size();
                    Map<String, Object> edge = new LinkedHashMap<>();
                    edge.put("candidateId", candidate.getId());
                    edge.put("jobId", job.getId());
                    edge.put("weight", Math.round(percentage * 10.0) / 10.0);
                    edge.put("matchedSkills", matched);
                    edge.put("missingSkills", missing);
                    edges.add(edge);
                }
            }
        }
    }

    public List<Map<String, Object>> getEdges() {
        return List.copyOf(edges);
    }

    public List<Map<String, Object>> getRecommendations(String candidateId) {
        List<Map<String, Object>> results = new ArrayList<>();
        for (Map<String, Object> edge : edges) {
            if (candidateId == null || candidateId.equals(edge.get("candidateId"))) {
                Map<String, Object> row = new LinkedHashMap<>(edge);
                row.put("candidateName", findCandidate((String) edge.get("candidateId")).getName());
                Job job = findJob((String) edge.get("jobId"));
                row.put("jobTitle", job.getTitle());
                row.put("company", job.getCompany());
                row.put("source", job.getSource());
                results.add(row);
            }
        }
        results.sort(Comparator.comparingDouble(row -> -((Number) row.get("weight")).doubleValue()));
        return results;
    }

    public Map<String, Object> toMap() {
        List<Map<String, Object>> nodes = new ArrayList<>();
        for (Candidate candidate : candidates) {
            Map<String, Object> node = new LinkedHashMap<>();
            node.put("id", "candidate:" + candidate.getId());
            node.put("entityId", candidate.getId());
            node.put("type", "candidate");
            node.put("label", candidate.getName());
            nodes.add(node);
        }
        for (Job job : jobs) {
            Map<String, Object> node = new LinkedHashMap<>();
            node.put("id", "job:" + job.getId());
            node.put("entityId", job.getId());
            node.put("type", "job");
            node.put("label", job.getTitle() + " @ " + job.getCompany());
            node.put("source", job.getSource());
            nodes.add(node);
        }
        List<Map<String, Object>> graphEdges = new ArrayList<>();
        for (Map<String, Object> edge : edges) {
            Map<String, Object> graphEdge = new LinkedHashMap<>();
            graphEdge.put("from", "candidate:" + edge.get("candidateId"));
            graphEdge.put("to", "job:" + edge.get("jobId"));
            graphEdge.put("weight", edge.get("weight"));
            graphEdge.put("label", edge.get("weight") + "%");
            graphEdges.add(graphEdge);
        }
        Map<String, Object> graph = new LinkedHashMap<>();
        graph.put("nodes", nodes);
        graph.put("edges", graphEdges);
        return graph;
    }

    public int getEdgeCount() {
        return edges.size();
    }

    private Candidate findCandidate(String id) {
        return candidates.stream().filter(candidate -> candidate.getId().equals(id)).findFirst().orElseThrow();
    }

    private Job findJob(String id) {
        return jobs.stream().filter(job -> job.getId().equals(id)).findFirst().orElseThrow();
    }

    private static Set<String> normalized(List<String> skills) {
        Set<String> result = new LinkedHashSet<>();
        for (String skill : skills) result.add(DataManager.normalizeSkill(skill));
        return result;
    }
}

package jobmatching;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class GraphAlgorithmsTest {
    public static void main(String[] args) {
        testBfsAndDfsAcrossBipartiteLayers();
        testKuhnReassignsToReachMaximumCardinality();
        testCandidateWithoutMatchesAndEmptyGraph();
        testSkillScoreUsesRequiredSkillsAsDenominator();
        System.out.println("All graph algorithm tests passed.");
    }

    private static void testBfsAndDfsAcrossBipartiteLayers() {
        List<Candidate> candidates = List.of(
                candidate("c1", "Asha", "Java", "SQL"),
                candidate("c2", "Ben", "Java"),
                candidate("c3", "Chen", "Go"));
        List<Job> jobs = List.of(
                job("j1", "Backend Developer", "Java"),
                job("j2", "Data Assistant", "SQL"));
        Graph graph = new Graph(candidates, jobs);
        check(graph.getEdgeCount() == 3, "Only candidates with shared skills should have edges.");

        GraphAlgorithms algorithms = new GraphAlgorithms(graph);
        Map<String, Object> bfs = algorithms.breadthFirstSearch("c1");
        Map<String, Object> dfs = algorithms.depthFirstSearch("c1");
        check(bfs.get("traversalOrder").equals(List.of(
                "candidate:c1", "job:j1", "job:j2", "candidate:c2")),
                "BFS should visit graph layers in queue order.");
        check(dfs.get("traversalOrder").equals(List.of(
                "candidate:c1", "job:j1", "candidate:c2", "job:j2")),
                "DFS should follow a branch before backtracking.");
        check(!((List<?>) bfs.get("steps")).isEmpty(), "BFS should include step-by-step trace data.");
        check(!((List<?>) dfs.get("steps")).isEmpty(), "DFS should include step-by-step trace data.");
    }

    private static void testKuhnReassignsToReachMaximumCardinality() {
        List<Candidate> candidates = List.of(
                candidate("c1", "Asha", "Java", "SQL"),
                candidate("c2", "Ben", "Java"),
                candidate("c3", "Chen", "Go"));
        List<Job> jobs = List.of(
                job("j1", "Backend Developer", "Java"),
                job("j2", "Data Assistant", "SQL"));
        Graph graph = new Graph(candidates, jobs);

        Map<String, Object> result = new MatchingAlgorithm(candidates, jobs, graph).run();
        List<?> assignments = (List<?>) result.get("assignments");
        check(result.get("maximumAssignments").equals(2), "Kuhn should find two assignments.");
        check(assignments.size() == 2, "Assignment rows should match the maximum cardinality.");

        Set<String> assignedCandidates = new HashSet<>();
        Set<String> assignedJobs = new HashSet<>();
        for (Object value : assignments) {
            Map<?, ?> assignment = (Map<?, ?>) value;
            check(assignedCandidates.add((String) assignment.get("candidateId")),
                    "A candidate must not be assigned more than once.");
            check(assignedJobs.add((String) assignment.get("jobId")),
                    "A job must not be assigned to more than one candidate.");
            check(assignment.get("weight") instanceof Number,
                    "Each assignment should include its skill-match percentage.");
        }

        boolean foundReassignment = false;
        for (Object value : (List<?>) result.get("steps")) {
            Map<?, ?> step = (Map<?, ?>) value;
            if ("reassign".equals(step.get("kind"))) foundReassignment = true;
        }
        check(foundReassignment, "The trace should show the augmenting-path reassignment.");
        check(((List<?>) result.get("unmatchedCandidates")).size() == 1,
                "A candidate with no remaining assignment must be reported unmatched.");
    }

    private static void testCandidateWithoutMatchesAndEmptyGraph() {
        Candidate candidate = candidate("c1", "Dara", "Art");
        Job job = job("j1", "Developer", "Java");
        Graph graph = new Graph(List.of(candidate), List.of(job));
        check(graph.getEdgeCount() == 0, "A candidate with no common skill should have no edge.");

        Map<String, Object> bfs = new GraphAlgorithms(graph).breadthFirstSearch("c1");
        check(bfs.get("traversalOrder").equals(List.of("candidate:c1")),
                "BFS from an isolated candidate should only visit its start node.");
        Map<String, Object> matching = new MatchingAlgorithm(List.of(candidate), List.of(job), graph).run();
        check(matching.get("maximumAssignments").equals(0),
                "No eligible edge means no assignment can be made.");

        Graph noJobs = new Graph(List.of(candidate), List.of());
        Map<String, Object> emptyMatching =
                new MatchingAlgorithm(List.of(candidate), List.of(), noJobs).run();
        check(emptyMatching.get("maximumAssignments").equals(0),
                "Matching must handle candidates when no jobs exist.");
    }

    private static void testSkillScoreUsesRequiredSkillsAsDenominator() {
        Candidate candidate = candidate("c1", "Asha", "Java", "SQL");
        Job job = job("j1", "Developer", "Java", "SQL", "Git");
        Graph graph = new Graph(List.of(candidate), List.of(job));
        Map<String, Object> match = graph.getRecommendations(null).get(0);
        check(match.get("weight").equals(66.7), "Two of three required skills should score 66.7 percent.");
        check(match.get("matchedSkills").equals(List.of("Java", "SQL")),
                "The recommendation should list the shared skills.");
        check(match.get("missingSkills").equals(List.of("Git")),
                "The recommendation should list missing required skills.");
    }

    private static Candidate candidate(String id, String name, String... skills) {
        return new Candidate(id, name, "University", "Entry level", List.of(skills));
    }

    private static Job job(String id, String title, String... skills) {
        return new Job(id, "Example Co", title, List.of(skills), "Entry level");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}

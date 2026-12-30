package jobmatching;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class MatchingAlgorithm {
    private final List<Candidate> candidates;
    private final List<Job> jobs;
    private final Map<String, Candidate> candidatesById = new LinkedHashMap<>();
    private final Map<String, Job> jobsById = new LinkedHashMap<>();
    private final Map<String, List<String>> jobsByCandidate = new LinkedHashMap<>();
    private final Map<String, Map<String, Object>> edgesByPair = new LinkedHashMap<>();
    private final Map<String, String> candidateByJob = new LinkedHashMap<>();
    private final List<Map<String, Object>> steps = new ArrayList<>();
    private final boolean includeSteps;

    public MatchingAlgorithm(List<Candidate> candidates, List<Job> jobs, Graph graph) {
        this(candidates, jobs, graph, true);
    }

    public MatchingAlgorithm(List<Candidate> candidates, List<Job> jobs, Graph graph,
                             boolean includeSteps) {
        this.candidates = List.copyOf(candidates);
        this.jobs = List.copyOf(jobs);
        this.includeSteps = includeSteps;
        for (Candidate candidate : candidates) {
            candidatesById.put(candidate.getId(), candidate);
            jobsByCandidate.put(candidate.getId(), new ArrayList<>());
        }
        for (Job job : jobs) jobsById.put(job.getId(), job);
        for (Map<String, Object> edge : graph.getEdges()) {
            String candidateId = (String) edge.get("candidateId");
            String jobId = (String) edge.get("jobId");
            jobsByCandidate.get(candidateId).add(jobId);
            edgesByPair.put(GraphAlgorithms.pairKey(
                    GraphAlgorithms.candidateNode(candidateId), GraphAlgorithms.jobNode(jobId)), edge);
        }
    }

    public Map<String, Object> run() {
        candidateByJob.clear();
        steps.clear();
        for (Candidate candidate : candidates) {
            addStep("candidate", candidate.getId(), null,
                    "Try to assign " + candidate.getName() + " to one available job.");
            boolean assigned = tryAugment(candidate.getId(), new HashSet<>());
            if (!assigned) {
                addStep("unmatched", candidate.getId(), null,
                        "No augmenting path is available; " + candidate.getName() + " remains unassigned.");
            }
        }

        List<Map<String, Object>> assignments = assignmentRows();
        Set<String> assignedCandidates = new HashSet<>(candidateByJob.values());
        List<Map<String, Object>> unmatched = new ArrayList<>();
        for (Candidate candidate : candidates) {
            if (!assignedCandidates.contains(candidate.getId())) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", candidate.getId());
                row.put("name", candidate.getName());
                unmatched.add(row);
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("algorithm", "Kuhn augmenting-path maximum-cardinality matching");
        result.put("maximumAssignments", assignments.size());
        result.put("totalCandidates", candidates.size());
        result.put("totalJobs", jobs.size());
        result.put("assignments", assignments);
        result.put("unmatchedCandidates", unmatched);
        result.put("steps", steps);
        result.put("explanation", "Kuhn's algorithm maximizes the number of assignments. Match percentages describe eligible edges; they are not optimized as total weight.");
        return result;
    }

    private boolean tryAugment(String candidateId, Set<String> visitedJobs) {
        for (String jobId : jobsByCandidate.get(candidateId)) {
            if (!visitedJobs.add(jobId)) continue;
            String currentOwner = candidateByJob.get(jobId);
            Map<String, Object> edge = edgesByPair.get(GraphAlgorithms.pairKey(
                    GraphAlgorithms.candidateNode(candidateId), GraphAlgorithms.jobNode(jobId)));
            String edgeScore = edge.get("weight") + "%";

            if (currentOwner == null) {
                candidateByJob.put(jobId, candidateId);
                addStep("assign", candidateId, jobId,
                        candidatesById.get(candidateId).getName() + " gets " + jobsById.get(jobId).getTitle()
                                + " (" + edgeScore + "); the job was free.");
                return true;
            }

            addStep("occupied", candidateId, jobId,
                    jobsById.get(jobId).getTitle() + " is assigned to "
                            + candidatesById.get(currentOwner).getName()
                            + "; search for another job for that candidate.");
            candidateByJob.remove(jobId);
            addStep("search", currentOwner, jobId,
                    "Temporarily free " + jobsById.get(jobId).getTitle()
                            + " while looking for an alternate job for "
                            + candidatesById.get(currentOwner).getName() + ".");
            if (tryAugment(currentOwner, visitedJobs)) {
                candidateByJob.put(jobId, candidateId);
                addStep("reassign", candidateId, jobId,
                        "Augmenting path found: assign " + jobsById.get(jobId).getTitle()
                                + " to " + candidatesById.get(candidateId).getName()
                                + " (" + edgeScore + ") and keep the previous candidate assigned elsewhere.");
                return true;
            }
            candidateByJob.put(jobId, currentOwner);
            addStep("blocked", candidateId, jobId,
                    "No alternate job could be found for " + candidatesById.get(currentOwner).getName()
                            + "; keep the current assignment.");
        }
        return false;
    }

    private Map<String, Object> createStep(String kind, String candidateId, String jobId,
                                           String description) {
        Map<String, Object> step = new LinkedHashMap<>();
        step.put("stepNumber", steps.size() + 1);
        step.put("kind", kind);
        step.put("currentCandidateId", candidateId);
        step.put("description", description);
        if (jobId == null) {
            step.put("selectedEdge", null);
        } else {
            Map<String, Object> selected = new LinkedHashMap<>();
            selected.put("from", GraphAlgorithms.candidateNode(candidateId));
            selected.put("to", GraphAlgorithms.jobNode(jobId));
            selected.put("weight", edgesByPair.get(GraphAlgorithms.pairKey(
                    GraphAlgorithms.candidateNode(candidateId), GraphAlgorithms.jobNode(jobId))).get("weight"));
            step.put("selectedEdge", selected);
        }
        step.put("matching", assignmentRows());
        return step;
    }

    private void addStep(String kind, String candidateId, String jobId, String description) {
        if (includeSteps) steps.add(createStep(kind, candidateId, jobId, description));
    }

    private List<Map<String, Object>> assignmentRows() {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map.Entry<String, String> assignment : candidateByJob.entrySet()) {
            String jobId = assignment.getKey();
            String candidateId = assignment.getValue();
            Map<String, Object> edge = edgesByPair.get(GraphAlgorithms.pairKey(
                    GraphAlgorithms.candidateNode(candidateId), GraphAlgorithms.jobNode(jobId)));
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("candidateId", candidateId);
            row.put("candidateName", candidatesById.get(candidateId).getName());
            row.put("jobId", jobId);
            row.put("jobTitle", jobsById.get(jobId).getTitle());
            row.put("company", jobsById.get(jobId).getCompany());
            row.put("weight", edge.get("weight"));
            row.put("matchedSkills", edge.get("matchedSkills"));
            rows.add(row);
        }
        rows.sort(Comparator.comparing(row -> String.valueOf(row.get("jobTitle"))));
        return rows;
    }
}

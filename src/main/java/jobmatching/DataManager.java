package jobmatching;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class DataManager {
    private final Path storageFile;
    private final Map<String, Candidate> candidates = new LinkedHashMap<>();
    private final Map<String, Job> jobs = new LinkedHashMap<>();

    public DataManager(Path storageFile) throws IOException {
        this.storageFile = storageFile;
        load();
    }

    public synchronized List<Candidate> getCandidates() {
        return List.copyOf(candidates.values());
    }

    public synchronized List<Job> getJobs() {
        return List.copyOf(jobs.values());
    }

    public synchronized Candidate addCandidate(Map<String, Object> input) throws IOException {
        String name = requiredText(input, "name");
        for (Candidate existing : candidates.values()) {
            if (existing.getName().equalsIgnoreCase(name)) {
                throw new IllegalArgumentException("A candidate with that name already exists.");
            }
        }
        Candidate candidate = new Candidate(UUID.randomUUID().toString(), name,
                requiredText(input, "education"), requiredText(input, "experience"),
                readStringList(input, "skills"));
        candidates.put(candidate.getId(), candidate);
        try {
            save();
        } catch (IOException exception) {
            candidates.remove(candidate.getId());
            throw exception;
        }
        return candidate;
    }

    public synchronized Job addJob(Map<String, Object> input) throws IOException {
        String company = requiredText(input, "company");
        String title = requiredText(input, "title");
        for (Job existing : jobs.values()) {
            if (existing.getCompany().equalsIgnoreCase(company)
                    && existing.getTitle().equalsIgnoreCase(title)) {
                throw new IllegalArgumentException("That job title already exists for this company.");
            }
        }
        Job job = new Job(UUID.randomUUID().toString(), company, title,
                readStringList(input, "requiredSkills"), requiredText(input, "experienceRequirements"));
        jobs.put(job.getId(), job);
        try {
            save();
        } catch (IOException exception) {
            jobs.remove(job.getId());
            throw exception;
        }
        return job;
    }

    public synchronized List<Job> importEscoOccupations(String release, String sourceUrl,
                                                        List<Map<String, Object>> occupations)
            throws IOException {
        if (release == null || release.isBlank()) {
            throw new IllegalArgumentException("The ESCO release or version is required.");
        }
        if (sourceUrl == null || !sourceUrl.startsWith("https://")) {
            throw new IllegalArgumentException("Provide the HTTPS URL of the official ESCO download.");
        }
        if (occupations == null || occupations.isEmpty() || occupations.size() > 250) {
            throw new IllegalArgumentException("Import between 1 and 250 ESCO occupation rows at a time.");
        }
        List<Job> imported = new ArrayList<>();
        for (Map<String, Object> row : occupations) {
            String title = requiredText(row, "occupation");
            for (Job existing : jobs.values()) {
                if (existing.getCompany().equalsIgnoreCase("ESCO")
                        && existing.getTitle().equalsIgnoreCase(title)) {
                    throw new IllegalArgumentException("ESCO occupation already exists: " + title);
                }
            }
            for (Job added : imported) {
                if (added.getTitle().equalsIgnoreCase(title)) {
                    throw new IllegalArgumentException("Duplicate occupation in import: " + title);
                }
            }
            imported.add(new Job(UUID.randomUUID().toString(), "ESCO", title,
                    readStringList(row, "skills"), "Not specified by ESCO",
                    "ESCO " + release.trim() + " · European Commission · " + sourceUrl.trim()));
        }
        for (Job job : imported) jobs.put(job.getId(), job);
        try {
            save();
        } catch (IOException exception) {
            for (Job job : imported) jobs.remove(job.getId());
            throw exception;
        }
        return List.copyOf(imported);
    }

    public synchronized boolean deleteCandidate(String id) throws IOException {
        Candidate removed = candidates.remove(id);
        if (removed == null) return false;
        try {
            save();
        } catch (IOException exception) {
            candidates.put(removed.getId(), removed);
            throw exception;
        }
        return true;
    }

    public synchronized boolean deleteJob(String id) throws IOException {
        Job removed = jobs.remove(id);
        if (removed == null) return false;
        try {
            save();
        } catch (IOException exception) {
            jobs.put(removed.getId(), removed);
            throw exception;
        }
        return true;
    }

    private void load() throws IOException {
        if (!Files.exists(storageFile)) return;
        Object parsed = Json.parse(Files.readString(storageFile));
        if (!(parsed instanceof Map<?, ?> root)) {
            throw new IOException("The saved data file must contain a JSON object.");
        }
        Object savedCandidates = root.get("candidates");
        Object savedJobs = root.get("jobs");
        if (savedCandidates instanceof List<?> list) {
            for (Object value : list) {
                Candidate candidate = candidateFromMap(asMap(value, "candidate"));
                candidates.put(candidate.getId(), candidate);
            }
        }
        if (savedJobs instanceof List<?> list) {
            for (Object value : list) {
                Job job = jobFromMap(asMap(value, "job"));
                jobs.put(job.getId(), job);
            }
        }
    }

    private void save() throws IOException {
        Path parent = storageFile.getParent();
        if (parent != null) Files.createDirectories(parent);
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("candidates", candidates.values().stream().map(Candidate::toMap).toList());
        root.put("jobs", jobs.values().stream().map(Job::toMap).toList());
        Files.writeString(storageFile, Json.stringify(root));
    }

    private static Candidate candidateFromMap(Map<String, Object> row) {
        return new Candidate(requiredText(row, "id"), requiredText(row, "name"),
                requiredText(row, "education"), requiredText(row, "experience"),
                readStringList(row, "skills"));
    }

    private static Job jobFromMap(Map<String, Object> row) {
        return new Job(requiredText(row, "id"), requiredText(row, "company"),
                requiredText(row, "title"), readStringList(row, "requiredSkills"),
                requiredText(row, "experienceRequirements"),
                row.get("source") instanceof String source ? source : "User-entered");
    }

    private static String requiredText(Map<String, Object> input, String key) {
        Object value = input.get(key);
        if (!(value instanceof String text) || text.isBlank()) {
            throw new IllegalArgumentException(key + " is required.");
        }
        return text.trim();
    }

    private static List<String> readStringList(Map<String, Object> input, String key) {
        Object value = input.get(key);
        if (!(value instanceof List<?> values)) {
            throw new IllegalArgumentException(key + " must be a list of skills.");
        }
        List<String> result = new ArrayList<>();
        for (Object item : values) {
            if (!(item instanceof String text)) {
                throw new IllegalArgumentException(key + " must contain only text values.");
            }
            if (!text.isBlank()) result.add(text.trim());
        }
        return result;
    }

    private static Map<String, Object> asMap(Object value, String label) throws IOException {
        if (!(value instanceof Map<?, ?> map)) {
            throw new IOException("Saved " + label + " record is invalid.");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            if (!(entry.getKey() instanceof String key)) {
                throw new IOException("Saved " + label + " record has an invalid field name.");
            }
            result.put(key, entry.getValue());
        }
        return result;
    }

    public static String normalizeSkill(String skill) {
        return skill.trim().toLowerCase(Locale.ROOT);
    }
}

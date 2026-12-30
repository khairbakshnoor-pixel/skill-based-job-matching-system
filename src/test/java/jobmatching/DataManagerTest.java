package jobmatching;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

public class DataManagerTest {
    public static void main(String[] args) throws IOException {
        Path temporaryDirectory = Files.createTempDirectory("skillbridge-data-test");
        try {
            runPersistenceAndValidationChecks(temporaryDirectory.resolve("app-data.json"));
            System.out.println("All data manager tests passed.");
        } finally {
            deleteTemporaryDirectory(temporaryDirectory);
        }
    }

    private static void runPersistenceAndValidationChecks(Path storageFile) throws IOException {
        DataManager manager = new DataManager(storageFile);
        Candidate candidate = manager.addCandidate(Map.of(
                "name", "Asha", "education", "BSc Computing", "experience", "1 year",
                "skills", List.of("Java", "SQL")));
        check(manager.getCandidates().size() == 1, "Candidate should be added.");
        expectInvalid(() -> manager.addCandidate(Map.of(
                "name", "asha", "education", "BSc", "experience", "1 year",
                "skills", List.of("Java"))), "Duplicate candidate names should be rejected.");

        Map<String, Object> candidateProfile = Map.of(
                "name", "Dataset Candidate 1",
                "category", "Information Technology",
                "education", "BSc Computing",
                "experience", "3 years",
                "skills", List.of("Java", "SQL"),
                "text", "raw resume text must not be persisted",
                "html", "<p>raw resume HTML must not be persisted</p>");
        Map<String, Object> candidateImport = manager.importCandidateProfiles(
                List.of(candidateProfile, candidateProfile));
        check(candidateImport.get("importedCount").equals(1),
                "A candidate dataset profile should be imported once.");
        check(candidateImport.get("duplicateCount").equals(1),
                "Duplicate candidate dataset profiles should be reported.");
        Candidate importedCandidate = manager.getCandidates().stream()
                .filter(item -> item.getName().equals("Dataset Candidate 1"))
                .findFirst().orElseThrow();
        check(importedCandidate.getCategory().equals("Information Technology")
                        && importedCandidate.getSource().contains("train.csv"),
                "Imported candidate category and local dataset provenance should be retained.");
        check(!importedCandidate.toMap().containsKey("text")
                        && !importedCandidate.toMap().containsKey("html"),
                "Resume text and HTML must not be persisted with candidate profiles.");

        manager.addJob(Map.of("company", "Example Co", "title", "Developer",
                "requiredSkills", List.of("Java"), "experienceRequirements", "Entry level"));
        expectInvalid(() -> manager.addJob(Map.of("company", "example co", "title", "developer",
                "requiredSkills", List.of("SQL"), "experienceRequirements", "Entry level")),
                "Duplicate company/title job records should be rejected.");

        Map<String, Object> pakistanJob = Map.of(
                "company", "ResearchSoft",
                "title", "Data Engineer",
                "requiredSkills", List.of("Python", "SQL"),
                "experienceRequirements", "2 Years",
                "department", "IT Jobs",
                "city", "Karachi",
                "postedDate", "12-Mar-21");
        Map<String, Object> importResult = manager.importPakistanJobs(List.of(pakistanJob, pakistanJob));
        check(importResult.get("importedCount").equals(1),
                "A Pakistan dataset job should be imported once.");
        check(importResult.get("duplicateCount").equals(1),
                "Duplicate dataset rows should be reported.");
        Job importedJob = manager.getJobs().stream()
                .filter(job -> job.getCompany().equals("ResearchSoft"))
                .findFirst().orElseThrow();
        check(importedJob.getSource().contains("Kaggle")
                        && importedJob.getSource().contains("Data files © Original Authors"),
                "Imported dataset jobs should retain source and copyright attribution.");

        DataManager reopened = new DataManager(storageFile);
        check(reopened.getCandidates().size() == 2, "Candidates should survive a server restart.");
        check(reopened.getJobs().size() == 2, "User and imported jobs should survive a server restart.");
        check(reopened.deleteCandidate(candidate.getId()), "Existing candidate should be deletable.");
        check(new DataManager(storageFile).getCandidates().size() == 1,
                "Deletion should persist to disk without removing imported candidates.");
    }

    private static void expectInvalid(ThrowingAction action, String message) throws IOException {
        try {
            action.run();
            throw new AssertionError(message);
        } catch (IllegalArgumentException expected) {
            // The input is invalid by design in this test.
        }
    }

    private static void deleteTemporaryDirectory(Path directory) throws IOException {
        try (Stream<Path> paths = Files.walk(directory)) {
            for (Path path : paths.sorted((left, right) -> right.compareTo(left)).toList()) {
                Files.deleteIfExists(path);
            }
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    @FunctionalInterface
    private interface ThrowingAction {
        void run() throws IOException;
    }
}

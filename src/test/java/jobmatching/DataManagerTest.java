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

        manager.addJob(Map.of("company", "Example Co", "title", "Developer",
                "requiredSkills", List.of("Java"), "experienceRequirements", "Entry level"));
        expectInvalid(() -> manager.addJob(Map.of("company", "example co", "title", "developer",
                "requiredSkills", List.of("SQL"), "experienceRequirements", "Entry level")),
                "Duplicate company/title job records should be rejected.");

        DataManager reopened = new DataManager(storageFile);
        check(reopened.getCandidates().size() == 1, "Candidates should survive a server restart.");
        check(reopened.getJobs().size() == 1, "User jobs should survive a server restart.");
        check(reopened.deleteCandidate(candidate.getId()), "Existing candidate should be deletable.");
        check(new DataManager(storageFile).getCandidates().isEmpty(),
                "Deletion should persist to disk.");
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

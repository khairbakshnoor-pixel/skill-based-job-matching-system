package jobmatching;

import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

public class Candidate {
    private final String id;
    private final String name;
    private final String education;
    private final String experience;
    private final List<String> skills;

    public Candidate(String id, String name, String education, String experience, List<String> skills) {
        this.id = requireText(id, "Candidate id");
        this.name = requireText(name, "Candidate name");
        this.education = requireText(education, "Education");
        this.experience = requireText(experience, "Experience");
        this.skills = cleanSkills(skills);
    }

    private static String requireText(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " is required.");
        }
        return value.trim();
    }

    private static List<String> cleanSkills(List<String> values) {
        if (values == null) {
            throw new IllegalArgumentException("At least one skill is required.");
        }
        Map<String, String> unique = new LinkedHashMap<>();
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                String cleaned = value.trim();
                unique.putIfAbsent(cleaned.toLowerCase(java.util.Locale.ROOT), cleaned);
            }
        }
        if (unique.isEmpty()) {
            throw new IllegalArgumentException("At least one skill is required.");
        }
        return new ArrayList<>(unique.values());
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getEducation() { return education; }
    public String getExperience() { return experience; }
    public List<String> getSkills() { return List.copyOf(skills); }

    public Map<String, Object> toMap() {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", id);
        row.put("name", name);
        row.put("education", education);
        row.put("experience", experience);
        row.put("skills", getSkills());
        return row;
    }
}

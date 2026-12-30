package jobmatching;

import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

public class Candidate {
    private final String id;
    private final String name;
    private final String category;
    private final String education;
    private final String experience;
    private final List<String> skills;
    private final String source;

    public Candidate(String id, String name, String education, String experience, List<String> skills) {
        this(id, name, "Not specified", education, experience, skills, "User-entered");
    }

    public Candidate(String id, String name, String category, String education, String experience,
                     List<String> skills, String source) {
        this.id = requireText(id, "Candidate id");
        this.name = requireText(name, "Candidate name");
        this.category = requireText(category, "Candidate category");
        this.education = requireText(education, "Education");
        this.experience = requireText(experience, "Experience");
        this.skills = cleanSkills(skills);
        this.source = requireText(source, "Candidate source");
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
    public String getCategory() { return category; }
    public String getEducation() { return education; }
    public String getExperience() { return experience; }
    public List<String> getSkills() { return List.copyOf(skills); }
    public String getSource() { return source; }

    public Map<String, Object> toMap() {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", id);
        row.put("name", name);
        row.put("category", category);
        row.put("education", education);
        row.put("experience", experience);
        row.put("skills", getSkills());
        row.put("source", source);
        return row;
    }
}

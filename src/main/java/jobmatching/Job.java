package jobmatching;

import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

public class Job {
    private final String id;
    private final String company;
    private final String title;
    private final List<String> requiredSkills;
    private final String experienceRequirements;
    private final String source;

    public Job(String id, String company, String title, List<String> requiredSkills,
               String experienceRequirements) {
        this(id, company, title, requiredSkills, experienceRequirements, "User-entered");
    }

    public Job(String id, String company, String title, List<String> requiredSkills,
               String experienceRequirements, String source) {
        this.id = requireText(id, "Job id");
        this.company = requireText(company, "Company name");
        this.title = requireText(title, "Job title");
        this.requiredSkills = cleanSkills(requiredSkills);
        this.experienceRequirements = requireText(experienceRequirements, "Experience requirements");
        this.source = requireText(source, "Job source");
    }

    private static String requireText(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " is required.");
        }
        return value.trim();
    }

    private static List<String> cleanSkills(List<String> values) {
        if (values == null) {
            throw new IllegalArgumentException("At least one required skill is needed.");
        }
        Map<String, String> unique = new LinkedHashMap<>();
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                String cleaned = value.trim();
                unique.putIfAbsent(cleaned.toLowerCase(java.util.Locale.ROOT), cleaned);
            }
        }
        if (unique.isEmpty()) {
            throw new IllegalArgumentException("At least one required skill is needed.");
        }
        return new ArrayList<>(unique.values());
    }

    public String getId() { return id; }
    public String getCompany() { return company; }
    public String getTitle() { return title; }
    public List<String> getRequiredSkills() { return List.copyOf(requiredSkills); }
    public String getExperienceRequirements() { return experienceRequirements; }
    public String getSource() { return source; }

    public Map<String, Object> toMap() {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", id);
        row.put("company", company);
        row.put("title", title);
        row.put("requiredSkills", getRequiredSkills());
        row.put("experienceRequirements", experienceRequirements);
        row.put("source", source);
        return row;
    }
}

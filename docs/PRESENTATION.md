# Presentation: Skill-Based Job Matching

Use this as a 10–12 slide presentation outline. Add the actual application screenshots described in `PROJECT_REPORT.md` after running the project.

## Slide 1 — Title

**Skill-Based Job Matching and Recommendation System**  
Discrete Mathematics · Weighted Bipartite Graphs · BFS · DFS · Kuhn Matching

## Slide 2 — Real-world problem

- Candidates and jobs describe skills in different lists.
- Manual comparison becomes slow as both lists grow.
- A job should be connected only when a candidate has at least one required skill.
- Group assignment must not give one opening to two people.

## Slide 3 — Why graph theory?

- Candidates and jobs naturally form two vertex sets.
- Edges encode eligible candidate/job relationships.
- Edge labels show the fraction of required skills matched.
- Graph traversal explores connected recommendations; bipartite matching assigns distinct jobs.

## Slide 4 — Dataset

- Source: **Pakistan's Job Market**, Kaggle, by Zeeshan-ul-hassan Usmani.
- Kaggle describes close to 7,000 postings from December 2019 to March 2021; the supplied CSV has 6,680 rows.
- Fields include job title, company, job type, experience, department, description, city, and posting date.
- The source has no structured skill field. The importer adds estimated tags by scanning the title and description with a keyword list.
- Kaggle says “Data files © Original Authors”; the source CSV is not bundled. Use only a copy you are authorized to use.
- A separate user-supplied candidate `train.csv` has 2,257 profiles, but its source/license is unknown. Do not call it a public dataset. The local-only importer uses its structured skills/category/education/experience and excludes IDs and raw resume text/HTML.
- Do not use the candidate CSV in the hosted demo or show personal resume information.
- README sample records are manual test examples, not dataset rows.

## Slide 5 — Graph representation

Draw candidates in a left column and jobs in a right column. Connect only shared-skill pairs. Put percentages on edges.

- Bipartite: no same-side edges.
- Undirected: the relationship is reciprocal.
- Weighted: weight is matching percentage.
- Example: 2 matching skills out of 3 requirements gives `66.7%`.

## Slide 6 — BFS manual example

Use edges Asha—Developer, Asha—Data Assistant, Ben—Developer.

Start at Asha; queue begins `[Asha]`. Discover Developer and Data Assistant, then discover Ben through Developer. Order: `Asha, Developer, Data Assistant, Ben`.

The dashboard exposes the queue and lets the audience step backward/forward.

## Slide 7 — DFS manual example

With the same adjacency order, start at Asha. Follow Developer to Ben, backtrack, then visit Data Assistant.

Order: `Asha, Developer, Ben, Data Assistant`. DFS can produce a different valid order if neighbor order changes.

## Slide 8 — Kuhn matching manual example

- Asha: Java, SQL. Ben: Java. Chen: Go.
- Developer requires Java. Data Assistant requires SQL.
- First assign Asha → Developer.
- Ben also needs Developer; find augmenting path: move Asha → Data Assistant, then Ben → Developer.
- Final cardinality: 2; Chen remains unmatched.

Percentages describe edge suitability. Kuhn maximizes assignment count, not total weight.

## Slide 9 — Complexity

| Algorithm | Complexity |
|---|---|
| BFS | `O(V + E)` |
| DFS | `O(V + E)` |
| Kuhn maximum matching | `O(VE)` |

Explain `V` as vertices and `E` as eligible edges.

## Slide 10 — Live demonstration

1. Start the server using the README PowerShell commands.
2. In the local Java app, open **Candidate data** and import a small sample from `train.csv`. Explain that its source/license is unknown, the labels are anonymized, and raw resume text/HTML is ignored.
3. Open **Pakistan jobs**, import 25 rows from the supplied CSV, and explain the Kaggle source and keyword-derived skill-tag limitation.
4. Add a candidate with skills shown on an imported role; demonstrate the recommendation percentage and missing skills.
5. Select the candidate and step through BFS, then DFS; point out the current node, visited nodes, selected edge, and traversal order. Demonstrate Previous, Next, Auto play, and Reset in the dark graph workspace.
6. Run Kuhn matching and confirm that no job is assigned to two candidates.
7. For a guaranteed reassignment example, use a clean data file and enter Asha (Java, SQL), Ben (Java), Chen (Go), Developer (Java), and Data Assistant (SQL), in that order. Show Asha moving to Data Assistant so Ben can take Developer.

For the Vercel public demo, explain that each browser stores its own synthetic records and sends them to stateless calculation functions; candidate dataset import is disabled there, and real candidate data must not be entered.

## Slide 11 — Testing and limitations

- Tie the evidence back to the rubric: problem/dataset (2), graph representation (2), three algorithms (6), correctness/visualization (3), manual explanation (4), viva/live demo (2), and report (1).
- Be transparent: the Kaggle CSV is imported from an authorized local copy and is not bundled; the supplementary candidate CSV has unknown provenance/license and is not claimed as public. Real screenshots must be captured from the running app.
- Imported Pakistan dataset skill tags are heuristics, not employer-authored requirements; Kaggle lists the files as “Data files © Original Authors.”
- Show the provided algorithm and data-manager test commands/results after execution.
- Mention exact text skill matching, local JSON storage, and no experience filtering.
- Distinguish maximum cardinality from maximum weight.
- Explain that the prototype supports, but does not automate, human hiring decisions.

## Slide 12 — Conclusion and questions

The project connects discrete graph concepts to a clear job-recommendation use case. It shows how traversal and augmenting paths find relationships and non-conflicting assignments.

## Presenter checklist before submission

1. Import a small, verified ESCO subset and keep its version, language, download URL, and attribution/license notice with the report. Do not call the README manual examples ESCO records.
2. Run both Java test programs and record the actual output.
3. Capture genuine screenshots of the dashboard, recommendations, a traversal step, and matching reassignment.
4. Rehearse the manual examples and explain the current node, visited set, selected edge, queue/recursion, and final assignment at each step.

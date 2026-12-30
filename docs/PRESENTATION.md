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

- Source planned/imported through the app: European Commission ESCO classification.
- Use an official version/language and the linked occupation-skill relations.
- Record release, URL, language, and attribution.
- The demo records in the README are manually created test examples, not ESCO data.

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
2. With an empty dataset, add Asha (BSc Computing, 1 year, Java and SQL), Ben (BSc Computing, entry level, Java), and Chen (BS Mathematics, entry level, Go), in that order.
3. Add Northstar Labs — Developer (Java) first, then Cedar Analytics — Data Assistant (SQL). Show that Chen has no edge.
4. Select Asha and step through BFS, then DFS; point out the queue/current node, visited nodes, selected edge, and traversal order.
5. Run Kuhn matching. Asha first takes Developer; Ben then triggers reassignment of Asha to Data Assistant, leaving Developer for Ben. Chen remains unmatched.
6. Confirm there are two assignments for two distinct jobs, then add another candidate with no shared skill and verify no edge appears.
7. Optionally import a verified ESCO subset and point out its source label.

For the Vercel public demo, explain that each browser stores its own synthetic records and sends them to stateless calculation functions; do not enter real candidate data.

## Slide 11 — Testing and limitations

- Tie the evidence back to the rubric: problem/dataset (2), graph representation (2), three algorithms (6), correctness/visualization (3), manual explanation (4), viva/live demo (2), and report (1).
- Be transparent: genuine ESCO rows are not bundled, Java test execution is pending, and real screenshots must be captured from the running app.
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

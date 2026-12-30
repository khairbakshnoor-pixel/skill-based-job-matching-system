# Skill-Based Job Matching and Recommendation System

## 1. Project introduction

This project models job recommendations as a weighted bipartite graph. Candidate profiles and job opportunities form separate vertex sets. An edge represents at least one shared skill, and its weight represents the percentage of that job's required skills held by the candidate. A local Java web application lets a user maintain records, inspect recommendations, traverse the graph, and compute a maximum-cardinality assignment.

## 2. Problem statement

Job seekers and employers often need to compare many candidate skills against many job requirements. Manual comparison can miss relevant connections and does not show how a group of candidates might be assigned to distinct jobs. This project provides a transparent graph model and algorithms for exploring those relationships. It is an educational prototype, not an automated hiring decision system.

## 3. Project objectives

- Represent candidates and job opportunities as the two vertex sets of a bipartite graph.
- Calculate skill-based edge eligibility and matching percentages.
- Support candidate/job entry, validation, duplicate checks, deletion, and local persistence.
- Implement BFS, DFS, and Kuhn augmenting-path maximum matching manually in Java.
- Explain and visualize graph traversal and matching steps.
- Keep imported public occupation data distinguishable from user-entered examples.
- Provide reproducible build/test instructions and presentation material.

## 20-mark rubric alignment

This table maps the project to the assessment rubric. It is an evidence checklist, not a predicted grade; the instructor awards marks based on the submitted work and live explanation.

| Assessment criterion | Marks | Project evidence and presentation plan | Current evidence status |
|---|---:|---|---|
| Real-world problem and dataset understanding | 2 | Sections 2, 4, and 5 explain job matching and cite the Kaggle Pakistan job-postings dataset; the dashboard imports an attributed CSV subset. | The importer is implemented and the supplied CSV was inspected (6,680 rows). Import it in the local app and verify the resulting records before claiming a live dataset demonstration. The raw CSV is not bundled. |
| Graph or tree representation | 2 | Sections 6–8 define candidate/job vertices, eligible edges, weights, and why the graph is bipartite, weighted, and undirected. | Explained and represented in the interactive graph. |
| Implementation of three algorithms | 6 | Sections 9–11 describe Java BFS, DFS, and Kuhn augmenting-path matching, with pseudocode and complexity. | Algorithms are implemented manually; execution of the Java test programs is still pending in this environment. |
| Correctness and step-by-step visualization | 3 | The dashboard exposes traversal/matching traces, visited/current nodes, selected edges, and previous/next/reset controls. Section 14 lists focused correctness scenarios. | Controls and traces are implemented. Capture actual application screenshots and run the Java tests before submission. |
| Algorithm explanation and manual working | 4 | Sections 9–11 and presentation slides 6–8 work through deterministic BFS, DFS, and Kuhn examples. | Manual examples are included; explain that neighbor order can change traversal order and Kuhn optimizes cardinality, not weights. |
| Viva and demonstration understanding | 2 | The presentation gives a live-demo sequence; `VIVA_QUESTIONS.md` provides concise answers. | Rehearse the same inputs and explain each observed step rather than only showing final output. |
| Report and documentation | 1 | This report, README setup/test instructions, presentation outline, and viva guide. | Written materials are present; replace pending test/screenshot notes with genuine results before final submission. |

## 4. Real-world application

The model can demonstrate how a career center, training program, or employment service might shortlist opportunities by skill overlap. A candidate with some required skills receives a recommendation that exposes both matched and missing skills. At group level, maximum matching illustrates how to avoid assigning one opening to multiple candidates. Real recruitment systems would also need consent, privacy safeguards, fair hiring review, richer skill equivalence, experience rules, and human oversight.

## 5. Dataset source and description

The primary public dataset selected for this project is **Pakistan's Job Market**, published on Kaggle by **Zeeshan-ul-hassan Usmani**: <https://www.kaggle.com/datasets/zusmani/pakistans-job-market>. Its Kaggle description reports close to 7,000 job openings in Pakistan from December 2019 to March 2021, with job title, department, experience, posting date, city, job type, description, and a post label. The CSV supplied for this project contains 6,680 data rows with those fields.

Kaggle lists the data-file terms as **“Data files © Original Authors”** and does not provide an open license identifier. The raw CSV is not committed or redistributed in this repository. The local dashboard accepts a user-authorized copy and imports at most 100 records per batch, retaining dataset attribution and available department, city, and posting-date metadata. The user must verify they have permission to use their copy.

The source has no structured skill-requirements column. To make skill-based matching possible, the importer applies a transparent built-in keyword list to the job name and description. Extracted terms (such as Java, SQL, Excel, Sales, or Customer Service) are **estimated skill tags**, not employer-verified requirements. Rows with no recognized terms and duplicate company/title records are skipped. This assumption must be explained in the presentation.

The README's hand-authored records are only test examples and are not dataset rows. The app also retains an optional ESCO occupation importer, but ESCO is not the primary dataset used for this project.

The user also supplied a separate candidate `train.csv` with 2,257 rows and structured `category`, `skills`, `education`, and `experience` fields, alongside `text` and `html` resume columns. Its source and license are not identified by the file, so it is supplementary user-provided input, **not a verified public dataset** and not the cited source for the public-dataset requirement. The local-only importer creates anonymous candidate labels and stores only those four structured fields plus extracted skills; it ignores the CSV ID and raw resume text/HTML. The original file is not bundled. Verify its provenance, processing permission, and privacy before using or presenting it.

## 6. Graph representation

Let `C` be the set of candidates and `J` the set of jobs. The graph is `G = (V, E, w)`, where `V = C ∪ J`. A candidate `c` and job `j` have an edge exactly when their skill sets share at least one job-required skill. The edge weight is:

`w(c, j) = (number of matched required skills / total required job skills) × 100`

For example, if a job requires Java, SQL, and Git and a candidate has Java and SQL, the edge weight is `(2 / 3) × 100 = 66.7%`. Git is shown as missing.

## 7. Vertices and edges

- **Candidate vertex:** candidate name and profile information, including education, experience, and skills.
- **Job vertex:** company, title, experience requirements, required skills, and data source.
- **Edge:** an eligible candidate/job skill relationship, with matching percentage and matched/missing skill lists.
- **No edge:** a candidate and job with zero matching required skills.

## 8. Graph type

- **Bipartite:** vertices divide into `C` and `J`; each edge has one endpoint in each set. Candidate-candidate and job-job edges are not permitted.
- **Weighted:** every eligible edge has a numeric skill matching percentage.
- **Undirected:** the edge expresses the same relationship from candidate to job or job to candidate. BFS/DFS may start at a candidate, but the relationship has no direction.

## 9. Breadth-First Search (BFS)

BFS explores the connected component in levels using a FIFO queue. The implementation records the queue, visited nodes, current node, selected edge, and traversal order for step controls.

**Pseudocode**

```text
BFS(start):
    visited = {start}
    queue = [start]
    while queue is not empty:
        current = removeFront(queue)
        for each neighbor of current:
            if neighbor is not in visited:
                add neighbor to visited
                addBack(queue, neighbor)
            record the current edge and queue as a step
    return traversal order and steps
```

**Manual example:** edges are Asha—Developer, Asha—Data Assistant, and Ben—Developer. Starting at Asha, BFS visits Asha, then both adjacent jobs, then Ben through the Developer job. One deterministic order is `Asha → Developer → Data Assistant → Ben`.

**Time complexity:** `O(V + E)` using adjacency lists and a queue.

## 10. Depth-First Search (DFS)

DFS follows one unvisited neighbor as far as possible before backtracking. The implementation uses recursion and records visits, selected edges, already-visited neighbors, and return steps.

**Pseudocode**

```text
DFS(current):
    mark current visited
    append current to traversal order
    for each neighbor of current:
        record the edge being considered
        if neighbor is not visited:
            DFS(neighbor)
        record backtracking when returning
```

**Manual example:** with the same graph and adjacency order, start at Asha, follow Developer to Ben, backtrack to Developer and Asha, then visit Data Assistant. The order is `Asha → Developer → Ben → Data Assistant`. A different neighbor order can produce a different valid DFS order.

**Time complexity:** `O(V + E)` using adjacency lists.

## 11. Bipartite maximum matching

The implementation uses Kuhn's augmenting-path algorithm. For each candidate, it searches eligible jobs. When a job is occupied, the algorithm tries to move its current candidate to another eligible job. If it finds a path, assignments along the path are updated. A per-search visited-job set prevents cycling.

**Pseudocode**

```text
for each candidate c:
    clear visitedJobs
    tryAugment(c)

tryAugment(c):
    for each eligible job j for c:
        if j is already in visitedJobs: continue
        mark j visited
        if j is free or tryAugment(owner(j)):
            assign j to c
            return true
    return false
```

**Manual example:** Asha has Java and SQL; Ben has Java; Chen has Go. Developer requires Java; Data Assistant requires SQL. First Asha gets Developer. Ben also needs Developer, so the search reroutes Asha to Data Assistant and assigns Developer to Ben. Chen has no eligible edge. The final result has two assignments: Asha—Data Assistant and Ben—Developer. No job is assigned twice.

Kuhn maximizes **cardinality** (the number of assignments), not the sum of edge weights. The edge percentages are displayed as suitability information and do not alter the objective.

**Time complexity:** `O(VE)` for the standard adjacency-list Kuhn algorithm.

## 12. Algorithm complexity summary

| Algorithm | Main data structure | Time complexity |
|---|---|---|
| BFS | Queue and visited set | `O(V + E)` |
| DFS | Recursion and visited set | `O(V + E)` |
| Kuhn maximum matching | Recursive augmenting-path search | `O(VE)` |

`V` is the number of graph vertices; `E` is the number of eligible skill-match edges.

## 13. Application screenshots

No screenshots are embedded yet. Do not treat mockups or test data as screenshots. After running `README.md` setup, capture these actual application states with Windows Snipping Tool and save them in `docs/screenshots/`:

1. `dashboard.png` — empty/overview dashboard and statistics.
2. `candidate-job-data.png` — entered candidates, jobs, and skill-match table.
3. `graph-bfs-step.png` — graph with a BFS step selected and visited nodes highlighted.
4. `kuhn-assignment.png` — final assignments and a reassignment step.
5. `pakistan-dataset.png` — imported source-attributed jobs after importing the provided CSV.
6. `candidate-dataset.png` — a small anonymized candidate sample imported from the local `train.csv`.
7. `esco-import.png` — only if a genuine ESCO subset has been imported.

This evidence is intentionally marked pending rather than fabricated.

## 14. Testing results

Dependency-free executable tests are in `src/test/java/jobmatching/GraphAlgorithmsTest.java` and `DataManagerTest.java`. They cover:

| Scenario | Expected check | Execution status in this environment |
|---|---|---|
| Multiple candidates/jobs and shared skills | BFS/DFS orders and eligible edge count | Passed with JDK 25 |
| Kuhn reassignment | Finds two assignments where a greedy first choice would block Ben | Passed with JDK 25 |
| More candidates than jobs | No duplicate job assignment; unmatched candidate reported | Passed with JDK 25 |
| No shared skills / no jobs | No graph edge and zero assignments | Passed with JDK 25 |
| Candidate/job validation and duplicates | Duplicate name and company/title rejected | Passed with JDK 25 |
| Candidate CSV import and duplicates | Anonymous profile, category, source note, duplicate handling, and no raw resume fields persisted | Passed with JDK 25 |
| Pakistan dataset import and duplicates | Source attribution retained; duplicate company/title rows reported | Passed with JDK 25 |
| Local persistence and deletion | Saved records survive reload; deletion persists | Passed with JDK 25 |

Both programs were compiled and executed with JDK 25; they printed `All graph algorithm tests passed.` and `All data manager tests passed.` The candidate importer is covered by the data-manager test; verify the browser upload in the local Java app using the instructions in `README.md`.

## 15. Limitations

- Skill equivalence is exact text matching after case normalization; synonyms and ESCO concept URIs are not yet used for matching.
- Experience and education are collected/displayed but are not eligibility filters.
- Local JSON storage is intended for a classroom demonstration, not concurrent production use.
- There is no authentication or multi-user access control; the server binds to loopback.
- Vis.js Network is loaded from a pinned CDN, so the interactive visualization requires internet access.
- The raw Pakistan dataset is not bundled because Kaggle lists its data files as © Original Authors. The importer relies on the user to select an authorized copy.
- Skill tags for the Pakistan dataset are keyword-derived estimates because the source has no structured required-skills field; the keyword list can miss skills or tag incidental mentions.
- The Vercel open-demo build is a separate Node.js serverless adapter; its records are browser-local and its calculation requests are sent to Vercel. The academic/local backend and primary algorithm implementation remain Java.
- The project is educational and must not make hiring decisions without human review.

## 16. Conclusion

SkillBridge demonstrates how a weighted bipartite graph can represent candidate/job skill overlap. It combines matching scores with BFS, DFS, and a manual Kuhn implementation to make graph traversal and maximum-cardinality assignment observable. The dashboard, import workflow, tests, and supporting materials provide a foundation for a university demonstration; runtime verification and actual screenshots should be completed on a JDK-equipped Windows computer.

## 17. AI tools used

Copilot SDK in VS Code assisted with code scaffolding, implementation suggestions, test design, and documentation drafting. The project author should review, run, understand, and be prepared to explain all submitted code and follow the university's AI-use disclosure rules.

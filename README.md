# SkillBridge — Skill-Based Job Matching System

Discrete Mathematics project: Java local app with a serverless Vercel demo and graph algorithms.

A local Java 17 application for demonstrating a skill-based weighted bipartite graph, plus a Vercel public-demo build. The academic/local backend uses Java's built-in `HttpServer`; BFS, DFS, and Kuhn matching are implemented manually in Java. The Vercel demo uses Node.js serverless calculation endpoints and browser-local record storage. Vis.js Network is used only to render the graph.

## Features

- Candidate and job create/list/delete flows, input checks, duplicate checks, and JSON-file persistence.
- Matching percentage, matched/missing skills, and graph edges only when at least one required skill is shared.
- BFS and DFS from a chosen candidate, with traversal order and previous/next/reset step controls.
- Kuhn augmenting-path maximum-cardinality matching with reassignment steps and a one-candidate/one-job assignment constraint.
- Responsive dashboard, interactive graph, statistics, and a CSV-to-ESCO-subset import flow that stores source attribution.
- Markdown report, presentation outline, viva questions, and dependency-free Java test programs.
- Vercel-ready public demo: each visitor's records stay in that browser; stateless Node.js endpoints calculate graph data and algorithms.

Kuhn maximizes the **number** of assignments. Match percentages describe eligible edges; they are not summed or optimized, so the algorithm is not maximum-weight matching.

## Project layout

```text
JobMatchingSystem/
├── Main.java                              # Simple root entry point for VS Code
├── src/
│   ├── main/java/jobmatching/
│   │   ├── Main.java                      # HTTP API and local web server
│   │   ├── Candidate.java
│   │   ├── Job.java
│   │   ├── Graph.java
│   │   ├── GraphAlgorithms.java            # Manual BFS and DFS
│   │   ├── MatchingAlgorithm.java          # Manual Kuhn augmenting paths
│   │   ├── DataManager.java
│   │   └── Json.java
│   ├── resources/web/
│   │   ├── index.html
│   │   ├── styles.css
│   │   └── app.js
│   └── test/java/jobmatching/
│       ├── GraphAlgorithmsTest.java
│       └── DataManagerTest.java
├── api/
│   ├── graph.js                            # Stateless Vercel graph/stat endpoint
│   └── algorithm.js                        # Stateless Vercel BFS/DFS/Kuhn endpoint
├── lib/vercel-graph.js                     # Manual Node.js graph algorithms for hosted demo
├── scripts/build-vercel.mjs                # Prepares static Vercel output
├── tests/vercel-graph.test.js               # Node built-in test runner
├── package.json
├── vercel.json
├── docs/
│   ├── PROJECT_REPORT.md
│   ├── PRESENTATION.md
│   └── VIVA_QUESTIONS.md
├── data/                                   # Local JSON storage created at runtime
├── out/                                    # Compiled .class files
├── .gitignore
└── README.md
```

## Install and run on Windows

1. Install a **JDK 17 or later**, for example [Eclipse Temurin JDK 17](https://adoptium.net/temurin/releases/?version=17). In its Windows MSI installer, enable `JAVA_HOME` and `PATH` options if offered.
2. Restart VS Code, open the project root folder, and run `java -version` and `javac -version` in its PowerShell terminal. Both must show version 17 or later.
3. Compile the backend and root entry point:

```powershell
New-Item -ItemType Directory -Force out
$mainSources = @(Get-ChildItem -Path src\main\java -Recurse -Filter *.java | ForEach-Object FullName) + @('Main.java')
javac --add-modules jdk.httpserver -d out $mainSources
```

4. Compile and run the focused tests:

```powershell
$testSources = Get-ChildItem -Path src\test\java -Recurse -Filter *.java | ForEach-Object FullName
javac --add-modules jdk.httpserver -cp out -d out $testSources
java --add-modules jdk.httpserver -cp out jobmatching.GraphAlgorithmsTest
java --add-modules jdk.httpserver -cp out jobmatching.DataManagerTest
```

5. Start the server and open the local address:

```powershell
java --add-modules jdk.httpserver -cp out Main
```

Visit [http://localhost:8080](http://localhost:8080). Keep the terminal open while using the app; press **Ctrl+C** to stop. Start it from the project root because the static assets and local data path are relative to that directory. The root `Main.java` delegates to the packaged server class in `src\main\java\jobmatching\Main.java`.

The Java backend has no Maven/Gradle or third-party dependency. The Vis.js Network renderer is loaded from a pinned CDN URL in `index.html`; an internet connection is needed for the interactive visualization. Other dashboard functions still work if the CDN is unavailable, and the page displays a renderer warning.

App data is saved locally in `data\app-data.json`. It is created when a record is first added. To clear demo data, stop the server and delete only that file.

## Vercel demo mode

The original Java/HttpServer app remains the local university-project implementation. The Vercel deployment is a separate open demo mode: candidate/job records use each visitor's browser `localStorage`, so visitors do not share records and there is no hosted database. When someone calculates graph results or runs BFS/DFS/matching, their current demo records are sent in that request to Vercel's Node.js function for computation. The project does not write those records to server storage. **Only use synthetic demonstration data on the public deployment; do not enter real candidate personal information.**

Vercel build files are ready in `vercel.json`, `package.json`, `scripts\build-vercel.mjs`, and `api\`. Requirements: Node.js 20+ for local build/test and an internet connection for Vis.js. Check locally:

```powershell
npm test
npm run build
```

For Vercel:

1. Push the project root (not only `src\`) to the chosen GitHub repository. The public repo must not contain `data\app-data.json`, real candidate records, passwords, or API tokens; `.gitignore` excludes the local data file, build output, and Vercel metadata.
2. In Vercel, **Add New → Project**, import that GitHub repository, and keep the repository root as the project root.
3. Use the `Other` preset if prompted. Build command: `npm run build`; output directory: `dist`. Vercel detects the `api\` functions automatically.
4. Deploy and open the resulting URL. Add demo records, refresh, then check they remain in that browser only. Test API functions and algorithm controls.

GitHub/Vercel account authentication and deployment are not stored in this source tree. No passwords or tokens belong in source files or chat.

Hosted demo calculation endpoints:

| Method | Endpoint | Purpose |
|---|---|---|
| `POST` | `/api/graph` | Calculate graph, recommendations, and per-visitor statistics from the request body |
| `POST` | `/api/algorithm` | Run `bfs`, `dfs`, or `matching` against submitted browser-local records |

## APIs

| Method | Endpoint | Purpose |
|---|---|---|
| `GET` | `/api/health` | Server health |
| `GET`, `POST` | `/api/candidates` | List or add candidates |
| `DELETE` | `/api/candidates/{id}` | Delete a candidate |
| `GET`, `POST` | `/api/jobs` | List or add jobs |
| `DELETE` | `/api/jobs/{id}` | Delete a job |
| `GET` | `/api/matches` | Recommendations sorted by match percentage |
| `GET` | `/api/matches?candidateId={id}` | Filter recommendations by candidate |
| `GET` | `/api/graph` | Graph nodes and weighted edges |
| `GET` | `/api/stats` | Dashboard totals, including maximum assignments |
| `GET` | `/api/algorithms/bfs?candidateId={id}` | BFS order and step trace |
| `GET` | `/api/algorithms/dfs?candidateId={id}` | DFS order and step trace |
| `GET` | `/api/matching` | Kuhn assignments, percentages, and augmenting-path steps |
| `POST` | `/api/dataset/esco/import` | Import up to 250 prepared ESCO occupation rows |

## Demo records and manual testing

The following are **manually authored demonstration inputs**, not public ESCO records. With the server running, use another PowerShell terminal:

```powershell
$base = 'http://localhost:8080'
Invoke-RestMethod -Method Post -Uri "$base/api/candidates" -ContentType 'application/json' -Body '{"name":"Sam Lee","education":"BSc Computing","experience":"1 year","skills":["Java","SQL","Git"]}'
Invoke-RestMethod -Method Post -Uri "$base/api/candidates" -ContentType 'application/json' -Body '{"name":"Riya Das","education":"BSc Information Systems","experience":"Entry level","skills":["Python","Communication"]}'
Invoke-RestMethod -Method Post -Uri "$base/api/jobs" -ContentType 'application/json' -Body '{"company":"Northstar Labs","title":"Junior Developer","requiredSkills":["Java","SQL","Testing"],"experienceRequirements":"Entry level"}'
Invoke-RestMethod -Method Post -Uri "$base/api/jobs" -ContentType 'application/json' -Body '{"company":"Cedar Analytics","title":"Data Assistant","requiredSkills":["Python","SQL"],"experienceRequirements":"0-1 years"}'
Invoke-RestMethod -Uri "$base/api/matches" | ConvertTo-Json -Depth 5
Invoke-RestMethod -Uri "$base/api/algorithms/bfs?candidateId=<Sam-ID>" | ConvertTo-Json -Depth 8
Invoke-RestMethod -Uri "$base/api/algorithms/dfs?candidateId=<Sam-ID>" | ConvertTo-Json -Depth 8
Invoke-RestMethod -Uri "$base/api/matching" | ConvertTo-Json -Depth 8
```

Replace `<Sam-ID>` with Sam's actual `id` from `GET /api/candidates` (without angle brackets). Expected graph: three edges—Sam to both jobs, and Riya to Cedar Analytics. A candidate with no shared required skills has no edge. There are more candidates than jobs only when you add additional candidate test data; the matching result must never assign a job twice.

## ESCO data source, attribution, and import

The application supports a user-prepared, manageable subset from the official [European Skills, Competences, Qualifications and Occupations (ESCO) classification](https://esco.ec.europa.eu/), maintained by the European Commission. This repository does **not** contain a bundled public ESCO sample. All demo records above are manual examples.

1. Visit the [official ESCO Download area](https://esco.ec.europa.eu/en/use-esco/download) and select a release, classification content, language, and file type. Follow the download flow to obtain the occupations and related skills/occupation-skill relation files for that release; it may require accepting the privacy statement and requesting a download link.
2. Select a small subset and map its occupation preferred labels and related skill labels into a UTF-8 CSV with these exact headers:

   ```csv
   occupation,skills
   "[occupation label from your selected ESCO release]","[skill label]|[another skill label]"
   ```

   The bracketed row is a format illustration, not an actual ESCO record. Keep the occupation-skill relation grounded in the files from the same ESCO release.
3. In the **ESCO data** dashboard section, provide that release/version, the official HTTPS source URL, and the prepared CSV. Import is capped at 250 rows per batch.
4. The imported job records retain the release and source URL. Preserve any license/attribution notice and language/version supplied with the actual download. Do not label manually invented sample records as ESCO.

The import endpoint expects JSON with `release`, `sourceUrl`, and `occupations`, where each occupation has `occupation` text and a `skills` string array. The UI converts the CSV format above to this request.

## Graph definition

- **Left vertex set:** candidates. **Right vertex set:** available jobs.
- **Bipartite:** only candidate-to-job edges are allowed; no edges connect two candidates or two jobs.
- **Undirected:** a candidate/job edge represents the same relationship from either endpoint. Algorithms choose a start candidate, but the relationship has no direction.
- **Weighted:** edge weight is `(matching required skills / total required job skills) × 100`.
- **Eligibility:** only create an edge when at least one required skill matches. Skill comparison ignores case; recommendation rows show matched and missing requirements.

## Algorithm notes

- **BFS:** queue-based exploration of the undirected graph, level by level; implementation returns queue, visited nodes, selected edge, and traversal order at each step.
- **DFS:** recursive exploration, descending to a new neighbor before backtracking; implementation reports visit, edge, and return steps.
- **Kuhn matching:** for each candidate, a recursive augmenting-path search visits each job at most once in that search. If an occupied job’s candidate can move to another eligible job, it reassigns the occupied job to the current candidate. This maximizes cardinality, not total edge weight.
- **Complexities:** BFS `O(V + E)`; DFS `O(V + E)`; Kuhn bipartite matching `O(VE)` in the standard adjacency-list bound, with `V` vertices and `E` eligible candidate-job edges.

See [the project report](docs/PROJECT_REPORT.md), [presentation outline](docs/PRESENTATION.md), and [viva questions](docs/VIVA_QUESTIONS.md) for the university submission material.

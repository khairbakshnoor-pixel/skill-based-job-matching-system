# Possible Viva Questions and Simple Answers

1. **What is the aim of this project?**  
   To recommend jobs from skill overlap and demonstrate graph algorithms on candidate/job data.

2. **Why use a graph?**  
   Candidates and jobs are entities, and a shared-skill relationship is naturally an edge.

3. **Why is this graph bipartite?**  
   Its vertices are split into candidates and jobs, and every edge joins one candidate to one job.

4. **Why is the graph undirected?**  
   A candidate-job match is the same relationship from either endpoint; it has no direction.

5. **What does an edge weight mean?**  
   The percentage of that job's required skills present in the candidate profile.

6. **When do you create an edge?**  
   Only when at least one required job skill matches a candidate skill.

7. **How do you calculate the matching percentage?**  
   Matching required skills divided by total required job skills, multiplied by 100.

8. **What data structure does BFS use?**  
   A FIFO queue and a visited set.

9. **How does DFS differ from BFS?**  
   DFS follows one path deeply and backtracks; BFS visits by levels.

10. **What is an augmenting path?**  
    An alternating path that can move an existing assignment and add one more candidate-job pair.

11. **What does Kuhn's algorithm maximize?**  
    The number of assignments, called maximum cardinality.

12. **Does Kuhn maximize the total matching percentage?**  
    No. The percentages label eligible edges; this implementation is not maximum-weight matching.

13. **How do you prevent a job being assigned twice?**  
    The matching keeps one current owner per job and reroutes that owner before taking an occupied job.

14. **What is BFS/DFS time complexity?**  
    `O(V + E)` with adjacency lists.

15. **What is Kuhn matching time complexity?**  
    The standard bound is `O(VE)` for `V` vertices and `E` edges.

16. **What if a candidate has no matching skills?**  
    The graph has no edge from that candidate to a job, so no recommendation or assignment is created.

17. **What is ESCO?**  
    The European Commission's classification of occupations, skills, competences, and qualifications.

18. **Are the README sample records from ESCO?**  
    No. They are manually authored demonstration examples and are labeled as such.

19. **What are the current project limitations?**  
    Skills use exact case-insensitive text matching, experience is not a filter, and data is stored locally in JSON.

20. **What does the backend use to serve the frontend?**  
    Java's built-in `HttpServer`, with JSON endpoints consumed by browser JavaScript.

21. **Which public dataset does the project use?**

    Pakistan's Job Market on Kaggle, published by Zeeshan-ul-hassan Usmani. It describes close to 7,000 postings from December 2019 to March 2021.

22. **Does that dataset provide structured required skills?**

    No. The importer estimates skill tags by matching a documented keyword list against job titles and descriptions.

23. **Why is the source CSV not committed to GitHub?**

    Kaggle lists the data files as “Data files © Original Authors,” not as an open-license file. The project imports an authorized local copy without redistributing it.

24. **What does the supplied candidate `train.csv` contribute?**

    It provides structured categories, skills, education, and experience for a small candidate sample. Its source and license are unknown, so we do not claim it as a public dataset.

25. **Are the resumes from `train.csv` saved or shown in the application?**

    No. The importer creates anonymous candidate labels and ignores the CSV ID, raw resume text, and HTML. It is enabled only in the local Java app.

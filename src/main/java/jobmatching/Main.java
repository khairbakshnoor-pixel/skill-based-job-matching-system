package jobmatching;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Main {
    private static final int PORT = 8080;
    private static final Path WEB_DIRECTORY = Path.of("src", "main", "resources", "web");

    public static void main(String[] args) throws IOException {
        DataManager dataManager = new DataManager(Path.of("data", "app-data.json"));
        HttpServer server = HttpServer.create(
                new InetSocketAddress(InetAddress.getLoopbackAddress(), PORT), 0);
        server.createContext("/", exchange -> handle(exchange, dataManager));
        server.start();
        System.out.println("Job Matching System is running at http://localhost:" + PORT);
        System.out.println("Data is saved in data\\app-data.json. Press Ctrl+C to stop the server.");
    }

    private static void handle(HttpExchange exchange, DataManager dataManager) throws IOException {
        try {
            String path = exchange.getRequestURI().getPath();
            String method = exchange.getRequestMethod();
            if (path.startsWith("/api/")) {
                handleApi(exchange, dataManager, method, path);
            } else if ("GET".equals(method)) {
                servePage(exchange, path);
            } else {
                sendError(exchange, 404, "The requested route was not found.");
            }
        } catch (IllegalArgumentException exception) {
            sendError(exchange, 400, exception.getMessage());
        } catch (IOException exception) {
            System.err.println("Request could not be completed: " + exception.getMessage());
            if (exchange.getResponseCode() == -1) {
                sendError(exchange, 500, "The request could not be completed.");
            }
        } finally {
            exchange.close();
        }
    }

    private static void handleApi(HttpExchange exchange, DataManager dataManager,
                                  String method, String path) throws IOException {
        if ("GET".equals(method) && "/api/health".equals(path)) {
            sendJson(exchange, 200, Map.of("status", "ok"));
            return;
        }
        if ("GET".equals(method) && "/api/candidates".equals(path)) {
            sendJson(exchange, 200, dataManager.getCandidates().stream().map(Candidate::toMap).toList());
            return;
        }
        if ("POST".equals(method) && "/api/candidates".equals(path)) {
            sendJson(exchange, 201, dataManager.addCandidate(readJsonObject(exchange)).toMap());
            return;
        }
        if ("POST".equals(method) && "/api/dataset/candidates/import".equals(path)) {
            Map<String, Object> body = readJsonObject(exchange);
            List<Map<String, Object>> candidates = readMapList(body, "candidates");
            sendJson(exchange, 201, dataManager.importCandidateProfiles(candidates));
            return;
        }
        if ("GET".equals(method) && "/api/jobs".equals(path)) {
            sendJson(exchange, 200, dataManager.getJobs().stream().map(Job::toMap).toList());
            return;
        }
        if ("POST".equals(method) && "/api/jobs".equals(path)) {
            sendJson(exchange, 201, dataManager.addJob(readJsonObject(exchange)).toMap());
            return;
        }
        if ("POST".equals(method) && "/api/dataset/esco/import".equals(path)) {
            Map<String, Object> body = readJsonObject(exchange);
            List<Map<String, Object>> occupations = readMapList(body, "occupations");
            List<Job> imported = dataManager.importEscoOccupations(
                    optionalText(body, "release"), optionalText(body, "sourceUrl"), occupations);
            sendJson(exchange, 201, Map.of(
                    "importedCount", imported.size(),
                    "jobs", imported.stream().map(Job::toMap).toList()));
            return;
        }
        if ("POST".equals(method) && "/api/dataset/pakistan/import".equals(path)) {
            Map<String, Object> body = readJsonObject(exchange);
            List<Map<String, Object>> jobs = readMapList(body, "jobs");
            sendJson(exchange, 201, dataManager.importPakistanJobs(jobs));
            return;
        }
        if ("GET".equals(method) && "/api/stats".equals(path)) {
            var candidates = dataManager.getCandidates();
            var jobs = dataManager.getJobs();
            Graph graph = new Graph(candidates, jobs);
            int assignments = (Integer) new MatchingAlgorithm(candidates, jobs, graph, false).run()
                    .get("maximumAssignments");
            sendJson(exchange, 200, Map.of(
                    "totalCandidates", candidates.size(),
                    "totalJobs", jobs.size(),
                    "totalMatchingConnections", graph.getEdgeCount(),
                    "totalSuccessfulAssignments", assignments));
            return;
        }
        if ("GET".equals(method) && "/api/graph".equals(path)) {
            Graph graph = new Graph(dataManager.getCandidates(), dataManager.getJobs());
            sendJson(exchange, 200, graph.toMap());
            return;
        }
        if ("GET".equals(method) && "/api/matches".equals(path)) {
            String candidateId = queryParameter(exchange, "candidateId");
            Graph graph = new Graph(dataManager.getCandidates(), dataManager.getJobs());
            sendJson(exchange, 200, graph.getRecommendations(candidateId));
            return;
        }
        if ("GET".equals(method) && "/api/algorithms/bfs".equals(path)) {
            String candidateId = queryParameter(exchange, "candidateId");
            if (candidateId == null || candidateId.isBlank()) {
                throw new IllegalArgumentException("Select a candidate before running BFS.");
            }
            Graph graph = new Graph(dataManager.getCandidates(), dataManager.getJobs());
            sendJson(exchange, 200, new GraphAlgorithms(graph).breadthFirstSearch(candidateId));
            return;
        }
        if ("GET".equals(method) && "/api/algorithms/dfs".equals(path)) {
            String candidateId = queryParameter(exchange, "candidateId");
            if (candidateId == null || candidateId.isBlank()) {
                throw new IllegalArgumentException("Select a candidate before running DFS.");
            }
            Graph graph = new Graph(dataManager.getCandidates(), dataManager.getJobs());
            sendJson(exchange, 200, new GraphAlgorithms(graph).depthFirstSearch(candidateId));
            return;
        }
        if ("GET".equals(method) && "/api/matching".equals(path)) {
            Graph graph = new Graph(dataManager.getCandidates(), dataManager.getJobs());
            sendJson(exchange, 200, new MatchingAlgorithm(
                    dataManager.getCandidates(), dataManager.getJobs(), graph).run());
            return;
        }
        if ("DELETE".equals(method) && path.startsWith("/api/candidates/")) {
            String id = path.substring("/api/candidates/".length());
            if (id.isBlank() || id.contains("/")) {
                sendError(exchange, 400, "A valid candidate id is required.");
            } else if (!dataManager.deleteCandidate(id)) {
                sendError(exchange, 404, "Candidate was not found.");
            } else {
                sendJson(exchange, 200, Map.of("deleted", true));
            }
            return;
        }
        if ("DELETE".equals(method) && path.startsWith("/api/jobs/")) {
            String id = path.substring("/api/jobs/".length());
            if (id.isBlank() || id.contains("/")) {
                sendError(exchange, 400, "A valid job id is required.");
            } else if (!dataManager.deleteJob(id)) {
                sendError(exchange, 404, "Job was not found.");
            } else {
                sendJson(exchange, 200, Map.of("deleted", true));
            }
            return;
        }
        sendError(exchange, 404, "The requested API route was not found.");
    }

    private static Map<String, Object> readJsonObject(HttpExchange exchange) throws IOException {
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Object parsed = Json.parse(body);
        if (!(parsed instanceof Map<?, ?> source)) {
            throw new IllegalArgumentException("The request body must be a JSON object.");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : source.entrySet()) {
            if (!(entry.getKey() instanceof String key)) {
                throw new IllegalArgumentException("JSON object keys must be text.");
            }
            result.put(key, entry.getValue());
        }
        return result;
    }

    private static String optionalText(Map<String, Object> input, String key) {
        Object value = input.get(key);
        if (!(value instanceof String text)) {
            throw new IllegalArgumentException(key + " must be text.");
        }
        return text;
    }

    private static List<Map<String, Object>> readMapList(Map<String, Object> input, String key) {
        Object value = input.get(key);
        if (!(value instanceof java.util.List<?> rows)) {
            throw new IllegalArgumentException(key + " must be a list.");
        }
        java.util.List<Map<String, Object>> result = new java.util.ArrayList<>();
        for (Object row : rows) {
            if (!(row instanceof Map<?, ?> source)) {
                throw new IllegalArgumentException(key + " must contain JSON objects.");
            }
            Map<String, Object> converted = new LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : source.entrySet()) {
                if (!(entry.getKey() instanceof String field)) {
                    throw new IllegalArgumentException(key + " contains an invalid field name.");
                }
                converted.put(field, entry.getValue());
            }
            result.add(converted);
        }
        return result;
    }

    private static String queryParameter(HttpExchange exchange, String name) {
        String query = exchange.getRequestURI().getRawQuery();
        if (query == null) return null;
        for (String part : query.split("&")) {
            String[] pair = part.split("=", 2);
            String key = URLDecoder.decode(pair[0], StandardCharsets.UTF_8);
            if (name.equals(key)) {
                return pair.length == 2 ? URLDecoder.decode(pair[1], StandardCharsets.UTF_8) : "";
            }
        }
        return null;
    }

    private static void servePage(HttpExchange exchange, String path) throws IOException {
        String fileName;
        String contentType;
        if ("/".equals(path) || "/index.html".equals(path)) {
            fileName = "index.html";
            contentType = "text/html; charset=utf-8";
        } else if ("/styles.css".equals(path)) {
            fileName = "styles.css";
            contentType = "text/css; charset=utf-8";
        } else if ("/app.js".equals(path)) {
            fileName = "app.js";
            contentType = "text/javascript; charset=utf-8";
        } else {
            sendError(exchange, 404, "The requested page was not found.");
            return;
        }
        Path file = WEB_DIRECTORY.resolve(fileName);
        if (!Files.isRegularFile(file)) {
            sendError(exchange, 500, "The web application file is missing: " + fileName);
            return;
        }
        byte[] content = Files.readAllBytes(file);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(200, content.length);
        exchange.getResponseBody().write(content);
    }

    private static void sendJson(HttpExchange exchange, int status, Object value) throws IOException {
        byte[] content = Json.stringify(value).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(status, content.length);
        exchange.getResponseBody().write(content);
    }

    private static void sendError(HttpExchange exchange, int status, String message) throws IOException {
        sendJson(exchange, status, Map.of("error", message == null ? "Invalid request." : message));
    }
}

package app.embeddings;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public class EmbeddingsClient {
    public static final String MODEL = "nomic-embed-text";


    private final String baseUrl;
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    private final JsonMapper mapper = JsonMapper.builder().build();

    public EmbeddingsClient() {
        String uri = System.getenv("OLLAMA_URI");
        if (uri == null || uri.isBlank()){
            throw new IllegalStateException("OLLAMA_URI is not set!");
        }
        this.baseUrl = uri.replaceAll("/+$","");
    }

    public List<Double> getEmbeddings (String text) {
        ObjectNode body = mapper.createObjectNode();
        body.put("model", MODEL);
        body.put("input",text);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/api/embed"))
                .header("Content-Type","application/json")
                .timeout(Duration.ofSeconds(60))
                .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)))
                .build();
        HttpResponse<String> response;

        try {
            response = http.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            throw new IllegalStateException("Ollama is not reachable: " + e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for Ollama: " + e);
        }

        if(response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IllegalStateException(
                    "Ollama returned Http " + response.statusCode() + ": " + response.body()
            );
        }
        JsonNode vector = mapper.readTree(response.body()).get("embeddings").get(0);
        List<Double> result = new ArrayList<>(vector.size());
        for (int i = 0; i < vector.size(); i++) {
            result.add(vector.get(i).doubleValue());
        }
        return result;
    }
}

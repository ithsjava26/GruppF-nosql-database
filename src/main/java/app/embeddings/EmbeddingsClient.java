package app.embeddings;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.awt.image.ImagingOpException;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;

public class EmbeddingsClient {
    public static final String MODEL = "nomic-embed-text";

    private static final String  BASE_URL =
            System.getenv("OLLAMA_URI");

    private final HttpClient http = HttpClient.newBuilder().build();
    private final JsonMapper mapper = JsonMapper.builder().build();

    static {
        if (BASE_URL == null || BASE_URL.isBlank()) {
            throw new IllegalStateException(
                    "OLLAMA_URI is not set!"
            );
        }
    }

    public List<Double> getEmbeddings (String text) {
        ObjectNode body = mapper.createObjectNode();
        body.put("model", MODEL);
        body.put("input",text);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/api/embed"))
                .header("Content-Type","application/json")
                .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)))
                .build();
        HttpResponse<String> response;

        try {
            response = http.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Ollama is not reachable" + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interupted while waiting for Ollama" + e.getMessage());
        }

        JsonNode vector = mapper.readTree(response.body()).get("embeddings").get(0);
        List<Double> result = new ArrayList<>(vector.size());
        for (int i = 0; i < vector.size(); i++) {
            result.add(vector.get(i).doubleValue());
        }
        return result;
    }
}

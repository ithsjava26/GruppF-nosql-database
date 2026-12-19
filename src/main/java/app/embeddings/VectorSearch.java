package app.embeddings;

import app.common.Document;
import app.common.DocumentSearch;
import app.common.SearchResult;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class VectorSearch implements DocumentSearch {
    private static final String COLLECTION_NAME = "chunks";

    private final MongoCollection<org.bson.Document> chunks;
    private final EmbeddingsClient embeddings = new EmbeddingsClient();

    public VectorSearch(MongoDatabase database) {
        this.chunks = database.getCollection(COLLECTION_NAME);
    }

    @Override
    public List<SearchResult> search(String query, int limit) {
        if (query == null || query.isBlank() || limit <= 0) {
            return List.of();
        }
        List<Double> queryVector = embeddings.getEmbeddings(query);

        List<SearchResult> results = new ArrayList<>();
        for (org.bson.Document chunk: chunks.find()) {
            List<Double> vector = chunk.getList("embedding", Double.class);
            double score = similarity(queryVector, vector);
            results.add(new SearchResult(
                    chunk.getString("documentId"),
                    chunk.getString("fileName"),
                    chunk.getString("text"),
                    score)
            );
        }

        List<SearchResult> best = results.stream()
                .sorted(Comparator.comparingDouble(SearchResult::score).reversed())
                .limit(limit)
                .toList();

        return best;
    }

    static double similarity (List<Double> a, List<Double> b) {
        if (a.size() != b.size()) {
            throw new IllegalArgumentException("Vectors must have the same size!");
        }
        double dot = 0;
        double normA = 0;
        double normB = 0;
        for (int i = 0; i < a.size(); i++) {
            dot += a.get(i) * b.get(i);
            normA += a.get(i) * a.get(i);
            normB += b.get(i) * b.get(i);
        }
        if (normA == 0 || normB == 0) {
            return 0;
        }
        return dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }
}

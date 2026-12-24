package app.embeddings;

import app.common.DocumentSearch;
import app.common.SearchResult;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import org.bson.BinaryVector;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class VectorSearch implements DocumentSearch {
    private static final String COLLECTION_NAME = "chunks";

    private final MongoCollection<org.bson.Document> chunks;
    private final EmbeddingsClient embeddings = new EmbeddingsClient();

    public VectorSearch(MongoDatabase database) {
        this.chunks = VectorChunkIndex.ensureExists(database);
    }

    @Override
    public List<SearchResult> search(String query, int limit) {
        if (query == null || query.isBlank() || limit <= 0) {
            return List.of();
        }
        float[] queryVector = embeddings.getEmbeddings(query);

        List<SearchResult> results = new ArrayList<>();
        for (org.bson.Document chunk: chunks.find()) {
            Object stored = chunk.get("embedding");
            float[] vector;
            if (stored instanceof BinaryVector binary) {
                vector = binary.asFloat32Vector().getData();
            } else if (stored instanceof List<?> list) {
                vector = new float[list.size()];
                for (int i = 0; i < vector.length; i++) {
                    vector[i] = ((Number) list.get(i)).floatValue();
                }
            } else continue;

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

    static double similarity (float[] a, float[] b) {
        if (a.length != b.length) {
            throw new IllegalArgumentException("Vectors must have the same size!");
        }
        double dot = 0;
        double normA = 0;
        double normB = 0;
        for (int i = 0; i < a.length; i++) {
            dot += (double) a[i] * b[i];
            normA += (double) a[i] * a[i];
            normB += (double) b[i] * b[i];
        }
        if (normA == 0 || normB == 0) {
            return 0;
        }
        return dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }
}

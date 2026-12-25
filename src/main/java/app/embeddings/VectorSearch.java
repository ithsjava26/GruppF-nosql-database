package app.embeddings;

import app.common.DocumentSearch;
import app.common.SearchResult;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Aggregates;
import com.mongodb.client.model.Projections;
import com.mongodb.client.model.search.SearchPath;
import com.mongodb.client.model.search.VectorSearchOptions;
import org.bson.BinaryVector;
import org.bson.Document;
import org.bson.conversions.Bson;
import redis.clients.jedis.params.ZParams;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static com.mongodb.client.model.search.SearchPath.fieldPath;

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
        int numCandidates = (int)Math.min((long)limit * 10, 10_000L);
        List<Bson> pipeline = List.of(
                Aggregates.vectorSearch(
                        fieldPath(VectorChunkIndex.FIELD),
                        BinaryVector.floatVector(queryVector),
                        VectorChunkIndex.NAME,
                        limit,
                        VectorSearchOptions.approximateVectorSearchOptions(numCandidates)),
                        Aggregates.project(Projections.fields(
                                Projections.include("documentId", "fileName", "text"),
                                Projections.metaVectorSearchScore("score")
                        )));
        List<SearchResult> results = new ArrayList<>();
        for (Document chunk : chunks.aggregate(pipeline)) {
            results.add(new SearchResult(
                    chunk.getString("documentId"),
                    chunk.getString("fileName"),
                    chunk.getString("text"),
                    chunk.getDouble("score")
            ));
        }
        return results;
    }
}

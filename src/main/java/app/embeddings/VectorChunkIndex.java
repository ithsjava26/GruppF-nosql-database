package app.embeddings;
import com.mongodb.client.model.SearchIndexModel;
import com.mongodb.client.model.SearchIndexType;
import org.bson.Document;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;

import javax.print.Doc;
import java.util.ArrayList;
import java.util.List;


public class VectorChunkIndex {
    static final String COLLECTION = "chunks";
    static final String NAME = "vector_chunk_index";
    static final String FIELD = "embedding";
    static final int DIMENSION = 768;

    private VectorChunkIndex() {

    }

    static synchronized MongoCollection<Document> ensureExists(MongoDatabase database) {
        if (!database.listCollectionNames().into(new ArrayList<>()).contains(COLLECTION)) {
            database.createCollection(COLLECTION);
        }
        MongoCollection<Document> chunks = database.getCollection(COLLECTION);

        if (!indexExists(chunks)) {
            Document definition = new Document("fields", List.of(
                    new Document("type", "vector")
                            .append("path", FIELD)
                            .append("numDimensions", DIMENSION)
                            .append("similarity", "cosine")));

            chunks.createSearchIndexes(List.of(
                    new SearchIndexModel(NAME, definition, SearchIndexType.vectorSearch())
            ));
        }

        waitUntilQueryable(chunks);
        return chunks;
    }

    private static boolean indexExists(MongoCollection<Document> chunks) {
        for (Document index : chunks.listSearchIndexes()) {
            if (NAME.equals(index.getString("name"))) {
                return true;
            }
        }
        return false;
    }

    private static void waitUntilQueryable(MongoCollection<Document> chunks) {
        for (int attempt = 0; attempt <60; attempt++) {
            for (Document index : chunks.listSearchIndexes()) {
                if (NAME.equals(index.getString("name"))
                && Boolean.TRUE.equals(index.getBoolean("queryable"))) {
                    return;
                }
            }

            try {
                Thread.sleep(500); //500 Milliseconds
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Interupted while waiting for the vector index", e);
            }
        }
        throw new IllegalStateException("Vector index is not ready after 30 seconds");
    }


}

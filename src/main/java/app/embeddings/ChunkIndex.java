package app.embeddings;

import app.common.Document;
import app.common.DocumentIndexer;
import com.mongodb.MongoException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

//splits documents into chunks and creates embeddings
public class ChunkIndex implements DocumentIndexer {
    private static final String COLLECTION_NAME = "chunks";

    private final MongoCollection<org.bson.Document> chunks;
    private final Chunker chunker = new Chunker();
    private final EmbeddingsClient embeddings = new EmbeddingsClient();

    public ChunkIndex(MongoDatabase database) {
        this.chunks = database.getCollection(COLLECTION_NAME);
    }

    @Override
    public int index(Document document) {
        List<String> parts = chunker.split(document.content());
        String batchId = UUID.randomUUID().toString();

        List<org.bson.Document> newChunks = new ArrayList<>();
        for (int i = 0; i < parts.size(); i++) {
            newChunks.add(new org.bson.Document()
                    .append("documentId", document.id())
                    .append("batchId", batchId)
                    .append("fileName", document.fileName())
                    .append("chunkIndex", i)
                    .append("text", parts.get(i))
                    .append("embedding", embeddings.getEmbeddings(parts.get(i))));
        }

        if (!newChunks.isEmpty()) {
            try {
                chunks.insertMany(newChunks);
            } catch (MongoException e) {
                chunks.deleteMany(Filters.eq("batchId", batchId));
                throw new IllegalStateException("Failed to store chunks" + e);
            }
        }
        try {
            chunks.deleteMany(Filters.and(
                    Filters.eq("documentId", document.id()
                    ), Filters.ne("batchId", batchId)
            ));
        } catch (MongoException e) {
            try {
                chunks.deleteMany(Filters.eq("batchId", batchId));
            } catch (MongoException cleanUpError) {
                e.addSuppressed(cleanUpError);
            }
            throw new IllegalStateException("Failed to replace old chunks: " + e);
        }

        return newChunks.size();
    }
}

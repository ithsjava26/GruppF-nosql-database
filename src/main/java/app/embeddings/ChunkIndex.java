package app.embeddings;

import app.common.Document;
import app.common.DocumentIndexer;
import com.mongodb.client.ClientSession;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import org.bson.BinaryVector;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

// Splits documents into chunks and creates embeddings
public class ChunkIndex implements DocumentIndexer {

    private static final String COLLECTION_NAME = "chunks";

    private final MongoCollection<org.bson.Document> chunks;
    private final Chunker chunker = new Chunker();
    private final EmbeddingsClient embeddings = new EmbeddingsClient();

    public ChunkIndex(MongoDatabase database) {
        this.chunks = VectorChunkIndex.ensureExists(database);
    }

    @Override
    public List<org.bson.Document> prepareChunks(Document document) {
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
                    .append("embedding",
                            BinaryVector.floatVector(embeddings.getEmbeddings(parts.get(i)))));
        }

        return newChunks;
    }

    @Override
    public int storeChunks(
            ClientSession session,
            Document document,
            List<org.bson.Document> newChunks) {

        chunks.deleteMany(
                session,
                Filters.eq("documentId", document.id())
        );

        if (!newChunks.isEmpty()) {
            chunks.insertMany(session, newChunks);
        }

        return newChunks.size();
    }
}
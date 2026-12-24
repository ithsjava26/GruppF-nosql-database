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

    static MongoCollection<Document> ensureExists(MongoDatabase database) {
        if (!database.listCollectionNames().into(new ArrayList<>()).contains(COLLECTION)) {
            database.createCollection(COLLECTION);
        }
        MongoCollection<Document> chunks = database.getCollection(COLLECTION);

        for (Document index : chunks.listSearchIndexes()) {
            if (NAME.equals(index.getString("name"))) {
                return chunks;
            }
        }
        Document definition = new Document("fields", List.of(
                new Document("type", "vector")
                        .append("path", FIELD)
                        .append("numDimensions", DIMENSION)
                        .append("similarity", "cosine")));

        chunks.createSearchIndexes(List.of(
                new SearchIndexModel(NAME, definition, SearchIndexType.vectorSearch())
        ));
        return chunks;
    }


}

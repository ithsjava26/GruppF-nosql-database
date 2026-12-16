package app.embeddings;

import app.common.Document;
import app.common.DocumentIndexer;
import com.mongodb.client.MongoDatabase;
import javax.print.Doc;

//splits documents into chunks and creates embeddings
public class ChunkIndex implements DocumentIndexer {
    private final MongoDatabase database;

    public ChunkIndex(MongoDatabase database) {
        this.database = database;
    }

    @Override
    public int index(Document document) {
        return 0;
    }
}

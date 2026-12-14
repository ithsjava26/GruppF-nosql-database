package app.embeddings;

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
    public int inde(Doc doc) {
        return 0;
    }
}

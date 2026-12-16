package app.common.databaseConnections;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;

public class MongoConnection {
    public static final String DATABASE = "database";
    public static final String DOCUMENTS = "documents";
    public static final String CHUNKS = "chunks";

    private MongoConnection() {}

    public static MongoClient connect() {
        String uri = System.getenv("MONGODB_URI");
        if (uri == null || uri.isBlank()) {
            throw new IllegalStateException("MONGODB_URI is not set!");
        }
        return MongoClients.create(uri);
    }

}

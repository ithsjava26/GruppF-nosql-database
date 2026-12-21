package app;

import app.cli.Cli;
import app.common.databaseConnections.MongoConnection;
import app.common.databaseConnections.RedisConnection;
import app.documents.FileImporter;
import app.documents.TextSearch;
import app.embeddings.ChunkIndex;
import app.embeddings.VectorSearch;
import com.mongodb.MongoException;
import com.mongodb.client.MongoClient;
import org.bson.Document;
import redis.clients.jedis.RedisClient;
import redis.clients.jedis.exceptions.JedisException;

public class Main {
    static void main() {
        try (MongoClient mongo = MongoConnection.connect()){
            var database = mongo.getDatabase(MongoConnection.DATABASE);
            database.runCommand(new Document("ping",1));
            IO.println("Connection to MONGODB, database: " + database.getName());

            try (RedisClient redis = RedisConnection.connect()) {
                try {
                    redis.ping();
                    IO.println("Connected to Redis");
                } catch (JedisException e) {
                    IO.println("Redis is not reachable: " + e.getMessage());
                }

                var indexer = new ChunkIndex(database);
                new Cli(
                        new FileImporter(mongo, database, indexer),
                        new TextSearch(database),
                        new VectorSearch(database),
                        redis
                ).run();
            }
        } catch (IllegalStateException e) {
            IO.println(e.getMessage());
        } catch (MongoException e) {
            IO.println("Mongo is not reachable: " + e.getMessage());
        }
    }
}

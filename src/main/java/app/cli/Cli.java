package app.cli;

import app.common.DocumentImporter;
import app.common.DocumentSearch;
import redis.clients.jedis.RedisClient;

public class Cli {
    private final DocumentImporter importer;
    private final DocumentSearch textSearch;
    private final DocumentSearch vectorSearch;
    private final RedisClient redis;

    public Cli(DocumentImporter importer, DocumentSearch textSearch, DocumentSearch vectorSearch, RedisClient redis) {
        this.importer = importer;
        this.textSearch = textSearch;
        this.vectorSearch = vectorSearch;
        this.redis = redis;
    }

    public void run() {
    IO.println("Cli program is not programmed yet.... please wait :)");
    }
}

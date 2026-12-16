package app.common.databaseConnections;

import redis.clients.jedis.RedisClient;

public class RedisConnection {
    private RedisConnection() {}

    public static RedisClient connect () {
        String uri =System.getenv("REDIS_URI");
        if (uri == null || uri.isBlank()) {
            throw new IllegalStateException("REDIS_URI is not set!");
        }
        return RedisClient.create(uri);
    }
}

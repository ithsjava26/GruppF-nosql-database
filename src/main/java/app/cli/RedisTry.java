package app.cli;

import app.common.databaseConnections.RedisConnection;
import redis.clients.jedis.RedisClient;

public class RedisTry {
    static void main() {
        try (RedisClient redis = RedisConnection.connect()) {
            var history = new SearchHistory(redis);
            history.add("kodstil");
            history.add("felhantering");
            history.add("mongodb");
            IO.println("Historik: " + history.recent());

            var stats = new Stats(redis);
            stats.increment(Stats.SEARCHES);
            stats.increment(Stats.SEARCHES);
            stats.incrementBy(Stats.IMPORTED_CHUNKS, 15);
            IO.println("Statistik: " + stats.all());
        }
    }
}
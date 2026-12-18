package app.cli;

import app.common.databaseConnections.RedisConnection;
import redis.clients.jedis.RedisClient;
import app.common.SearchResult;
import java.util.List;
import app.common.DocumentSearch;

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
            var cache = new SearchCache(redis);
            var results = List.of(
                    new SearchResult("1", "kodstil.md", "Använd camelCase för variabler", 0.91),
                    new SearchResult("2", "felhantering.md", "Fånga aldrig Exception utan att logga", 0.74));

            IO.println("Nyckel: " + SearchCache.key("vector", "  Kodstil ", 5));
            IO.println("Före put:  " + cache.get("vector", "kodstil", 5));
            cache.put("vector", "kodstil", 5, results);
            IO.println("Efter put: " + cache.get("vector", "KODSTIL", 5));
            IO.println("TTL kvar:  " + cache.ttl("vector", "kodstil", 5) + " s");
            IO.println("Rensade:   " + cache.clear() + " nycklar");
            IO.println("Efter clear: " + cache.get("vector", "kodstil", 5));

            DocumentSearch slowSearch = (query, limit) -> {
                try {
                    Thread.sleep(1500);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                return results;
            };

            var vector = new CachingSearch("vector", slowSearch, cache, new Stats(redis));
            for (String query : List.of("Kodstil", "  kodstil ", "felhantering")) {
                SearchOutcome outcome = vector.search(query, 5);
                String status = outcome.fromCache()
                        ? "HIT  (" + outcome.millis() + " ms, går ut om " + outcome.ttlSeconds() + " s)"
                        : "MISS (" + outcome.millis() + " ms)";
                IO.println("\"" + query + "\" -> " + status + ", " + outcome.results().size() + " träffar");
            }
            IO.println("Statistik: " + new Stats(redis).all());
        }
    }
}
package app.cli;

import redis.clients.jedis.RedisClient;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Counters stored in Redis with INCR, e.g. number of searches and cache hits.
 */
public class Stats {

    public static final String SEARCHES = "stats:searches";
    public static final String CACHE_HITS = "stats:cache:hits";
    public static final String CACHE_MISSES = "stats:cache:misses";
    public static final String IMPORTED_FILES = "stats:imported:files";
    public static final String IMPORTED_CHUNKS = "stats:imported:chunks";

    private static final String[] ALL =
            {SEARCHES, CACHE_HITS, CACHE_MISSES, IMPORTED_FILES, IMPORTED_CHUNKS};

    private final RedisClient redis;

    public Stats(RedisClient redis) {
        this.redis = redis;
    }

    public void increment(String counter) {
        redis.incr(counter);
    }

    public void incrementBy(String counter, long amount) {
        if (amount > 0) {
            redis.incrBy(counter, amount);
        }
    }

    public Map<String, Long> all() {
        Map<String, Long> values = new LinkedHashMap<>();
        for (String counter : ALL) {
            String value = redis.get(counter);
            values.put(counter, value == null ? 0 : Long.parseLong(value));
        }
        return values;
    }
}
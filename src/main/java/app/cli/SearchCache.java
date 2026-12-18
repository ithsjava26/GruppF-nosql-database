package app.cli;

import app.common.SearchResult;
import redis.clients.jedis.RedisClient;
import redis.clients.jedis.params.ScanParams;
import redis.clients.jedis.resps.ScanResult;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Caches search results in Redis as JSON, with a TTL.
 */
public class SearchCache {

    public static final long TTL_SECONDS = 300;
    private static final String PREFIX = "cache:";

    private final RedisClient redis;
    private final JsonMapper mapper = JsonMapper.builder().build();

    public SearchCache(RedisClient redis) {
        this.redis = redis;
    }

    public Optional<List<SearchResult>> get(String type, String query, int limit) {
        String key = key(type, query, limit);
        String json = redis.get(key);
        if (json == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(mapper.readValue(json, new TypeReference<List<SearchResult>>() {}));
        } catch (JacksonException e) {
            redis.del(key);
            return Optional.empty();
        }
    }

    public void put(String type, String query, int limit, List<SearchResult> results) {
        redis.setex(key(type, query, limit), TTL_SECONDS, mapper.writeValueAsString(results));
    }

    public long ttl(String type, String query, int limit) {
        return redis.ttl(key(type, query, limit));
    }

    public int clear() {
        int removed = 0;
        String cursor = ScanParams.SCAN_POINTER_START;
        ScanParams params = new ScanParams().match(PREFIX + "*").count(100);
        do {
            ScanResult<String> page = redis.scan(cursor, params);
            List<String> keys = page.getResult();
            if (!keys.isEmpty()) {
                removed += (int) redis.del(keys.toArray(String[]::new));
            }
            cursor = page.getCursor();
        } while (!cursor.equals(ScanParams.SCAN_POINTER_START));
        return removed;
    }

    static String key(String type, String query, int limit) {
        String normalized = query.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
        return PREFIX + type + ":" + limit + ":" + normalized;
    }
}
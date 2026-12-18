package app.cli;

import redis.clients.jedis.RedisClient;

import java.util.List;

/**
 * The most recent search queries, stored in a Redis list.
 * The newest query is first.
 */
public class SearchHistory {

    static final String KEY = "recent:queries";
    static final int MAX_SIZE = 20;

    private final RedisClient redis;

    public SearchHistory(RedisClient redis) {
        this.redis = redis;
    }

    public void add(String query) {
        redis.lpush(KEY, query);
        redis.ltrim(KEY, 0, MAX_SIZE - 1);
    }

    public List<String> recent() {
        return redis.lrange(KEY, 0, -1);
    }
}
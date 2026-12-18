package app.cli;

import app.common.DocumentSearch;
import app.common.SearchResult;

import java.util.List;
import java.util.Optional;

/**
 * Wraps a DocumentSearch with a Redis cache and counts hits and misses.
 */
public class CachingSearch {

    private final String type;
    private final DocumentSearch search;
    private final SearchCache cache;
    private final Stats stats;

    public CachingSearch(String type, DocumentSearch search, SearchCache cache, Stats stats) {
        this.type = type;
        this.search = search;
        this.cache = cache;
        this.stats = stats;
    }

    public SearchOutcome search(String query, int limit) {
        long start = System.nanoTime();
        stats.increment(Stats.SEARCHES);

        Optional<List<SearchResult>> cached = cache.get(type, query, limit);
        if (cached.isPresent()) {
            stats.increment(Stats.CACHE_HITS);
            return new SearchOutcome(cached.get(), true, cache.ttl(type, query, limit), millisSince(start));
        }

        stats.increment(Stats.CACHE_MISSES);
        List<SearchResult> results = search.search(query, limit);
        cache.put(type, query, limit, results);
        return new SearchOutcome(results, false, SearchCache.TTL_SECONDS, millisSince(start));
    }

    private static long millisSince(long start) {
        return (System.nanoTime() - start) / 1_000_000;
    }
}
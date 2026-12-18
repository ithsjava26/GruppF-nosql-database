package app.cli;

import app.common.SearchResult;

import java.util.List;

/**
 * Result of a search, plus info about how it was answered.
 */
public record SearchOutcome(List<SearchResult> results, boolean fromCache, long ttlSeconds, long millis) {
}
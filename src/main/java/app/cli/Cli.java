package app.cli;

import app.common.DocumentImporter;
import app.common.DocumentSearch;
import app.common.SearchResult;
import redis.clients.jedis.RedisClient;
import redis.clients.jedis.exceptions.JedisException;

import java.util.List;
import java.util.Locale;

public class Cli {

    private static final int LIMIT = 5;
    private static final int SNIPPET_LENGTH = 150;

    private final DocumentImporter importer;
    private final CachingSearch textSearch;
    private final CachingSearch vectorSearch;
    private final SearchCache cache;
    private final Stats stats;
    private final SearchHistory history;

    public Cli(DocumentImporter importer, DocumentSearch textSearch, DocumentSearch vectorSearch, RedisClient redis) {
        this.importer = importer;
        this.cache = new SearchCache(redis);
        this.stats = new Stats(redis);
        this.history = new SearchHistory(redis);
        this.textSearch = new CachingSearch("text", textSearch, cache, stats);
        this.vectorSearch = new CachingSearch("vector", vectorSearch, cache, stats);
    }

    public void run() {
        IO.println("Skriv 'help' för att se kommandon.");
        while (true) {
            String line = IO.readln("> ");
            if (line == null) {
                break;
            }
            line = line.strip();
            if (line.isEmpty()) {
                continue;
            }
            if (!handle(line)) {
                break;
            }
        }
        IO.println("Hej då!");
    }

    /**
     * Runs one command. Returns false when the user wants to quit.
     */
    private boolean handle(String line) {
        String[] parts = line.split("\\s+", 2);
        String command = parts[0].toLowerCase(Locale.ROOT);
        String argument = parts.length > 1 ? parts[1].strip() : "";

        try {
            switch (command) {
                case "help" -> printHelp();
                case "search" -> search(textSearch, argument);
                case "vsearch" -> search(vectorSearch, argument);
                case "exit", "quit" -> {
                    return false;
                }
                default -> IO.println("Okänt kommando: " + command + ". Skriv 'help'.");
            }
        } catch (IllegalStateException e) {
            IO.println("Fel: " + e.getMessage());
        } catch (JedisException e) {
            IO.println("Redis svarar inte: " + e.getMessage());
        }
        return true;
    }

    private void search(CachingSearch search, String query) {
        if (query.isEmpty()) {
            IO.println("Skriv vad du vill söka efter, t.ex. 'search kodstil'.");
            return;
        }

        SearchOutcome outcome = search.search(query, LIMIT);
        history.add(query);

        String source = outcome.fromCache()
                ? "Cache HIT, går ut om " + outcome.ttlSeconds() + " s"
                : "Cache MISS, hämtat från MongoDB";
        IO.println(source + " (" + outcome.millis() + " ms)");
        printResults(outcome.results());
    }

    private void printResults(List<SearchResult> results) {
        if (results.isEmpty()) {
            IO.println("Inga träffar.");
            return;
        }
        for (int i = 0; i < results.size(); i++) {
            SearchResult result = results.get(i);
            IO.println("%d. %s  (score %.3f)".formatted(i + 1, result.fileName(), result.score()));
            IO.println("   " + shorten(result.snippet()));
        }
    }

    private void printHelp() {
        IO.println("""
                Kommandon:
                  search <fråga>    fulltextsökning
                  vsearch <fråga>   semantisk sökning (vektorer)
                  help              visa den här listan
                  exit              avsluta""");
    }

    private static String shorten(String text) {
        if (text == null) {
            return "";
        }
        String oneLine = text.replaceAll("\\s+", " ").strip();
        return oneLine.length() <= SNIPPET_LENGTH ? oneLine : oneLine.substring(0, SNIPPET_LENGTH) + "...";
    }
}
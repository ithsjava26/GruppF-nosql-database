package app.cli;

import app.common.DocumentImporter;
import app.common.DocumentSearch;
import app.common.ImportResult;
import app.common.SearchResult;
import redis.clients.jedis.RedisClient;
import redis.clients.jedis.exceptions.JedisException;

import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;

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
                case "import" -> importPath(argument);
                case "search" -> search(command, textSearch, argument);
                case "vsearch" -> search(command, vectorSearch, argument);
                case "history" -> showHistory(argument);
                case "stats" -> printStats();
                case "help" -> printHelp();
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

    private void search(String command, CachingSearch search, String query) {
        if (query.isEmpty()) {
            IO.println("Skriv vad du vill söka efter, t.ex. '" + command + " kodstil'.");
            return;
        }

        SearchOutcome outcome = search.search(query, LIMIT);
        history.add(command + " " + query);

        String source = outcome.fromCache()
                ? "Cache HIT, går ut om " + outcome.ttlSeconds() + " s"
                : "Cache MISS, hämtat från MongoDB";
        IO.println(source + " (" + outcome.millis() + " ms)");
        printResults(outcome.results());
    }

    private void importPath(String argument) {
        String cleaned = argument.replace("\"", "").strip();
        if (cleaned.isEmpty()) {
            IO.println("Ange en fil eller mapp, t.ex. 'import testdata'.");
            return;
        }

        Path path;
        try {
            path = Path.of(cleaned);
        } catch (InvalidPathException e) {
            IO.println("Ogiltig sökväg: " + cleaned);
            return;
        }

        IO.println("Importerar " + path.toAbsolutePath() + " ...");
        long start = System.nanoTime();
        ImportResult result = importer.importPath(path);
        long millis = (System.nanoTime() - start) / 1_000_000;

        printImportResult(result, millis);

        int changed = result.imported() + result.updated();
        stats.incrementBy(Stats.IMPORTED_FILES, changed);
        stats.incrementBy(Stats.IMPORTED_CHUNKS, result.chunks());

        if (changed > 0) {
            int removed = cache.clear();
            IO.println("Cachen tömd (" + removed + " sparade sökningar borttagna).");
        }
    }

    private void printImportResult(ImportResult result, long millis) {
        IO.println("Klart på " + millis + " ms:");
        IO.println("  Nya filer:        " + result.imported());
        IO.println("  Uppdaterade:      " + result.updated());
        IO.println("  Överhoppade:      " + result.skipped());
        IO.println("  Chunks skapade:   " + result.chunks());
        if (!result.errors().isEmpty()) {
            IO.println("  Fel (" + result.errors().size() + "):");
            for (String error : result.errors()) {
                IO.println("    - " + error);
            }
        }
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
                  import <sökväg>   importera en .txt/.md-fil eller en hel mapp
                  search <fråga>    fulltextsökning
                  vsearch <fråga>   semantisk sökning (vektorer)
                  history           visa de senaste sökningarna
                  history <nr>      kör om en sökning från historiken
                  stats             visa statistik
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

    private void showHistory(String argument) {
        List<String> entries = history.recent();

        if (argument.isEmpty()) {
            if (entries.isEmpty()) {
                IO.println("Ingen historik än.");
                return;
            }
            for (int i = 0; i < entries.size(); i++) {
                IO.println("%2d. %s".formatted(i + 1, entries.get(i)));
            }
            IO.println("Kör om en sökning med 'history <nummer>'.");
            return;
        }

        int number;
        try {
            number = Integer.parseInt(argument);
        } catch (NumberFormatException e) {
            IO.println("Skriv ett nummer, t.ex. 'history 2'.");
            return;
        }
        if (number < 1 || number > entries.size()) {
            IO.println("Det finns ingen sökning nummer " + number + ".");
            return;
        }

        String entry = entries.get(number - 1);
        IO.println("Kör om: " + entry);
        handle(entry);
    }

    private void printStats() {
        Map<String, Long> values = stats.all();
        long hits = values.get(Stats.CACHE_HITS);
        long misses = values.get(Stats.CACHE_MISSES);
        long lookups = hits + misses;

        IO.println("Statistik (från Redis):");
        IO.println("  Sökningar:          " + values.get(Stats.SEARCHES));
        IO.println("  Cache hits:         " + hits);
        IO.println("  Cache misses:       " + misses);
        if (lookups > 0) {
            IO.println("  Andel cacheträffar: %.0f %%".formatted(100.0 * hits / lookups));
        }
        IO.println("  Importerade filer:  " + values.get(Stats.IMPORTED_FILES));
        IO.println("  Importerade chunks: " + values.get(Stats.IMPORTED_CHUNKS));
    }
}
package app.documents;

import app.common.DocumentSearch;
import app.common.SearchResult;
import com.mongodb.MongoException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Projections;
import com.mongodb.client.model.Sorts;
import org.bson.Document;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TextSearch implements DocumentSearch {

    private static final String COLLECTION_NAME = "documents";
    private static final int SNIPPET_LENGTH = 200;
    private static final int CONTEXT_LENGTH = 50;

    private final MongoDatabase database;

    public TextSearch(MongoDatabase database) {
        this.database = database;
    }

    @Override
    public List<SearchResult> search(String query, int limit) {

        if (query == null || query.isBlank() || limit <= 0) {
            return List.of();
        }

        List<SearchResult> results = new ArrayList<>();

        try {
            MongoCollection<Document> collection =
                    database.getCollection(COLLECTION_NAME);

            collection.createIndex(
                    Indexes.text("content"),
                    new IndexOptions().defaultLanguage("none")
            );

            for (Document document : collection
                    .find(Filters.text(query))
                    .projection(Projections.metaTextScore("score"))
                    .sort(Sorts.metaTextScore("score"))
                    .limit(limit)) {

                String documentId = document.getString("_id");
                String fileName = document.getString("fileName");
                String content = document.getString("content");

                Number score = document.get("score", Number.class);

                String snippet = createSnippet(content, query);

                results.add(new SearchResult(
                        documentId,
                        fileName,
                        snippet,
                        score.doubleValue()
                ));
            }

            return results;

        } catch (MongoException e) {
            throw new IllegalStateException(
                    "Full-text search failed", e
            );
        }
    }

    private String createSnippet(String content, String query) {

        if (content == null || content.isBlank()) {
            return "";
        }

        int matchPosition = -1;

        String[] words = query.replace("\"", "")
                .split("\\s+");

        for (String word : words) {

            if (word.isBlank() || word.startsWith("-")) {
                continue;
            }

            Pattern pattern = Pattern.compile(
                    Pattern.quote(word),
                    Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE
            );

            Matcher matcher = pattern.matcher(content);

            if (matcher.find()) {
                int position = matcher.start();

                if (matchPosition == -1 || position < matchPosition) {
                    matchPosition = position;
                }
            }
        }

        int start = Math.max(0, matchPosition - CONTEXT_LENGTH);

        int end = Math.min(
                content.length(),
                start + SNIPPET_LENGTH
        );

        String snippet = content.substring(start, end).strip();

        if (start > 0) {
            snippet = "..." + snippet;
        }

        if (end < content.length()) {
            snippet += "...";
        }

        return snippet;
    }
}

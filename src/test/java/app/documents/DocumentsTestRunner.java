package app.documents;

import app.common.ImportResult;
import app.common.databaseConnections.MongoConnection;
import app.embeddings.ChunkIndex;
import com.mongodb.client.MongoClient;
import app.common.Document;
import app.common.DocumentIndexer;
import com.mongodb.client.ClientSession;
import java.util.List;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

public class DocumentsTestRunner {

    private static final int SEARCH_LIMIT = 10;

    public static void main(String[] args) throws Exception {

        Path directory = Files.createTempDirectory("nosql-test-");
        Path file = directory.resolve("java.txt");
        Path duplicate = directory.resolve("copy.txt");
        Path empty = directory.resolve("empty.txt");

        String content = "Java programming is used for "
                + "backend development. MongoDB stores documents.";

        Files.writeString(file, content);
        Files.writeString(duplicate, content);
        Files.writeString(empty, "");

        try (MongoClient mongo = MongoConnection.connect()) {

            var database = mongo.getDatabase(
                    "documents_test_" + UUID.randomUUID()
            );

            var indexer = new ChunkIndex(database);
            var importer = new FileImporter(mongo, database, indexer);
            var search = new TextSearch(database);

            System.out.println("\nTEST 1: Import new file");
            ImportResult first = importer.importPath(file);
            System.out.println(first);

            check(first.imported() == 1
                    && first.chunks() > 0
                    && first.errors().isEmpty());

            System.out.println("\nTEST 2: Import same file");
            ImportResult second = importer.importPath(file);
            System.out.println(second);

            check(second.skipped() == 1
                    && second.errors().isEmpty());

            System.out.println("\nTEST 3: Duplicate content");
            ImportResult third = importer.importPath(duplicate);
            System.out.println(third);

            check(third.skipped() == 1
                    && third.errors().isEmpty());

            System.out.println("\nTEST 4: Empty file");
            ImportResult fourth = importer.importPath(empty);
            System.out.println(fourth);

            check(fourth.skipped() == 1
                    && fourth.errors().isEmpty());

            System.out.println("\nTEST 5: Update file");

            Files.writeString(
                    file,
                    content + " Redis provides fast caching."
            );

            ImportResult fifth = importer.importPath(file);
            System.out.println(fifth);

            check(fifth.updated() == 1
                    && fifth.chunks() > 0
                    && fifth.errors().isEmpty());

            System.out.println("\nTEST 6: Full-text search");

            var results = search.search("Redis", SEARCH_LIMIT);
            results.forEach(System.out::println);

            check(!results.isEmpty());

            System.out.println("\nTEST 7: Phrase search");

            var phrases = search.search(
                    "\"backend development\"",
                    SEARCH_LIMIT
            );

            phrases.forEach(System.out::println);
            check(!phrases.isEmpty());

            System.out.println("\nTEST 8: No matching results");

            var missing = search.search(
                    "xyznonexistentword",
                    SEARCH_LIMIT
            );

            check(missing.isEmpty());

            System.out.println("\nTEST 9: Transaction rollback");

            Path rollbackFile = directory.resolve("rollback.txt");
            Files.writeString(rollbackFile, "Transaction rollback test content.");

            var documents = database.getCollection("documents");
            var chunks = database.getCollection("chunks");

            long documentsBefore = documents.countDocuments();
            long chunksBefore = chunks.countDocuments();

            var failingImporter = new FileImporter(
                    mongo,
                    database,
                    new DocumentIndexer() {

                        @Override
                        public List<org.bson.Document> prepareChunks(
                                Document document) {
                            return indexer.prepareChunks(document);
                        }

                        @Override
                        public int storeChunks(
                                ClientSession session,
                                Document document,
                                List<org.bson.Document> newChunks) {

                            indexer.storeChunks(session, document, newChunks);

                            throw new IllegalStateException("Intentional failure");
                        }
                    }
            );

            ImportResult rollbackResult = failingImporter.importPath(rollbackFile);
            System.out.println(rollbackResult);

            check(
                    rollbackResult.errors().stream()
                            .anyMatch(error -> error.contains("Intentional failure"))
                            && documents.countDocuments() == documentsBefore
                            && chunks.countDocuments() == chunksBefore
            );
            System.out.println("\nTesting completed.");
            System.out.println("Test database: " + database.getName());
        }
    }

    private static void check(boolean condition) {
        System.out.println(condition ? "PASS" : "FAIL");
    }
}


package app.documents;

import app.common.Document;
import app.common.DocumentImporter;
import app.common.DocumentIndexer;
import app.common.ImportResult;
import com.mongodb.MongoException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.MongoClient;
import com.mongodb.client.ClientSession;
import tools.jackson.core.JacksonException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Stream;

public class FileImporter implements DocumentImporter {

    private static final String COLLECTION_NAME = "documents";

    private final MongoClient mongo;
    private final MongoDatabase database;
    private final DocumentIndexer indexer;

    public FileImporter(MongoClient mongo,
                        MongoDatabase database,
                        DocumentIndexer indexer) {
        this.mongo = mongo;
        this.database = database;
        this.indexer = indexer;
    }

    @Override
    public ImportResult importPath(Path path) {

        if (!Files.exists(path)) {
            return new ImportResult(
                    0, 0, 0, 0,
                    List.of("Path does not exist: " + path)
            );
        }

        List<Path> files;

        try {
            files = collectFiles(path);
        } catch (IOException e) {
            return new ImportResult(
                    0, 0, 0, 0,
                    List.of("Failed to collect files: " + e.getMessage())
            );
        }

        MongoCollection<org.bson.Document> collection =
                database.getCollection(COLLECTION_NAME);

        int imported = 0;
        int updated = 0;
        int skipped = 0;
        int chunksCreated = 0;

        List<String> errors = new ArrayList<>();

        for (Path file : files) {

            if (!isSupportedFile(file)) {
                skipped++;
                continue;
            }

            try {
                String content = readFile(file);

                if (content.isBlank()) {
                    skipped++;
                    continue;
                }

                String hash = generateHash(content);

                String filePath = file.toAbsolutePath()
                        .normalize()
                        .toString();

                org.bson.Document existingDocument = collection
                        .find(Filters.eq("path", filePath))
                        .first();

                if (existingDocument != null
                        && hash.equals(existingDocument.getString("hash"))) {
                    skipped++;
                    continue;
                }

                org.bson.Document duplicateDocument = collection
                        .find(Filters.and(
                                Filters.eq("hash", hash),
                                Filters.ne("path", filePath)
                        ))
                        .first();

                if (duplicateDocument != null) {
                    skipped++;
                    continue;
                }

                String documentId = existingDocument == null
                        ? UUID.randomUUID().toString()
                        : existingDocument.getString("_id");

                String fileName = file.getFileName().toString();

                Instant importAt = Instant.now();

                Document document = new Document(
                        documentId,
                        fileName,
                        filePath,
                        hash,
                        content,
                        importAt
                );

                org.bson.Document mongoDocument =
                        new org.bson.Document("_id", documentId)
                                .append("fileName", fileName)
                                .append("path", filePath)
                                .append("hash", hash)
                                .append("content", content).append("importAt", Date.from(importAt));
                List<org.bson.Document> newChunks =
                        indexer.prepareChunks(document);
                try (ClientSession session = mongo.startSession()) {
                    int indexChunks = session.withTransaction(() -> {
                        int count = indexer.storeChunks(
                                session, document, newChunks
                        );
                        if (existingDocument == null) {
                            collection.insertOne(session, mongoDocument);
                        } else {
                            collection.replaceOne(
                                    session,
                                    Filters.eq("_id", documentId),
                                    mongoDocument
                            );
                        }
                        return count;
                    });
                    if (existingDocument == null) {
                        imported++;
                    } else {
                        updated++;
                    }
                    chunksCreated += indexChunks;
                }
            } catch (IOException e) {
                errors.add("Failed to read file: " + file
                        + " - " + e.getMessage());

            } catch (MongoException | IllegalStateException | JacksonException e) {
                errors.add("Failed to import file: " + file
                        + " - " + e.getMessage());
            }
        }

        return new ImportResult(
                imported,
                updated,
                skipped,
                chunksCreated,
                errors
        );
    }

    private String readFile(Path path) throws IOException {
        return Files.readString(path);
    }

    private boolean isSupportedFile(Path path) {

        String fileName = path.getFileName()
                .toString()
                .toLowerCase(Locale.ROOT);

        return fileName.endsWith(".txt")
                || fileName.endsWith(".md");
    }

    private String generateHash(String content) {

        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    content.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(
                    "SHA-256 is unavailable", e
            );
        }
    }

    private List<Path> collectFiles(Path path) throws IOException {

        if (Files.isDirectory(path)) {
            try (Stream<Path> paths = Files.walk(path)) {
                return paths
                        .filter(Files::isRegularFile)
                        .toList();
            }
        }

        return List.of(path);
    }
}


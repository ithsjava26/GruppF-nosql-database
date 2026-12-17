package app.documents;

import app.common.DocumentImporter;
import app.common.DocumentIndexer;
import app.common.ImportResult;
import com.mongodb.client.MongoDatabase;
import java.nio.file.Path;
import java.util.List;
import java.nio.file.Files;
import java.io.IOException;
import java.util.Locale;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.stream.Stream;
import java.util.ArrayList;

//read and save in MONGODB

public class FileImporter implements DocumentImporter {
    private final MongoDatabase database;
    private final DocumentIndexer indexer;

    public FileImporter (MongoDatabase database, DocumentIndexer indexer){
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
        int skipped = 0;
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
            } catch (IOException e) {
                skipped++;
                errors.add("Failed to read file: " + file
                + " _ " + e.getMessage());
            }
        }

        return new ImportResult(0, 0, skipped, 0, errors);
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
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(content.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is unavailable", e);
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


package app.common;

import java.time.Instant;

public record Document(String id, String fileName, String path, String hash, String content, Instant importAt) {
}

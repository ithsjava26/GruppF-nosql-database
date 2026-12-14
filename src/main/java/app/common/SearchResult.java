package app.common;

public record SearchResult(String documentId, String fileName, String snippet, double score) {
}

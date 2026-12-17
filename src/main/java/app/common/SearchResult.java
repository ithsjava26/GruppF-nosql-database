package app.common;

/**
 * One search hit.
 *
 * @param documentId the MongoDB id of the matching document
 * @param fileName   the file the hit comes from (the source shown to the user)
 * @param snippet    the matching text: the chunk text for vector search,
 *                   a short excerpt around the match for full-text search
 * @param score      how well it matches; higher is better
 */
public record SearchResult(String documentId, String fileName, String snippet, double score) {
}
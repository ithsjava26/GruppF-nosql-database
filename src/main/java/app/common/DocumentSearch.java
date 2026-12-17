package app.common;

import java.util.List;

/**
 * A way of searching the imported documents. There are two implementations:
 * <ul>
 *   <li>{@code app.documents.TextSearch} – full-text search in the documents collection</li>
 *   <li>{@code app.embeddings.VectorSearch} – semantic search in the chunks collection</li>
 * </ul>
 * The CLI uses both in the same way and does not need to know which one it has.
 */
public interface DocumentSearch {

    /**
     * Searches for the query.
     *
     * @param query the words or question to search for
     * @param limit the maximum number of results
     * @return the best matches first; an empty list if nothing matches, never null
     * @throws IllegalStateException if a database or the embedding model cannot be reached
     */
    List<SearchResult> search(String query, int limit);
}
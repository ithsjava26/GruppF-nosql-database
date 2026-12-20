package app.common;

import com.mongodb.client.ClientSession;
/**
 * Splits a document into chunks, creates an embedding for each chunk and stores them.
 * Called by the importer for every new or changed document, so the importer does not
 * need to know how chunking or embeddings work.
 */
public interface DocumentIndexer {

    /**
     * Indexes a document. Any existing chunks for the same document id are removed
     * first, so a changed file never leaves old chunks behind.
     *
     * @return the number of chunks that were stored
     * @throws IllegalStateException if the embedding model cannot be reached
     */
    int index(ClientSession session, Document document);
}
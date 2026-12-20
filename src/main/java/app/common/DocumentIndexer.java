package app.common;

import com.mongodb.client.ClientSession;
import java.util.List;

public interface DocumentIndexer {

    /**
     * Prepares chunks and embeddings before the transaction.
     */
    List<org.bson.Document> prepareChunks(Document document);

    /**
     * Replaces existing chunks within the transaction.
     *
     * @return the number of chunks stored
     */
    int storeChunks(
            ClientSession session,
            Document document,
            List<org.bson.Document> newChunks
    );
}
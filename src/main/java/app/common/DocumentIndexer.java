package app.common;

import javax.print.Doc;
/*
An Interface so Person (documents package) can call it without knowing how Person (embeddings) does it.
 */
public interface DocumentIndexer {
    int index(Document document);
}

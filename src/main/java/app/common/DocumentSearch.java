package app.common;

import java.util.List;
/*
Full text and vector search will use it, so the Person (cli package) can use it in the same way.
 */
public interface DocumentSearch {
    List<SearchResult> search(String query, int limit);
}

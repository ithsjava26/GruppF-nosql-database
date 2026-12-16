package app.embeddings;

import app.common.DocumentSearch;
import app.common.SearchResult;
import com.mongodb.client.MongoDatabase;

import java.util.List;

public class VectorSearch implements DocumentSearch {
    private final MongoDatabase database;

    public VectorSearch(MongoDatabase database){
        this.database = database;
    }

    @Override
    public List<SearchResult> search(String query, int limit) {
        return List.of();
    }
}

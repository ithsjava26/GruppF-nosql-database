package app.documents;

import app.common.DocumentSearch;
import app.common.SearchResult;
import com.mongodb.client.MongoDatabase;
import java.util.List;

// full text search for multiple words and phrases.
public class TextSearch implements DocumentSearch {
    private final MongoDatabase database;

    public TextSearch(MongoDatabase database){
        this.database = database;
    }


    @Override
    public List<SearchResult> search(String query, int limit) {
        return List.of();
    }
}

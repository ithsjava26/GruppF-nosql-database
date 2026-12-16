package app.documents;

import app.common.DocumentImporter;
import app.common.DocumentIndexer;
import app.common.ImportResult;
import com.mongodb.client.MongoDatabase;
import java.nio.file.Path;
import java.util.List;

//read and save in MONGODB

public class FileImporter implements DocumentImporter {
    private final MongoDatabase database;
    private final DocumentIndexer indexer;

    public FileImporter (MongoDatabase database, DocumentIndexer indexer){
        this.database = database;
        this.indexer = indexer;
    }

    @Override
    public ImportResult importPath(Path path) {
        return new ImportResult(0, 0,0, 0, List.of("Import is not implemented yet"));
    }
}

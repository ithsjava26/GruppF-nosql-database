# GruppF-nosql-database
A Java command line application that imports text documents (`txt` and `md`) into MongoDB and makes them searchable in two ways.

- **Full text search** on ducument content
- **Vector search**: documents are split into chunks, each chunk gets an embedding from a local model and the question is matched against the chunks by it's meaning.

Redis is used to search cache, counters and search History. Everything in this program runns locally. 

## Responsibilities
|Package| Owner| Responsibility| 
|---|---|---|
|`common`| used by everyone| Shared records and interfaces that speack to eachother and database connections| 
|`document`| Yusur| Import files to MongoDb and full text search|
|`embeddings`| Lisa|Chunking with overlaping, embeddings via Ollama and vector search|
|`Cli`| Emil | Cli commands and Redis |

## Set up
### Requirements 
- JDK 25
- MongoDB Atlas local version: 9.0.8
- Redis version 8.12.2
- Ollama

## Containers
Run these in Powershell. All ports are bound to `127.0.0.1`(localhost), in that way the containers can only be reached from your computer and not from anyone else in the same network. 

*MongoDB: documents, chuncs and vectors*
```
docker run -p 127.0.0.1:27017:27017 --name nosql-mongo -d mongodb/mongodb-atlas-local:9.0.8 
```
*Redis: chache, counters and search history
```
docker run -p 127.0.0.1:6379:6379 --name redis -d redis:8.12.2
```
*Ollama: local embedding model*
```
docker run -p 127.0.0.1:11434:11434 --name ollama -d ollama/ollama
docker exec ollama ollama pull nomic-embed-text
```


## Enviroment variables
The connection addresses are not in the code, set them as enviroment variables.
```
MONGODB_URI=mongodb://localhost:27017
REDIS_URI=redis://localhost:6379
OLLAMA_URI=http://localhost:11434
```

Each search lives in the same package as the data it searches: full-text search uses
the `documents` collection, vector search uses the `chunks` collection and must use the
same embedding model as the indexer.


## Usage

Start the containers, set the environment variables and run `Main`.

| Command | What it does |
|---|---|
| `import <path>` | Import a `.txt`/`.md` file or a whole folder (e.g. `import testdata`) |
| `search <query>` | Full-text search in MongoDB |
| `vsearch <query>` | Semantic search with embeddings |
| `history` | Show the 20 latest searches |
| `history <nr>` | Run a search from the history again |
| `stats` | Show counters from Redis |
| `help` / `exit` | Show commands / quit |

### How Redis is used

- **Cache:** search results are stored as JSON under `cache:{type}:{limit}:{query}` with a TTL of 5 minutes (`SETEX`). The CLI shows `Cache HIT` or `Cache MISS` and the time.
- **Cache invalidation:** the cache is cleared after every import that adds or changes a file, so a search never returns old results.
- **Counters:** `INCR`/`INCRBY` for searches, cache hits/misses and imported files/chunks.
- **History:** `LPUSH` + `LTRIM` on `recent:queries`, max 20 entries.

Redis only holds cache, counters and history. MongoDB is the source of truth, so no documents are lost if Redis is emptied.
`docker exec redis redis-cli FLUSHALL` resets everything in Redis, including history and stats (useful before a demo).

## File import and full-text search

### How file import works

- Supports `.txt` and `.md` files.
- Accepts a single file or a directory.
- Skips empty and unsupported files.
- Uses SHA-256 to calculate a hash of the file content.
- Skips duplicate and unchanged files.
- Updates existing documents when their content changes.

### Document storage

Documents are stored in the `documents` collection in MongoDB.

| Field | Description |
|---|---|
| `_id` | Unique document identifier |
| `fileName` | Name of the imported file |
| `path` | Path to the file |
| `hash` | SHA-256 hash of the content |
| `content` | Full text content |
| `importAt` | Import timestamp |

### Transaction handling

- Chunks and embeddings are prepared before starting the transaction.
- MongoDB transactions are handled using `ClientSession` and `withTransaction()`.
- The document and its chunks are stored within the same transaction.
- New documents are inserted using `insertOne()`.
- Existing documents are updated using `replaceOne()`.
- If an operation fails and the transaction is aborted, its changes are rolled back to prevent inconsistent data.

### Full-text search

Full-text search uses a MongoDB text index on the document
content. The index is initialized in the constructor instead
of being created for every search.

Search results include the file name, relevance score and
a text snippet. Results are sorted by relevance.

### Classes

| Class | Task |
|---|---|
| `FileImporter` | Validates, reads, hashes, imports and updates files in MongoDB |
| `TextSearch` | Implements `DocumentSearch` and performs full-text search using MongoDB |

## Embeddings and vector search 
### How it works
```
file text 
| split into overlapping chunks (Chunker) 
v
chunk 1, chunk 2, chunk 3 ...
| one embedding per chunk from Ollama (EmbeddingsClient) 
v
chunks and embedding stored in MongoDB (ChunkIndex -> collection "chunks")
|
| question -> embedding (same model) -> vector search with index (Vectorsearch) 
v
best matching chunks get listed.
```

### Classes 
|Class| Task|
|---|---|
|`Chunker`| Splits text into chunks of words with overlaping words|
|`EmbeddingsClient`|Calls Ollama and returns the embedding as `float[]`|
|`ChunkerIndex`| Implements `DocumentIndexer` it creates the chunks and embeddings for a document and replaces the old chunks of that document|
|`vectorChunkIndex`| creates the vector search index on the `chunks` collection if it's missing and waits until ready|
|`VectorSearch`| Implements `DocumentSearch` it embdes the question and runs `$vectorSearch` in MongoDB|

### Embedding model 
- Model: `nomic-embed-text` (via Ollama) **768 dimensions**
- The same model must be used for indexing and for searching. If the model is changed, the dimension of the vector index needs to be changed too.
- Embeddings are handled as `fload[]` in Java and stored in MongoDB as `BinaryVector`.

## Known limits
- The vector index is loading asynchronously. Which means that after an import the chunks can need a few seconds before they show up in a search list.
- All enviromentvariables must be set before it can run the program.


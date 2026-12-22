# GruppF-nosql-database

## Set up
- JDK 25
- MongoDB Atlas local version: 9.0.8
- Redis version 8.12.2

## Terminal/Powershell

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

## Responsibilities

| Package | Owner | Responsibility |
|---|---|---|
| `documents` | Yusur | Import files to MongoDB (hash, duplicates, metadata) + full-text search |
| `embeddings` | Lisa | Chunking with overlap, embeddings via Ollama + vector search |
| `cli` | Emil | CLI commands + Redis (cache with TTL, INCR counters, history) |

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
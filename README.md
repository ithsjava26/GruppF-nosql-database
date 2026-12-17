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


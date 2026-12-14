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




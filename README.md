# GruppF-nosql-database

## SetUP
- JDK 25
- MongoDB Atlas local version: 9.0.8
- Redis version 8.12.2

## Terminal/Powershell
```
docker run -p 27017:27017 --name nosql-mongo -d mongodb/mongodb-atlas-local:9.0.8 
docker run -p 6379:6379 --name redis -d redis:8.12.2
```


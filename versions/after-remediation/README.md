# Variante Java après correction

La variante sécurisée active est le projet Spring Boot situé à la racine (`src/main/java/`), construit et lancé par Compose sur `127.0.0.1:3000`. Elle utilise Java 24, Spring Security, JWT HS256 signé avec expiration, BCrypt, validation d’entrée, contrôle du propriétaire et du rôle, CORS explicite, JPA/Flyway et MySQL 8.4.

Le fichier `run.js` est conservé comme artefact historique Node.js et n’est pas utilisé par Compose.

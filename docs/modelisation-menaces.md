# Modélisation des menaces — STRIDE

## Architecture, composants et flux

```mermaid
flowchart LR
  Browser[React / navigateur local] -->|HTTP JSON + JWT, port 3000| Secure[API Spring Boot sécurisée]
  Secure -->|JPA / JDBC paramétré| MySQLS[(MySQL sécurisé)]
  Tester[Client de test / Burp / ZAP] -->|HTTP sur loopback| Secure
  Tester -->|HTTP sur loopback| Vulnerable[API Spring volontairement vulnérable, port 3100]
  Vulnerable --> MySQLV[(MySQL vulnérable isolé)]
```

Le profil de laboratoire publie seulement les ports applicatifs sur loopback. Chaque variante Java possède son service MySQL et son volume. Le serveur sécurisé utilise Spring Security, JPA et Flyway; le client est React/Vite. Les données de démonstration sont fictives.

## Actifs, flux sensibles et surfaces

| Élément | Actif / enjeu | Surface observable |
|---|---|---|
| Identifiants et hachages | Confidentialité des comptes | `/api/auth/register`, `/api/auth/login`, MySQL |
| Clé HS256 et claims JWT | Intégrité des identités, rôles et expiration | `Authorization: Bearer`, configuration secrète du conteneur |
| Documents et propriétaire | Confidentialité et intégrité des documents | `/api/resources`, identifiants de chemin |
| Rôle ADMIN | Accès à l’annuaire et à Actuator | `/api/admin/users`, `/actuator/**` |
| Règles de navigateur | CORS, CSP, framing, ressources inter-origines | En-têtes HTTP et préflight |
| Déploiement de laboratoire | Isolation des bases et secrets | Docker Compose, ports publiés, volumes, configuration |

## Menaces STRIDE prioritaires

Le [rapport technique](../output/rapports-java/pdf/rapport-technique.pdf) détaille les six catégories STRIDE à la section 4. Les sept fiches de qualification et les réserves de contrôle sont réunies dans le [rapport d’audit](../output/rapports-java/pdf/rapport-audit.pdf).

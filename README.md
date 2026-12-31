# Secure Docs · ENSET Mohammedia · CCN 3

Application de gestion de documents confidentiels développée dans le cadre du module de sécurité des applications. Le laboratoire compare deux variantes Java 24 et Spring Boot 4.2.1, chacune associée à une base MySQL 8.4. Les deux services embarquent la même interface React.

**[Rapport technique](output/rapports-java/pdf/rapport-technique.pdf) · [Rapport d’audit de sécurité](output/rapports-java/pdf/rapport-audit.pdf) · [Sources LaTeX et figures](output/rapports-java/)**

## Contenu

| Composant | Emplacement |
| --- | --- |
| Service corrigé et tests unitaires | [Serveur Java](src/main/java/) et [tests](src/test/java/) |
| Schéma, migration et paramètres | [Ressources Spring](src/main/resources/) |
| Variante pédagogique isolée | [Application avant correction](versions/before-remediation/java-app/) |
| Client et fichiers compilés | [Sources React](web/) et [ressources statiques](public/) |
| Déploiement local | [Compose](docker-compose.yml) et [configuration sans secret](.env.example) |
| Contrat OpenAPI | [Sept chemins et dix opérations](openapi.yaml) |
| Campagne de référence | [Mesures expurgées](output/rapports-java/preuves/) et [matrice ASVS](output/rapports-java/preuves/matrice-asvs.csv) |
| Interface et légendes | [Seize captures](output/rapports-java/figures/captures_rapport/) et [index CSV](output/rapports-java/figures/captures_rapport/index-captures.csv) |
| Périmètre de publication | [Origine, confidentialité et réserves](docs/provenance-git.md) |

## Installation locale

Utiliser Docker avec Compose v2 et Node.js 22 ou une version compatible avec le fichier de verrouillage. Les ressources React sont déjà compilées. La première construction des images nécessite une connexion aux registres et aux dépôts de dépendances.

1. Générer une configuration locale avec la commande ci-dessous. Le script ne remplace jamais un fichier existant et ne montre aucune valeur générée.
2. Construire et lancer les services. Les ports 3000 et 3100 doivent être libres.
3. Ouvrir [l’espace corrigé](http://localhost:3000) et utiliser uniquement des données fictives. Ne jamais transférer les services sur une interface publique.

~~~sh
node scripts/init-local-env.mjs
docker compose up --build -d
docker compose ps
~~~

Le serveur corrigé est lié à la boucle locale sur le port 3000. La version de comparaison est limitée à la boucle locale sur le port 3100. Chaque application dispose d’un volume MySQL distinct. Flyway crée les tables et Hibernate vérifie le schéma.

Pour arrêter les services tout en conservant les volumes, utiliser la commande suivante.

~~~sh
docker compose down
~~~

## Compilation et tests

Le wrapper Gradle utilise un JDK 24. Depuis la racine du dépôt, les commandes suivantes reconstruisent le client puis exécutent les tests unitaires et construisent le JAR du serveur corrigé.

~~~sh
npm ci
npm run client:build
./gradlew test bootJar
~~~

La recette fonctionnelle de la variante corrigée demande un serveur local déjà démarré. Elle utilise un compte fictif et enregistre un bilan local ignoré par Git.

~~~sh
npm run test:compose-smoke
~~~

La [notice des rapports](output/rapports-java/README.md) décrit la compilation des deux volumes. Les résultats des outils de sécurité sont ceux de la campagne de référence. Les contrôles manuels Burp Suite restent à justifier. Les [priorités de validation](docs/plan-action-priorise.md) détaillent les autres limites.

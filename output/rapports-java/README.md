# Secure Docs · CCN 3

Ce dossier réunit le travail de Nizar AMRI, Abdelbarie RHAYOUR et Hamza EL BARRAK, encadré par M. Abdelmajid BOUSSELHAM à l’ENSET Mohammedia. Les rapports reprennent les rubriques du projet de sécurité des applications.

| Livrable | PDF à lire | Document maître |
| --- | --- | --- |
| § 10.2. Rapport technique | [Ouvrir le rapport](pdf/rapport-technique.pdf) | [Source LaTeX](rapport-technique.tex) |
| § 10.3. Rapport d’audit | [Ouvrir le rapport](pdf/rapport-audit.pdf) | [Source LaTeX](rapport-audit.tex) |

## Pièces du dossier

- Le fichier [identite.tex](identite.tex) regroupe les noms, la filière et l’année universitaire. La composition de la page de garde est commune aux deux volumes.
- Les [captures originales](figures/captures_rapport/) sont numérotées. Le [tableau de figures](figures/captures_rapport/index-captures.csv) propose les titres, descriptions, légendes et sections. Certains détails sont cadrés directement en LaTeX. La vue de retour à la connexion reste dans le dossier pour éviter un doublon dans le texte.
- Le [schéma de déploiement](diagrammes/architecture.tex) et les autres diagrammes inclus dans les chapitres sont éditables en TikZ.
- La [matrice ASVS](preuves/matrice-asvs.csv) compte douze exigences. Les onze assertions HTTP de la campagne automatisée ont une portée distincte.
- L’[index de provenance](preuves/index-provenance.csv) relie les pièces locales à leur empreinte SHA-256. Les fichiers bruts contenant des données de session ne font pas partie de la remise. Les mesures expurgées figurent dans le dossier [preuves](preuves/).
- Le [logo institutionnel](https://enset-media.ac.ma/wp-content/uploads/2025/12/ENSET-logo.png) provient du site de l’ENSET Mohammedia.

## Séries de référence

Les mesures P01 à P14 identifient la campagne Java du 31 décembre 2026. La démonstration complémentaire P15 à 13 h 09 UTC documente un parcours ordinaire de propriétaire sur le serveur corrigé. Le support initial de soutenance et les rapports du prototype sont antérieurs à cette consolidation.

Le dossier ne contient aucune preuve manuelle Repeater attribuable à la variante Java. Les preuves HTTP automatisées et les captures de Chrome sont présentées séparément. La campagne Schemathesis de référence totalise 241 cas et dix opérations. La couverture des droits ADMIN et des objets par identifiant reste incomplète.

## Compilation

Depuis cette racine, utiliser Tectonic ou XeLaTeX avec une distribution TeX Live incluant le français, Latin Modern, fontspec, TikZ et les extensions listées dans le fichier de style. Tectonic effectue les passes de résolution des références.

~~~sh
tectonic --outdir pdf rapport-technique.tex
tectonic --outdir pdf rapport-audit.tex
~~~

Pour un autre environnement, choisir XeLaTeX et compiler chaque document maître au moins deux fois. Conserver l’arborescence du dossier. Les polices Palatino, Arial et Menlo disposent d’une solution de repli si elles sont indisponibles. Une substitution peut déplacer des sauts de ligne. Les PDF fournis sont les exemplaires de référence pour l’impression au format A4.

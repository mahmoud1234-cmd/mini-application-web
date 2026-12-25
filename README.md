# Suivi du chiffre d'affaires des entrepreneurs

Mini-application web pour suivre le chiffre d'affaires (CA) d'entrepreneurs à trois étapes d'un programme : **démarrage**, **mi-parcours** et **fin**. Elle calcule l'évolution du CA entre le démarrage et la fin, pour chaque entrepreneur et pour le groupe, et signale les données manquantes ou atypiques. Les données sont stockées dans **PostgreSQL**. La base est créée avec les six entrepreneurs de l'énoncé, et on peut en ajouter, en modifier et en supprimer depuis l'interface.

- **Base de données** : PostgreSQL (testé avec la version 17).
- **Backend** : Spring Boot 4.2 (Java 17+), API REST qui fait tous les calculs.
- **Frontend** : Angular 19, interface pensée d'abord pour mobile (vérifiée à 360 px de large).

## Structure du dépôt

```
mini-application web/
├── mini-application-web-b/      # Backend Spring Boot
│   ├── database/init.sql        # Création de la table + données de départ (E1 à E6)
│   └── src/main/java/com/example/mini_application_web/
│       ├── domain/              # Entrepreneur + accès à PostgreSQL (requêtes SQL)
│       ├── service/             # Calculs, détection des anomalies, ajout / modification / suppression
│       └── web/                 # Contrôleur REST et gestion des erreurs
└── mini-application-web/        # Frontend Angular
    └── src/app/
        ├── sidebar/             # Barre latérale : liste, filtre par nom, ajout
        ├── group-overview/      # Vue « Ensemble du groupe » (texte, graphique, tableau)
        ├── entrepreneur-detail/ # Fiche d'un entrepreneur (graphique, remarques, modifier, supprimer)
        ├── entrepreneur-form/   # Formulaire d'ajout et de modification
        ├── shared/              # Format des nombres, couleurs selon l'état
        ├── models/              # Types des réponses de l'API
        └── services/            # Appels HTTP
```

## Lancer le projet

Prérequis : **PostgreSQL**, **Java 17+** (testé avec Java 21), **Node.js 18.19+** (testé avec Node 20.18) et npm. Maven n'est pas obligatoire, le wrapper `mvnw` est fourni.

### 1. Base de données (une seule fois)

```bash
createdb -U postgres suivi_ca
psql -U postgres -d suivi_ca -f mini-application-web-b/database/init.sql
```

Le script crée la table `entrepreneur` et y insère E1 à E6. Il ne réinsère rien si la table contient déjà des lignes : on peut le relancer sans risque.

Par défaut, le backend se connecte à `jdbc:postgresql://localhost:5432/suivi_ca` avec l'utilisateur `postgres` et un mot de passe vide. Pour une autre configuration, définir les variables d'environnement `DB_URL`, `DB_USER` et `DB_PASSWORD` avant de lancer le backend, par exemple `DB_PASSWORD=monmotdepasse ./mvnw spring-boot:run`.

### 2. Backend et frontend

```bash
cd mini-application-web-b
./mvnw spring-boot:run          # Windows : mvnw.cmd spring-boot:run   → http://localhost:8080
```

```bash
cd mini-application-web
npm install
npm start                       # → http://localhost:4200
```

Ouvrir <http://localhost:4200>. Le serveur Angular redirige les appels `/api` vers le backend (fichier `proxy.conf.json`).

## API

| Méthode | URL                       | Rôle                                                                                  |
| ------- | ------------------------- | ------------------------------------------------------------------------------------- |
| GET     | `/api/report`             | Entrepreneurs, évolutions, indicateurs du groupe et remarques sur les données         |
| POST    | `/api/entrepreneurs`      | Ajoute un entrepreneur : `{"name": "Salma", "start": 2000, "mid": null, "end": 3000}` |
| PUT     | `/api/entrepreneurs/{id}` | Modifie un entrepreneur (même corps)                                                  |
| DELETE  | `/api/entrepreneurs/{id}` | Supprime un entrepreneur                                                              |

Une mesure manquante vaut `null`. Elle n'est jamais remplacée par 0.

Règles vérifiées par le backend :

- le nom est obligatoire (40 caractères au plus) et unique, sans tenir compte des majuscules ;
- il faut au moins un chiffre d'affaires ;
- aucun montant ne peut être négatif.

En cas d'erreur, l'API répond `400`, `404` ou `409` avec `{"message": "..."}`, et l'interface affiche ce message tel quel.

## Interface

- **Barre latérale** : lien vers « Ensemble du groupe », liste des entrepreneurs avec leur évolution, champ « Filtrer par nom » et bouton « + Ajouter un entrepreneur ». Un « ! » signale les données à vérifier.
- **Ensemble du groupe** :
  - une phrase donne le résultat ;
  - l'encadré « Pour bien lire ce chiffre » dit qui est compté, qui ne l'est pas et pourquoi, le poids de E6, et la médiane ;
  - un graphique en barres montre l'évolution de chaque entrepreneur ;
  - un tableau donne les chiffres, avec une ligne de total.
- **Fiche d'un entrepreneur** : évolution, histogramme des trois mesures, puis « À noter », qui liste ses données manquantes ou atypiques. Les boutons « Modifier » et « Supprimer » sont en haut (la suppression demande confirmation).
- **Couleurs selon l'état**, dans les graphiques et la liste :
  - **vert** = forte hausse (50 % et plus) ;
  - **jaune** = stable ou hausse modérée (moins de 50 %) ;
  - **rouge** = baisse ;
  - **gris** = non calculable.

## Données manquantes ou atypiques

| Entrepreneur | Constat                                                | Traitement                                                                                                                                                       |
| ------------ | ------------------------------------------------------ | ---------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **E2**       | CA de **fin manquant**                                 | Évolution **non calculée** et exclu du calcul du groupe. Rien n'est inventé : reporter les 800 TND du mi-parcours supposerait une stagnation que rien ne prouve. |
| **E3**       | CA de **démarrage = 0**                                | % **indéfini** (division par zéro), on affiche l'écart en TND (+1 500 TND). E3 est **inclus** dans le total du groupe.                                           |
| **E4**       | CA de **mi-parcours manquant**                         | Sans effet : le calcul ne dépend que du démarrage et de la fin.                                                                                                  |
| **E5**       | **Baisse continue** (500 → 450 → 400)                  | Ce n'est pas une erreur. Signalé pour information.                                                                                                               |
| **E6**       | **Saut ×10** entre mi-parcours et fin (1 500 → 15 000) | Valeur **atypique** à vérifier (erreur de saisie possible). Conservée, mais son poids est montré.                                                                |

Une valeur est jugée atypique quand le CA est multiplié ou divisé par au moins 5 entre deux mesures consécutives.

## Choix de calcul

**Évolution individuelle** = (CA fin − CA démarrage) / CA démarrage × 100

**Évolution du groupe** = (Σ CA fin − Σ CA démarrage) / Σ CA démarrage, sur les entrepreneurs qui ont **à la fois** un CA de démarrage et un CA de fin.

On compare ainsi le même groupe au début et à la fin. Une moyenne des % individuels ne conviendrait pas : elle ne peut pas inclure E3 et serait dominée par E6. Comme le total reste très sensible à E6, l'application affiche aussi l'évolution **sans les valeurs atypiques** et la **médiane** des évolutions individuelles.

### Résultats (recalculés à la main)

|                                        | Démarrage |    Fin | Calcul            |                   Évolution |
| -------------------------------------- | --------: | -----: | ----------------- | --------------------------: |
| E1                                     |     1 200 |  2 600 | 1 400 / 1 200     |               **+116,67 %** |
| E2                                     |       800 |      – | –                 |              non calculable |
| E3                                     |         0 |  1 500 | division par 0    | non calculable (+1 500 TND) |
| E4                                     |     3 000 |  3 600 | 600 / 3 000       |                **+20,00 %** |
| E5                                     |       500 |    400 | −100 / 500        |                **−20,00 %** |
| E6                                     |     1 000 | 15 000 | 14 000 / 1 000    |             **+1 400,00 %** |
| **Groupe** (E1, E3–E6)                 |     5 700 | 23 100 | 17 400 / 5 700    |               **+305,26 %** |
| Groupe sans E6                         |     4 700 |  8 100 | 3 400 / 4 700     |                **+72,34 %** |
| Médiane de {−20 ; 20 ; 116,67 ; 1 400} |           |        | (20 + 116,67) / 2 |                **+68,33 %** |

À retenir : le +305 % du groupe vient surtout de E6. Sans E6, la croissance tombe à +72 %, proche de la médiane (+68 %).

## Limites

- La base doit être créée à la main avec `init.sql`. Il n'y a pas d'outil de migration (Flyway, Liquibase) : inutile pour une seule table.

## Utilisation de l'IA

Ce projet a été réalisé avec l'assistance de **Claude Code** (modèle Claude Opus 5.5, Anthropic), J'ai piloté le travail : correction de quelques bugs de consommation des API entre le back-end et le front-end (dont une désynchronisation des champs du formulaire), ajustement des couleurs et du design, et modification de quelques blocs HTML..

J'ai piloté le travail : choix des fonctionnalités (barre latérale, filtre par nom, ajout, modification et suppression, passage à PostgreSQL), organisation et style de l'interface, couleurs des graphiques, demandes de corrections, et vérification des résultats.

Vérification des résultats :

1. **Calculs refaits à la main** (tableau ci-dessus) et comparés à la réponse de l'API.

2. **Vérification manuelle de l'API** avec PostgreSQL :
   - mêmes résultats qu'au tableau ;
   - ajout (201), modification (200), nom déjà pris (409), identifiant inconnu (404), suppression (204) ;
3. **Contrôle dans Chrome**, en émulation mobile à 360 px et sur bureau à 1 280 px : aucun défilement horizontal, couleurs conformes à l'état, et parcours complet modifier puis supprimer depuis l'interface.
4. Les choix de calcul (données manquantes, départ à 0, valeur atypique, seuils de couleur) sont des choix méthodologiques expliqués ci-dessus, pas des vérités absolues.

# 03 · Plan des Pull Requests

[Retour à la feuille de route](../ROADMAP-STABILISATION.md)

Chaque PR du plan porte un identifiant stable (`PR-17`), repris dans son titre GitHub. Les PR qui existent déjà sur GitHub gardent leur numéro (#270…#274, #308). Les actions sans PR (réglages, fermetures, tags) sont notées `R-` (réglage) ou `A-` (action).

**Comment lire une fiche**

> **Branche** source → cible · **Fusion** squash ou commit de fusion · **Responsable** / **Relecture** · **Issues** · **Après** (dépendances) · **Taille** indicative : S (≤ 1 jour), M (2 à 4 jours), L (1 à 2 semaines)

Puis : **Pourquoi**, **À faire**, **Tests exigés** (ils font partie de la PR) et **Terminé quand**.

Les issues `N-xx` sont de nouveaux constats, à ouvrir pendant J0 (R-9). Leur liste est dans l'[annexe A](annexes/A-tracabilite.md#3-issues-à-ouvrir).

---

## J0 · Socle

Objectif : rendre les règles applicables et disposer d'une première CI avant toute fusion fonctionnelle.

### R-0 · Confirmer l'équipe et ouvrir les issues

**Responsable** Nomena · **Avant** toute autre action

- ~~Chaque personne du [tableau des responsables](../ROADMAP-STABILISATION.md#5-qui-fait-quoi) confirme son temps disponible.~~ **Fait le 20 décembre 2026** : les quatre stagiaires sont disponibles, 1 à 2 heures par jour, bénévolement.
- Ouvrir les issues N-01 à N-27 et N-29 à N-31 (R-9), les milestones J0 à J8, les libellés et le Project « Stabilisation » (R-6).

### PR-01 · Publier la feuille de route V3

> `docs/roadmap-v3` → `dev` · squash · Nomena / **un stagiaire au moins** · Taille S

- **Pourquoi** : tout le monde doit travailler sur le même plan.
- **À faire** : ce dossier `docs/stabilisation/` et la nouvelle `docs/ROADMAP-STABILISATION.md`.
- **Test exigé** : le relecteur stagiaire explique, sans aide, l'ordre des jalons et les étapes de sa première PR. Toute incompréhension devient une correction du document.
- **Terminé quand** : la PR est fusionnée et le lien est épinglé dans le README du dépôt.

### PR-02 · Rétablir le wrapper Gradle complet

> `build/gradle-wrapper` → `dev` · squash · Nomena / Vanille · Taille S · Issue N-06

- **Pourquoi** : `gradlew` manque sur `dev`, parce que le `.gitignore` global de Nomena (`~/.gitignore_global`) ignore ce fichier ; il faut donc l'ajouter avec `git add -f gradlew`. Sans lui, la CI et les nouveaux venus dépendent d'un Gradle installé à la main.
- **À faire** : `gradle wrapper --gradle-version 9.5.1 --distribution-type bin` avec JDK 21. Committer `gradlew` avec le bit exécutable (`git update-index --chmod=+x gradlew`). Ajouter `distributionSha256Sum` dans `gradle-wrapper.properties`.
- **Tests exigés** : sur un clone neuf, `./gradlew --version` puis `./gradlew :genesis-core:compileJava`. En CI : action `gradle/actions/wrapper-validation`.
- **Terminé quand** : la CI de PR-03 utilise `./gradlew`.

### PR-03 · Poser la CI de palier L0

> `ci/palier-l0` → `dev` · squash · Nomena / Vanille · Taille M · Issue N-07 · Après PR-02

- **Pourquoi** : aujourd'hui, aucune PR n'est vérifiée automatiquement.
- **À faire** : workflows `ci.yml` (tâches `l0-build`, `l0-tests`, `l0-secrets`, `dependency-review`, `gate`) et `codeql.yml`, décrits dans l'[intégration continue](05-integration-continue.md#4-les-workflows). Construire `genesis-core`, `genesis-cli` et `genesis-intellij` (`buildPlugin` et `verifyPlugin`). Publier les rapports JUnit.
- **Tests exigés** : la CI tourne sur la PR elle-même. Une PR de démonstration (non fusionnée) qui casse un test fait passer `gate` au rouge.
- **Terminé quand** : `CI / gate` est vert sur `dev` et peut être rendu obligatoire (R-1).

### PR-04 · Trier les tests existants

> `test/tri-tests-existants` → `dev` · squash · Nomena / Myah · Taille S · Après PR-03

- **Pourquoi** : 9 des 17 fichiers de test de `dev` dépendent d'une base locale ou d'un chemin personnel, ou ne vérifient rien. Les exécuter en CI donnerait des échecs sans signification.
- **À faire** :
  - marquer `@Tag("local")` sur les six fichiers non portables (`TableMetadataTest{Mysql,Oracle,Postgres,SQLServer}`, `GenesisCoreTest`, `FrontEndTest`) et sur `MergeTest` et `PostGenerationTest` ;
  - exclure ces tags de la tâche `test` et ajouter une tâche `localTest` pour les lancer à la main ;
  - supprimer `SyncTest.java`, vide.
  
  Le détail par fichier est dans la [stratégie de tests](04-strategie-de-tests.md#3-inventaire-des-tests-existants).
- **Tests exigés** : le rapport CI montre les 7 classes portables exécutées et 0 échec.
- **Terminé quand** : chaque fichier tagué a une issue ou une PR de remplacement identifiée (PR-10 à PR-13 pour `TableMetadataTest*`, PR-23 et PR-30 pour les autres).

### PR-05 · Ajouter les modèles et règles GitHub

> `chore/gouvernance-github` → `dev` · squash · Nomena / Ny Antema · Taille S

- **À faire** : `.github/pull_request_template.md`, `.github/CODEOWNERS`, `.github/ISSUE_TEMPLATE/` (anomalie, amélioration), `SECURITY.md`, entrées `.gitignore` (`hs_err_pid*.log`, `replay_pid*.log`, `*.vsix` hors dossier de sortie). Contenus fournis dans l'[annexe D](annexes/D-modeles-github.md).
- **Tests exigés** : ouvrir une PR de test et vérifier que le modèle s'affiche et que les *code owners* sont demandés.

### PR-06 · Ajouter la variante « clés composées » de Bibliothèque

> `test/bibliotheque-cles-composees` → `dev` · squash · Nomena / Vanille · Taille S

- **Pourquoi** : #279 et la génération de CRUD sur des clés primaires composées doivent être testés sur des données réalistes. Le fichier `cles-composees.dump` est indexé localement mais pas encore committé.
- **À faire** : ajouter le dump, son empreinte dans `SHA256SUMS`, les contrôles adaptés et une section du README qui décrit les tables à clé composée (`ouvrage_auteur`, `indexation`, `participation`).
- **Tests exigés** : restauration dans une base PostgreSQL 16 vide, 0 anomalie sur les contrôles, totaux identiques à la variante simple.
- **État** : vérifié le 20 décembre (contrôles à zéro, 35 effectifs identiques), puis **arrivé dans `dev` sans PR** (`38656642`) : la branche avait été créée depuis `origin/dev`, qui était donc sa branche distante par défaut, et un push l'y a envoyée. Contenu conforme ; la règle `--no-track` de la [section 2 des règles de contribution](01-regles-de-contribution.md#2-créer-sa-branche-de-travail) évite que cela se reproduise.

### PR-07 · Réintégrer `main` dans `dev`

> `sync/main-vers-dev` → `dev` · **commit de fusion** · Nomena / Myah · Taille M · Après PR-03

- **Pourquoi** : `main` contient 53 commits absents de `dev`. Les réintégrer tôt évite un écart qui grossit et une PR finale `dev → main` conflictuelle.
- **À faire** : `git merge --no-ff origin/main` sur une branche issue de `dev`. Résoudre `FrameworkFrontendMetadataProvider.java` (identifier ce qui est applicatif) et `angular-skeletoon/package.json` (versions les plus récentes, fichier de verrouillage cohérent). Lister dans la PR chaque commit de `main` qui n'est pas une montée de dépendance.
- **Tests exigés** : L0. Dans chaque squelette Angular et React, `npm ci && npm run build`. Génération d'un projet Vue, React et Angular avec les tests du palier L4 disponibles à ce moment.
- **Terminé quand** : `git merge-base --is-ancestor origin/main origin/dev` répond 0.

### PR-08 · Construire tous les modules dans une seule exécution Gradle

> `build/n24-plugin-kotlin` → `dev` · squash · Nomena / Myah · Taille S · Issue Closes N-24 · Après PR-03 · **Faite dans #321, intégrée à #319 le 21 décembre** (le contournement en trois exécutions était devenu instable sur GitHub)

- **Pourquoi** : `./gradlew build` échoue dès que Core et le plugin IntelliJ sont dans la même exécution. Le plugin Kotlin 1.9.24, appliqué à tous les modules par le `build.gradle.kts` racine, est incompatible avec Gradle 9.5.1. Aucun module ne contient de fichier Kotlin. PR-03 contourne le problème avec trois exécutions séparées.
- **À faire** : retirer le plugin Kotlin des modules qui n'en ont pas besoin, ou le monter dans une version compatible avec Gradle 9 si le plugin IntelliJ l'exige. Garder `kotlin-test` seulement s'il est utilisé.
- **Tests exigés** : `./gradlew build` passe. Les tests portables, `shadowJar`, `buildPlugin` et `verifyPlugin` donnent les mêmes résultats qu'avant. La CI repasse à une seule exécution Gradle.

### PR-09 · Corriger les dépendances Gradle vulnérables

> `build/n27-dependances-gradle` → `dev` · squash · Nomena / Ny Antema · Taille S · Issue Refs N-27 · Après PR-08

- **Pourquoi** : 25 alertes Dependabot portent sur les dépendances Gradle du dépôt (Jackson 2.18.1 en direct, Log4j, jsoup et Undertow en transitif). Dependabot ne sait pas corriger les transitives ; ses tentatives laissaient des exécutions rouges, d'où sa suspension (#322).
- **À faire** : monter les dépendances directes (absorber la PR Dependabot #318), puis imposer des versions corrigées aux transitives par des contraintes Gradle (`constraints`) au plus près du module concerné. Ne pas toucher aux versions proposées aux projets générés : c'est J7.
- **Tests exigés** : L0 vert, contenu du JAR de la CLI comparé avant et après (seules les versions changent), `verifyPlugin` inchangé. Les alertes Gradle sont fermées par GitHub après fusion.

### Réglages du dépôt (R-1 à R-9)

À faire par un administrateur (Nomena) **après PR-03**, dans cet ordre :

| N° | Réglage | Détail |
|---|---|---|
| R-1 | Rulesets sur `dev`, `main`, `spring-mvc`, `integration/genesis-vsc_and_genesis-api` | PR obligatoire, 1 approbation, *code owners*, check `CI / gate`, conversations résolues, interdiction du force-push et de la suppression. Aucun contournement, pas même pour un administrateur (`bypass_actors` vide). Configuration dans l'[annexe D](annexes/D-modeles-github.md#3-rulesets). |
| R-2 | Branche par défaut `dev` | **Fait le 20 décembre 2026** (décision Q-01). Retour à `main` en J8. |
| R-3 | Fusions | Autoriser « squash » et « commit de fusion », désactiver « rebase ». Supprimer automatiquement les branches fusionnées. Proposer la mise à jour des PR en retard. |
| R-4 | Actions | Approbation obligatoire des workflows venant de contributeurs externes. Permissions par défaut du `GITHUB_TOKEN` en lecture seule. |
| R-5 | Sécurité | *Secret scanning*, *push protection*, alertes Dependabot, signalement privé de vulnérabilités. Les mises à jour Dependabot (version et sécurité) restent suspendues jusqu'à J8 : décision de Nomena du 21 décembre 2026, #322. |
| R-6 | Organisation du travail | Milestones J0–J8, libellés de l'annexe D, Project « Stabilisation » avec colonnes À faire / En cours / En relecture / Fusionné / Vérifié après fusion. |
| R-7 | Photographie de référence | **Fait le 21 décembre 2026.** L0 de Core (78 tests, 19 échecs dus à l'environnement, 7 classes portables vertes) et génération Spring REST de Bibliothèque (311 fichiers, compilation Maven, 41/41 listes conformes). Rapports dans la release brouillon `reference-dev-54ac8a9f`, visible des membres ayant le droit d'écriture. Tout écart futur se mesure par rapport à elle. |
| R-8 | Rôles du dépôt | Décision Q-03. `admin` : `Nomena-1918`, `WesleyRS-creator`. `maintain` : `VanilleSoa`, `AlphaTech23`, `tookNyAina0907`. `write` : tous les autres contributeurs (11 administrateurs et 7 `maintain` actuels). `read` inchangé (`Dinamx`, `Pymkly`). `FanantenanaR` reste administrateur en tant que propriétaire de l'organisation `superealabs` (accepté par Nomena). Vérifier ensuite avec `gh api repos/superealabs/Genesis/collaborators`. |
| R-9 | Issues N-01 à N-27 et N-29 à N-31 | Voir l'annexe A. Tout constat ultérieur suit la règle D-09 ([annexe A, section 5](annexes/A-tracabilite.md#5-ne-rien-laisser-filer-décision-d-09)). |

**J0 est terminé** quand R-1 est actif, `CI / gate` est vert et obligatoire sur `dev`, PR-01 à PR-09 sont fusionnées et R-7 est archivé.

---

## J1 · Fiabiliser le Core sur `dev`

Objectif : corriger ce qui fausse déjà la génération sur `dev`, avec l'ancien moteur, et disposer de Bibliothèque sur les quatre SGBD.

**Ordre conseillé** : PR-10 d'abord. PR-11 à PR-16 et PR-19 à PR-21 ensuite, en parallèle. PR-17 puis PR-18 (même code). PR-22 après PR-18. PR-23 en dernier.

### PR-10 · Banc L1 PostgreSQL et parité JDBC / script

> `test/palier-l1-postgresql` → `dev` · squash · Nomena / Vanille · Taille L · Issue N-08 · Après J0

- **Pourquoi** : on doit pouvoir prouver qu'une connexion JDBC et la lecture du script du même schéma donnent la même description de la base.
- **À faire** :
  - créer un jeu de sources `integrationTest` dans `genesis-core`, exécuté par la tâche `./gradlew :genesis-core:integrationTest` ;
  - démarrer `postgres:16-alpine` avec Testcontainers, restaurer `bibliotheque.dump` et la variante à clés composées, exécuter `controles.sql` ;
  - produire deux descriptions JSON normalisées du schéma (tables, vues, colonnes dans l'ordre, types et précision, nullabilité, PK, FK par contrainte), l'une par `PostgreSQLDatabase`, l'autre par la lecture de `schema.sql` ;
  - comparer les deux descriptions, puis les comparer à une référence versionnée `tests/fixtures/bibliotheque/schema/pg16.json`.
  
  Les écarts connus (vues de #298, relations manquantes de N-03) sont listés dans `parite-ecarts-connus.yaml`. Le test échoue si un **nouvel** écart apparaît, mais aussi si un écart connu **disparaît** : il faut alors retirer la ligne. C'est le principe du « cliquet ».
- **Tests exigés** : 35 tables, 6 vues, 46 contraintes FK et 282 246 lignes vérifiés par assertions. Ce test remplace `TableMetadataTestPostgres`.
- **Terminé quand** : la tâche L1 PostgreSQL tourne sur chaque PR.

### PR-11 · Bibliothèque sur MySQL 8.4

> `test/bibliotheque-mysql84` → `dev` · squash · Tokiniaina / Vanille · Taille M · Issue N-08 · Après PR-10

- **À faire** : export déterministe des données depuis PostgreSQL (script versionné `sample-db/bibliotheque/outils/exporter.sh`, CSV UTF-8, conventions NULL, dates et décimaux écrites dans le README). DDL `bibliotheque-mysql84.sql` dans ses deux variantes. Chargement par `LOAD DATA LOCAL INFILE`. Adapter `controles.sql`. Paramétrer le test de PR-10 pour MySQL (`mysql:8.4`).
- **Points d'attention** : `AUTO_INCREMENT` repositionné après chargement, collation `utf8mb4`, précision des montants, booléens `TINYINT(1)`, mode SQL strict.
- **Tests exigés** : mêmes totaux qu'en PostgreSQL. Parité JDBC/script. Une insertion obtient un identifiant inédit. Remplace `TableMetadataTestMysql`.

### PR-12 · Bibliothèque sur SQL Server 2022

> `test/bibliotheque-mssql2022` → `dev` · squash · Myah / Vanille · Taille M · Issue N-08 · Après PR-10

- **À faire** : comme PR-11, avec `mcr.microsoft.com/mssql/server:2022-latest`, schéma `dbo`, `IDENTITY_INSERT` pendant le chargement (`bcp` ou `BULK INSERT`), `nvarchar`, `datetime2`.
- **Point d'attention** : l'image n'existe qu'en x86-64. Sur un Mac Apple Silicon, elle tourne par émulation (Rosetta dans Docker Desktop), plus lentement : préférer la CI.
- **Tests exigés** : mêmes contrôles. Remplace `TableMetadataTestSQLServer`.

### PR-13 · Bibliothèque sur Oracle (Free 23ai en CI, 19c sur le Mac de Nomena)

> `test/bibliotheque-oracle` → `dev` · squash · Vanille / Nomena · Taille L · Issue N-08 · Après PR-10

- **À faire** : DDL compatible **Oracle 19c**, donc sans syntaxe propre à 23ai (`BOOLEAN`, `IF NOT EXISTS`…). Chargement par SQL*Loader ou JDBC par lots. Sur PR, conteneur `gvenzl/oracle-free:23-slim-faststart` (module Testcontainers `oracle-free`). Sur le Mac de Nomena, même test contre la PDB 19c `BIBLIO`, sélectionnée par `GENESIS_ORACLE_URL`, `GENESIS_ORACLE_USER` et `GENESIS_ORACLE_PASSWORD`. Écrire `sample-db/bibliotheque/oracle/README.md` : construction de l'image ARM64 19.19, volume, chargement, campagne ([CI, section 1.1](05-integration-continue.md#11-oracle-19c-sur-le-mac-de-nomena)). Créer l'étiquette `oracle-19c`.
- **Points d'attention** : chaîne vide équivalente à NULL, identifiants en majuscules, `NUMBER` sans précision, `CLOB`, `DATE` qui porte l'heure, séquences, droits sur `ALL_CONSTRAINTS` et `ALL_CONS_COLUMNS`. Le dépôt utilise le pilote `ojdbc8 23.5.0.24.07` : vérifier qu'il lit 19c et 23ai de la même façon, et documenter tout écart.
- **Tests exigés** : mêmes contrôles sur 23ai et sur 19c. Les différences entre 23ai et 19c sont listées et expliquées. Remplace `TableMetadataTestOracle`.

### PR-14 · Ne plus écrire le mot de passe JDBC dans `genesis-context.json`

> `fix/n01-secret-contexte` → `dev` · squash · Myah / Nomena · Taille M · Issues Closes N-01, Refs #289

- **Pourquoi** : le 18 décembre, le mot de passe JDBC est apparu en clair dans `database.credentials.pwd` du contexte généré. La configuration `.env` de #309 ne suffit pas.
- **À faire** : exclure le secret de la sérialisation. Relire un ancien contexte qui contient encore le secret, puis le réécrire sans lui. À la reprise d'un projet, redemander le mot de passe ou le résoudre depuis `.env` ou une variable d'environnement.
- **Tests exigés** :
  - unitaire : la sérialisation ne contient aucun champ secret ;
  - compatibilité : un ancien contexte se charge correctement ;
  - palier L4 : `gitleaks` ne détecte rien dans le dossier généré, le ZIP, l'historique Git du projet et les journaux.

### PR-15 · Générer un backend seul sans port frontend

> `fix/n02-backend-sans-frontend` → `dev` · squash · Nomena / Vanille · Taille S · Issues Closes N-02, Closes N-25

- **Pourquoi** : `FrontendGenerationModel.java:27` applique `Integer.parseInt` à un port nul. La génération échoue en laissant 328 fichiers partiels. De même, `ProjectGenerator.initGit` lève une `NullPointerException` sans `GitConfiguration` (N-25). La synchronisation d'un projet échoue de la même façon, car un contexte rechargé n'a ni Git ni Docker.
- **À faire** :
  - sans frontend demandé (option désactivée ou aucun framework choisi), ignorer un port absent ou invalide ;
  - avec un frontend, prendre le port par défaut de son framework si aucun n'est choisi, et refuser un port invalide avant toute écriture ;
  - sans configuration Git ou Docker, considérer Git ou Docker comme désactivé.
- **Hors sujet** : le nettoyage après un échec (PR-15b), les types en mode script (PR-15c) et les choix perdus en multi-projets (PR-15d).
- **Tests exigés** : port absent, vide, invalide et valide, croisés avec frontend activé et désactivé. Contexte sans configuration Git ni Docker : génération réussie, Git et Docker considérés comme désactivés.

### PR-15b · Rendre la génération de projet atomique

> `fix/n29-generation-atomique` → `dev` · squash · Nomena / Vanille · Taille M · PR [#326](https://github.com/superealabs/Genesis/pull/326) · Issue Closes N-29

- **Pourquoi** : la génération écrit directement dans la destination, le code d'abord et la configuration ensuite. Une erreur laisse donc un projet incomplet, impossible à démarrer, que l'assistant IntelliJ propose quand même d'ouvrir. Le bouton « Annuler » n'interrompt rien.
- **À faire** :
  - générer dans un dossier caché voisin de la destination (`.genesis-xxxx`), puis déplacer le résultat en cas de succès et supprimer le dossier en cas d'erreur ou d'annulation ;
  - refuser, avant toute écriture, une destination qui existe et n'est pas vide ;
  - traiter plusieurs projets en tout ou rien ;
  - faire Git local et Docker avant le déplacement, l'environnement Python, le dépôt GitHub et le push après. Un échec de ces dernières étapes garde le projet et affiche un avertissement ;
  - supprimer à la génération suivante le dossier laissé par un arrêt brutal, reconnu grâce à un verrou de fichier ;
  - dans IntelliJ, n'ouvrir le projet qu'après un succès et garder la saisie après un échec. Même comportement dans la CLI.
- **Hors périmètre** : la synchronisation et l'option « composants seuls » de la CLI modifient un projet existant. Elles demandent une sauvegarde puis une restauration, dans une autre PR.
- **Point d'attention** : la PR #323 change l'arborescence de sortie. Reprendre sa méthode `getDestinationParentFolder()` à l'identique pour limiter les conflits.
- **Tests exigés** : erreur au milieu de la génération, erreur de Git, annulation et deuxième projet en erreur, avec une destination restée dans son état initial. Dossier existant préservé. Seconde tentative réussie. Dossier abandonné supprimé, dossier d'une génération en cours conservé. Fichiers identiques à ceux de `dev` après un succès.
- **Terminé quand** : ces tests sont verts et, dans IntelliJ, un échec n'ouvre rien et une seconde tentative réussit.

### PR-15c · Reconnaître les types SQL en mode script avec un frontend

> `fix/n30-types-script-frontend` → `dev` · squash · Nomena / Myah · Taille S · Issue Closes N-30

- **Pourquoi** : le mode script met les types en majuscules, alors que `databases.json` les déclare en minuscules pour PostgreSQL et SQL Server. La recherche ne trouve rien et la génération du frontend s'arrête.
- **À faire** : chercher le type sans tenir compte de la casse, dans une seule méthode de `Database`. Ajouter `INTEGER` pour SQL Server.
- **Tests exigés** : `INTEGER`, `VARCHAR` et `TEXT`, en majuscules et en minuscules, sur les quatre bases, avec le type backend et le type frontend. Génération complète d'un projet PostgreSQL avec React à partir d'un script.

### PR-15d · Transmettre le port, Git et Docker à chaque projet en multi-projets

> `fix/n31-options-multi-projets` → `dev` · squash · à attribuer (Nomena par défaut) · Taille S · Issue Closes N-31 · Après PR-15b

- **Pourquoi** : en multi-projets, l'assistant IntelliJ enregistre le port du frontend, Git et Docker dans le contexte principal seulement. Les projets générés ne les reçoivent pas.
- **À faire** : appliquer ces choix à chaque contexte de la liste. Décider avec Nomena du nom des dépôts et des conteneurs quand il y a plusieurs projets.
- **Tests exigés** : deux projets avec Git, Docker et un port choisi ; chaque projet reçoit sa configuration.

### PR-16 · Supprimer le mot de passe administrateur universel (REST)

> `fix/289-admin-spring-rest` → `dev` · squash · Vanille / Myah · Taille M · Issue Refs #289

- **Pourquoi** : `framework-securities.yaml` crée un administrateur avec un mot de passe fixe, documenté dans le README généré.
- **À faire** : l'administrateur initial n'est créé que si un secret externe est fourni (variable du `.env` de #309). Sans secret, aucun compte n'est créé et le journal l'explique sans rien révéler. Au redémarrage, on ne modifie jamais un compte existant. Le README généré explique la procédure sans aucune valeur.
- **Tests exigés** : génération avec et sans authentification. Démarrage sur une base vierge sans secret, puis avec secret. Redémarrage avec mot de passe et rôles conservés. Recherche d'un secret fixe dans les sources, le README et les journaux.
- **Suite** : la partie Spring MVC (`frameworks-mvc.yaml`) est traitée par PR-52, qui ferme #289.

### PR-17 · Conserver les noms SQL physiques et retrouver les relations manquantes

> `fix/280-noms-sql-physiques` → `dev` · squash · Nomena / Myah · Taille L · Issues Refs #280, Closes N-03 · Après PR-10

- **Pourquoi** : `TableMetadata` convertit `client_final` en `clientFinal` avant de comparer aux noms SQL. Sur Bibliothèque, seules 41 relations sur 46 contraintes sont détectées. Manquent `animation → type_animation`, `edition → format_livre`, `exemplaire → ligne_commande`, `indexation → mot_cle` et l'auto-référence `categorie → categorie`.
- **À faire** : stocker séparément les identifiants physiques (schéma, table, colonne) et les noms Java. Utiliser les premiers pour toute résolution SQL, avec la délimitation propre au dialecte. Traiter l'auto-référence sans récursion infinie. Chaque contrainte reste traçable par son nom, même si l'utilisateur choisit de ne pas générer la relation.
- **Tests exigés** :
  - 46 contraintes sur 46 retrouvées, en JDBC et en script, sur les 4 SGBD (L1) ;
  - noms en snake_case composés, casse délimitée, tables homonymes dans deux schémas ;
  - les noms Java des CRUD générés restent identiques (L4 Spring REST PostgreSQL) ;
  - l'écart correspondant disparaît de `parite-ecarts-connus.yaml`.
- **Suite** : #280 est fermée par PR-43, qui vérifie le même comportement dans le dashboard.

### PR-18 · Regrouper les clés étrangères composites par contrainte

> `fix/279-fk-composites` → `dev` · squash · Nomena / Vanille · Taille M · Issue Refs #279 · Après PR-06, PR-17

- **Pourquoi** : `fetchForeignKeys` crée une relation par colonne. Une FK composite devient deux relations fausses.
- **À faire** : regrouper par nom de contrainte et schéma, et ordonner les colonnes par `KEY_SEQ`. Gérer les contraintes sans nom sans confondre deux FK parallèles.
- **Tests exigés** : exemple de l'issue (`client(id, site)` avec (1,1) et (1,2), `vente(client_id, site, montant)`). FK simple, FK composite inversée, deux FK distinctes vers la même table, FK nullable. Variante `cles-composees` de Bibliothèque sur les 4 SGBD.
- **Suite** : si la génération Spring REST ou .NET REST ne compile pas sur les tables à clé primaire composée, traiter N-15 dans **PR-18b** (Vanille). #279 est fermée par PR-43.

### PR-18b · Générer un CRUD compilable pour les clés primaires composées

> `fix/n15-pk-composees-rest` → `dev` · squash · Vanille / Nomena · Taille L · Issue Closes N-15 · Après PR-18

- **Pourquoi** : le bilan signale que `cles-composees.dump` ne compile pas sur `ouvrage_auteur`, `indexation` et `participation` en Spring REST.
- **À faire** : `@IdClass` ou `@EmbeddedId` en Spring (Spring MVC le fait déjà, à réutiliser), clé composite EF Core en .NET, routes et DTO adaptés.
- **Tests exigés** : L4 et L5 sur la variante composée, avec CRUD complet sur les trois tables.

### PR-19 · Figer la découverte PostgreSQL sur plusieurs schémas

> `test/292-multi-schemas` → `dev` · squash · Vanille / Nomena · Taille M · Issue Refs #292

- **Pourquoi** : `spring-mvc` modifie la recherche de schéma de `PostgreSQLDatabase`. On fige d'abord le comportement actuel de `dev` pour détecter tout changement à la synchronisation (PR-42).
- **Tests exigés** : schémas `public` et `metier` avec tables homonymes, vues et FK. Schéma absent, explicite, différent du `search_path`, vide, avec underscore, à droits restreints. Aucune sélection ne bascule en silence sur un autre schéma. Une erreur JDBC se distingue d'un schéma vide.
- **Suite** : #292 est fermée quand ces tests sont verts après PR-42.

### PR-20 · Décrire les vraies colonnes des vues en mode script (Core)

> `fix/298-vues-script` → `dev` · squash · Tokiniaina / Nomena · Taille M · Issue Refs #298

- **Pourquoi** : `buildViewsFromScript` fabrique une seule colonne `id VARCHAR` pour chaque vue. Les six vues de Bibliothèque ont pourtant 4, 6, 3, 4, 8 et 7 colonnes.
- **À faire** : lire la liste de projection du `CREATE VIEW` (alias, `table.*` développé à partir des tables connues, expressions avec alias). Si une colonne est indéterminable, refuser la vue avec un message qui la nomme et permettre de générer les tables seules.
- **Tests exigés** : les six vues ont les colonnes du dictionnaire PostgreSQL. Vue sans `id`, vue avec alias, vue en `*`, vue indéterminable. L'écart disparaît de `parite-ecarts-connus.yaml`.
- **Suite** : la partie API (sélection par défaut des vues dans `ScriptModeService`) est traitée dans #271, qui ferme #298.

### PR-21 · Rendre uniques les identifiants des générateurs

> `fix/n05-identifiants-django` → `dev` · squash · à attribuer (Nomena par défaut) / Tokiniaina · Taille M · Issue Closes N-05

- **Pourquoi** : Django API et Django MVT déclarent tous deux `id=7`. La constante `Django_mvt` vaut 6, l'identifiant de Spring MVC. Un profil sauvegardé peut donc rouvrir le mauvais générateur.
- **À faire** : identifiants uniques, contrôle d'unicité au chargement des catalogues, migration des profils sauvegardés selon langage et type de projet. En cas d'ambiguïté, les assistants demandent un choix explicite.
- **Tests exigés** : chargement des catalogues sans doublon, migration d'un ancien profil Django, correspondance des identifiants entre Core, CLI, IntelliJ et API.

### PR-22 · Gérer plusieurs clés étrangères vers une même table (#308)

> `fix/multi-foreign-key-same-table-support` → `dev` · squash · Myah / Nomena · Taille M · PR existante [#308](https://github.com/superealabs/Genesis/pull/308) · Après PR-17, PR-18

- **À faire** : fusionner `dev` dans la branche, puis résoudre avec les changements de PR-17 et PR-18 sur `TableMetadata`. Relire `RelationParameter.equals/hashCode`, `cleanFkVariableName` et `computeDisplayField`. Retirer les retouches de `docker-configuration.yaml` et `GitConfigurationForm.form`, ou les justifier.
- **Tests exigés** :
  - unitaires sur `cleanFkVariableName` (`id_category`, `client_id`, `beneficiary_id`…) et `computeDisplayField` ;
  - fixture `sample-db/fixtures/multi-fk.sql` : table `transfert(source_id, destination_id)`, les deux référençant `bibliotheque.id` ;
  - L4 et L5 avec Vue, React et Angular : choisir deux sites différents, enregistrer, rouvrir, inverser, relire en SQL. Un choix n'écrase jamais l'autre.
- **Terminé quand** : la PR est fusionnée, la branche supprimée et le cas `transfert` ajouté à la matrice.

### PR-23 · Premier parcours complet L4–L5 automatisé

> `test/premier-parcours-l4-l5` → `dev` · squash · Nomena / Vanille · Taille L · Après PR-10, PR-15

- **Pourquoi** : transformer l'essai manuel du 18 décembre en test reproductible, qui servira de modèle à toutes les autres combinaisons.
- **À faire** : créer le module `genesis-e2e` (banc de bout en bout, voir la [stratégie de tests](04-strategie-de-tests.md#8-le-module-genesis-e2e)). Premier cas `pg16-jdbc-core-springrest-maven-none` :
  1. construire le contexte de génération ;
  2. générer dans un `@TempDir` ;
  3. lancer `mvn -B verify` **sans** `-DskipTests` ;
  4. démarrer le JAR sur un port libre et attendre `/actuator/health` ou la première route ;
  5. vérifier les 41 listes contre `COUNT(*)`, puis le cycle création, lecture, modification et suppression sur `fonction` ;
  6. vérifier OpenAPI ;
  7. écrire `diagnostic.json`.
- **Tests exigés** : le cas passe en CI. Il échoue volontairement si l'on casse un template du contrôleur, et le diagnostic désigne le palier L4.
- **Terminé quand** : le cas tourne après chaque fusion dans `dev`.

### PR-24 · Réécrire `MergeTest` et `PostGenerationTest` en tests portables

> `test/n18-regeneration-portable` → `dev` · squash · Tokiniaina / Nomena · Taille M · Issue Closes N-18 · Après PR-04

- **Pourquoi** : ces deux tests lisent un projet généré sur le poste d'un stagiaire (`/home/itu-chan-alex/…`) et ne vérifient rien. La fusion à trois voies (`MergeTool`) et la régénération d'un projet modifié par l'utilisateur ne sont donc pas testées.
- **À faire** : générer le projet de départ dans un dossier temporaire (`@TempDir`) à partir d'un petit schéma figé, simuler une modification utilisateur, régénérer, puis vérifier le contenu fusionné, les conflits signalés et la préservation des fichiers de l'utilisateur. Retirer le tag `local`.
- **Tests exigés** : les deux classes passent en CI sans base ni chemin local, avec au moins un cas sans conflit et un cas avec conflit.
- **Terminé quand** : aucun test de `genesis-core` ne référence un chemin absolu.

### PR-25 · Adopter SLF4J comme unique interface de journalisation

> `chore/n19-slf4j` → `dev` · squash · Nomena / Myah · Taille S · Issue Refs N-19 · Après PR-03

- **Pourquoi** : Core n'a aucun outil de journalisation. Ses diagnostics passent par 83 `System.out`, `System.err` ou `printStackTrace`, qu'on ne peut ni filtrer, ni rediriger, ni couper. Décision D-10.
- **À faire** :
  - ajouter `org.slf4j:slf4j-api` (2.x) à `genesis-core`. Core est une bibliothèque : il ne déclare **aucune implémentation** ;
  - `genesis-cli` : ajouter `slf4j-simple` en `runtimeOnly`, réglé par `simplelogger.properties` (niveau `info`, sortie d'erreur). Les messages destinés à l'utilisateur de la CLI (questions, résultats) restent des affichages, pas des journaux ;
  - `genesis-intellij` : la plateforme IntelliJ fournit déjà SLF4J et l'écrit dans `idea.log`. Le plugin n'embarque ni `slf4j-api` ni implémentation ; le vérifier dans le ZIP construit et avec `verifyPlugin` ;
  - `genesis-api` (lors de PR-67) : rien à ajouter, Spring Boot fournit Logback ;
  - tests : `slf4j-simple`, déjà déclaré en `testImplementation` ;
  - ajouter un contrôle « cliquet » à la tâche L0 de la CI : le nombre de `System.out`, `System.err` et `printStackTrace` dans `genesis-core/src/main` ne peut que baisser (83 au départ).
- **Tests exigés** : la CLI affiche un message de journal de Core au niveau `info` et masque le niveau `debug` ; le ZIP du plugin ne contient aucun JAR `slf4j-*` ; le cliquet échoue sur une PR d'essai qui ajoute un `System.out`.
- **Terminé quand** : le cliquet est actif dans `CI / gate`.

**J1 est terminé** quand L1 est vert sur les quatre SGBD (Oracle 19c compris, contrôlé sur le Mac de Nomena), que `parite-ecarts-connus.yaml` ne contient plus que l'écart documenté et accepté de #298 côté API, et que PR-23 est vert.

---

## J2 · Moteur optimisé

### PR-30 · Tests d'approbation des fichiers générés

> `test/approbation-sorties` → `dev` · squash · Nomena / Vanille · Taille L · Après PR-23

- **Pourquoi** : avant de changer le moteur, il faut un filet qui détecte le moindre changement dans les fichiers produits.
- **À faire** : dans `genesis-e2e`, générer un ensemble de combinaisons de référence à partir d'un schéma figé (le JSON de PR-10, sans base). Combinaisons : Spring REST Maven et Gradle, .NET REST, Vue, React, Angular, NestJS, Django API, Django MVT, .NET MVC. Enregistrer pour chacune un manifeste (chemin, taille, SHA-256) et le contenu complet d'un échantillon de fichiers. Ajouter le corpus de 198 scénarios moteur de `benchmarks/template-engine/`. Mise à jour par `./gradlew :genesis-e2e:approvalTest -Papproval.update`.
- **Règle** : on ne normalise que les valeurs volatiles listées (horodatages, UUID, chemins absolus). **Jamais les espaces ni les fins de ligne**, qui sont précisément ce que le moteur peut casser.
- **Tests exigés** : contrôle « aucune directive Genesis résiduelle » (`{{#if`, `{{#each`, `{{#unless`, `{{else}}`, `{{/…}}`) dans tous les fichiers générés. Les expressions `{{ … }}` légitimes de Vue et d'Angular restent autorisées. Aujourd'hui, ce contrôle échoue à cause de N-04 : l'écart est inscrit comme connu.

### PR-31 · Intégrer le moteur optimisé (#306)

> `feat/306-moteur-combine` → `dev` · squash · Nomena / Vanille et Ny Antema · Taille L · Issue Refs #306 · Après PR-30

- **Pourquoi** : le moteur optimisé accélère la génération, mais il garde un défaut déjà présent dans `dev` : `stripLeading()` supprime l'indentation au début de chaque tour de `{{#each}}`. Le Python généré peut devenir invalide.
- **Condition bloquante** : la PR n'est pas fusionnée tant que l'étape 2 et le test Python ci-dessous ne sont pas verts.
- **À faire** : suivre le plan de #306.
  1. Partir de `41b550c4`. Garder `tokenAt`, le curseur de substitution, le cache limité à 128 plans et l'isolation par thread, avec nettoyage en `finally`.
  2. Remplacer `stripLeading()` par la suppression d'**au plus un** saut initial LF ou CRLF dans `processLoopContent`.
  3. Reprendre les deux tests de conditions imbriquées de `a7a65085`.
  4. Lancer `perRenderCompatibility` avec `-PreferenceClasses` pointant sur une compilation indépendante de la référence.
- **Tests exigés** :
  - `GenesisTemplateEngineTest` (9 + 2), `GenesisTemplateEngineAdaptiveTest` (15), `VueParentChildFormTest` ;
  - `{{#if outer}}A{{#if inner}}B{{else}}C{{/if}}D{{else}}E{{/if}}`, avec `outer` vrai et `inner` faux, donne `ACD` ;
  - exemple Python de #306 en LF et en CRLF, analysé par `python3 -m py_compile`, puis vérification de la portée ;
  - deux rendus concurrents avec des données différentes, et une exception en cours de rendu ;
  - indentation conservée à chaque tour, y compris dans les boucles imbriquées, avec des espaces et des tabulations ;
  - tests d'approbation identiques à `dev`, sauf différences qualifiées une à une dans la PR. Les changements d'indentation dus à l'étape 2 en font partie. Les 39 écarts historiques à expliquer de #306 y figurent ;
  - mesure selon le protocole de #306 (5 JVM neuves par variante, ordre alterné, JDK et mémoire fixés) : gain ≥ 1,5× sur le lot en deux passes. Données brutes jointes.
- **Suite** : #306 est fermée après PR-42 et PR-66b, quand les deux branches d'intégration utilisent le nouveau moteur avec des tests verts.

### PR-32 · Supprimer les balises `{{#unless` résiduelles d'OpenAPI

> `fix/n04-openapi-unless` → `dev` · squash · Nomena / Vanille · Taille S · Issues Closes N-04, Refs #291 · Après PR-31

- **Pourquoi** : le 18 décembre, `{{#unless` subsistait dans 20 contrôleurs et 41 fois dans la réponse OpenAPI.
- **À faire** : vérifier d'abord si PR-31 a corrigé le défaut. Sinon, identifier le template ou la construction non prise en charge et corriger.
- **Tests exigés** : l'écart connu de PR-30 disparaît. Le texte des opérations OpenAPI est relu dans le cas L5 de PR-23.

### PR-33 · Borner la réinterprétation des substitutions du moteur

> `fix/n17-moteur-recursion` → `dev` · squash · Nomena / Vanille · Taille S · Issue Closes N-17 · Après PR-31

- **Pourquoi** : le moteur réinterprète les valeurs substituées sans limite. Une valeur qui se référence elle-même bloque le rendu, et un template ou une donnée malveillants peuvent épuiser le processus.
- **À faire** : Nomena choisit d'abord l'option (ne plus réinterpréter les valeurs, ou fixer une profondeur et un nombre maximal de substitutions), puis la PR l'applique. Le dépassement lève une exception claire qui nomme la variable en cause.
- **Tests exigés** : une valeur auto-référente se termine en moins d'une seconde avec l'exception attendue ; les tests d'approbation de PR-30 restent identiques.

**J2 est terminé** quand PR-31, PR-32 et PR-33 sont fusionnées et que la campagne d'après-fusion est verte.

---

## J3 · Spring MVC et dashboard sur `spring-mvc`, puis dans `dev`

Toutes les PR de J3 visent `spring-mvc`, sauf PR-40b et PR-55 qui visent `dev`. PR-40 et PR-41 peuvent commencer dès la fin de J0.

### A-3.1 · Fermer #276 et supprimer `feat/dashboard-spring`

> Vanille · Taille S

Refaire `git merge-base --is-ancestor origin/feat/dashboard-spring origin/spring-mvc` et `git diff --quiet origin/spring-mvc origin/feat/dashboard-spring`. Si les deux commandes confirment, fermer [#276](https://github.com/superealabs/Genesis/pull/276) avec les deux résultats et un lien vers ce plan, puis supprimer la branche.

### PR-40 · Apporter la CI sur `spring-mvc`

> `ci/spring-mvc` → `spring-mvc` · squash · Vanille / Nomena · Taille S · Après PR-05

- **À faire** : reprendre par `git cherry-pick -x` les commits de PR-02 à PR-05. Les échecs L0 révélés sont corrigés dans cette PR s'ils sont triviaux, sinon listés en issues.
- **Pourquoi pas une synchronisation complète tout de suite** : elle ferait 10 conflits avec un `dev` encore en mouvement. On la fait une seule fois, après J2 (PR-42).

### PR-40b · Mettre à jour le plugin Gradle IntelliJ pour les tests d'interface

> `build/n14-plugin-gradle-intellij` → `dev` · squash · Myah / Nomena · Taille M · Issue Closes N-14 · Après J0

- **Pourquoi** : le dépôt utilise `org.jetbrains.intellij.platform` 2.16.0. La tâche `testUi` (Starter et Driver) décrite par JetBrains n'existe qu'à partir de 2.20.0. Sans elle, le parcours graphique IntelliJ du palier L3 reste manuel.
- **À faire** : monter le plugin Gradle, adapter `genesis-intellij/build.gradle.kts`, créer une suite d'interface séparée (exécutée la nuit sur un runner GitHub, sous `xvfb-run`), puis propager le changement à `spring-mvc` lors de PR-42.
- **Tests exigés** : `buildPlugin`, `verifyPlugin`, `runIde` démarre. Un premier test d'interface ouvre l'assistant Genesis dans un profil vierge.

### PR-41 · Porter le dashboard REST, .NET et SPA de `feat/dashboard-backend`

> `feat/dashboard-rest-dotnet` → `spring-mvc` · **commit de fusion** · Myah / Vanille · Taille L · Issue Closes N-16 · Après PR-40

- **Pourquoi** : le dashboard REST/.NET fait partie de 1.1.0. Il n'existe que sur `feat/dashboard-backend`, dans les commits `7d5d3194` et `ce84d780` (voir l'[inventaire](02-inventaire-des-branches.md#27-featdashboard-backend--6a581077)).
- **À faire** : sur une branche issue de `spring-mvc`, `git merge --no-ff origin/feat/dashboard-backend`, puis résoudre `style.css`, `TableRenderer.java` et `DashboardVisualComponent.java`. **Conserver `data_genesis/gradle/gradlew` et `gradlew.bat`**, absents de `feat/dashboard-backend` mais nécessaires aux projets Gradle générés. Comparer ensuite l'arbre obtenu à `feat/dashboard-backend` et lister chaque différence restante avec sa justification. Si la PR est trop grosse pour être relue, la découper en PR-41a (cœur commun, IntelliJ, tests) et PR-41b (générateurs REST, .NET et SPA).
- **Tests exigés** :
  - `DashboardQueryBuilderTest` complet (adapter l'ancien usage de `GEOGRAPHY`), `SpringApiDashboardMetadataProviderTest`, `SpringApiDashboardQueryRendererTest`, `DotNetApiDashboardMetadataProviderTest` ;
  - L4 : génération et compilation de Spring REST + Vue, React et Angular, et de .NET REST + Vue, React et Angular, avec dashboard ;
  - `buildPlugin` IntelliJ ;
  - tests d'approbation des combinaisons sans dashboard inchangés.
- **Terminé quand** : `feat/dashboard-backend` peut être supprimée sans perte (diff d'arbre justifié).

### PR-42 · Synchroniser `spring-mvc` avec `dev` après J2

> `sync/dev-vers-spring-mvc-j2` → `spring-mvc` · **commit de fusion** · Vanille / Myah et Nomena · Taille L · Issues Refs #295, #291 · Après J2, PR-41

- **À faire** : résoudre les 10 fichiers listés dans l'[inventaire](02-inventaire-des-branches.md#25-spring-mvc--9bee40cf) et ceux qu'ont ajoutés PR-41 et J1. Utiliser le moteur de `dev` (PR-31) : la version de `GenesisTemplateEngine.java` de `spring-mvc` est abandonnée, sauf différence prouvée par un test. Vérifier que les cinq tests de `dev` absents de `spring-mvc` sont présents et exécutés.
- **Tests exigés** :
  - tous les tests des deux côtés ;
  - **tests d'approbation des combinaisons qui existent déjà sur `dev` (REST, SPA, .NET MVC…) identiques à `dev`** : Spring MVC ne doit rien changer hors de son périmètre ;
  - tests de PR-19 (multi-schémas) verts ;
  - L1 sur les quatre SGBD.
- **Suite** : fermer #295 à la main avec un lien vers cette PR. Fermer #292 si PR-19 est verte.

### PR-43 à PR-54 · Correctifs du dashboard

Une PR par issue, chacune vers `spring-mvc`, en squash. Les tests à écrire sont ceux de la section « Tests de non-régression » de chaque issue, que l'on ne recopie pas ici. **Chaque correctif s'applique aux trois générateurs** (Spring MVC, Spring REST, .NET REST) quand le défaut les concerne.

| PR | Issue | Responsable / relecture | Après | Taille | Point d'attention propre à la PR |
|---|---|---|---|---|---|
| PR-43 | Closes [#279](https://github.com/superealabs/Genesis/issues/279), [#280](https://github.com/superealabs/Genesis/issues/280) (partie dashboard) | Myah / Nomena | PR-42 | M | `DashboardJoinResolver` consomme les contraintes groupées et les noms physiques de PR-17 et PR-18. Une FK composite donne **une** jointure avec conditions liées par `AND`. |
| PR-44 | Closes [#281](https://github.com/superealabs/Genesis/issues/281) | Myah / Vanille | PR-43 | L | Chemin choisi enregistré dans `DashboardConfiguration`, revalidé au rechargement, utilisé dans l'aperçu **et** la génération. Ancienne configuration sans chemin : on demande, on ne choisit pas en silence. |
| PR-45 | Closes [#282](https://github.com/superealabs/Genesis/issues/282) | Myah / Vanille | PR-43 | M | Alias technique stable distinct du libellé, propagé du SQL jusqu'au template et au JSON des routes REST. |
| PR-46 | Closes [#283](https://github.com/superealabs/Genesis/issues/283) | Vanille / Myah | PR-43 | M | Même conversion de types pour jOOQ, JPA (MVC et REST) et EF Core (.NET). |
| PR-47 | Closes [#285](https://github.com/superealabs/Genesis/issues/285) | Vanille / Myah | PR-42 | M | États `SUCCESS`, `EMPTY` et `ERROR` par visualisation, dans les pages Thymeleaf comme dans les composants SPA. |
| PR-48 | Closes [#286](https://github.com/superealabs/Genesis/issues/286) | Vanille / Myah | PR-47 | M | Chargement de la page active seulement, limite et délai configurables, mesure du nombre de requêtes jointe. |
| PR-49 | Closes [#287](https://github.com/superealabs/Genesis/issues/287) | Myah / Vanille | PR-41 | M | La règle de compatibilité, commune à l'assistant et à `ProjectGenerator`, inclut désormais Spring REST + SPA et .NET REST + SPA. |
| PR-50 | Closes [#288](https://github.com/superealabs/Genesis/issues/288) | Vanille / Ny Antema | PR-42 | S | Échappement selon le contexte (texte, attribut, JS) dans Thymeleaf, Vue, React et Angular. Vérification dans Chromium. |
| PR-51 | Closes [#290](https://github.com/superealabs/Genesis/issues/290) | Vanille / Myah | PR-47 | M | Droits vérifiés côté serveur sur les vues **et** les routes de données REST, avant toute requête SQL. |
| PR-52 | Closes [#289](https://github.com/superealabs/Genesis/issues/289) | Vanille / Myah | PR-42 | S | Partie Spring MVC (`frameworks-mvc.yaml`), même règle que PR-16. |
| PR-53 | Closes [#284](https://github.com/superealabs/Genesis/issues/284) | Myah et Vanille / Nomena | PR-43 à PR-48 | L | Banc automatique « SQL de contrôle = aperçu jOOQ = réponse HTTP = navigateur » pour les 9 visualisations, les 3 générateurs et les 4 SGBD. Voir la [stratégie de tests](04-strategie-de-tests.md#11-dashboard--du-sql-au-navigateur). |
| PR-54 | Closes [#291](https://github.com/superealabs/Genesis/issues/291) | Vanille / Nomena | PR-42 | M | Corpus d'approbation Spring MVC Maven et Gradle, avec et sans dashboard. Comparaison `85163ac0` / `9bee40cf` / état courant, et qualification des différences. |

### PR-55 · Fusionner `spring-mvc` dans `dev`

> `spring-mvc` → `dev` · **commit de fusion** · Vanille et Myah / Nomena · Taille L · Après PR-43 à PR-54

- **Avant d'ouvrir** : si `dev` a avancé depuis PR-42, refaire une synchronisation (PR-42b).
- **Description** : liste `Closes` de toutes les issues traitées en J3, liste des conflits résolus en PR-42, résultats de la campagne.
- **Tests exigés** : campagne de qualification de la [stratégie de tests](04-strategie-de-tests.md#7-quand-exécuter-quoi-), pour toutes les combinaisons Spring MVC et dashboard. Tests d'approbation hors MVC identiques à `dev`. Installation du plugin IntelliJ dans un profil vierge et parcours dashboard complet (L3).
- **Terminé quand** : la campagne d'après-fusion est verte sur `dev`. Supprimer alors `spring-mvc` et `feat/dashboard-backend`.

**J3 est terminé** quand PR-55 est fusionnée et vérifiée.

---

## J4 · Branche API, VS Code et chaîne SQL

Toutes les PR de J4 visent `integration/genesis-vsc_and_genesis-api`, sauf PR-67. Ordre : PR-60, PR-61, PR-64, PR-62, PR-63, puis la chaîne #270 → #271 → #273 → #272 → #274 → PR-65. Les synchronisations PR-66a et PR-66b s'intercalent dès que J1 puis J2 sont terminés. PR-66c vient après J3.

### PR-60 · Apporter la CI sur la branche API

> `ci/branche-api` → branche API · squash · Ny Antema / Nomena · Taille M · Après PR-05

- **À faire** : `git cherry-pick -x` des commits de PR-02 à PR-05. Ajouter les tâches `l0-sdk-web` (construction des trois paquets npm) et `l2-api` (`./gradlew :genesis-api:test`). `RestContractRegressionTest` est provisoirement marqué « échec connu » jusqu'à PR-64. Le rapport le montre, il ne disparaît pas.

### PR-61 · Rendre le VSIX reproductible (#307)

> `fix/307-vsix-reproductible` → branche API · squash · Ny Antema / Nomena · Taille M · Issue Refs #307 · Après PR-60

- **À faire** :
  - appliquer le correctif publié dans #307 : les six sources (`request.ts`, `RecentHandler.ts`, `RecentStorageService.ts`, `RepositoryHandler.ts`, `Repository.service.ts`, `recent.service.ts`) et le typage `MouseEvent` dans `GenesisDropdown.vue` ;
  - ajouter `resources/genesis-icon.png` ;
  - réparer les scripts npm racine (`build:vsc` appelle un script `build` absent, `build:web` vise un dossier absent) ;
  - copier le JAR de l'API dans `bin/` avec contrôle d'empreinte ;
  - épingler Node dans `.nvmrc` et `vsce` dans `devDependencies`.
- **Tests exigés** : en CI, depuis un checkout neuf, construire le JAR, les types partagés, le Core Vue, la webview et l'extension, puis `vsce package`. Inspecter le paquet avec `vsce ls` : JAR présent, aucun fichier parasite, aucune source map non voulue. Publier le VSIX comme artefact.

### PR-62 · Assainir l'extension VS Code

> `fix/n09-hygiene-vscode` → branche API · squash · Ny Antema / Vanille · Taille M · Issues Closes N-09, Refs #307 · Après PR-61

- **À faire** :
  - retirer les six fichiers parasites ;
  - manifeste : identifiant et nom définitifs, éditeur réel enregistré sur le Marketplace, version issue de la source unique (D-08), commandes renommées (`genesis.openHome`…), activation à la commande ou à l'ouverture de la vue au lieu de `onStartupFinished` ;
  - `Content-Security-Policy` avec *nonce* dans la webview ;
  - réactiver `scheduleShutdown()` et libérer `watchConfiguration()` dans `onDidDispose()` ;
  - corréler les requêtes IPC par `requestId`, avec un délai de 30 s et un échec explicite si l'API Git est indisponible.
- **Tests exigés** : ceux de PR-63 pour la corrélation, le délai et l'arrêt du JAR.

### PR-63 · Tests L3 de l'extension VS Code

> `test/palier-l3-vscode` → branche API · squash · Ny Antema / Vanille · Taille L · Après PR-62

- **À faire** : remplacer `extension.test.ts` (exemple Yeoman) par une suite `@vscode/test-cli` et `@vscode/test-electron`, exécutée sous `xvfb` en CI.
- **Tests exigés** :
  - activation de l'extension ;
  - routage des messages ;
  - appels au vrai JAR sur l'adresse de boucle locale ;
  - deux requêtes de même type avec réponses inversées, chacune reçue par le bon appelant ;
  - délai de 30 s dépassé, réponse tardive ignorée, API Git indisponible ;
  - installation du VSIX avec `code --install-extension` dans des dossiers `--user-data-dir` et `--extensions-dir` neufs, puis parcours JDBC PostgreSQL jusqu'à la génération ;
  - récents dédupliqués, limités à cinq et réinitialisables ;
  - arrêt du JAR quand le dernier client le libère.
- **Suite** : #307 est fermée par PR-67, quand ces tests sont verts dans `dev`.

### PR-64 · Rétablir le contrat REST (#305)

> `fix/305-contrat-rest` → branche API · squash · Vanille / Tokiniaina · Taille M · Issue Refs #305 · Après PR-60

- **À faire** : examiner un par un les 8 écarts préexistants (55 → 63). Chaque route ajoutée est approuvée ou retirée. Renommer `rest-contracts-before.json` en `rest-contracts.json`. Ajouter un test qui vérifie que le test détecte bien une suppression de route et un renommage de champ JSON.
- **Tests exigés** : `RestContractRegressionTest` vert à 63 routes et bloquant en CI.
- **Suite** : chaque PR de la chaîne SQL ajoute ses routes au contrat (63 → 67 → 69 → 75). #305 est fermée par PR-67.

### #270 à #274 · Chaîne SQL (PR existantes)

Toutes ces PR visent la branche API, sont fusionnées par **commit de fusion** et relèvent de Tokiniaina (relecture Vanille pour l'API, Nomena pour le Core). Avant chaque relecture, fusionner la branche API à jour dans la branche de la PR (règle 6.3).

| PR | Après | Taille | À corriger dans la PR | Tests exigés en plus de ceux de l'issue |
|---|---|---|---|---|
| [#270](https://github.com/superealabs/Genesis/pull/270) | PR-64 | L | Règles de dialecte dans `databases.json` (`scriptValidation`). Analyseur lexical unique dans le Core, partagé par IntelliJ, CLI et API : commentaires, littéraux, identifiants délimités, mots-clés. | Les 9 cas de la revue. Variantes MySQL, SQL Server et Oracle. Tests négatifs croisés (un script Oracle refusé en mode PostgreSQL, etc.). La décision du vérificateur est comparée à celle du vrai serveur L1 dans une base jetable. |
| [#271](https://github.com/superealabs/Genesis/pull/271) | #270, PR-66a | L | [#296](https://github.com/superealabs/Genesis/issues/296) : même verrou, même préparation temporaire et mêmes contrôles de collision que `GenerationExecutionService`. [#297](https://github.com/superealabs/Genesis/issues/297) : changement de source centralisé, connexions fermées, sélections et relations réinitialisées. [#298](https://github.com/superealabs/Genesis/issues/298) : vues non sélectionnées par défaut si non résolues, en s'appuyant sur PR-20. | Deux lancements concurrents. Publication interrompue. Script A → B → JDBC → script sans état mélangé. Contrat à 67 routes. |
| [#273](https://github.com/superealabs/Genesis/pull/273) | #271 | M | [#303](https://github.com/superealabs/Genesis/issues/303) : validation après `clean()`. [#304](https://github.com/superealabs/Genesis/issues/304) : délais de connexion et de lecture dans `LlmApiClient`, erreur métier stable, message public filtré. | Fournisseur simulé avec WireMock : SQL valide, « Sorry », bloc Markdown vide, refus, réponse lente, erreur 500. Aucun appel à un fournisseur réel en CI. Contrat à 69 routes. |
| [#272](https://github.com/superealabs/Genesis/pull/272) | #273 | M | [#301](https://github.com/superealabs/Genesis/issues/301) : filtre absent, vide, table inconnue et sélection précise distingués. [#302](https://github.com/superealabs/Genesis/issues/302) : configurations invalidées ou revalidées au changement de source. | Persistance puis rechargement. Colonne homonyme dont le type change. Contrat à 75 routes. |
| [#274](https://github.com/superealabs/Genesis/pull/274) | #272 | M | [#299](https://github.com/superealabs/Genesis/issues/299) : un `schema.sql` modifié n'est jamais écrasé, création exclusive des noms en mode ajout. [#300](https://github.com/superealabs/Genesis/issues/300) : sauvegarde unique dans le lot de structure de `/api/generator/launch`. | Deux générations successives. Deux ajouts rapprochés. Échec de génération. Absence du script en JDBC. Contenu du ZIP et du dossier publiés. |

### PR-65 · Valider le changement de modèle IA (`fix/model_llm`)

> `fix/model_llm` → branche API · commit de fusion · Tokiniaina / Vanille · Taille S · Après #274

- **À faire** : ouvrir la PR et vérifier le seul apport de `04a9a673` (`llm-api-config.json`).
- **Tests exigés** : aucune clé ni secret dans le fichier. Choix du modèle depuis le client. Simulation de succès et d'indisponibilité. Contrat inchangé.

### PR-66a, b, c · Synchroniser la branche API avec `dev`

> `sync/dev-vers-api-j1`, `-j2`, `-j3` → branche API · **commit de fusion** · Ny Antema et Vanille / Nomena · Taille M à L

- **Quand** : 66a après J1, 66b après J2, 66c après J3. Des synchronisations fréquentes donnent des conflits plus petits.
- **À faire** : résoudre `framework_frontend.yaml` entrée par entrée en préservant les options des trois SPA, puis les fichiers Core touchés par J1 à J3. Après 66b, le moteur de la branche API est remplacé par celui de `dev`.
- **Tests exigés** : L0 à L3 de la branche API, tests d'approbation, contrat REST.

### PR-67 · Fusionner la branche API dans `dev`

> branche API → `dev` · **commit de fusion** · Ny Antema, Vanille et Tokiniaina / Nomena · Taille L · Après J3, PR-66c, chaîne SQL, PR-65

- **À faire** : ajouter `genesis-api` au `settings.gradle.kts` de `dev` et vérifier qu'aucun fichier parasite ni ancien moteur ne revient.
- **Description** : `Closes` #296 à #305, #307, et #298 si non fermée.
- **Tests exigés** :
  - campagne de qualification complète ;
  - **parité des deux IDE** : même source (JDBC puis script), même sélection et mêmes options dans IntelliJ et VS Code. On compare les options exposées, le plan, la liste des fichiers et le comportement de l'application. Chaque différence est un écart de parité documenté (Q-02 pour le dashboard) ;
  - installation du VSIX et du plugin dans des profils vierges.
- **Terminé quand** : la campagne d'après-fusion est verte. Supprimer alors la branche API et les six branches de la chaîne SQL.

**J4 est terminé** quand PR-67 est fusionnée et vérifiée.

---

## J5 · Site vitrine

### PR-70 · Extraire le site vitrine et le Playground

> `feat/site-vitrine` → `dev` · squash · Tokiniaina / Nomena et Ny Antema · Taille L · Issue Closes N-10 · Après J4

- **À faire** :
  1. Partir d'une branche neuve issue de `dev`, puis `git restore --source=origin/feat/integration_site_vitrine -- genesis-sdk-web/genesis-web-site-vitrine/`. Contrôler avec `git status --short --untracked-files=all` : rien hors de ce dossier, pas de `tatus`, pas de configuration de déploiement privée.
  2. Dans `AdminService.java`, rétablir l'enregistrement des jetons de confirmation et de session (vers les lignes 133–134) et utiliser `dureeSession()` pour l'expiration de session (vers la ligne 183).
  3. Ajouter au workflow les tâches `site-nuxt` (construction avec le gestionnaire du fichier de verrouillage) et `siteback` (Maven).
- **Tests exigés** :
  - Siteback avec Spring Boot Test, une horloge contrôlée et un serveur SMTP local : connexion, mauvais code, code expiré, usage unique, session valide puis expirée, déconnexion, accès refusé ;
  - aucun code ni jeton dans les journaux ;
  - Nuxt avec Playwright : bascule français / anglais, Playground branché sur l'API de `dev`, chargement d'un script, changement d'un champ, téléchargement du ZIP ;
  - le ZIP décompressé passe L4 et L5 ;
  - deux sessions parallèles isolées ;
  - routes derrière Nginx dans Compose. **Aucun déploiement public** dans la PR.
- **Terminé quand** : fusionnée, ancienne branche archivée (`archive/site-vitrine-2026-12`) puis supprimée.

---

## J6 · Historique et refactorings

### A-6.1 · Archiver les branches historiques

> Nomena · Taille S

Poser les tags `archive/dev-apj-2026-01`, `archive/dev-frontend-merge-django-2025-10` et `archive/fix-dev-frontend-merge-python-2025-11`. Supprimer les branches après accord. Peut être fait dès J0 pour `dev-frontend-merge-django`, qui n'a aucun contenu propre.

### PR-80 · Reprendre les correctifs génériques des branches historiques

> `fix/reprise-historique-<sujet>` → `dev` · squash · Nomena / Tokiniaina · Taille S à M · Facultative

Une PR par correctif encore utile, réécrite sur `dev` avec son test. Si aucun n'est retenu, noter la décision et ses raisons dans A-6.1.

### PR-81 · Découper les composants IntelliJ du dashboard (#293)

> `refactor/293-composants-dashboard` → `dev` · squash · Myah / Nomena · Taille L · Issue Closes [#293](https://github.com/superealabs/Genesis/issues/293)

Séparer `DashboardVisualComponent`, `DataProvider` et `DataPanelTree`. Exécuter JDBC hors du thread d'interface. Tests : configurations et résultats figés avant extraction, requête lente, changement rapide de sélection, aucun résultat obsolète affiché.

### PR-82 · Finaliser l'abstraction des générateurs de dashboard et isoler jOOQ (#294)

> `refactor/294-generateurs-dashboard` → `dev` · squash · Myah / Vanille · Taille L · Issue Closes [#294](https://github.com/superealabs/Genesis/issues/294) · Après PR-81

Compléter `DashboardGenerator` et ses trois implémentations (Spring MVC, Spring REST, .NET REST), choisies par capacité. Déplacer jOOQ dans `genesis-intellij` seul. Tests : tests d'approbation identiques avant et après, graphe de dépendances de Core et de la CLI sans jOOQ, aperçu jOOQ fonctionnel dans le plugin empaqueté.

### PR-83 · Remplacer les affichages console de Core et des clients par SLF4J

> `chore/n19-slf4j-migration` → `dev` · squash · Tokiniaina / Nomena · Taille M · Issue Closes N-19 · Après PR-25, PR-55 et PR-67

- **Pourquoi** : terminer N-19 une fois `spring-mvc` et la branche API fusionnées. Le faire plus tôt créerait des conflits, en particulier dans `ProjectGenerator` (46 des 83 appels), déjà en conflit avec `spring-mvc`.
- **À faire** : remplacer chaque `System.out`, `System.err` et `printStackTrace` de diagnostic dans Core, IntelliJ et la CLI par un journal SLF4J au bon niveau, avec l'exception en dernier argument. Ne pas toucher aux affichages destinés à l'utilisateur de la CLI. Ramener le cliquet de PR-25 à 0 pour Core.
- **Tests exigés** : tests d'approbation identiques ; aucune valeur secrète dans les journaux d'un parcours L4 complet (contrôle `gitleaks` sur les journaux).
- **Terminé quand** : le cliquet de Core est à 0.

---

## J7 · Montées de version

Détail dans [06 · Montées de version](06-montees-de-version.md). Une PR par famille. Les valeurs par défaut ne changent que dans PR-95.

| PR | Contenu | Responsable / relecture | Taille |
|---|---|---|---|
| PR-90 | Java 25 proposé dans `languages.json` pour les projets générés compatibles | Nomena / Vanille | M |
| PR-91 | Spring Boot 3.5.x pour Spring REST et MVC | Vanille / Myah | M |
| PR-92 | Spring Boot 4.0.x puis 4.1.x | Vanille / Nomena | L |
| PR-93 | .NET 10 et EF Core 10 pour .NET REST et MVC | Myah / Vanille | L |
| PR-94a | Dépendances de `genesis-api` | Vanille / Ny Antema | M |
| PR-94b | Siteback (parent Spring Boot 3.3.6) | Tokiniaina / Vanille | M |
| PR-96 | Squelettes Angular et React : version supportée et lockfiles sans vulnérabilité connue (N-27) | Myah / Tokiniaina | L |
| PR-95 | Nouvelles valeurs par défaut, après réussite des PR précédentes sur les 4 SGBD | Nomena / Vanille | S |

---

## J8 · Livraison

Détail dans [07 · Livraison vers `main`](07-livraison-vers-main.md).

| PR | Contenu | Responsable / relecture |
|---|---|---|
| PR-100 | Version `1.1.0` en source unique (D-08), `CHANGELOG.md`, nouvelle réintégration de `main` si `main` a bougé depuis PR-07 | Nomena / Vanille |
| PR-101 | `dev → main`, commit de fusion | Nomena / un second relecteur |

# Annexe A · Traçabilité des issues, des PR et des constats

[Retour à la feuille de route](../../ROADMAP-STABILISATION.md)

Chaque issue ou PR ouverte au 20 décembre 2026, ainsi que chaque nouveau constat, est reliée à au moins une PR du [plan](../03-plan-des-pull-requests.md). La colonne « Fermée par » désigne la PR **dont la fusion ferme l'issue**. Quand une issue est traitée en plusieurs étapes, les autres PR la citent avec `Refs`.

---

## 1. Les 29 issues ouvertes (#279 à #307)

| Issue | Priorité | Sujet | Traitée dans | Fermée par | Jalon |
|---|---|---|---|---|---|
| [#279](https://github.com/superealabs/Genesis/issues/279) | P1 | Jointures sur FK composites | PR-18 (Core), PR-43 (dashboard) | PR-43 → PR-55 | J1, J3 |
| [#280](https://github.com/superealabs/Genesis/issues/280) | P1 | Noms SQL physiques | PR-17 (Core), PR-43 (dashboard) | PR-43 → PR-55 | J1, J3 |
| [#281](https://github.com/superealabs/Genesis/issues/281) | P1 | Choix mémorisé du chemin de jointure | PR-44 | PR-55 | J3 |
| [#282](https://github.com/superealabs/Genesis/issues/282) | P1 | Alias uniques des colonnes homonymes | PR-45 | PR-55 | J3 |
| [#283](https://github.com/superealabs/Genesis/issues/283) | P1 | Typage des filtres jOOQ / Spring | PR-46 | PR-55 | J3 |
| [#284](https://github.com/superealabs/Genesis/issues/284) | P1 | Comparaison automatique aperçu / projet généré | PR-53 | PR-55 | J3 |
| [#285](https://github.com/superealabs/Genesis/issues/285) | P2 | Erreur ou absence de données | PR-47 | PR-55 | J3 |
| [#286](https://github.com/superealabs/Genesis/issues/286) | P2 | Chargement à la demande et limites | PR-48 | PR-55 | J3 |
| [#287](https://github.com/superealabs/Genesis/issues/287) | P2 | Étape Dashboard réservée aux générateurs compatibles | PR-49 | PR-55 | J3 |
| [#288](https://github.com/superealabs/Genesis/issues/288) | P2 | Échappement HTML | PR-50 | PR-55 | J3 |
| [#289](https://github.com/superealabs/Genesis/issues/289) | P2 | Mot de passe administrateur universel | PR-14, PR-16, PR-52 | PR-52 → PR-55 | J1, J3 |
| [#290](https://github.com/superealabs/Genesis/issues/290) | P2 | Autorisations du dashboard | PR-51 | PR-55 | J3 |
| [#291](https://github.com/superealabs/Genesis/issues/291) | P2 | Compatibilité des templates après #277 | PR-30, PR-32, PR-42, PR-54 | PR-54 → PR-55 | J2, J3 |
| [#292](https://github.com/superealabs/Genesis/issues/292) | P2 | Découverte PostgreSQL multi-schémas | PR-19, vérifiée après PR-42 | Fermeture manuelle après PR-42 | J1, J3 |
| [#293](https://github.com/superealabs/Genesis/issues/293) | P3 | Découpage des composants IntelliJ | PR-81 | PR-81 | J6 |
| [#294](https://github.com/superealabs/Genesis/issues/294) | P3 | Abstraction des générateurs de dashboard, isolement de jOOQ | PR-82 | PR-82 | J6 |
| [#295](https://github.com/superealabs/Genesis/issues/295) | P1 | Huit conflits de #276 | A-3.1, PR-42 (la voie #276 est abandonnée) | Fermeture manuelle après PR-42 | J3 |
| [#296](https://github.com/superealabs/Genesis/issues/296) | P1 | Lancement SQL et contrôles de l'API | #271 | PR-67 | J4 |
| [#297](https://github.com/superealabs/Genesis/issues/297) | P1 | Réinitialisation de la source | #271 | PR-67 | J4 |
| [#298](https://github.com/superealabs/Genesis/issues/298) | P1 | Vues avec colonne `id` fictive | PR-20 (Core), #271 (API) | PR-67 | J1, J4 |
| [#299](https://github.com/superealabs/Genesis/issues/299) | P1 | Préservation de `schema.sql` | #274 | PR-67 | J4 |
| [#300](https://github.com/superealabs/Genesis/issues/300) | P1 | Script SQL dans la publication VS Code | #274 | PR-67 | J4 |
| [#301](https://github.com/superealabs/Genesis/issues/301) | P2 | Filtre de tables des formulaires | #272 | PR-67 | J4 |
| [#302](https://github.com/superealabs/Genesis/issues/302) | P2 | Configurations de formulaire au changement de schéma | #272 | PR-67 | J4 |
| [#303](https://github.com/superealabs/Genesis/issues/303) | P2 | Réponses IA inutilisables | #273 | PR-67 | J4 |
| [#304](https://github.com/superealabs/Genesis/issues/304) | P2 | Délais et erreurs du fournisseur IA | #273 | PR-67 | J4 |
| [#305](https://github.com/superealabs/Genesis/issues/305) | P2 | Contrat REST | PR-64, puis #271, #273, #272 | PR-67 | J4 |
| [#306](https://github.com/superealabs/Genesis/issues/306) | P1 | Moteur optimisé | PR-30, PR-31, PR-42, PR-66b | Fermeture manuelle après PR-42 et PR-66b | J2 à J4 |
| [#307](https://github.com/superealabs/Genesis/issues/307) | — (à classer P1) | VSIX reproductible | PR-61, PR-62, PR-63 | PR-67 | J4 |

La notation « PR-43 → PR-55 » signifie que l'issue est corrigée dans `spring-mvc` par PR-43, puis fermée automatiquement quand PR-55 l'apporte dans `dev`. Pour cela, PR-55 porte `Closes #279`.

## 2. Les 7 PR ouvertes

| PR | Branche | Décision | Étape du plan |
|---|---|---|---|
| [#270](https://github.com/superealabs/Genesis/pull/270) | `feat/add_script_analyser` | Corriger les 9 cas et refondre l'analyse, puis fusionner | J4, chaîne SQL |
| [#271](https://github.com/superealabs/Genesis/pull/271) | `feat/api_script_mode` | Corriger #296, #297, #298, puis fusionner | J4 |
| [#273](https://github.com/superealabs/Genesis/pull/273) | `feat/api_scriptIA_generation` | Corriger #303, #304, puis fusionner | J4 |
| [#272](https://github.com/superealabs/Genesis/pull/272) | `feat/api_forms_config` | Corriger #301, #302, puis fusionner | J4 |
| [#274](https://github.com/superealabs/Genesis/pull/274) | `feat/save_sql_script_in_project` | Corriger #299, #300, puis fusionner | J4 |
| [#276](https://github.com/superealabs/Genesis/pull/276) | `feat/dashboard-spring` | **Fermer** (doublon de `spring-mvc`) | A-3.1 |
| [#308](https://github.com/superealabs/Genesis/pull/308) | `fix/multi-foreign-key-same-table-support` | Mettre à jour après PR-17 et PR-18, ajouter les tests, fusionner | PR-22 |

Les PR déjà fusionnées qui servent de référence ([#193](https://github.com/superealabs/Genesis/pull/193) Git, [#232](https://github.com/superealabs/Genesis/pull/232) Docker, [#258](https://github.com/superealabs/Genesis/pull/258) formulaires, [#262](https://github.com/superealabs/Genesis/pull/262)–[#264](https://github.com/superealabs/Genesis/pull/264) scripts, [#277](https://github.com/superealabs/Genesis/pull/277) dashboard Spring, [#309](https://github.com/superealabs/Genesis/pull/309) `.env`, [#311](https://github.com/superealabs/Genesis/pull/311) Bibliothèque) sont protégées par les parcours de la [stratégie de tests](../04-strategie-de-tests.md#10-parcours-métier-à-rejouer).

## 3. Issues à ouvrir

Constats vérifiés pendant la préparation de cette V3, qui n'ont pas encore d'issue. À ouvrir pendant J0 (R-9), avec le modèle d'anomalie de l'annexe D.

| N° | Titre proposé | Constat | PR | Jalon |
|---|---|---|---|---|
| N-01 | Ne plus enregistrer le mot de passe JDBC dans `genesis-context.json` | Mot de passe en clair dans `database.credentials.pwd` (essai du 18 décembre) | PR-14 | J1 |
| N-02 | Générer un backend seul sans port frontend | `Integer.parseInt(null)` dans `FrontendGenerationModel.java:27`, 328 fichiers partiels laissés | PR-15 | J1 |
| N-03 | Retrouver les 46 relations de Bibliothèque | 41 relations détectées pour 46 contraintes : 4 omissions de noms physiques et l'auto-référence de `categorie` | PR-17 | J1 |
| N-04 | Supprimer les directives `{{#unless` résiduelles d'OpenAPI | 20 contrôleurs, 41 occurrences dans la réponse OpenAPI | PR-32 | J2 |
| N-05 | Rendre uniques les identifiants des générateurs | Django API et Django MVT en `id=7`, constante `Django_mvt` à 6 comme Spring MVC | PR-21 | J1 |
| N-06 | Rétablir le lanceur `gradlew` | Seul `gradlew.bat` est présent sur `dev` : le `.gitignore` global de Nomena ignore `gradlew` | PR-02 | J0 |
| N-07 | Mettre en place la CI de bout en bout | Aucun workflow GitHub Actions | PR-03 et suivantes (issue parapluie) | J0 à J8 |
| N-08 | Décliner Bibliothèque sur MySQL, SQL Server et Oracle | Seul PostgreSQL existe | PR-10 à PR-13 | J1 |
| N-09 | Assainir l'extension VS Code | Manifeste de prototype, CSP absente, `scheduleShutdown()` commenté, `watchConfiguration()` non libéré, 6 fichiers parasites | PR-62 | J4 |
| N-10 | Rétablir la 2FA et la durée de session de Siteback | Jetons non enregistrés (`AdminService.java` l. 133–134), session de 10 min (l. 183) | PR-70 | J5 |
| N-11 | Configurer le dashboard depuis VS Code | Aucune fonction dashboard dans `genesis-api` ni `genesis-sdk-web` | Milestone 1.2 (Q-02) | après J8 |
| N-12 | Unifier le numéro de version des livrables | `0.0.1`, `1.0.1`, `1.0.3`, `1.0.0`, `0.0.1` selon le livrable | PR-100 | J8 |
| N-13 | Rendre les tests indépendants de la date du jour | `v_retards` dépend de `CURRENT_DATE` (1 005 puis 1 617 lignes) | PR-10, PR-23 | J1 |
| N-14 | Mettre à jour le plugin Gradle IntelliJ pour les tests d'interface | Version 2.16.0, tâche `testUi` disponible à partir de 2.20.0 | PR-40b | J3 |
| N-15 | Générer un CRUD compilable pour les clés primaires composées (REST) | Échec de compilation sur `ouvrage_auteur`, `indexation`, `participation` | PR-18b | J1 |
| N-16 | Porter le dashboard REST, .NET et SPA dans `spring-mvc` | Présent uniquement dans `feat/dashboard-backend` (`7d5d3194`, `ce84d780`) | PR-41 | J3 |
| N-17 | Borner la réinterprétation des substitutions du moteur | `GenesisTemplateEngine` réinterprète les valeurs substituées sans limite de profondeur : une valeur qui se référence elle-même bloque le rendu. Faille à corriger selon l'option choisie par Nomena | PR-33 | J2 |
| N-18 | Rendre portables `MergeTest` et `PostGenerationTest` | Ils lisent un projet généré dans `/home/itu-chan-alex/…` et échouent ailleurs (vérifié le 20 décembre, 4 échecs). Aucune assertion | PR-04 (tag `local`), PR-24 | J1 |
| N-19 | Journaliser avec SLF4J (décision D-10) | Aucun outil de journalisation : 83 `System.out`, `System.err` ou `printStackTrace` dans `genesis-core/src/main` (13 fichiers, dont 46 dans `ProjectGenerator`), 126 dans IntelliJ et la CLI | PR-25 (interface et cliquet), PR-83 (migration) | J1, J6 |
| N-20 | Remplacer les `throws Exception` par des exceptions précises | 225 `throws Exception`, 33 `catch (Exception`, une seule exception propre (`InvalipRelationParameter`) | Milestone 1.2, par module | après J8 |
| N-21 | Sortir l'interface graphique de Core | `FolderSelectorCombo` (Swing) et `FrontendLayout` (`java.awt`) dans `genesis-core`, dépendance FlatLaf | Milestone 1.2 | après J8 |
| N-22 | Découper les trois classes de plus de 800 lignes | `FrameworkMetadataProvider` (1 089), `ProjectGenerator` (1 074), `Database` (801). Découpage sous tests d'approbation (PR-30) | Milestone 1.2, compléments de #293 et #294 | après J8 |
| N-23 | Corriger les noms de classes mal orthographiés | `FontendGenerator`, `InvalipRelationParameter`. Renommer en gardant l'ancien nom déprécié pendant une version | Milestone 1.2 | après J8 |
| N-24 | Construire Core et le plugin IntelliJ dans la même exécution Gradle | `./gradlew build` échoue : `checkKotlinGradlePluginConfigurationErrors` ne peut pas être créé. Plugin Kotlin 1.9.24 appliqué à tous les modules, incompatible avec Gradle 9.5.1, alors que le dépôt ne contient aucun fichier Kotlin (vérifié le 21 décembre). Correctif : #321, intégrée à PR-03 (#319) | PR-08 | J0 |
| N-25 | Générer sans configuration Git ni Docker | `ProjectGenerator.initGit` lève une `NullPointerException` si le contexte n'a pas de `GitConfiguration`, après avoir écrit les fichiers (photographie R-7) | PR-15 | J1 |
| N-26 | Empêcher les tests d'écrire hors d'un dossier temporaire | `GenesisCoreTest` génère dans `E:/stage/dotnet mvc/hotfix` : sur macOS et Linux, ce chemin Windows crée un dossier `genesis-core/E:/` dans la copie de travail, qu'un `git add .` embarquerait (vérifié le 21 décembre) | PR-04 (tag `local`), puis remplacement par `genesis-e2e` (PR-23, PR-30) | J1 |
| N-27 | Résorber les alertes Dependabot ouvertes | Au moins 100 alertes ouvertes le 21 décembre : 71 sur le `package-lock.json` du squelette Angular (Angular CLI 17), 25 sur les dépendances Gradle du dépôt (Jackson, Log4j, jsoup, Undertow, plugin Kotlin), 4 sur le squelette React. Les mises à jour de sécurité automatiques échouent et laissent des exécutions rouges dans Actions : `dependency_not_found` côté Gradle (dépendances transitives), `security_update_not_possible` côté Angular (`glob` 14 exige un Angular plus récent) | PR-08 (plugin Kotlin), PR-09, PR-96 | J0, J7 |
| N-29 | Ne laisser aucun projet incomplet après un échec ou une annulation | `ProjectGenerator` écrit directement dans la destination, le code avant la configuration : une erreur laisse un projet impossible à démarrer. `SpecificConfigurationWizardStep` propose de l'ouvrir même après un échec, car `Task.Modal` ne transmet pas l'exception, et rien ne vérifie l'annulation (constaté le 26 décembre en testant #323) | PR-15b | J1 |
| N-32 | Rétablir l'installation et la compilation des frontends React et Angular | La montée groupée #313 laisse des versions incompatibles : `npm install` échoue (`ERESOLVE`) sur les deux squelettes. La fusion `dd430797` a laissé une erreur de syntaxe dans `GenericFormBuilder.tsx`. Les services React des vues appellent `create`, `update` et `remove` sans les importer, et `iso8601-duration` n'est pas déclaré (vérifié le 27 décembre en générant Bibliothèque) | PR-07b | J0 |
| N-33 | Générer un frontend Angular compilable quand une table se référence elle-même | Sur `categorie`, les composants liste et formulaire importent deux fois `Categorie` et `CategorieService`, et déclarent deux fois le même champ : 20 erreurs. Sans cette table, le projet compile (vérifié le 27 décembre) | PR-26 | J1 |
| N-34 | Générer un frontend Vue installable et compilable | `npm install` échoue : `@vitest/eslint-plugin` 1.6 exige TypeScript 6. Ensuite, chaque `FormDTO` est tronqué par un `{{else}}` en trop (fusion `dd430797`), `GenesisInput.vue` contient `<style scoped>=</style>`, `vue-codemirror` et les paquets `@codemirror` manquent, et les cartes et lignes utilisent les fonctions de fichier sans les importer (vérifié le 27 décembre) | PR-26 | J1 |
| N-35 | Donner une couleur secondaire valide par défaut au frontend | `FrontendLayout` initialise `secondaryColor` avec `Color.toString()`, soit `java.awt.Color[r=83,g=124,b=194]`. Le thème React lève une erreur et la page reste blanche. L'assistant IntelliJ n'est pas touché, car il renseigne toujours la couleur (vérifié le 27 décembre) | PR-26 | J1 |

## 4. Branches sans PR

| Branche | Étape |
|---|---|
| `fix/model_llm` | PR-65 (à ouvrir) |
| `feat/integration_site_vitrine` | PR-70 (branche neuve, extraction du dossier) |
| `feat/optim-engine` | PR-31 |
| `feat/dashboard-backend` | PR-41 |
| `dev-apj-project`, `dev-frontend-merge-django`, `fix-dev-frontend-merge-python` | A-6.1, PR-80 |

## 5. Ne rien laisser filer (décision D-09)

Ce registre est la liste complète des problèmes connus. Tout nouveau constat, par un humain ou un agent, suit le même chemin :

1. **Vérifier** le constat (commande, fichier, ligne, résultat obtenu).
2. **L'inscrire** dans la section 3 avec le numéro `N-xx` suivant, ou dans la section 1 s'il complète une issue existante.
3. **Ouvrir l'issue GitHub** avec le modèle de l'annexe D, et l'affecter à un milestone : un jalon J0 à J8, ou `1.2` si le correctif attendra la livraison.
4. **Le relier à une PR** du plan, existante ou nouvelle.

Un problème remarqué pendant une autre PR ne se corrige pas en passant : il est inscrit ici, puis traité dans sa propre PR. Avant J8, chaque N-xx est soit fermée, soit dans le milestone `1.2` avec une justification.

### Actions hors dépôt

| Action | Responsable | Quand |
|---|---|---|
| Construire l'image Oracle 19c ARM64 sur le Mac et charger Bibliothèque ([CI, section 1.1](../05-integration-continue.md#11-oracle-19c-sur-le-mac-de-nomena)) | Nomena | Avec PR-13, en J1 |
| ~~Faire confirmer la disponibilité de chaque stagiaire (R-0)~~ Fait le 20 décembre 2026 : 1 à 2 h par jour, bénévolement | Nomena | J0 |
| Appliquer les rôles de la décision Q-03 (R-8) | Nomena | J0 |

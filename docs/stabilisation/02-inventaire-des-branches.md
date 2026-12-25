# 02 · Inventaire des branches

[Retour à la feuille de route](../ROADMAP-STABILISATION.md)

Relevé du **20 décembre 2026** avec `git fetch --prune`, `git rev-list` et `git merge-tree` sur les têtes distantes. Les chiffres « en avance » et « en retard » comptent les commits, fusions comprises. Les « fichiers en conflit » sont ceux d'une fusion simulée avec `dev`, sauf mention contraire. **Recalcule toujours ces valeurs le jour de la PR** avec les commandes de la [section 6.1 des règles](01-regles-de-contribution.md#61-avant-toute-pr-de-synchronisation-ou-de-fusion--mesurer).

---

## 1. Vue d'ensemble

| # | Branche | SHA | Responsable | Décision | Jalon | PR du plan |
|---:|---|---|---|---|---|---|
| 1 | `main` | `9ec7fc99` | Nomena | Réintégrer dans `dev`, puis ne recevoir que `dev` | J0, J8 | PR-07, PR-101 |
| 2 | `dev` | `54ac8a9f` | Nomena | Branche cible de tout le travail | — | — |
| 3 | `fix/multi-foreign-key-same-table-support` | `0fa6ec2c` | Myah | Fusionner dans `dev` via [#308](https://github.com/superealabs/Genesis/pull/308) | J1 | PR-22 |
| 4 | `feat/optim-engine` | `41b550c4` | Nomena | Retravailler, puis fusionner dans `dev` | J2 | PR-31 |
| 5 | `spring-mvc` | `9bee40cf` | Vanille | Branche d'intégration MVC et dashboard, puis fusion dans `dev` | J3 | PR-40 à PR-55 |
| 6 | `feat/dashboard-spring` | `29310678` | Vanille | **Fermer [#276](https://github.com/superealabs/Genesis/pull/276) et supprimer** (doublon prouvé) | J3 | A-3.1 |
| 7 | `feat/dashboard-backend` | `6a581077` | Myah | Porter tout son contenu dans `spring-mvc`, puis supprimer | J3 | PR-41 |
| 8 | `integration/genesis-vsc_and_genesis-api` | `e73fb148` | Ny Antema, Vanille | Branche d'intégration API et VS Code, puis fusion dans `dev` | J4 | PR-60 à PR-67 |
| 9 | `feat/add_script_analyser` | `cb2d0ebf` | Tokiniaina | Corriger puis fusionner [#270](https://github.com/superealabs/Genesis/pull/270) | J4 | #270 |
| 10 | `feat/api_script_mode` | `b3c47221` | Tokiniaina | Corriger puis fusionner [#271](https://github.com/superealabs/Genesis/pull/271) | J4 | #271 |
| 11 | `feat/api_scriptIA_generation` | `04f6b372` | Tokiniaina | Corriger puis fusionner [#273](https://github.com/superealabs/Genesis/pull/273) | J4 | #273 |
| 12 | `feat/api_forms_config` | `a9a16af4` | Tokiniaina | Corriger puis fusionner [#272](https://github.com/superealabs/Genesis/pull/272) | J4 | #272 |
| 13 | `feat/save_sql_script_in_project` | `54c6eedc` | Tokiniaina | Corriger puis fusionner [#274](https://github.com/superealabs/Genesis/pull/274) | J4 | #274 |
| 14 | `fix/model_llm` | `04a9a673` | Tokiniaina | Ouvrir une PR, la valider, la fusionner | J4 | PR-65 |
| 15 | `feat/integration_site_vitrine` | `169c89d4` | Tokiniaina | **Ne pas fusionner.** Extraire le seul dossier du site dans une PR neuve | J5 | PR-70 |
| 16 | `dev-apj-project` | `8d2868ea` | Nomena (arbitre) | Archiver par tag, reprendre un éventuel correctif générique | J6 | A-6.1, PR-80 |
| 17 | `dev-frontend-merge-django` | `8c2a2532` | Nomena (arbitre) | Archiver par tag puis supprimer | J6 | A-6.1 |
| 18 | `fix-dev-frontend-merge-python` | `d08e3437` | Nomena (arbitre) | Archiver par tag, vérifier sur `dev` les 3 correctifs Python | J6 | A-6.1, PR-80 |

**Après J8, il ne reste que `main` et `dev`.** Toute autre branche aura été fusionnée puis supprimée, ou archivée sous un tag `archive/…`.

---

## 2. Fiches détaillées

Chaque fiche répond à quatre questions : que contient la branche, que doit-elle contenir au moment de sa fusion, qu'en retire-t-on, et comment sait-on que c'est terminé.

### 2.1. `main` · `9ec7fc99`

- **Contient** : l'ancienne version stable et 53 commits absents de `dev` (36 hors fusions), surtout les montées de dépendances Dependabot des squelettes Angular et React (#275, #278…). Dependabot vise désormais `dev`, mais ces PR avaient été fusionnées dans `main`.
- **En retard** : 92 commits de `dev`.
- **Conflits simulés avec `dev`** : 2 fichiers, `FrameworkFrontendMetadataProvider.java` et `angular-skeletoon/package.json`.
- **Décision** : PR-07 réintègre `main` dans `dev` dès J0, par commit de fusion. Ensuite, `main` ne reçoit plus que la PR `dev → main` (PR-101). À J8, `main` doit être un ancêtre de `dev` (`git merge-base --is-ancestor origin/main origin/dev` répond 0).
- **Pourquoi dès J0** : plus l'écart attend, plus il grossit. Les montées de dépendances de `main` touchent les squelettes générés : il faut qu'elles soient testées avec le reste.

### 2.2. `dev` · `54ac8a9f`

- **Contient** : Git (#193), Docker (#232, #257), formulaires `uiType` (#258), mode script dans Core et IntelliJ (#262–#264), `.env` (#309), Bibliothèque PostgreSQL (#311), V2 de la roadmap.
- **Ce qui manque pour servir de base saine** : lanceur `gradlew` (PR-02), CI (PR-03), protections (J0), variante `cles-composees` de Bibliothèque (PR-06, le fichier est prêt localement mais pas encore committé).
- **À protéger** : tous les parcours listés dans la [stratégie de tests](04-strategie-de-tests.md#10-parcours-métier-à-rejouer), notamment Git, Docker, `.env` et formulaires, qui n'ont aujourd'hui aucun test automatisé de bout en bout.

### 2.3. `fix/multi-foreign-key-same-table-support` · `0fa6ec2c` · PR #308

- **Contient** : 1 commit, 10 fichiers. Suppression de la déduplication de `getFieldsFKList`, nouvelles méta-données `fkTypesNonParent`, `cleanFkVariableName`, `computeDisplayField`, adaptation des templates Angular, Vue et React. Plus deux retouches sans lien apparent : `docker-configuration.yaml` et `GitConfigurationForm.form`.
- **Retard / conflits** : 10 commits de retard sur `dev`, 0 conflit simulé. Mais elle modifie `TableMetadata.java`, `ProjectGenerationContext.java` et `FrameworkMetadataProvider.java`, que PR-17 et PR-18 modifient aussi.
- **Doit contenir à la fusion** : le correctif multi-FK, ses tests unitaires (aujourd'hui absents) et un test de bout en bout sur la table `transfert` (deux FK vers `bibliotheque`). Les deux retouches annexes sont retirées, ou justifiées dans la description, ou déplacées dans une PR distincte.
- **Ordre** : après PR-17 et PR-18. Myah fusionne `dev` dans sa branche, résout, puis demande la relecture.
- **Terminé quand** : PR-22 fusionnée et branche supprimée.

### 2.4. `feat/optim-engine` · `41b550c4`

- **Contient** : 7 commits, 24 fichiers. Moteur adaptatif (≈ 3,1× sur le lot mesuré), `GenesisTemplateEngineAdaptiveTest`, harnais `benchmarks/template-engine/`, `.gitignore`.
- **Défaut connu** : `stripLeading()` supprime l'indentation initiale dans `{{#each}}`. Le Python généré devient invalide et 80 fichiers sur 250 changent face à `spring-mvc`. L'appel vient de `dev`, qui a donc le même défaut.
- **Doit contenir à la fusion** : le « moteur combiné » décrit dans [#306](https://github.com/superealabs/Genesis/issues/306). Il réunit les optimisations, les deux tests de conditions imbriquées de `a7a65085` et la suppression d'**un seul** saut de ligne initial (LF ou CRLF) issue de #277. Rien d'autre que le moteur, ses tests et le harnais de mesure facultatif.
- **Terminé quand** : PR-31 fusionnée, puis propagée à `spring-mvc` (PR-42) et à la branche API (PR-66) avec des tests verts. #306 est alors fermée.

### 2.5. `spring-mvc` · `9bee40cf`

- **Contient** : 134 commits d'avance (117 hors fusions) et 92 de retard sur `dev`. Spring Boot MVC + Thymeleaf (Maven et Gradle), sécurité par session, dashboard commun, écrans IntelliJ du dashboard, génération du dashboard **Spring MVC uniquement**, 9 classes de test dashboard, `docs/documentation-spring-mvc.md`.
- **Conflits simulés avec `dev`** : 10 fichiers.

  | Fichier | Comportement à préserver des deux côtés |
  |---|---|
  | `ProjectGenerationContext.java` | Mode script, `.env`, construction du dashboard |
  | `FrameworkMetadataProvider.java` | Noms SQL, relations, plusieurs FK vers une même table |
  | `ProjectGenerator.java` | Ordre de génération, `.env`, publication, dashboard |
  | `ColumnMetadata.java`, `StringUtils.java` | Type physique, alias, noms de champs stables |
  | `framework-securities.yaml`, `frameworks-mvc.yaml`, `projects.yaml` | Variantes Maven et Gradle, secrets externalisés, formulaires |
  | `GenesisWizardDialog.java`, `GenesisModuleType.java` | Ordre des écrans, reprise d'un projet, options Git, Docker et dashboard |

- **Ce qui lui manque** : le dashboard Spring REST, ASP.NET Core REST et SPA (voir 2.7). Les correctifs #279–#291. La CI.
- **À retirer** : toute modification involontaire du wrapper Gradle des projets générés (`data_genesis/gradle/…`). Le diff avec `feat/dashboard-backend` montre des suppressions de `gradlew` et `gradlew.bat` à examiner.
- **Terminé quand** : PR-55 (`spring-mvc → dev`) fusionnée. La branche est alors supprimée.

### 2.6. `feat/dashboard-spring` · `29310678` · PR #276

- **Contient** : rien de propre. Elle est ancêtre de `spring-mvc` (`git merge-base --is-ancestor` répond 0) et son arbre est identique à celui de `spring-mvc` (`git diff --stat` vide). Son contenu est entré dans `spring-mvc` par [#277](https://github.com/superealabs/Genesis/pull/277).
- **#276** vise `feat/optim-engine` et présente 8 conflits ([#295](https://github.com/superealabs/Genesis/issues/295)). Cette voie est abandonnée : le moteur arrive dans `dev` par PR-31, puis dans `spring-mvc` par PR-42.
- **Action A-3.1** : refaire les deux vérifications ci-dessus le jour même. Fermer #276 avec un commentaire qui cite ces deux résultats et renvoie vers PR-42 et PR-55. Supprimer la branche. #295 est fermée à la fusion de PR-42, avec un lien vers la résolution réelle des conflits.

### 2.7. `feat/dashboard-backend` · `6a581077`

- **Contient** : 123 commits d'avance (110 hors fusions). **Contrairement à ce qu'indique le bilan des stagiaires, ce n'est pas un simple sous-ensemble de `spring-mvc` plus deux commits.** Le diff d'arbre `spring-mvc → feat/dashboard-backend` touche **80 fichiers (+4 841 / −1 653 lignes)** dans `genesis-core` et `genesis-intellij`. On y trouve :
  - la génération du dashboard **Spring REST** (`SpringApiDashboardMetadataProvider`, `SpringApiDashboardQueryRenderer`) et **ASP.NET Core REST** (`DotNetApiDashboardMetadataProvider`), appelée depuis `ProjectGenerator` ;
  - la partie **SPA** (`DashboardFrontendMetadataProvider`, `dashboard-visualizations.ts`, 848 lignes de plus dans `framework_frontend.yaml`, 358 dans `frameworks.yaml`) ;
  - les tests `DashboardQueryBuilderTest` (version complète), `SpringApiDashboardMetadataProviderTest`, `SpringApiDashboardQueryRendererTest` et `DotNetApiDashboardMetadataProviderTest` ;
  - des évolutions IntelliJ (`GridCanvas`, `DashboardVisualComponent`, `DataProvider`, `TableRenderer`, `ScatterPlotRenderer`, `JooqDashboardQueryRenderer`…).
- **Par empreinte de patch** (`git cherry`), seuls deux commits sont absents de `spring-mvc`. Le bilan les présente comme des ajouts de tests et d'optimisations, mais leur portée est bien plus large. `7d5d3194` (« fix: restore TableRenderer.java and clean commit history », 6 novembre) **introduit à lui seul** les générateurs de dashboard REST, .NET et SPA : `git log --diff-filter=A` le désigne comme le commit de création de `SpringApiDashboardMetadataProvider.java`. `ce84d780` (« fix: optimisation », 9 novembre) complète les tests et le rendu IntelliJ. Ces fichiers n'ont jamais existé dans l'historique de `spring-mvc`. Un titre de commit ne suffit donc pas pour juger de ce qu'il contient.
- **Conflits simulés avec `spring-mvc`** : 3 fichiers (`style.css`, `TableRenderer.java`, `DashboardVisualComponent.java`).
- **Décision** : le dashboard REST/.NET fait partie de 1.1.0 (D-01). PR-41 porte **tout** le diff utile dans `spring-mvc`. Si la PR dépasse ce qui se relit raisonnablement, on la découpe en PR-41a (cœur commun, tests et IntelliJ) et PR-41b (générateurs REST, .NET et SPA).
- **Terminé quand** : le diff d'arbre `spring-mvc → feat/dashboard-backend` ne montre plus que des différences volontaires, listées dans PR-41. La branche est alors supprimée.

### 2.8. `integration/genesis-vsc_and_genesis-api` · `e73fb148` (« branche API »)

- **Contient** : 332 commits d'avance (307 hors fusions), 11 de retard sur `dev`. `genesis-api` (contrôleurs, DTO, services, planification multi-profil, lots, collisions, 14 classes de test et `rest-contracts-before.json`), `genesis-sdk-web` (`genesis-web-types-shared`, `genesis-web-core`, `genesis-vsc`), des adaptations du Core, et quatre tests Core absents de `dev` (`PostgreSQLSchemaTest`, `FrontendJwtGenerationTest`, `FrontendListDefaultsTest`, `FrontendPortGenerationTest`).
- **Conflit simulé avec `dev`** : 1 fichier, `framework_frontend.yaml`.
- **Défauts vérifiés le 20 décembre** :
  - les six sources de [#307](https://github.com/superealabs/Genesis/issues/307) sont absentes (`request.ts`, `RecentHandler.ts`, `RecentStorageService.ts`, `RepositoryHandler.ts`, `Repository.service.ts`, `recent.service.ts`), ainsi que l'icône et la copie du JAR ;
  - fichiers parasites suivis par Git : `hs_err_pid29920.log`, `hs_err_pid7192.log`, `replay_pid29920.log`, `replay_pid7192.log`, `tatus`, `genesis-sdk-web/genesis-vsc/src/text.txt` ;
  - manifeste d'extension en état de prototype (`name: "Genesis"`, `version: "0.0.1"`, `publisher: "GenesisDevelopper"`, commande `genesis.helloWorld`, activation `onStartupFinished`) ;
  - `RestContractRegressionTest` rouge (55 routes attendues, 63 observées) ;
  - `genesis-api` absent du `settings.gradle.kts` de `dev`. Il faudra l'y ajouter à la fusion.
- **Aucune fonction dashboard** dans `genesis-api` ni dans `genesis-sdk-web` (0 fichier). Voir la décision Q-02.
- **Terminé quand** : PR-67 fusionnée, la CI construit et installe le VSIX depuis un checkout neuf. La branche est alors supprimée.

### 2.9 à 2.14. La chaîne SQL de Tokiniaina (#270, #271, #273, #272, #274, `fix/model_llm`)

Les six branches partent du même point de la branche API, qui a depuis avancé de 16 commits. Chacune ajoute **un** commit à la précédente.

| Branche | PR | Apport propre | Défauts à corriger dans la PR | Routes REST après fusion |
|---|---|---|---|---:|
| `feat/add_script_analyser` | #270 | `ScriptDatabaseChecker`, `databases.json`, écrans IntelliJ | Les 9 cas PostgreSQL de la revue. Règles déplacées dans `databases.json` (`scriptValidation`), analyseur lexical unique dans le Core. | 63 |
| `feat/api_script_mode` | #271 | `ScriptModeController`, `ScriptModeService` (4 routes) | [#296](https://github.com/superealabs/Genesis/issues/296), [#297](https://github.com/superealabs/Genesis/issues/297), partie API de [#298](https://github.com/superealabs/Genesis/issues/298) | 67 |
| `feat/api_scriptIA_generation` | #273 | `ScriptAiController`, `ScriptAiService` (2 routes) | [#303](https://github.com/superealabs/Genesis/issues/303), [#304](https://github.com/superealabs/Genesis/issues/304) | 69 |
| `feat/api_forms_config` | #272 | `FormConfigController`, `FormConfigService` (6 routes) | [#301](https://github.com/superealabs/Genesis/issues/301), [#302](https://github.com/superealabs/Genesis/issues/302) | 75 |
| `feat/save_sql_script_in_project` | #274 | Sauvegarde de `schema.sql` dans le projet | [#299](https://github.com/superealabs/Genesis/issues/299), [#300](https://github.com/superealabs/Genesis/issues/300) | 75 |
| `fix/model_llm` | PR-65 (à ouvrir) | `llm-api-config.json` (+25/−27) | Aucun secret, test avec fournisseur simulé | 75 |

Chaque PR met à jour le fichier de contrat REST avec ses propres routes. Ainsi, `RestContractRegressionTest` reste vert à chaque étape (voir PR-64).

**Terminé quand** : les six apports sont dans la branche API, les branches sont supprimées, et le contrat compte 75 routes.

### 2.15. `feat/integration_site_vitrine` · `169c89d4`

- **Contient** : 33 commits d'avance sur la branche API (24 hors fusions) et 6 de retard. Depuis son point de départ sur la branche API, le diff ne touche que `genesis-sdk-web/genesis-web-site-vitrine/` (321 fichiers : Nuxt 4, Siteback Spring Boot avec 2FA, Playground, Docker Compose, Nginx, configuration Render), plus `tatus` et `.gitignore`.
- **Pourquoi ne pas la fusionner** : elle embarque une copie ancienne de la branche API. La fusionner après J4 ramènerait un historique concurrent et le fichier `tatus`.
- **Défaut bloquant** : dans `Siteback/…/AdminService.java`, l'enregistrement des jetons de confirmation et de session est commenté (vers les lignes 133–134). La durée de session utilise `dureeCode()` (10 min) au lieu de `dureeSession()` (8 h), vers la ligne 183.
- **Décision** : PR-70 part d'une branche neuve issue de `dev` après J4 et ne restaure que le dossier du site. Voir le [plan des PR](03-plan-des-pull-requests.md#pr-70--extraire-le-site-vitrine-et-le-playground).
- **Terminé quand** : PR-70 fusionnée, ancienne branche archivée par tag `archive/site-vitrine-2026-12`, puis supprimée.

### 2.16. `dev-apj-project` · `8d2868ea` (janvier 2026, `zazart`)

- **Contient** : 55 commits propres sur un générateur spécifique APJ (`ApjWizardDialog`, `PageRechercheGroupe`). 1 149 commits de retard, 13 fichiers en conflit simulé.
- **Décision** : hors périmètre de 1.1.0. Tag `archive/dev-apj-2026-01` (A-6.1). Nomena parcourt les 55 commits pour repérer un éventuel correctif générique (connexion, métadonnées). Chaque correctif retenu fait l'objet d'une PR neuve avec test (PR-80). La suppression de la branche demande l'accord de son auteur ou de Nomena.

### 2.17. `dev-frontend-merge-django` · `8c2a2532` (octobre 2025)

- **Contient** : un seul commit de fusion, aucun commit propre hors fusion. 442 commits de retard.
- **Décision** : tag `archive/dev-frontend-merge-django-2025-10`, puis suppression. Les résolutions manuelles de cette fusion ne justifient pas une reprise. Django est requalifié de zéro au jalon J1 (PR-21) et par la matrice de tests.

### 2.18. `fix-dev-frontend-merge-python` · `d08e3437` (novembre 2025)

- **Contient** : 3 commits Python/venv. 419 commits de retard, 11 fichiers en conflit simulé.
- **Décision** : tag `archive/fix-dev-frontend-merge-python-2025-11`. Nomena vérifie sur `dev` si les trois défauts corrigés (indentation, relations, environnement Python) existent encore, à l'aide des tests d'approbation Django. S'ils existent, ils sont corrigés par une PR neuve (PR-80), sans reprendre ces commits tels quels. Le premier forçait `venv` et supprimait une option d'interface. Suppression ensuite.

---

## 3. Commandes de contrôle

```sh
# Une branche est-elle entièrement contenue dans une autre ?
git merge-base --is-ancestor origin/feat/dashboard-spring origin/spring-mvc && echo "contenue"

# Deux branches ont-elles le même arbre ?
git diff --quiet origin/spring-mvc origin/feat/dashboard-spring && echo "identiques"

# Commits d'une branche absents d'une autre, en ignorant les commits rejoués (cherry-pick)
git cherry -v origin/spring-mvc origin/feat/dashboard-backend | grep '^+'

# Poser un tag d'archive signé avant suppression
git tag -s archive/dev-apj-2026-01 origin/dev-apj-project -m "Archive de dev-apj-project avant nettoyage (J6)"
git push origin archive/dev-apj-2026-01
```

Ne supprime une branche distante (`git push origin --delete <branche>`) qu'après fusion confirmée, ou après pose et push du tag d'archive.

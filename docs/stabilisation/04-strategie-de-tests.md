# 04 · Stratégie de tests

[Retour à la feuille de route](../ROADMAP-STABILISATION.md)

Ce document explique **ce que l'on teste, avec quoi, à quel moment, et comment on évite d'exécuter des milliers de combinaisons inutiles** tout en couvrant toutes celles qui comptent. La mise en œuvre dans GitHub Actions est décrite dans l'[intégration continue](05-integration-continue.md).

---

## 1. Principes

1. **Le vrai produit de Genesis est le projet généré.** Un test du Core qui passe ne prouve rien si le projet produit ne compile pas, ne démarre pas ou affiche de faux chiffres. La chaîne de tests va donc jusqu'à l'application en marche.
2. **Le réalisme se place là où il est indispensable.** Les vrais SGBD servent à lire les schémas (L1) et à exécuter les applications (L5). Les vrais IDE servent à prouver que l'assistant produit le bon contexte (L3). Ailleurs, on préfère des tests rapides et déterministes.
3. **Prouver une équivalence en amont plutôt que multiplier les essais en aval.** Si la lecture JDBC et la lecture du script donnent exactement la même description du schéma (L1), et si IntelliJ et VS Code produisent exactement le même contexte (L3), il n'est pas utile de compiler et démarrer chaque projet quatre fois. C'est ce qui rend la matrice exécutable en temps raisonnable (section 7).
4. **Chaque défaut commence par un test rouge.** Une PR de correction contient le test qui échouait avant.
5. **Une régression se mesure par rapport à une référence.** Les sorties attendues (schémas, fichiers générés, réponses HTTP, chiffres du dashboard) sont versionnées. Une différence est soit une régression, soit un changement voulu et approuvé dans la PR.
6. **Un test non exécuté reste visible.** Les rapports comptent les cas prévus, réussis, échoués, bloqués par l'environnement, en quarantaine et exclus avec leur justification.

---

## 2. Les six paliers (L0 à L5)

Chaque combinaison franchit les paliers dans l'ordre. Elle s'arrête au premier palier en échec. Les autres combinaisons continuent. Le palier atteint indique où chercher la cause.

| Palier | Ce qu'il prouve | Outils | Où | Cause isolée en cas d'échec |
|---|---|---|---|---|
| **L0 · Construire et tester unitairement** | Genesis compile, ses tests unitaires passent, ses paquets se construisent. | Gradle, JUnit 5, Mockito, npm, `vue-tsc`, Vitest, `vsce`, `verifyPlugin` | `genesis-core`, `genesis-cli`, `genesis-intellij`, `genesis-api`, `genesis-sdk-web` | Le module et la classe en échec. |
| **L1 · Lire le schéma** | Chaque SGBD est correctement introspecté. La lecture du script donne le même résultat. | Testcontainers, PostgreSQL 16, MySQL 8.4, SQL Server 2022, Oracle Free 23ai / 19c | Jeu de sources `integrationTest` de `genesis-core` | Le fournisseur `<SGBD>Database`, `TableMetadata`, l'analyse du script, `ScriptDatabaseChecker`. |
| **L2 · Préparer la génération** | L'API planifie, isole, verrouille et publie correctement. Son contrat REST ne change pas sans qu'on le veuille. | Spring Boot Test, MockMvc, WireMock, `RestContractRegressionTest` | `genesis-api` | Contrôleur, DTO ou service de l'API. |
| **L3 · Piloter les clients** | IntelliJ et VS Code installés produisent le contexte attendu à partir des choix de l'utilisateur. | IntelliJ Platform Test Framework, Starter et Driver, `@vscode/test-electron`, Playwright Electron | `genesis-intellij`, `genesis-sdk-web/genesis-vsc` | L'écran, le gestionnaire de messages ou le service du client. |
| **L4 · Générer et compiler** | Les fichiers produits sont ceux attendus, sans secret, et compilent avec leurs propres tests. | Tests d'approbation, `gitleaks`, Maven, Gradle, `dotnet`, npm, Python | `genesis-e2e` | Le template et le fournisseur de métadonnées responsables, grâce à la provenance des fichiers. |
| **L5 · Utiliser l'application** | L'application démarre sur la vraie base et rend les bonnes données, les bonnes erreurs et les bons droits. | REST Assured, Playwright (Chromium, puis Firefox et WebKit la nuit), SQL de contrôle | `genesis-e2e` | La route, la page ou la requête fautive, comparée au SQL indépendant. |

---

## 3. Inventaire des tests existants

Relevé Git du 20 décembre sur toutes les branches à intégrer : **50 fichiers de test distincts** (plus `TestUtils`, qui est un utilitaire, et deux fichiers de ressources). `dev` n'en contient que 17. Le bilan des stagiaires en annonçait 46, dont « 35 prêts pour la CI ». Ses sous-totaux donnent en réalité 36, et il omet `DotNetApiDashboardMetadataProviderTest` et `SitebackApplicationTests`.

### 3.1. Catégories

| Catégorie | Signification | Traitement |
|---|---|---|
| **A · Exécutable en CI** | Autonome : ni base locale, ni chemin personnel, avec de vraies assertions. | Exécuté dès que le fichier est sur la branche testée. |
| **B · Utile mais rouge** | Bon test qui échoue pour une raison connue. | Marqué « échec connu », corrigé dans une PR identifiée, puis bloquant. |
| **C · Non portable** | Dépend d'une base ou d'un chemin local, ou n'a aucune assertion. | Tag `local` (exclu de la CI), remplacé par un test portable, puis supprimé. |
| **D · Coquille** | Vide ou factice. | Supprimé ou remplacé. |

### 3.2. Détail par fichier

| Fichier | Présent sur | Cat. | Action | PR |
|---|---|---|---|---|
| `engine/GenesisTemplateEngineTest` | toutes | A | Ajouter les 2 cas de `a7a65085` | PR-31 |
| `engine/GenesisTemplateEngineAdaptiveTest` | `feat/optim-engine` | A | Arrive avec le moteur | PR-31 |
| `frontend/VueParentChildFormTest` | `dev`, branche API | A | Vérifier sa présence après PR-42 (absent de `spring-mvc`) | PR-42 |
| `org/…/form/FormConfigurationTest` | `dev`, branche API | A | Ajouter les cas #301 et #302 | #272 |
| `…/ruleToCode/CodeInjectorTest` | `dev`, branche API | A | — | — |
| `…/ruleToCode/DotNetMetaDataExtractorTest` | `dev`, branche API | A | — | — |
| `org/…/connexion/ScriptDatabaseGenerationTest` | `dev`, branche API | A | Ajouter les vues réelles (#298) et les dialectes (#270) | PR-20, #270 |
| `utils/StringUtilsTest` | toutes | A | — | — |
| `database/PostgreSQLSchemaTest` | branche API | A | Compléter par le test réel multi-schémas | PR-19 |
| `frontend/FrontendJwtGenerationTest`, `FrontendListDefaultsTest`, `FrontendPortGenerationTest` | branche API | A | Arrivent avec PR-67. `FrontendPortGenerationTest` recoupe PR-15 : fusionner les cas | PR-15, PR-67 |
| `dashboard/DashboardGenerationModelBuilderTest`, `DashboardIntegrationTest`, `DashboardStatisticResolverTest`, `DashboardStatisticRulesTest`, `DashboardVisualizationRulesTest`, `FrameworkMVCDashboardFilesTest`, `SpringMvcDashboardMetadataProviderTest`, `SpringMvcDashboardQueryRendererTest` | `spring-mvc`, `feat/dashboard-backend` | A | — | PR-55 |
| `dashboard/DashboardQueryBuilderTest` | les deux | A | **Garder la version complète** de `feat/dashboard-backend` et adapter `GEOGRAPHY` | PR-41 |
| `dashboard/SpringApiDashboardMetadataProviderTest`, `SpringApiDashboardQueryRendererTest`, `DotNetApiDashboardMetadataProviderTest` | `feat/dashboard-backend` | A | Portés avec le dashboard REST/.NET | PR-41 |
| `api/service/*` (13 classes : `GitIntegrationTest`, `GenerationPlanningServiceTest`, `SqlScriptServiceTest`, `FrontendFrameworkIsolationServiceTest`, `MetadataServiceTest`, `GeneratedFilesPublisherTest`, `GenerationRelationServiceTest`, `GenerationStagingServiceTest`, `FrontendConfigServiceTest`, `FrontendGenerationPolicyTest`, `GenerationConcurrencyTest`, `ApiConfigurationTest`, `GenerationConfigurationSnapshotServiceTest`) | branche API | A | Étendre `GenerationConcurrencyTest` à #296 | PR-60, #271 |
| `api/contract/RestContractRegressionTest` | branche API | **B** | 55 attendues, 63 observées | PR-64 |
| `siteback/SitebackApplicationTests` | `feat/integration_site_vitrine` | A (minimal) | Complété par les tests 2FA | PR-70 |
| `database/TableMetadataTestMysql`, `…Oracle`, `…Postgres`, `…SQLServer` | toutes | **C** | 0 assertion, identifiants locaux. Remplacés par L1 | PR-10 à PR-13 |
| `project/GenesisCoreTest` | toutes | **C** | 868 lignes, chemin `/home/itu-chan-alex/…`, Oracle `C##SUPER`. Remplacé par `genesis-e2e` | PR-23, PR-30 |
| `frontend/FrontEndTest` | toutes | **C** | Chemins et base locaux. Remplacé par `genesis-e2e` | PR-30 |
| `merge/MergeTest`, `sub/PostGenerationTest` | toutes | **C** | 0 assertion, chemin local. Réécrits en tests de régénération portables (section 10) | PR-04, puis PR-24 |
| `internal/SyncTest` | toutes | **D** | Fichier vide, supprimé | PR-04 |
| `genesis-vsc/src/test/extension.test.ts` | branche API | **D** | Exemple Yeoman, remplacé | PR-63 |

**Règle de non-régression des tests eux-mêmes** : la CI publie le nombre de tests exécutés par module. Une PR qui fait baisser ce nombre doit l'expliquer. C'est précisément ce qui arriverait si une synchronisation de `spring-mvc` perdait les tests de `dev` qu'elle ne contient pas encore.

---

## 4. Données d'essai

### 4.1. Bibliothèque, jeu principal

Réseau fictif de six bibliothèques : **35 tables, 6 vues, 46 contraintes FK, 282 246 lignes**. On y trouve 3 040 ouvrages, 4 240 éditions, 12 240 exemplaires, 105 763 prêts, 2 159 soldes impayés pour 3 764 €, 720 animations, 16 218 participations, et une hiérarchie `categorie.parent_id`. Origine : `sample-db/bibliotheque/` (dump PostgreSQL, `schema.sql`, `controles.sql`, `validation.csv`, empreintes SHA-256).

| Variante | Contenu | PR |
|---|---|---|
| Clés simples | Le dump actuel | Déjà dans `dev` (#311) |
| Clés composées | `ouvrage_auteur`, `indexation`, `participation` en PK composites | PR-06 |
| Déclinaisons MySQL 8.4, SQL Server 2022, Oracle | DDL par dialecte et données identiques, chargées en masse | PR-11 à PR-13 |

**Mêmes données partout.** L'export depuis PostgreSQL est déterministe : CSV UTF-8, ordre par clé primaire, conventions écrites pour NULL, chaîne vide, décimaux, dates, booléens et textes multilignes. Les différences inévitables sont documentées, par exemple la chaîne vide qui devient NULL en Oracle. Chaque déclinaison doit retrouver les mêmes totaux que `validation.csv` et 0 anomalie sur les neuf règles.

**Chargement rapide.** Pour PostgreSQL, MySQL et SQL Server, une image de conteneur pré-chargée est construite par un workflow dédié et publiée sur `ghcr.io/superealabs/genesis-bibliotheque-<sgbd>:<version>`. Les données sont fictives et publiables. Pour Oracle, la licence des images dérivées doit être vérifiée avant toute publication. À défaut, on charge à chaque exécution en CI. Pour Oracle 19c, une PDB pré-chargée est conservée dans un volume Docker sur le Mac de Nomena.

**Lectures et écritures.** Les tests de lecture partagent une base immuable. Chaque scénario d'écriture travaille sur sa propre copie (nouveau conteneur, ou base clonée par `CREATE DATABASE … TEMPLATE` en PostgreSQL).

**Attention à la date.** La vue `v_retards` utilise `CURRENT_DATE` : 1 005 retards au 13 décembre 2026, 1 617 au 18 décembre. Les tests ne comparent donc jamais à un nombre figé. Ils calculent l'attendu par une requête de contrôle exécutée **au même moment, sur la même base**, et notent la date du serveur dans le rapport (issue N-13).

### 4.2. Petits jeux ciblés

Certains défauts se démontrent mieux sur quelques lignes que sur 282 246. Chaque jeu vit dans `sample-db/fixtures/` avec un README d'une ligne.

| Fixture | Sert à | PR |
|---|---|---|
| `multi-fk.sql` : `transfert(source_id, destination_id)` vers `bibliotheque` | #308 | PR-22 |
| `fk-composite.sql` : `client(id, site)`, `vente(client_id, site, montant)` | #279 | PR-18 |
| `multi-schemas.sql` : `public` et `metier` avec objets homonymes | #292 | PR-19 |
| `chemins-ambigus.sql` : `vente → client → region` et `vente → magasin → region` | #281 | PR-44 |
| `noms-physiques.sql` : `client_final`, casse délimitée | #280 | PR-17 |
| `vues.sql` : vue sans `id`, avec alias, avec `*` | #298 | PR-20 |
| `dialectes/*.sql` : les 9 cas de #270 et leurs variantes | #270 | #270 |
| `types-formulaires.sql` : géométrie, fichier, montant, texte enrichi | Formulaires `uiType` | Section 10 |

---

## 5. Double entrée : connexion JDBC et lecture de script

Genesis peut décrire une base de deux façons : en s'y connectant (JDBC) ou en lisant son script SQL. Les deux doivent aboutir à **la même description**.

1. **Au palier L1**, pour chaque SGBD et chaque variante de Bibliothèque, le test produit deux fichiers JSON normalisés : tables, vues, colonnes dans l'ordre, type et précision normalisés, nullabilité, PK, FK par contrainte avec colonnes ordonnées. Il compare ensuite :
   - JDBC et script entre eux ;
   - chacun à la référence versionnée `tests/fixtures/bibliotheque/schema/<sgbd>.json`.
2. **Écarts connus** : listés dans `parite-ecarts-connus.yaml`, avec l'issue qui les corrigera. Le test échoue si un écart non listé apparaît, ou si un écart listé disparaît sans que la ligne soit retirée. La liste ne peut que rétrécir.
3. **Vérification du dialecte** : chaque script de `fixtures/dialectes/` est aussi exécuté sur le vrai serveur du dialecte, dans une base jetable. La décision de `ScriptDatabaseChecker` (accepter ou refuser) doit être identique à celle du serveur.
4. **En mode script, aucune connexion JDBC pendant l'analyse et la génération.** Le test le vérifie en coupant le réseau du conteneur pendant ces étapes. L'application générée reçoit ensuite la vraie base peuplée.

---

## 6. Tests d'approbation des fichiers générés

Un générateur se teste mal avec des assertions classiques : on ne peut pas écrire une assertion par ligne de 300 fichiers. On utilise donc des **tests d'approbation** (*approval* ou *golden tests*).

- **Principe** : pour chaque combinaison de référence, on génère le projet à partir d'un schéma figé, puis on compare le résultat à une version approuvée et versionnée dans `genesis-e2e/src/test/resources/approved/<identifiant-de-cas>/` :
  - `manifest.json` : liste des fichiers avec chemin, taille et SHA-256 ;
  - `files/` : contenu complet d'un échantillon représentatif (un contrôleur, un service, une page, un fichier de configuration…).
- **Une différence fait échouer le test.** Le rapport affiche le diff, fichier par fichier.
- **Approuver un changement voulu** : `./gradlew :genesis-e2e:approvalTest -Papproval.update`, puis committer les nouvelles références **dans la même PR**. Le relecteur voit le diff des références et juge si chaque changement est voulu.
- **Normalisation minimale** : seuls les horodatages, UUID et chemins absolus sont remplacés par des jetons. Les espaces, l'indentation et les fins de ligne ne sont **jamais** normalisés : ce sont précisément les défauts du moteur (#291, #306).
- **Contrôles transverses** sur tous les fichiers produits :
  - aucune directive Genesis résiduelle (`{{#if`, `{{#each`, `{{#unless`, `{{else}}`, `{{/…}}`) ; les expressions `{{ … }}` de Vue et d'Angular restent autorisées ;
  - aucun secret (`gitleaks`) ;
  - fichiers Python analysables (`py_compile`), JSON et YAML valides.
- **Provenance** : en mode test, le générateur écrit `.genesis/provenance.json`, qui associe chaque fichier produit au template et au fournisseur de métadonnées qui l'ont créé. Un échec de L4 peut ainsi désigner le template exact.

---

## 7. Quand exécuter quoi ?

### 7.1. La matrice de base

Dimensions de base : 4 SGBD × 2 sources (JDBC, script) × 2 clients (IntelliJ, VS Code) × famille, outil de build et frontend.

| Famille | Variantes | Calcul | Parcours |
|---|---|---|---:|
| Spring Boot REST | Maven ou Gradle × aucun frontend, Vue, React ou Angular | 4 × 2 × 2 × 2 × 4 | 128 |
| ASP.NET Core REST | Aucun frontend, Vue, React ou Angular | 4 × 2 × 2 × 4 | 64 |
| Spring MVC + Thymeleaf | Maven ou Gradle | 4 × 2 × 2 × 2 | 32 |
| ASP.NET Core MVC + Razor | — | 4 × 2 × 2 | 16 |
| Dashboard Spring MVC | Maven ou Gradle, IntelliJ seul (Q-02) | 4 × 2 × 1 × 2 | 16 |
| Dashboard Spring REST | Maven ou Gradle × Vue, React ou Angular, IntelliJ seul | 4 × 2 × 1 × 2 × 3 | 48 |
| Dashboard .NET REST | Vue, React ou Angular, IntelliJ seul | 4 × 2 × 1 × 3 | 24 |
| **Total** | | | **328** |

Viennent s'y ajouter :

- **les options** : sécurité (aucune, JWT, session, cookie), cache (aucun, EhCache, mémoire .NET, Redis ou cache Nest), formulaires `uiType`, Git (désactivé, dépôt unique, dépôts séparés), Docker, `.env`, versions de framework et de langage ;
- **les générateurs `isProd: false`** (NestJS, Django API, Django MVT, Eureka Server, API Gateway), qualifiés dans une campagne séparée. Une régression de ce qui y fonctionnait déjà reste bloquante ;
- **les autres points d'entrée** : CLI et Playground.

Le catalogue complet est décrit dans `genesis-e2e/src/test/resources/matrix/combinations.yaml` (section 8). Le nombre de cas est **calculé par le générateur de cas**, jamais estimé à la main.

### 7.2. Réduire sans perdre de couverture

Exécuter les 328 parcours jusqu'à L5, puis les croiser avec toutes les options, coûterait des jours de calcul par fusion. On réduit en **prouvant les équivalences au palier le moins cher** :

| Équivalence | Prouvée à | Conséquence |
|---|---|---|
| JDBC et script donnent la même description du schéma | L1 (section 5) | Aux paliers L4 et L5, une seule source suffit par combinaison. L'autre est vérifiée par l'égalité des manifestes L4. |
| IntelliJ et VS Code produisent le même contexte pour les mêmes choix | L3 : contexte exporté comparé à un contexte approuvé, par famille | L4 et L5 partent du contexte approuvé, sans rejouer l'IDE pour chaque cas. |
| Les fichiers générés sont ceux attendus | L4 : tests d'approbation | L5 n'a pas besoin de couvrir les combinaisons dont les fichiers n'ont pas changé dans la PR. |

Les options sont croisées par **test combinatoire** :

- **couverture par paires** sur chaque PR : chaque paire de valeurs de deux dimensions apparaît dans au moins un cas, avec l'outil PICT ou équivalent ;
- **couverture par triplets** la nuit ;
- **le produit complet** seulement pour les dimensions qui interagissent connues (par exemple Git × Docker × `.env`).

Cette méthode est la pratique courante quand le produit exhaustif est hors de portée. Elle détecte l'essentiel des défauts d'interaction, qui mettent rarement en jeu plus de deux ou trois options à la fois.

### 7.3. Calendrier d'exécution

| Moment | L0 | L1 | L2 | L3 | L4 | L5 | Bloquant |
|---|---|---|---|---|---|---|---|
| **Chaque PR** (runners GitHub) | complet | 4 SGBD (Oracle Free 23ai) | complet si `genesis-api` présent | tests de messages + VSIX empaqueté | cas **affectés** + couverture par paires des options | cas affectés, PostgreSQL et un second SGBD tourné | Oui, via `CI / gate` |
| **Après chaque fusion dans `dev`** | complet | 4 SGBD (Oracle Free 23ai) | complet | installation réelle des deux IDE | 328 parcours de base (approbation + compilation) | 1 source par combinaison, 4 SGBD | **Oui : `dev` rouge = arrêt des fusions** |
| **Chaque nuit** | complet | complet | complet | parcours graphiques complets (Starter/Driver, Playwright Electron) | base + options en triplets + générateurs `isProd: false` | idem, + Firefox et WebKit | Ouvre une issue si rouge |
| **Version candidate (J8)** | complet | complet, **Oracle 19c réel** compris | complet | complet sur les paquets finaux | tout le catalogue retenu pour 1.1.0 | idem, les deux sources | 100 % requis |

**Cas affectés.** Un fichier `tests/matrix/impact.yaml` associe des chemins du dépôt à des dimensions. Exemples :

- `**/skeletoons/angular/**` → tous les cas Angular ;
- `**/connexion/providers/OracleDatabase.java` → tous les cas Oracle ;
- `**/engine/**` → toute la matrice de base.

Un changement du moteur, des métadonnées SQL ou du contrat REST impose donc toute la matrice de base avant fusion.

---

## 8. Le module `genesis-e2e`

Un nouveau module Gradle, créé par PR-23. Il ne fait pas partie de la distribution et ne contient que le banc de bout en bout.

```text
genesis-e2e/
├── build.gradle.kts                 tâches approvalTest, e2eTest, runCase
└── src/test/
    ├── java/org/labs/genesis/e2e/
    │   ├── matrix/                  lecture de combinations.yaml, sélection (affectés, paires, triplets, complet)
    │   ├── steps/                   Generate, Build, Start, HttpChecks, BrowserChecks, SecretScan
    │   ├── db/                      conteneurs et chargement de Bibliothèque par SGBD
    │   └── report/                  diagnostic.json, résumé Markdown, JUnit XML
    └── resources/
        ├── matrix/combinations.yaml catalogue des dimensions, valeurs, exclusions
        ├── matrix/impact.yaml       chemins → dimensions
        ├── approved/<cas>/          références des tests d'approbation
        └── expected/<sgbd>/         résultats SQL attendus (listes, dashboard)
```

### 8.1. Identifiant d'un cas

`<sgbd>-<source>-<client>-<famille>-<build>-<frontend>[-<option>…]`, par exemple `pg16-script-vscode-springrest-gradle-vue-jwt-git-docker`. L'identifiant est stable : il sert de nom de dossier, de nom de test JUnit et de clé dans les rapports.

### 8.2. Extrait de `combinations.yaml`

```yaml
dimensions:
  sgbd:      [pg16, mysql84, mssql2022, oracle23ai]   # oracle19c : contrôle manuel, voir 05 §1.2
  source:    [jdbc, script]
  client:    [intellij, vscode]
  famille:   [springrest, dotnetrest, springmvc, dotnetmvc]
  build:     {springrest: [maven, gradle], springmvc: [maven, gradle], dotnetrest: [dotnet], dotnetmvc: [dotnet]}
  frontend:  {springrest: [none, vue, react, angular], dotnetrest: [none, vue, react, angular], springmvc: [none], dotnetmvc: [none]}
  dashboard: [off, on]
  securite:  {springrest: [none, jwt], dotnetrest: [none, jwt], springmvc: [none, session], dotnetmvc: [none, cookie]}
  git:       [off, single, split]
  docker:    [off, on]
exclusions:
  - regle: "dashboard REST/.NET exige un frontend SPA"
    si: {famille: [springrest, dotnetrest], dashboard: on, frontend: none}
    origine: "PR-49 (#287)"
    test: "DashboardCompatibilityTest#refuseRestSansSpa"
  - regle: "dashboard non configurable depuis VS Code en 1.1.0"
    si: {client: vscode, dashboard: on}
    origine: "Q-02"
    test: "VsCodeOptionsTest#dashboardAbsent"
  - regle: "dépôts Git séparés seulement avec un frontend"
    si: {git: split, frontend: none}
    origine: "Comportement de #193"
    test: "GitIntegrationTest#splitSansFrontendRefuse"
```

Chaque exclusion cite son origine et le test qui prouve que le choix est absent ou refusé proprement. **Une erreur de compilation, un pilote manquant ou un écran absent ne justifient jamais une exclusion.** Ce sont des défauts.

### 8.3. Déroulement d'un cas

1. **Préparer** : démarrer ou réutiliser le conteneur du SGBD et vérifier l'empreinte des données.
2. **Contexte** : charger le contexte approuvé du client (L3) ou le construire depuis la combinaison.
3. **Générer** dans un répertoire temporaire neuf, avec la provenance activée.
4. **L4** :
   - tests d'approbation ;
   - contrôles transverses (section 6) ;
   - compilation avec les tests embarqués (`mvn -B verify`, `./gradlew build`, `dotnet build` et `dotnet test`, `npm ci` et `npm run build`, `python -m compileall` et `manage.py check`).
5. **L5** :
   - démarrage sur un port libre ;
   - attente bornée (120 s) d'une réponse applicative ;
   - contrôles HTTP puis navigateur ;
   - comparaison au SQL de contrôle.
6. **Nettoyer** : arrêter les processus, libérer les ports et supprimer le répertoire, même en cas d'échec (`finally`).

### 8.4. Le diagnostic

Chaque cas écrit `test-reports/<run>/<cas>/diagnostic.json` :

```json
{
  "cas": "pg16-jdbc-intellij-springrest-maven-vue-jwt",
  "commit": "54ac8a9f",
  "palier": "L4",
  "etape": "compilation",
  "module": "projet généré",
  "fichier": "backend/src/main/java/org/demo/bibliotheque/controller/ClientFinalController.java",
  "template": "frameworks.yaml › Spring Boot - WEB API REST › controller",
  "fournisseur": "FrameworkMetadataProvider",
  "source": "jdbc",
  "attendu": "compilation réussie",
  "obtenu": "cannot find symbol: class ClientfinalService (ligne 14)",
  "reproduire": "./gradlew :genesis-e2e:runCase --case pg16-jdbc-intellij-springrest-maven-vue-jwt --until L4",
  "versions": {"jdk": "21.0.9", "maven": "3.9.11", "postgres": "16.16"},
  "donnees": {"bibliotheque.dump": "2f91b2a1…"},
  "preuves": ["build.log", "approved-diff.txt"]
}
```

La commande `reproduire` rejoue le cas en local en moins d'une minute pour L0 à L4 (base déjà démarrée). Si le template responsable est inconnu, le diagnostic indique le fichier produit et le dernier composant identifié.

---

## 9. Tests instables

- **Aucune relance automatique d'un test qui échoue.** Seules les étapes d'infrastructure (téléchargement d'image, démarrage de conteneur) sont relancées une fois, et la relance est signalée dans le rapport.
- Un test qui échoue sans changement de code est **mis en quarantaine** : tag `quarantaine`, issue `test-instable` avec responsable, exécution séparée non bloquante. La correction doit intervenir sous deux semaines. Au-delà, le test est réécrit ou supprimé avec l'accord du relecteur.
- Causes classiques à vérifier d'abord : port fixe, ordre de résultats sans `ORDER BY`, date courante, attente par `sleep` au lieu d'une attente conditionnelle, état partagé entre tests.

---

## 10. Parcours métier à rejouer

Ces parcours couvrent ce que les utilisateurs font réellement. Ils entrent dans la campagne de `dev` dès l'arrivée de la fonctionnalité concernée. Chaque comparaison porte sur une donnée visible ou persistée.

| Parcours | Actions | Résultat vérifié |
|---|---|---|
| **Catalogue et vues** | 41 listes, deux pages, tri avec départage, filtre, détail, export CSV filtré. | Totaux égaux à `COUNT(*)` (3 040 titres, 105 763 prêts…), bornes de pages, accents, colonnes du CSV et total filtré. En MVC, pagination affichée. |
| **Écritures** | Cycle complet sur `fonction`. Catégorie rattachée à un parent, puis changement de parent. Référence absente, doublon, suppression interdite. Cas `transfert` (#308). | Chaque changement relu par SQL indépendant. Erreurs attendues. Aucune modification partielle. Aucune écriture proposée sur une vue. |
| **Formulaires et SPA** | Sous Vue, Angular et React : types de champ `uiType`, listes liées, détail, tri, recherche, retour. Sous Vue : bascule liste / cartes. | Valeurs exactes après rechargement, champs masqués respectés, montant décimal intact, coordonnées cohérentes, fichier identique après décodage Base64. |
| **Sécurité et cache** | Anonyme, rôle autorisé, rôle refusé, expiration, déconnexion, second utilisateur. Lire deux fois, modifier, relire. | Aucune lecture interdite par appel direct. Aucune donnée d'un autre utilisateur. Aucune valeur périmée après écriture. |
| **Régénération et lots** | Modifier un fichier généré et un fichier libre. Ajouter une table. Régénérer avec un second profil. Interrompre un lot puis reprendre. | Diff minimal et expliqué. Fichiers libres préservés. Conflits signalés. Aucun écrasement silencieux. Recompilation et CRUD rejoués. |
| **Git** (#193) | Dépôts nus locaux (`git init --bare`), API distante simulée par WireMock. Git désactivé, dépôt unique, dépôts séparés, dépôt existant. Divergence distante, service indisponible. | Premier commit, push, reclonage puis compilation depuis le clone. Échec expliqué, fichiers et historique préservés. Aucun secret dans l'historique ni dans les URL des remotes. |
| **Docker** (#232) | `docker compose config`, `build`, `up --wait`, tests HTTP, `restart`, `down --volumes`, avec un nom de projet unique. Port occupé, base momentanément indisponible. | Application joignable, données relues après redémarrage, ressources du scénario nettoyées. Une image construite ne suffit pas pour conclure. |
| **`.env`** (#309) | Mot de passe et jeton fictifs reconnaissables. Valeur absente, fichier local, surcharge par variable, caractère spécial. | Priorité documentée respectée dans l'application démarrée. Les valeurs n'apparaissent que dans le mécanisme prévu, ni dans le contexte, ni dans les fichiers suivis, les commits, le ZIP, les journaux, les artefacts CI ou les couches Docker. |

---

## 11. Dashboard : du SQL au navigateur

Pour [#284](https://github.com/superealabs/Genesis/issues/284), on compare quatre niveaux pour chaque visualisation : **SQL de contrôle → aperçu jOOQ → réponse du projet généré → affichage navigateur**. On vérifie les clés, les types, les lignes manquantes, les doublons, les NULL, les totaux et l'ordre quand un tri est demandé. Les montants sont comparés en centimes.

Les requêtes de contrôle sont écrites **indépendamment des générateurs** et versionnées dans `genesis-e2e/src/test/resources/expected/<sgbd>/dashboard/`. La comparaison est faite pour Spring MVC, Spring REST + SPA et .NET REST + SPA.

| Visualisation | Configuration d'exemple | Contrôle |
|---|---|---|
| Indicateur, tableau | Impayés, puis détail paginé des amendes | 2 159 soldes ouverts pour 3 764 €. La somme des pages redonne le total. |
| Barres verticales et horizontales | Prêts par bibliothèque, ouvrages les plus empruntés | Six sites. Rang, égalités et valeurs identiques à la requête triée. |
| Secteurs, anneau | Répartition des exemplaires | 8 429 disponibles, 3 478 prêtés, 333 en réparation : 12 240 au total. |
| Courbe | Fréquentation par période | Chaque période égale à `v_frequentation`, y compris une période vide. |
| Carte | Sites géolocalisés (ou fixture géographique) | Nombre de points, latitude, longitude, libellés, valeurs absentes. |
| Nuage de points | Capacité de salle et inscriptions par animation | Couples identiques à la requête, points superposés conservés. |

On répète avec le dashboard désactivé : aucun écran, aucune route ni aucune ressource du dashboard ne doit être généré.

---

## 12. Tester les deux IDE

### 12.1. IntelliJ

- **L0** : `./gradlew :genesis-intellij:buildPlugin verifyPlugin`, avec Plugin Verifier sur les bornes annoncées (`251` à `262.*`) et l'IDE configuré dans le dépôt.
- **L3, tests de plateforme** (IntelliJ Platform Test Framework, sans interface) : étapes de l'assistant, validation, retour arrière, contexte produit, reprise d'un projet existant, annulation pendant la découverte SQL. Le contexte produit est comparé au contexte approuvé de chaque famille.
- **L3, tests d'interface** (nuit, runner GitHub sous `xvfb-run`) : installation du ZIP dans un profil vierge, puis pilotage avec Starter et Driver. Parcours : source, tables et vues, relations, formulaires, dashboard, Git, Docker, aperçu jOOQ, génération, réouverture, régénération. Le plugin Gradle IntelliJ du dépôt est en **2.16.0**. La tâche `testUi` décrite par JetBrains arrive en **2.20.0** : mise à jour à valider dans une PR dédiée (issue N-14).

### 12.2. VS Code

- **L0** : construction des trois paquets npm, puis `vsce package` depuis un checkout neuf (PR-61).
- **L3, tests d'extension** (`@vscode/test-electron` sous `xvfb`) : activation, routage, appels au vrai JAR, corrélation `requestId`, délai, indisponibilité de l'API Git, cycle de vie du JAR (PR-63).
- **L3, installation réelle** : `code --install-extension genesis.vsix` avec `--user-data-dir` et `--extensions-dir` neufs, puis parcours JDBC et script jusqu'à la génération.
- **L3, interface** (nuit) : Playwright sur Electron. Si un écran ne se laisse pas piloter, une recette manuelle illustrée sur le VSIX installé le remplace provisoirement, avec une issue ouverte.

---

## 13. Construire et démarrer chaque famille générée

| Projet produit | Construction (L4) | Contrôles au démarrage (L5) |
|---|---|---|
| Spring REST, Spring MVC | `mvn -B verify` ou `./gradlew build`, puis `java -jar` | Connexion réelle, JPA, routes HTTP, pages Thymeleaf, sessions, routes du dashboard |
| ASP.NET Core REST et MVC | `dotnet restore`, `dotnet build --no-restore`, `dotnet test --no-build` si une suite existe, puis `dotnet run --no-build` | EF Core, relations, précision des montants, JWT, cookies, Razor, pagination |
| Vue 3, React, Angular | `npm ci` puis `npm run build` et contrôle TypeScript. Servir le build et le brancher au vrai backend | Playwright : console sans erreur, URL de l'API, CORS, rechargement d'une route profonde |
| NestJS | Installation selon le verrou, compilation, tests, démarrage | Connexion, JWT, cache, HTTP, SPA |
| Django API et MVT | Environnement isolé, `python -m compileall .`, `manage.py check`, `manage.py test`, serveur de test | Portée Python, base existante préservée, CRUD, pages ou API |

Pour chaque démarrage, la recréation automatique du schéma est désactivée (`hibernateDdlAuto=none` et équivalents). Le rapport consigne le pilote JDBC effectivement chargé et les versions des outils. Sans fichier de verrouillage, le build n'est pas qualifié de reproductible tant qu'une seconde installation propre n'a pas donné le même résultat.

# AGENTS.md — Genesis

Consignes pour les agents de code et les contributeurs humains. Mis à jour le
20 décembre 2026 sur `dev` (`54ac8a9f`). En cas de conflit, l'ordre est :
consigne explicite de Nomena, puis ce fichier, puis le reste de `docs/`. Pour
décrire ce que fait Genesis, **le code fait foi** : un document qui le
contredit est faux (décision D-11).

## 1. Le projet

Genesis est un générateur *Database First*. Il lit un schéma (JDBC ou script
SQL), le croise avec des configurations déclaratives, puis produit des projets
backend, des vues MVC et des frontends.

```
source JDBC/script → Database (un fournisseur par SGBD) → TableMetadata / ColumnMetadata
  → ProjectGenerationContext + data_genesis/ (YAML, JSON, templates)
  → GenesisTemplateEngine → générateurs → fichiers, fusionnés par MergeTool
```

| Module | Rôle | Présent sur `dev` |
|---|---|---|
| `genesis-core` | Métadonnées, configurations, moteur, génération, synchronisation, fusion, Git, Docker, LLM | Oui |
| `genesis-cli` | Assistant en terminal | Oui |
| `genesis-intellij` | Assistant JetBrains | Oui |
| `genesis-api` | Façade REST Spring Boot pour VS Code | Non : branche `integration/genesis-vsc_and_genesis-api` |
| `genesis-sdk-web` | Types partagés, Core Vue, extension VS Code | Non : même branche |

Sur `dev`, les dossiers `genesis-api/` et `genesis-sdk-web/` du disque ne
contiennent que des restes ignorés par Git. `build/`, `generated/`, `output/` et
`graphify-out/` sont des artefacts : ils ne décrivent pas le comportement actuel.

## 2. Commandes

JDK 21 obligatoire. Le shell choisit parfois Java 8 : définir `JAVA_HOME` avant
toute commande. `gradlew` n'est pas versionné tant que PR-02 n'est pas fusionnée
(il est ignoré par un `.gitignore` global). Il faut donc soit une copie locale de
`gradlew`, soit Gradle 9.5.1 installé.

| But | Commande |
|---|---|
| Compiler Core | `./gradlew :genesis-core:compileJava` |
| Tests rapides, sans ressource externe (38 tests verts au 20/12) | `./gradlew :genesis-core:test --tests 'engine.*' --tests 'utils.*' --tests 'org.labs.genesis.config.*'` |
| Lancer l'IDE avec le plugin | `./gradlew :genesis-intellij:runIde` |
| Lancer la CLI | `./gradlew :genesis-cli:runGenesisCLI` |

Ces tests exigent une ressource externe : vérifier leurs prérequis avant de les
lancer et ne pas les considérer comme cassés s'ils échouent sans elle.

- `database.TableMetadataTest*` : une base de données réelle.
- `project.GenesisCoreTest` : bases et chemins locaux.
- `merge.MergeTest` et `sub.PostGenerationTest` : un projet généré sur le poste
  d'un stagiaire (`/home/itu-chan-alex/...`). Ils échouent ailleurs.
- `frontend.FrontEndTest` et
  `org.labs.genesis.connexion.ScriptDatabaseGenerationTest` : des chemins ou des
  connexions locaux.
- Appels LLM : `genesis-core.properties`, ignoré par Git, et un exemple dans
  `genesis-core.properties.example`.

Sur d'autres branches :

- **API**, sur la branche d'intégration : `./gradlew :genesis-api:bootJar`.
- **VS Code** : suivre `genesis-sdk-web/_docs/conventions/compilation.md`. Les
  scripts npm racine `build:vsc` et `build:web` sont cassés.
- **Moteur** (`feat/optim-engine`) : tests `engine.GenesisTemplateEngine*`, tâche
  `perRenderCompatibility`, benchmark opt-in dans `benchmarks/template-engine/`.

Oracle 19c réel ne tourne que sur le Mac de Nomena : voir
`docs/stabilisation/05-integration-continue.md`, section 1.1.

## 3. Méthode de travail

1. **Comprendre avant d'écrire.** Lire le code concerné, ses appelants et ses
   tests. Chercher l'existant (section 4) avant de créer une classe, une
   méthode, une dépendance ou un fichier de configuration.
2. **Faire le plus petit changement qui résout le problème.** Pas de refactoring
   opportuniste, pas de renommage, pas de réorganisation de fichiers. Pas de
   reformatage avant J8 (décision D-06) : il créerait des conflits dans toutes
   les branches ouvertes. Un nettoyage utile mais hors sujet se propose dans
   une PR séparée.
3. **Prouver par un test.** Pour une anomalie, écrire d'abord le test qui
   échoue. Pour un générateur ou un template, comparer les fichiers produits
   avant et après la modification.
4. **Vérifier puis rapporter.** Compiler, lancer les tests ciblés, ouvrir le
   résultat dans le navigateur quand une interface est concernée. Dire ce qui a
   été vérifié et ce qui ne l'a pas été.
5. **Ne rien laisser filer.** Un problème remarqué hors du sujet n'est pas
   corrigé en passant. Le signaler, puis l'inscrire au registre
   (`docs/stabilisation/annexes/A-tracabilite.md`, section 3, numéro `N-xx`
   suivant), en suivant la décision D-09.

## 4. Réutiliser avant d'écrire

| Besoin | Déjà disponible |
|---|---|
| Casse, pluriel, libellé lisible | `org.labs.utils.StringUtils` : `toCamelCase`, `toPascalCase`, `toKebabCase`, `pluralize`, `majStart`, `minStart`, `formatReadable` |
| Lire ou écrire JSON, YAML, ressources | `FileUtils` : `fromJson`, `fromYaml`, `toJson`, `toYaml`, `getFileContent` |
| Écrire un fichier généré sans écraser les modifications de l'utilisateur | `FileUtils.createOrMergeFile`, `MergeTool.merge` (fusion à trois voies JGit) |
| Produire du texte à partir d'un modèle | `GenesisTemplateEngine.render`. Ne pas concaténer du code généré dans le Java. |
| Exécuter ou découper du SQL | `SQLRunner` : `removeComments`, `execute`, `splitClauses`, `extractTableNames` |
| Lire un schéma | Sous-classes de `Database` (`getEntities`, `fetchColumns`, `fetchColumnsFromScript`) et `yaml/constraint-queries.yaml` |
| Savoir si un type est natif d'un SGBD | `NativeDatabaseTypeRegistry` et `json/native-database-types.json` |
| Système, Git, Docker | `EnvironmentUtils`, `GitUtils`, `DockerUtils` |
| Afficher une progression sans dépendre de l'IDE | `ProgressReporter`, avec `NoOpProgressReporter` (tests, CLI) et `IntelliJProgressAdapter` |
| Construire un contexte de test | `utils.TestUtils.createBaseContext` |
| Journaliser | SLF4J (`org.slf4j.Logger`), à partir de PR-25 |

Les configurations (`data_genesis/json`, `data_genesis/yaml`, templates) se
trouvent dans `genesis-core/src/main/resources/data_genesis/`.

## 5. Architecture

- **La donnée avant le code.** Pour ajouter un framework, un langage, un type ou
  une option, compléter d'abord `data_genesis/`. N'écrire du Java que si la
  configuration ne suffit pas. C'est ainsi que Genesis s'étend sans modifier
  l'existant (principe ouvert/fermé).
- **Nouveau SGBD** : une sous-classe de `Database` qui respecte le contrat de la
  classe mère, une entrée dans `databases.json`, un `case` dans
  `DatabaseDeserializer`, ses requêtes dans `constraint-queries.yaml` et un test
  de lecture du schéma.
- **Les dépendances vont des clients vers Core.** CLI, IntelliJ et API dépendent
  de Core, jamais l'inverse. Ne pas ajouter de dépendance d'interface graphique
  dans Core : Swing et FlatLaf y sont déjà une dette.
- **Des clients minces.** La logique métier vit dans Core. IntelliJ et VS Code
  doivent produire le même contexte à partir des mêmes choix. Un formulaire ne
  calcule rien qu'un autre client devrait recalculer.
- **Une responsabilité par classe.** `FrameworkMetadataProvider`,
  `ProjectGenerator` et `Database` dépassent chacune 800 lignes. Ne pas les
  faire grossir : placer la nouvelle logique dans une classe dédiée, appelée
  depuis elles. Les découper demande une PR à part, avec des tests
  d'approbation.
- **Dépendre des abstractions existantes** : `GenesisGenerator`,
  `IFrontendGenerator`, `ProgressReporter`, `IDatabaseEvaluator`. Ne créer une
  interface que pour au moins deux implémentations réelles : pas d'abstraction
  spéculative.
- **Pas de nouvel état statique modifiable.** Passer les valeurs en paramètre ou
  par le contexte.

## 6. Écrire le code

- **Java 21 moderne, dans le code touché** : `record` pour les données
  immuables, expressions `switch`, blocs de texte, `try` avec ressources pour
  JDBC et les fichiers, `Optional` en retour mais jamais en paramètre. Lombok
  est déjà utilisé : suivre le style de la classe modifiée.
- **Lisibilité** :
  - des noms qui disent l'intention et des méthodes courtes ;
  - pas de nombre magique ;
  - pas de code mort ni de code commenté ;
  - un commentaire explique pourquoi, pas ce que fait le code.
  - Suivre la langue des identifiants du package modifié.
- **Rétrocompatibilité** : ce qui fonctionnait doit continuer à fonctionner. Sont
  publics :
  - les signatures publiques de Core, appelées par les clients ;
  - les clés YAML et JSON, présentes dans les configurations des utilisateurs ;
  - le format de `genesis-context.json` ;
  - les fichiers générés.

  On ajoute (surcharge, champ optionnel avec une valeur par défaut) plutôt que
  de modifier ou supprimer.
- **Exceptions** :
  - ne pas ajouter de `throws Exception` : on en compte déjà 225 ;
  - lever une exception précise, avec son contexte (SGBD, table, colonne ou
    fichier) et sa cause ;
  - jamais de `catch` vide, d'exception avalée ou de `printStackTrace` ;
  - une erreur de l'utilisateur (connexion refusée, YAML invalide) doit produire
    un message qu'il comprend.
- **Journaux : SLF4J uniquement** (décision D-10).
  - Dans le code nouveau ou modifié :
    `private static final Logger log = LoggerFactory.getLogger(MaClasse.class);`
  - Messages paramétrés (`log.info("Table {} lue", table)`), pas de
    concaténation. L'exception va en dernier argument.
  - Niveaux : `error` pour une opération qui échoue, `warn` pour une
    opération dégradée qui continue, `info` pour une étape de génération,
    `debug` pour le détail.
  - Jamais de nouveau `System.out`, `System.err` ni `printStackTrace` dans
    Core : un contrôle de CI le refuse dès PR-25. Les questions et résultats
    affichés à l'utilisateur de la CLI ne sont pas des journaux.
  - Core ne déclare que `slf4j-api`, jamais une implémentation.
  - Ne journaliser ni mot de passe, ni clé, ni chaîne de connexion complète.

## 7. Tester

- JUnit 5, AssertJ et Mockito sont déjà disponibles : ne pas ajouter d'autre
  bibliothèque de test sans raison.
- Un test vérifie un seul comportement, en trois temps : préparer, agir,
  vérifier.
- Un test de base de données démarre sa base (Testcontainers, à partir de
  PR-10) ou s'ignore explicitement quand elle manque. Il ne suppose jamais une
  base installée sur le poste.
- Une référence approuvée (sortie générée attendue) ne se met à jour qu'après
  lecture du diff.
- Ne jamais désactiver, supprimer ou affaiblir un test pour obtenir du vert. Un
  `@Disabled` cite son issue.
- Comparer les sorties avant les vitesses. Ne pas modifier le moteur ni les
  templates de production pour favoriser un benchmark.

## 8. Git et pull requests

Les règles complètes sont dans `docs/stabilisation/01-regles-de-contribution.md`.
L'essentiel :

- une branche `<type>/<issue>-<sujet>` depuis `dev`, une PR vers `dev`, un seul
  sujet, moins de 400 lignes visées ;
- des commits en français, à l'infinitif ;
- ne jamais committer de secret (`genesis-core.properties`, `.env`, mots de
  passe), d'artefact (`build/`, `generated/`, `output/`, `hs_err_pid*`,
  `replay_pid*`) ni le fichier d'un autre ;
- préserver les modifications et l'index existants de l'utilisateur ;
- ne committer, pousser, fusionner ou ouvrir une PR que sur demande explicite de
  Nomena.

## 9. Sécurité

Le dépôt est public. Signaler une faille à Nomena **avant** de choisir une
correction.

Faiblesses connues :

- Le moteur réinterprète les valeurs substituées, sans limite de récursion : une
  valeur qui se référence elle-même peut bloquer le rendu. Templates et données
  ne sont pas isolés : ne pas les traiter comme une entrée sûre.
- Le mot de passe JDBC est écrit dans `genesis-context.json` (issue N-01,
  PR-14).

Règles pour le code nouveau ou modifié :

- Passer les valeurs SQL par `PreparedStatement`. Mettre les identifiants entre
  guillemets selon le SGBD : ils viennent des métadonnées.
- Le code généré ne contient aucun secret.

## 10. Où trouver quoi

- Feuille de route et plan des PR : `docs/ROADMAP-STABILISATION.md`, puis
  `docs/stabilisation/`.
- Stratégie de tests (paliers L0 à L5, base Bibliothèque) :
  `docs/stabilisation/04-strategie-de-tests.md`.
- Base de test : `sample-db/bibliotheque/README.md`.

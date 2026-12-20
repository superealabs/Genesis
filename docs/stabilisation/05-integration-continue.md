# 05 · Intégration continue

[Retour à la feuille de route](../ROADMAP-STABILISATION.md)

Ce document décrit la CI de Genesis : où elle s'exécute, quels workflows existent, quels checks bloquent une PR, comment la sécuriser et dans quel ordre la construire. Ce qui est testé et pourquoi est expliqué dans la [stratégie de tests](04-strategie-de-tests.md).

**État au 20 décembre 2026 : aucune CI.** Le dossier `.github/` ne contient que `dependabot.yml`.

---

## 1. Architecture retenue (décision D-02)

```mermaid
flowchart LR
  PR["Pull Request"] --> H["Runners GitHub<br/>ubuntu-24.04<br/>L0, L1 (Oracle Free 23ai), L2, L3 messages, L4/L5 sélectionnés"]
  H --> G{"CI / gate"}
  G -->|vert| M["Fusion"]
  M --> D["Push sur dev"]
  D --> H2["Runners GitHub<br/>matrice de base, IDE installés"]
  N["Planification nocturne"] --> H2
  N --> W["windows-2025 / macos<br/>échantillon L4"]
  O["Point de contrôle Oracle<br/>PR étiquetée oracle-19c, fin de J1, version candidate"] --> MAC["Mac de Nomena, hors CI<br/>Oracle 19c réel dans Docker"]
  MAC -->|rapport| C["Commentaire sur la PR"]
```

| Exécuteur | Rôle | Pourquoi |
|---|---|---|
| **Runners hébergés par GitHub** (`ubuntu-24.04`) | Toute l'automatisation : chaque PR, la matrice de base après fusion, la campagne nocturne, y compris les tests d'interface IntelliJ et VS Code sous écran virtuel (`xvfb-run`). | Gratuits et sans limite de minutes pour un dépôt public, propres à chaque exécution, Docker disponible pour Testcontainers. |
| **Runners Windows et macOS hébergés** | Échantillon nocturne L4 : génération et compilation Spring REST + Vue et .NET REST. | Les utilisateurs génèrent aussi sous Windows : chemins, fins de ligne CRLF, scripts `.bat`. |
| **Mac de Nomena** (manuel, hors CI) | Oracle 19c réel, aux points de contrôle de la section 1.2. | Aucune image Oracle 19c ne peut être utilisée librement sur un runner GitHub. Une image construite soi-même ne doit pas être redistribuée. |

### 1.1. Oracle 19c sur le Mac de Nomena

Oracle 19c est la version que les utilisateurs de Genesis ont en production. Oracle Free 23ai la remplace dans chaque exécution automatique parce qu'elle démarre vite et s'utilise librement. Mais 23ai accepte des syntaxes que 19c refuse (`BOOLEAN`, `IF NOT EXISTS`…) et ses vues de dictionnaire ont évolué. Un contrôle sur une vraie 19c reste donc nécessaire, à des moments choisis.

| Élément | Valeur retenue |
|---|---|
| Machine | MacBook Pro M3 Pro, 36 Go de RAM, Docker Desktop. Réserver à Docker au moins 4 cœurs et 8 Go de RAM. |
| Image | Construite une seule fois avec les scripts officiels d'Oracle (`oracle/docker-images`, dossier `OracleDatabase/SingleInstance`) et l'archive **Oracle Database 19c (19.19) pour Linux ARM (aarch64)** téléchargée sur le site d'Oracle. Elle s'exécute nativement sur Apple Silicon, sans émulation. Étiquette locale : `oracle/database:19.19.0-ee`. |
| Licence | Le téléchargement exige un compte Oracle et l'acceptation de la licence OTN, qui couvre le développement et les tests internes, pas la redistribution. **L'image n'est jamais poussée** sur `ghcr.io`, Docker Hub ou un autre registre. |
| Données | Volume Docker nommé pour `/opt/oracle/oradata`. La base est créée une fois (compter 20 à 40 minutes), puis Bibliothèque est chargée dans une PDB `BIBLIO` par le script de PR-13. Les campagnes suivantes réutilisent ce volume. |
| Connexion des tests | Les tests Oracle de L1 et les cas L4/L5 acceptent une base existante à la place du conteneur Testcontainers, par trois variables d'environnement : `GENESIS_ORACLE_URL`, `GENESIS_ORACLE_USER`, `GENESIS_ORACLE_PASSWORD`. Le mot de passe est un mot de passe de test local, jamais committé. |
| Procédure | Écrite dans `sample-db/bibliotheque/oracle/README.md` par PR-13 : construction de l'image, création du volume, chargement, lancement de la campagne. N'importe quel contributeur peut la rejouer sur sa propre machine (archive x86-64 sur un PC). |

### 1.2. Quand lancer Oracle 19c

| Moment | Qui | Bloquant |
|---|---|---|
| PR qui touche la lecture Oracle (`OracleDatabase.java`, requêtes de contraintes, `sample-db/**` côté Oracle) ou les templates SQL propres à Oracle | Le relecteur pose l'étiquette `oracle-19c`. Nomena lance la campagne sur la branche de la PR. | Oui. Nomena, propriétaire de `genesis-core` dans CODEOWNERS, n'approuve qu'après avoir publié le résultat en commentaire. |
| Fin de J1, montée du pilote `ojdbc` (J7), version candidate (J8) | Nomena | Oui, c'est un critère de sortie du jalon. |

```sh
gh pr checkout 1234
docker start genesis-oracle19c
export GENESIS_ORACLE_URL=jdbc:oracle:thin:@//localhost:1521/BIBLIO
# GENESIS_ORACLE_USER et GENESIS_ORACLE_PASSWORD viennent du fichier local non versionné
./gradlew :genesis-core:integrationTest --tests '*Oracle*'
gh pr comment 1234 --body-file genesis-core/build/reports/oracle19c/resume.md
```

Les noms exacts de la tâche et du résumé sont fixés par PR-13.

**Limite assumée** : une seule personne exécute ce contrôle. Si Nomena est indisponible, une PR étiquetée `oracle-19c` attend, ou bien la PR indique explicitement que le risque est accepté et le contrôle est fait à la fin du jalon.

---

## 2. Pas de runner auto-hébergé

Le Mac n'est **pas** enregistré comme runner GitHub Actions :

- sur un dépôt public, une PR venue d'un fork pourrait faire exécuter son code sur la machine ;
- un portable en veille ou hors réseau bloquerait les workflows qui l'attendent ;
- la machine contient des données personnelles et des accès qui n'ont rien à faire dans une CI.

Il n'exécute donc que du code que Nomena a lu, lancé à la main. Le réglage du dépôt R-4 s'applique à tous les workflows : approbation obligatoire des workflows de contributeurs externes, `GITHUB_TOKEN` en lecture seule par défaut.

Si une machine dédiée devient nécessaire plus tard, elle suivra les règles habituelles : mode éphémère, jamais de déclencheur `pull_request` ni `pull_request_target`, lancement sur une PR seulement après lecture du code et approbation d'un environnement protégé.

---

## 3. Checks obligatoires

Le ruleset de chaque branche partagée exige **un seul check : `CI / gate`**. Cette tâche attend toutes les autres et échoue si l'une a échoué. Une tâche ignorée parce que rien ne la concerne est acceptée.

Pourquoi un seul check : si l'on rendait obligatoires dix tâches dont certaines sont filtrées par chemin, une PR qui ne déclenche pas l'une d'elles resterait bloquée indéfiniment en « Expected — Waiting for status ». Le motif `gate` évite ce piège.

---

## 4. Les workflows

| Fichier | Déclencheurs | Exécuteur | Contenu | Bloquant |
|---|---|---|---|---|
| `ci.yml` | `pull_request`, `merge_group`, `push` sur les branches partagées | GitHub | L0, L1, L2, L3 (messages, empaquetage), L4/L5 sélectionnés, secrets, revue des dépendances, `gate` | Oui |
| `codeql.yml` | `pull_request`, `push` sur `dev`, hebdomadaire | GitHub | Analyse CodeQL Java/Kotlin et JavaScript/TypeScript | Oui pour les alertes « élevée » et « critique » nouvelles |
| `apres-fusion.yml` | `push` sur `dev` | GitHub | Matrice de base complète (section 7.3 de la stratégie), installation des deux IDE | Bloque les fusions suivantes (règle « `dev` rouge ») |
| `nuit.yml` | `schedule` à 22 h UTC (1 h à Antananarivo), `workflow_dispatch` | GitHub (Linux, Windows, macOS) | Triplets d'options, générateurs `isProd: false`, interfaces IDE, Firefox et WebKit | Ouvre ou met à jour une issue `nuit-rouge` |
| `images-bibliotheque.yml` | `push` sur `dev` qui touche `sample-db/**`, `workflow_dispatch` | GitHub | Construit et publie les images pré-chargées PostgreSQL, MySQL et SQL Server sur `ghcr.io` | — |
| `livraison.yml` | `push` d'un tag `v*` | GitHub | Construit CLI, JAR API, VSIX et ZIP IntelliJ, calcule les empreintes, crée la *release* en brouillon. La publication sur les Marketplaces passe par l'environnement `publication` (approbation manuelle). | — |

### 4.1. Squelette de `ci.yml`

Cible à atteindre au fil des jalons. Les versions d'actions sont à **épingler par SHA complet**. Dependabot est suspendu jusqu'à J8 (#322) : d'ici là, ces SHA se montent à la main, avec l'empreinte vérifiée sur la release de l'action.

La version réellement en place est `.github/workflows/ci.yml` (PR-03). Elle diffère de ce squelette sur trois points :

- **trois exécutions Gradle séparées** (tests de Core, CLI, plugin IntelliJ) tant que N-24 n'est pas corrigé par PR-08 ;
- **tests de Core en liste explicite** (7 classes portables) jusqu'à PR-04 ;
- **gitleaks lancé en ligne de commande**, binaire officiel à l'empreinte vérifiée : `gitleaks-action` exige une licence pour les dépôts d'organisation.

`verifyPlugin` vérifie le plugin contre l'IDE de compilation (`ides { current() }`). Les bornes 251 à 262 arrivent avec PR-40b.

```yaml
name: CI

on:
  pull_request:
  merge_group:
  push:
    branches: [dev, main, spring-mvc, "integration/**"]

permissions:
  contents: read

concurrency:
  group: ci-${{ github.event.pull_request.number || github.ref }}
  cancel-in-progress: ${{ github.event_name == 'pull_request' }}

jobs:
  l0-build:
    name: L0 · build et tests unitaires
    runs-on: ubuntu-24.04
    timeout-minutes: 30
    steps:
      - uses: actions/checkout@v4
      - uses: gradle/actions/wrapper-validation@v4
      - uses: actions/setup-java@v4
        with: { distribution: temurin, java-version: "21" }
      - uses: gradle/actions/setup-gradle@v4
      - run: ./gradlew build :genesis-intellij:verifyPlugin --continue
      - uses: actions/upload-artifact@v4
        if: always()
        with: { name: l0-rapports, path: "**/build/test-results/**/*.xml", retention-days: 14 }

  l0-secrets:
    name: L0 · secrets
    runs-on: ubuntu-24.04
    steps:
      - uses: actions/checkout@v4
        with: { fetch-depth: 0 }
      - uses: gitleaks/gitleaks-action@v2

  dependances:
    name: Revue des dépendances
    if: github.event_name == 'pull_request'
    runs-on: ubuntu-24.04
    steps:
      - uses: actions/checkout@v4
      - uses: actions/dependency-review-action@v4
        with: { fail-on-severity: high }

  l1-schema:
    name: L1 · ${{ matrix.sgbd }}
    needs: l0-build
    runs-on: ubuntu-24.04
    timeout-minutes: 30
    strategy:
      fail-fast: false
      matrix:
        sgbd: [pg16, mysql84, mssql2022, oraclefree23]
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with: { distribution: temurin, java-version: "21" }
      - uses: gradle/actions/setup-gradle@v4
      - run: ./gradlew :genesis-core:integrationTest -Pgenesis.sgbd=${{ matrix.sgbd }}

  selection:
    name: Sélection des cas L4/L5
    needs: l0-build
    runs-on: ubuntu-24.04
    outputs:
      cas: ${{ steps.sel.outputs.cas }}
    steps:
      - uses: actions/checkout@v4
        with: { fetch-depth: 0 }
      - uses: actions/setup-java@v4
        with: { distribution: temurin, java-version: "21" }
      - uses: gradle/actions/setup-gradle@v4
      - id: sel
        run: |
          base="${{ github.event.pull_request.base.sha || github.event.before }}"
          ./gradlew -q :genesis-e2e:selectCases -Pmode=pr -Pbase="$base" > cas.json
          echo "cas=$(cat cas.json)" >> "$GITHUB_OUTPUT"

  l4-l5:
    name: L4/L5 · ${{ matrix.cas }}
    needs: [selection, l1-schema]
    if: needs.selection.outputs.cas != '[]'
    runs-on: ubuntu-24.04
    timeout-minutes: 45
    strategy:
      fail-fast: false
      matrix:
        cas: ${{ fromJSON(needs.selection.outputs.cas) }}
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with: { distribution: temurin, java-version: "21" }
      - uses: gradle/actions/setup-gradle@v4
      - run: ./gradlew :genesis-e2e:runCase --case "${{ matrix.cas }}"
      - uses: actions/upload-artifact@v4
        if: always()
        with: { name: "diag-${{ matrix.cas }}", path: test-reports/, retention-days: 14 }

  gate:
    name: gate
    if: always()
    needs: [l0-build, l0-secrets, dependances, l1-schema, selection, l4-l5]
    runs-on: ubuntu-24.04
    steps:
      - name: Vérifier que rien n'a échoué
        env:
          NEEDS: ${{ toJSON(needs) }}
        run: |
          echo "$NEEDS" | jq -e 'all(.[]; .result == "success" or .result == "skipped")'
```

Les tâches `l0-sdk-web`, `l2-api` et `l3-vscode` (avec `xvfb-run`) s'ajoutent sur la branche API par PR-60 et PR-63. Elles arrivent dans `dev` avec PR-67. Les tâches `site-nuxt` et `siteback` arrivent avec PR-70.

### 4.2. Contrôler une PR sur Oracle 19c

Hors CI, sur le Mac de Nomena : voir la [section 1.2](#12-quand-lancer-oracle-19c).

---

## 5. Accélérer sans tricher

| Technique | Effet |
|---|---|
| Cache Gradle (`gradle/actions/setup-gradle`), npm (`actions/setup-node` avec `cache`), Maven et NuGet dans `genesis-e2e` | Pas de téléchargement des dépendances à chaque exécution |
| Images Bibliothèque pré-chargées (`ghcr.io`) | Démarrage de la base en secondes au lieu d'un chargement de 282 246 lignes |
| Un conteneur SGBD partagé par tâche pour les lectures, une copie par scénario d'écriture | Moins de démarrages sans partage d'état modifiable |
| Sélection des cas affectés (`impact.yaml`) et couverture par paires sur PR | Le nombre de cas L4/L5 d'une PR reste borné |
| `concurrency` avec annulation des exécutions périmées d'une même PR | Les ressources servent au dernier commit |
| Merge queue (Q-04) | Teste chaque PR sur le `dev` le plus récent sans demander à l'auteur de remettre sa branche à jour |

**Interdits** : relancer un test jusqu'à ce qu'il passe, exclure un test rouge pour accélérer, utiliser `-DskipTests` ou `--no-verify` dans un parcours qualifiant.

**Budget de temps** : objectif inférieur à 30 minutes sur PR, mesuré dès PR-23 puis publié dans le résumé de chaque exécution. Sur le plan gratuit, une organisation peut exécuter 20 tâches simultanées sur les runners GitHub. Si la matrice d'après-fusion dépasse deux heures, on la découpe en plusieurs tâches parallèles, plutôt que de réduire la couverture.

---

## 6. Qualité du code

| Outil | Ce qu'il contrôle | Introduit par | Bloquant |
|---|---|---|---|
| Compilation et tests (`./gradlew build`) | Le code compile, les tests de catégorie A passent | PR-03 | Oui |
| `gitleaks` + *push protection* GitHub | Secrets dans le code et l'historique de la PR | PR-03, R-5 | Oui |
| CodeQL (Java/Kotlin, JavaScript/TypeScript) | Injections, désérialisation, chemins, XSS… | PR-03 | Oui pour les nouvelles alertes élevées et critiques |
| `dependency-review-action` | Dépendance ajoutée avec une vulnérabilité connue ou une licence interdite | PR-03 | Oui (sévérité ≥ élevée) |
| Dependabot (cible `dev`) | Montées de version des dépendances Gradle, Actions, squelettes Angular et React | **Suspendu le 21 décembre 2026** (#322) ; alertes conservées | Réactivé en J8 |
| JaCoCo (Core, API) | Couverture des lignes modifiées, publiée en commentaire de PR | J1 | Non au départ. Bloquant si la couverture des lignes modifiées baisse après J4 |
| `vue-tsc --noEmit`, ESLint (`genesis-sdk-web`) | Types et règles TypeScript/Vue, sans désactiver les contrôles | PR-61 | Oui |
| Plugin Verifier | Compatibilité du plugin avec les versions IntelliJ annoncées | PR-03 | Oui |
| Cliquet des affichages console | Le nombre de `System.out`, `System.err` et `printStackTrace` dans `genesis-core/src/main` ne peut que baisser (D-10) | PR-25 | Oui |

**Pas de formateur automatique (Spotless, Prettier) avant J8** (D-06). Reformater le dépôt maintenant créerait des conflits dans toutes les branches encore ouvertes. Après J8, on l'introduit en un seul commit de reformatage, référencé dans `.git-blame-ignore-revs`.

---

## 7. Construire la CI au fil des jalons

| Jalon | Ce que la CI sait faire à la fin du jalon | PR |
|---|---|---|
| J0 | L0 (build, tests A, `verifyPlugin`), secrets, dépendances, CodeQL, `gate` obligatoire | PR-02 à PR-05 |
| J1 | L1 sur 4 SGBD avec parité JDBC/script. Premier cas L4/L5. `apres-fusion.yml` et `nuit.yml` en place. Image Oracle 19c construite sur le Mac de Nomena et premier contrôle publié. Images Bibliothèque publiées. | PR-10 à PR-13, PR-23, PR-25 |
| J2 | Tests d'approbation, contrôle des directives résiduelles, protocole de mesure du moteur | PR-30, PR-31 |
| J3 | Comparaison dashboard du SQL au navigateur, tests de plateforme IntelliJ, matrice MVC et dashboard | PR-53, PR-55 |
| J4 | L2 (`genesis-api`, contrat REST), L3 VS Code, VSIX construit et installé | PR-60, PR-61, PR-63, PR-64 |
| J5 | Nuxt et Siteback | PR-70 |
| J7 | Variantes de versions (JDK 25, Spring Boot 4.1, .NET 10) dans la matrice | PR-90 à PR-95 |
| J8 | `livraison.yml`, campagne de version candidate | PR-100 |

---

## 8. Rapports

- **Résumé de chaque exécution** (`$GITHUB_STEP_SUMMARY`) : cas prévus, réussis, échoués, bloqués par l'environnement, en quarantaine, exclus, avec un lien vers chaque `diagnostic.json`.
- **Artefacts** : rapports JUnit, diagnostics, journaux de compilation et de démarrage, captures Playwright, diff des tests d'approbation. Conservation : 14 jours sur PR, 90 jours pour `apres-fusion` et `nuit`.
- **Après chaque fusion dans `dev`** : le tableau de résultats de la matrice est publié comme artefact `matrice-<sha>.md`. L'artefact du dernier SHA vert sert de référence à la prochaine comparaison.
- **Aucune donnée sensible dans les rapports** : les journaux sont filtrés (mots de passe de test, jetons), et les captures n'affichent que des données fictives de Bibliothèque.

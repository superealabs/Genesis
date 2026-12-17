# Genesis · Roadmap de stabilisation V2

**18 décembre 2026** · [Dépôt Genesis](https://github.com/superealabs/Genesis) · [Version précédente dans dev](https://github.com/superealabs/Genesis/blob/6dd24b72df1ad0643c64115537c2ccb4b08cf4bf/docs/ROADMAP-STABILISATION.md)

**Objectif** — Fusionner les travaux retenus un à un dans `dev`, vérifier après chaque fusion ce qui vient de changer et ce qui marchait déjà, puis livrer le même ensemble dans `main` par une seule PR. Un développeur doit pouvoir installer Genesis sur une machine vierge, générer son projet depuis IntelliJ ou VS Code et s'en servir avec sa base.

### Par quoi commencer ?

1. **Partager Bibliothèque par une PR dédiée à `dev`.** Préparer les données et la procédure de restauration de la section 1. Un deuxième développeur doit pouvoir refaire les neuf contrôles sans récupérer la configuration du premier.
2. **Corriger les échecs déjà reproductibles sur `dev`.** Commencer par la fuite de mot de passe et la génération sans frontend. Figer ensuite les relations, les colonnes des vues et le contenu d'OpenAPI dans des tests qui échouent aujourd'hui.
3. **En parallèle, débloquer VS Code et l'API** sur leur branche d'intégration ([#307](https://github.com/superealabs/Genesis/issues/307) et [#305](https://github.com/superealabs/Genesis/issues/305)). Préparer les trois autres bases et les tests des deux extensions dès maintenant.
4. **Commencer les fusions fonctionnelles par [#308](https://github.com/superealabs/Genesis/pull/308)**, après vérification des noms physiques. Enchaîner avec le moteur, Spring MVC et le dashboard, puis l'API et ses clients. La section 3 décrit les dépendances et les vérifications qui autorisent chaque passage.

| Pour… | Aller à |
|---|---|
| Refaire l'essai PostgreSQL et préparer le premier partage | [1. Bibliothèque](#bibliotheque) |
| Savoir quelle branche garder, fusionner ou extraire | [2. Inventaire et méthode Git](#branches) |
| Préparer les PR et résoudre les conflits connus | [3. Ordre des fusions](#fusions) |
| Choisir les bases, les frameworks et les options à croiser | [4. Matrice de tests](#matrice) |
| Automatiser les contrôles, du Core aux deux IDE | [5. Tests et outils](#outils) |
| Rejouer les parcours métier après une fusion | [6. Scénarios de non-régression](#parcours) |
| Monter de version sans casser les projets existants | [7. Java, Spring Boot et .NET](#versions) |
| Décider si la version peut partir dans `main` | [8. Livraison](#livraison) |

### Ce que la revue change

Le bilan relie les 679 commits hors fusions et les 134 PR à quatre parcours à préserver. On doit pouvoir partir de l'assistant et retrouver le résultat dans l'application générée, même quand le changement touche plusieurs contributions.

| Travaux décrits dans le bilan | Cas à conserver après chaque intégration |
|---|---|
| Vanille · SGBD, Spring MVC, dashboard, API | Sélectionner des tables, planifier les lots, générer avec Maven et Gradle, comparer l'aperçu aux données affichées. |
| Myah · formulaires, relations, Git, Docker, environnement, dashboard | Configurer deux relations distinctes, modifier un formulaire, livrer le projet via Git et le démarrer avec Compose. |
| Ny Antema · SDK web et VS Code | Installer le VSIX reconstruit, ouvrir l'assistant, reprendre un projet récent et terminer une génération via le JAR embarqué. |
| Tokiniaina · scripts, IA, API formulaires, vitrine | Charger ou produire un script, choisir les champs, régénérer sans perdre un fichier modifié et vérifier le ZIP du Playground. |

Le relevé GitHub compte **18 branches, 7 PR et 29 issues ouvertes**. Cette V2 retient **28 issues**, de [#280](https://github.com/superealabs/Genesis/issues/280) à [#307](https://github.com/superealabs/Genesis/issues/307). [#279](https://github.com/superealabs/Genesis/issues/279) reste hors du périmètre de cette version, sans clôture automatique. Pour planifier le travail, traiter [#307](https://github.com/superealabs/Genesis/issues/307) en priorité haute. On obtient alors 13 P1, 13 P2 et 2 P3 dans le périmètre. Les constats supplémentaires ci-dessous sont à rattacher à un ticket existant ou à ouvrir séparément. Les cases à cocher représentent du travail à réaliser. Les résultats déjà obtenus sont datés et rattachés à un commit.

<a id="bibliotheque"></a>

## 1. Partager Bibliothèque et savoir ce qu'elle permet de vérifier

**Bibliothèque peut servir de jeu d’essai commun. Il reste des blocages dans la génération.** Le 18 décembre, le Core de [`dev` à `6dd24b72`](https://github.com/superealabs/Genesis/commit/6dd24b72) a réellement généré un backend à partir du dump restauré dans PostgreSQL 16.16. L'essai a utilisé un pilote Java temporaire qui appelle `ProjectGenerator.generateProject` directement. Aucun changement dans le code du moteur.

### Résultats mesurés le 18 décembre

| Vérification | Résultat | Ce qu'il reste à faire |
|---|---|---|
| Restauration dans une base vide | 282 246 lignes de tables, 35 tables, 6 vues, 46 clés étrangères. Aucune anomalie sur les 9 règles de `controles.sql`. | Refaire l'import avec un second compte et décliner le jeu sur les trois autres SGBD. |
| Tests Core ciblés | 9 tests de `GenesisTemplateEngineTest` et 5 de `VueParentChildFormTest` réussis sous Java 21. | Étendre les tests de rendu et exécuter les applications. |
| Spring Boot REST 3.3.6, Java 21, Maven, JDBC | Premier essai interrompu sans port frontend. Deuxième essai dans un dossier vide avec `frontendPort="5173"` et frontend toujours désactivé. 331 fichiers, `mvn -B -o -DskipTests package` réussi, JAR démarré en local. | Rendre ce port facultatif. La commande Maven a ignoré les tests du projet généré. |
| Lectures HTTP | **41 listes sur 41** en HTTP 200. Deux objets en première page et `data.page.totalElements` égal au `COUNT(*)` SQL de chacun des 41 objets. OpenAPI répond en HTTP 200. | Comparer aussi les valeurs, l'ordre des pages, les filtres et les projections. |
| Écritures HTTP | Sur `fonction`, création 201, lecture 200, modification 200, relecture de la nouvelle valeur 200, suppression 200, dernière lecture 404. | Étendre aux relations et aux contraintes. Aucune écriture testée sur les autres tables. |
| Lecture hors ligne de `schema.sql` | Le Core retrouve les noms des 35 tables et 6 vues. Les six descriptions de vue sont incorrectes. | Corriger [#298](https://github.com/superealabs/Genesis/issues/298) avant de qualifier une application générée depuis le script. |
| API sur sa propre branche `e73fb148` | `:genesis-api:bootJar` produit le JAR. `RestContractRegressionTest` échoue avec 55 routes attendues et 63 observées. | Revoir les huit écarts de [#305](https://github.com/superealabs/Genesis/issues/305). L'API et le VSIX ne font pas encore partie de ce `dev`. |

Le test du 13 décembre documenté dans le README passait par une API issue de `83d248a3` et un VSIX réparé localement. Les 332 fichiers et les 45 relations de cet essai ne sont pas des seuils pour le Core actuel. Comparer deux générations avec les mêmes options, le même point d'entrée et le même jeu de données. Aucune validation des deux IDE, des autres SGBD, d'une SPA, de Git ou de Docker ne découle de l'essai du 18.

### Ce qui peut bloquer un développeur

| Priorité proposée | Observation sur `dev` | Correction et test qui doit passer |
|---|---|---|
| Bloque le partage d'un projet généré | Le mot de passe JDBC fictif se retrouve en clair dans `genesis-context.json`, champ `database.credentials.pwd`. La configuration `.env` de [#309](https://github.com/superealabs/Genesis/pull/309) ne suffit donc pas. | Créer un ticket dédié lié à [#289](https://github.com/superealabs/Genesis/issues/289). Exclure la valeur de la sérialisation, redemander le secret à la reprise ou le résoudre à l'exécution. Tester lecture d'un ancien contexte puis réécriture sans secret. Contrôler aussi ZIP, Git, images et journaux. |
| Bloque le backend seul via le Core | `FrontendGenerationModel.java:27` appelle `Integer.parseInt` sur un port nul dans `GenesisContextBuilder`. 328 fichiers restent après l'échec. | Ne construire la configuration frontend que si elle est demandée. Tester port absent, vide, invalide et valide, frontend activé puis désactivé. En cas d'échec, conserver intact le dernier projet publié. Vérifier les deux IDE séparément. |
| Fausse la sélection des relations | `autoDetectRelationParameters()` donne **41 relations pour 46 contraintes** en JDBC. Même nombre en mode script. | Suivre chaque contrainte par son nom et ses extrémités. Réparer les quatre omissions de noms physiques avec [#280](https://github.com/superealabs/Genesis/issues/280) et traiter l'auto-référence séparément. |
| Bloque les vues en mode script | `buildViewsFromScript` fournit seulement `id` pour chaque vue. | Avec [#298](https://github.com/superealabs/Genesis/issues/298), comparer noms, types, ordre et alias aux métadonnées réelles. Si la projection est indéterminable, indiquer la vue et empêcher une génération erronée. |
| Dégrade la documentation de l'API | La balise `{{#unless` subsiste dans 20 contrôleurs et apparaît 41 fois dans la réponse OpenAPI. | Rattacher à [#291](https://github.com/superealabs/Genesis/issues/291). Identifier le template ou le bloc non pris en charge et vérifier le texte des opérations après rendu, sans interdire les expressions légitimes des frameworks clients. |

**Les cinq relations manquantes** sont `animation → type_animation`, `edition → format_livre`, `exemplaire → ligne_commande`, `indexation → mot_cle` et `categorie → categorie`. Dans `TableMetadata.fetchForeignKeys`, vérifier la conversion des noms en camelCase avant comparaison au nom SQL. Le test d'inégalité entre parent et enfant écarte la dernière relation. Proposer le parent de catégorie sans récursion infinie. Les 46 contraintes doivent rester traçables, y compris lorsqu'un utilisateur choisit de ne pas générer une relation.

| Vue | `v_catalogue` | `v_frequentation` | `v_impayes` | `v_popularite` | `v_retards` | `v_stock` |
|---|---:|---:|---:|---:|---:|---:|
| Colonnes PostgreSQL | 4 | 6 | 3 | 4 | 8 | 7 |
| Colonnes déduites du script | 1 | 1 | 1 | 1 | 1 | 1 |

**Attention à la date.** Les 1 005 retards du 13 décembre 2026 sont reproductibles avec la date fixe de `controles.sql`. La vue `v_retards` utilise `CURRENT_DATE` et renvoie 1 617 lignes le 18 décembre. Les 40 autres totaux concordent avec le CSV d'origine. Garder `validation.csv` comme historique. Pour la recette en direct, relever la date du serveur et comparer SQL, HTTP et écran le même jour, sur le même état des données. Relancer le cas si la date change pendant la mesure.

### Première PR vers `dev` · uniquement les données et la notice

- [ ] Relire les données déclarées fictives et les métadonnées du dump. Ne sélectionner que `bibliotheque.dump`, `schema.sql`, `controles.sql`, `validation.csv`, `resultats.txt` daté et un `README.md` portable dans `sample-db/bibliotheque/`. Ajouter `MCD.html` après contrôle de son contenu. Joindre les empreintes SHA-256.
- [ ] Retirer de la notice les chemins personnels, l'ancien paquet de démonstration, les références aux fichiers exclus et les identifiants locaux. Distinguer l'installation de PostgreSQL, la restauration des données et la génération. Indiquer que `schema.sql` contient la structure seule.
- [ ] Ne joindre ni autre dump, ni configuration privée, ni sortie de génération. Examiner `git diff --cached --name-status` et le contenu de l'archive avant la PR. Tester sur un clone neuf.
- [ ] Ajouter un test d'intégration reproductible sous JUnit 5 dans une PR suivante. Il construit le contexte décrit ci-dessous, lance le Core puis le JAR et publie les résultats HTTP expurgés. Le pilote temporaire utilisé pour la revue reste à transformer en test du dépôt.

Depuis `sample-db/bibliotheque/`, utiliser les outils PostgreSQL 16 et un compte local autorisé à créer une base. Ces commandes s'arrêtent si le nom est déjà pris. Choisir alors un nouveau nom de base vide.

```sh
set -eu
base="biblio_recette_$(date +%Y%m%d%H%M%S)"
createdb "$base"
pg_restore --exit-on-error --no-owner --no-privileges -d "$base" bibliotheque.dump
psql -X -v ON_ERROR_STOP=1 -d "$base" -f controles.sql
psql -X -d "$base" -c 'SELECT CURRENT_DATE, count(*) FROM public.v_retards'
printf 'Base de recette créée = %s\n' "$base"
```

Empreinte SHA-256 du dump testé · `2f91b2a18231ff9de1995ecd0e14fde3e06f224c72274f91ee34a687cf117c91`.

Pour refaire la génération, choisir PostgreSQL, schéma `public`, Spring Boot REST 3.3.6, Java 21, Maven, groupe `org.demo`, projet `bibliotheque` et un port libre. Désactiver sécurité, cache, cloud, Git, Docker et frontend. Choisir `hibernateDdlAuto=none` et générer la structure, Model, DAO, Service et Controller pour les 41 objets. Dans le pilote Core, renseigner provisoirement le port frontend du second essai. Appeler chaque route du CSV avec `?page=0&size=2` sous le chemin de l'application. À la fin, arrêter le JAR et supprimer uniquement la base jetable créée pour cet essai.

<a id="branches"></a>

## 2. Décider du sort de chaque branche avant de la fusionner

Les SHA ci-dessous proviennent des têtes distantes relevées avec `gh` le 18 décembre. Dans la suite, **branche API** désigne `integration/genesis-vsc_and_genesis-api`. Les intégrations intermédiaires servent à tester des fonctionnalités interdépendantes. Toutes les fonctionnalités retenues passent ensuite par `dev`.

| Branche | SHA | Ce qu'on en fait |
|---|---|---|
| `dev` | `6dd24b72` | Point de départ des correctifs communs. Protéger Git [#193](https://github.com/superealabs/Genesis/pull/193), Docker [#232](https://github.com/superealabs/Genesis/pull/232), formulaires [#258](https://github.com/superealabs/Genesis/pull/258), scripts [#262](https://github.com/superealabs/Genesis/pull/262), [#263](https://github.com/superealabs/Genesis/pull/263), [#264](https://github.com/superealabs/Genesis/pull/264) et configuration d'environnement [#309](https://github.com/superealabs/Genesis/pull/309). |
| `main` | `9ec7fc99` | Examiner ses 53 commits propres, reporter leurs effets utiles dans `dev`, puis recevoir la version validée. |
| `fix/multi-foreign-key-same-table-support` | `0fa6ec2c` | [#308](https://github.com/superealabs/Genesis/pull/308) vers `dev`. Conserver les deux sélecteurs indépendants dans Vue, Angular et React. |
| `feat/optim-engine` | `41b550c4` | Préparer la PR du ticket [#306](https://github.com/superealabs/Genesis/issues/306) vers `dev` avec les correctifs de rendu présents sur les autres branches. |
| `spring-mvc` | `9bee40cf` | Réunir Thymeleaf, Maven, Gradle, le dashboard et ses tests. Une seule PR de cette branche vers `dev`. |
| `feat/dashboard-spring` | `29310678` | Travail déjà repris par [#277](https://github.com/superealabs/Genesis/pull/277). Vérifier l'équivalence avant de fermer [#276](https://github.com/superealabs/Genesis/pull/276), qui vise le moteur. |
| `feat/dashboard-backend` | `6a581077` | Porter les apports utiles de `7d5d3194` et `ce84d780` par PR vers `spring-mvc`. Inventorier aussi les chemins REST et .NET. |
| `integration/genesis-vsc_and_genesis-api` | `e73fb148` | Réparer API et VSIX, intégrer la chaîne SQL, puis soumettre l'ensemble à `dev` après Spring MVC. |
| `feat/add_script_analyser` | `cb2d0ebf` | [#270](https://github.com/superealabs/Genesis/pull/270) vers la branche API. Validation du dialecte dans le Core commun. |
| `feat/api_script_mode` | `b3c47221` | [#271](https://github.com/superealabs/Genesis/pull/271) après [#270](https://github.com/superealabs/Genesis/pull/270). Quatre routes et gestion des changements de source. |
| `feat/api_scriptIA_generation` | `04f6b372` | [#273](https://github.com/superealabs/Genesis/pull/273) après [#271](https://github.com/superealabs/Genesis/pull/271). Deux routes de génération assistée. |
| `feat/api_forms_config` | `a9a16af4` | [#272](https://github.com/superealabs/Genesis/pull/272) après [#273](https://github.com/superealabs/Genesis/pull/273). Six routes de configuration des champs. |
| `feat/save_sql_script_in_project` | `54c6eedc` | [#274](https://github.com/superealabs/Genesis/pull/274) après [#272](https://github.com/superealabs/Genesis/pull/272). Conservation du SQL lors de la publication et de la régénération. |
| `fix/model_llm` | `04a9a673` | PR après [#274](https://github.com/superealabs/Genesis/pull/274). Valider uniquement le changement de modèle dans `llm-api-config.json`. |
| `feat/integration_site_vitrine` | `169c89d4` | Extraire le répertoire du site depuis une branche neuve basée sur `dev`, après l'arrivée de l'API. |
| `dev-apj-project` | `8d2868ea` | 55 commits propres par ascendance. Séparer les besoins spécifiques APJ des éventuels correctifs génériques à reporter. |
| `dev-frontend-merge-django` | `8c2a2532` | Un commit de fusion propre. Relire les résolutions manuelles et retester Django avant archivage. |
| `fix-dev-frontend-merge-python` | `d08e3437` | Trois commits propres. Vérifier l'indentation, les relations et la génération Python sur la version intégrée. |

### Mesurer l'écart avant chaque PR

Depuis un clone dédié, vérifier la base sur GitHub et enregistrer les deux SHA. Exemple pour [#308](https://github.com/superealabs/Genesis/pull/308), à adapter à chaque ligne du tableau.

```sh
git fetch origin --prune
gh pr view 308 --json baseRefName,headRefName,headRefOid,mergeable,statusCheckRollup
cible=origin/dev
source=origin/fix/multi-foreign-key-same-table-support
git rev-parse "$cible" "$source"
git merge-base "$cible" "$source"
git rev-list --left-right --count "$cible...$source"
git log --left-right --cherry-pick --oneline "$cible...$source"
git diff --name-status "$cible...$source"
git merge-tree --write-tree --name-only "$cible" "$source"
```

`merge-tree` simule la fusion sans changer les fichiers du développeur. Un code 0 signifie que Git sait assembler les fichiers, 1 signale des conflits. Pour toute autre erreur, corriger la commande ou la récupération des objets avant de conclure. Comparer aussi `git diff cible source` si deux branches ont repris le même travail par des chemins différents. Pour une ancienne fusion, examiner `git show --remerge-diff <sha>`.

| Simulation du 18 décembre | Ce qu'il faut vérifier à nouveau sur les SHA du jour |
|---|---|
| `dev` avec [#308](https://github.com/superealabs/Genesis/pull/308) et `dev` avec `feat/optim-engine` | Aucun conflit pour [#308](https://github.com/superealabs/Genesis/pull/308) ni pour le moteur. Les dix fichiers de [#308](https://github.com/superealabs/Genesis/pull/308) restent à relire. Ces simulations individuelles ne prédisent pas le résultat de leur enchaînement. |
| `dev` avec `spring-mvc` | **10 fichiers en conflit**. Les huit de [#295](https://github.com/superealabs/Genesis/issues/295) concernaient un autre couple de branches. |
| `spring-mvc` avec `feat/dashboard-backend` | Trois conflits dans `style.css`, `TableRenderer.java` et `DashboardVisualComponent.java`. |
| `dev` avec la branche API | Un conflit dans `framework_frontend.yaml`. Sept commits propres à `dev` et 332 à la branche API. Recalculer après le moteur et le dashboard. |
| Branche API avec chacune des cinq PR SQL et `fix/model_llm` | Aucun conflit textuel dans les simulations individuelles. Les branches s'empilent et héritent des commits précédents. |
| `dev` avec `main` | 88 commits propres à `dev` et 53 à `main`. Conflits dans `FrameworkFrontendMetadataProvider.java` et `package.json`. Identifier les changements applicatifs en plus des mises à jour de dépendances. |

### Une PR par correction, une PR par fusion

1. **Préparer la correction sur la bonne base.** Créer une branche courte `codex/…` à partir de la cible à jour. Pour corriger une PR existante, viser sa branche source par une PR distincte. Garder le ticket, le test qui reproduit le défaut et la correction ensemble. Ne jamais pousser une fusion directement sur une branche partagée.
2. **Rejouer la fusion dans un espace isolé.** Pour une résolution complexe, partir de la cible propre et lancer `git merge --no-ff --no-commit <source>`. Lister `git diff --name-only --diff-filter=U`, relire chaque version et préserver les deux comportements attendus. Contrôler `git diff --cached --check` et `git diff --cached --stat` avant de créer le commit de rapprochement. Si la fusion est propre, conserver la PR d'origine et tester son résultat potentiel.
3. **Préserver l'historique des branches empilées.** Privilégier un commit de fusion pour les intégrations. Si la politique impose le squash, comparer les patchs et reporter seulement le changement inédit sur une branche neuve. Lier la PR remplacée, vérifier l'équivalence et ne jamais réécrire de force la branche d'un autre développeur.
4. **Faire relire le résultat.** Ouvrir la PR avec `gh pr create --draft --base <cible> --head <branche>` si elle n'existe pas. Documenter conflits et décisions, joindre la comparaison avant/après et les rapports de tests. Examiner `gh pr checks <numéro> --watch`. Un contrôle de dépendances Gradle vert ne démontre pas que les projets fonctionnent.
5. **Fusionner une seule PR à la fois par cible.** Si la base ou la source avance, recalculer le résultat et rejouer les tests. Après fusion, récupérer le SHA réellement créé, y relancer la campagne de la section 4 et attendre le bilan avant de poursuivre. Conserver le lien ticket → PR → SHA → tests. Vérifier la clôture sur GitHub lorsque la cible intermédiaire diffère de la branche par défaut.
6. **Si une régression arrive dans `dev`**, suspendre les fusions suivantes et reproduire sur le dernier SHA vert puis sur celui en défaut. Ouvrir une PR corrective avec le test ou une PR d'annulation validée. Pour un commit de fusion, vérifier que le premier parent est bien l'ancien `dev` avant `git revert -m 1 <sha>` sur la branche de réparation. Pour un squash, annuler le commit simple. Rejouer la campagne complète du périmètre intégré avant de reprendre.

Les branches historiques restent disponibles jusqu'à la revue de leurs écarts. Pour chaque différence, noter la fonctionnalité, son test, son éventuel équivalent sur `dev` et la décision de reprise. Une fonctionnalité utile fait l'objet d'une PR avec test. Archiver le reste avec un tag vérifié et demander l'accord de l'équipe avant suppression. Ne pas importer les anciens JAR ou fichiers de configuration locaux.

<a id="fusions"></a>

## 3. Dans quel ordre fusionner les travaux ?

**Ordre sur `dev`** — Bibliothèque et CI → correctifs Core → [#308](https://github.com/superealabs/Genesis/pull/308) → moteur → Spring MVC et dashboard → branche API avec VS Code et SQL → site → reprises historiques utiles → maintenance et versions → validation finale. Les PR internes des branches API et MVC peuvent avancer en parallèle. Les points de passage ci-dessous évitent de devoir diagnostiquer plusieurs nouveaux comportements à la fois.

### 3.1. Fiabiliser la génération actuelle avant de changer le moteur

- [ ] **Données et CI.** Après la PR Bibliothèque, installer les tests des sections 4 à 6 par petites PR. Capturer sur `dev` le résultat des parcours déjà disponibles, le manifeste des fichiers générés et les erreurs connues. Ajouter un test rouge qui reproduit chaque défaut avant son correctif.
- [ ] **Secrets et backend seul.** Livrer les deux correctifs distincts de la section 1. Pour [#289](https://github.com/superealabs/Genesis/issues/289), retirer les comptes administrateurs à mot de passe universel des configurations de sécurité et de MVC. Prévoir une initialisation contrôlée quand un secret est fourni, une erreur explicite si nécessaire et la conservation du compte au redémarrage. Vérifier les deux fichiers YAML de nouveau après l'arrivée de Spring MVC.
- [ ] **Noms SQL et schémas.** Avec [#280](https://github.com/superealabs/Genesis/issues/280), conserver les noms physiques de schéma, table et colonne, les délimiter selon le dialecte et réserver les noms transformés aux modèles générés. Avec [#292](https://github.com/superealabs/Genesis/issues/292), créer `public` et `metier` contenant des objets homonymes, changer le `search_path` et demander un schéma explicite, absent, vide, avec underscore puis à droits restreints. Aucune sélection ne doit basculer silencieusement sur un autre schéma.
- [ ] **Relations.** Réparer la relation récursive de `categorie` et les quatre absences identifiées. Vérifier les relations détectées avant et après sauvegarde du projet, la navigation parent/enfant, la sérialisation et le filtrage des listes.
- [ ] **Vues et documentation.** Corriger le Core de [#298](https://github.com/superealabs/Genesis/issues/298) sur `dev` pour tous les clients. Reporter ce changement via la synchronisation de la branche API puis adapter [#271](https://github.com/superealabs/Genesis/pull/271). Corriger les balises résiduelles d'OpenAPI et vérifier leur absence après [#306](https://github.com/superealabs/Genesis/issues/306).
- [ ] **PR [#308](https://github.com/superealabs/Genesis/pull/308).** Repartir de ce `dev` et examiner en particulier `RelationParameter.equals/hashCode`, les champs d'affichage et la création des noms de variables. Ajouter en dehors de Bibliothèque une table `transfert` avec `source_id` et `destination_id` référençant chacune `bibliotheque.id`. Choisir deux sites différents, sauver, rouvrir, inverser les sites et relire les deux valeurs en SQL. Le choix de l'un ne doit pas écraser l'autre. Tester les trois SPA. Extraire les retouches de `docker-configuration.yaml` et `GitConfigurationForm.form` si elles ne servent pas cette correction.

**Avant la PR moteur**, rejouer la génération initiale sans port frontend, le cycle sur `fonction`, les relations et les vues. Les fichiers de contexte doivent pouvoir être relus sans publier de secret. Contrôler les fonctions Git, Docker, formulaires et environnement déjà dans `dev`.

### 3.2. Intégrer le moteur optimisé et conserver le rendu attendu

Pour [#306](https://github.com/superealabs/Genesis/issues/306), préparer une PR qui ne modifie que le moteur, ses tests et les outils de mesure. Garder l'ancien et le nouveau moteur sur les mêmes versions des générateurs et des templates pendant la comparaison.

1. Reprendre `tokenAt`, le curseur de substitution, le cache limité à 128 plans et l'isolation par thread de `41b550c4`. Vérifier le nettoyage en `finally` en cas d'exception et deux rendus concurrents dont les données diffèrent.
2. Récupérer les deux tests de conditions imbriquées de `a7a65085`. Pour une condition externe vraie et interne fausse, le cas de [#306](https://github.com/superealabs/Genesis/issues/306) doit produire `ACD`. Dans `processLoopContent`, retirer au plus un saut initial LF ou CRLF comme dans [#277](https://github.com/superealabs/Genesis/pull/277). Préserver les espaces significatifs. Contrôler l'arbre syntaxique Python et la portée de la deuxième itération.
3. Relancer `perRenderCompatibility` avec `-PreferenceClasses` pointant sur une compilation indépendante de la référence API. Contrôler les empreintes. Refaire les 1 908 comparaisons et qualifier les 278 différences historiques face à l'ancien `dev`, dont 239 entrées volontairement mal formées et 39 autres cas à expliquer. Comparer aussi avec le `dev` du jour.
4. Rejouer les 198 scénarios du corpus et les 250 fichiers de génération. Pour [#291](https://github.com/superealabs/Genesis/issues/291), confronter `85163ac0` et `9bee40cf` puis le candidat. Neutraliser uniquement le répertoire de travail. Comparer contenu, erreurs, indentation, fichiers absents ou en trop. Compiler Java et C#, analyser Python et exécuter les formulaires, détails, tris, listes et cartes Vue.
5. Après validation fonctionnelle, mesurer la même charge sur cinq JVM neuves par version, dans un ordre alterné, sur une machine dédiée. Fixer JDK, mémoire, échauffement, entrées et opérations chronométrées. Publier médianes, dispersion et données brutes. Viser au moins 1,5× sur le panier en deux passes et 5 % de gain par cas de liste sur la référence figée de [#306](https://github.com/superealabs/Genesis/issues/306). Refaire cinq JVM si le ralentissement dépasse à la fois 5 % et 1 µs. Expliquer et résoudre toute régression confirmée. Le gain historique proche de 3,1× du prototype reste à mesurer sur la fusion.

Après la fusion, ouvrir une PR de synchronisation de `dev` vers la branche API et une vers `spring-mvc`. Revoir `GenesisTemplateEngine.java` et `.gitignore` indépendamment si les deux côtés les ont modifiés. Terminer [#306](https://github.com/superealabs/Genesis/issues/306) quand les branches consommatrices ont elles aussi passé les tests.

### 3.3. Réunir le dashboard sur `spring-mvc`

**Éviter deux fusions du même dashboard.** Le relevé montre zéro commit propre à `feat/dashboard-spring` face à `spring-mvc` et des arbres identiques après [#277](https://github.com/superealabs/Genesis/pull/277). Revérifier `git merge-base --is-ancestor` et `git diff --exit-code` sur les deux têtes avant de faire évoluer la branche. Si l'équivalence tient, fermer [#276](https://github.com/superealabs/Genesis/pull/276) avec le lien vers la nouvelle voie d'intégration. Reporter dans [#295](https://github.com/superealabs/Genesis/issues/295) la résolution effective et les preuves de [#291](https://github.com/superealabs/Genesis/issues/291).

1. À partir de `spring-mvc`, porter les ajouts de `feat/dashboard-backend` par PR. Trois commits sont propres par ascendance, dont deux hors fusion. Comparer les deux versions de `DashboardQueryBuilderTest` (189 et 39 lignes), reprendre les cinq cas pertinents et adapter l'ancien usage de `GEOGRAPHY` au modèle disponible. Conserver les tests Spring API et `DotNetApiDashboardMetadataProviderTest`. Vérifier si les implémentations correspondantes sont complètes. Reprendre les améliorations de rendu après comparaison de `TableRenderer`, `DashboardVisualComponent`, `DashboardFrontendMetadataProvider` et des styles.
2. Synchroniser le `dev` qui contient [#308](https://github.com/superealabs/Genesis/pull/308) et le moteur. Résoudre les conflits du tableau ci-dessous puis rejouer les tests des deux branches. Préserver la configuration du wrapper retenue par le projet.
3. Appliquer une PR ciblée par correction du dashboard, dans l'ordre des dépendances de la section 6. Comparer les chiffres avant de juger l'affichage. Livrer les contrôles d'accès avant d'exposer les pages.
4. Ouvrir la PR **`spring-mvc → dev`** avec les rapports Maven et Gradle, dashboard actif puis inactif, les neuf visualisations, les projets REST antérieurs et les deux clients dès qu'ils sont disponibles. Tester l'intégration API en parallèle sur une fusion temporaire. Répéter les essais sur le SHA final de `dev`.

| Fichiers à rapprocher | Comportement à préserver |
|---|---|
| `ProjectGenerationContext.java`, `FrameworkMetadataProvider.java`, `ProjectGenerator.java` | Noms SQL, deux relations vers le même parent, scripts, construction du dashboard, ordre de génération de `.env` et publication des fichiers. |
| `ColumnMetadata.java`, `StringUtils.java` | Type physique et alias, noms de champs stables, typage des filtres. Comparer les sorties avant/après sur les quatre dialectes. |
| `framework-securities.yaml`, `frameworks-mvc.yaml`, `projects.yaml` | Préserver les variantes Maven/Gradle, les secrets externalisés et les formulaires. Charger chaque configuration et générer au moins un projet par variante. |
| `GenesisWizardDialog.java`, `GenesisModuleType.java` | Conserver l'ordre des écrans, la reprise d'un projet et les options Git, Docker et dashboard après retour arrière. |
| `GenesisTemplateEngine.java` si un conflit apparaît après [#306](https://github.com/superealabs/Genesis/issues/306) | Garder l'optimisation validée, les conditions imbriquées et les espaces des boucles. Rejouer le corpus avant la fusion. |

### 3.4. Réparer le VSIX puis intégrer les PR SQL dans l'ordre de leurs commits

Sur la branche API, commencer par [#307](https://github.com/superealabs/Genesis/issues/307) et [#305](https://github.com/superealabs/Genesis/issues/305). **L'ordre des PR est [#270](https://github.com/superealabs/Genesis/pull/270) → [#271](https://github.com/superealabs/Genesis/pull/271) → [#273](https://github.com/superealabs/Genesis/pull/273) → [#272](https://github.com/superealabs/Genesis/pull/272) → [#274](https://github.com/superealabs/Genesis/pull/274) → `fix/model_llm`.** La branche des formulaires hérite de celle de l'IA. Après chaque fusion, vérifier que la suivante n'affiche plus les changements déjà repris. La colonne de droite donne des prévisions à confronter au contrat réel.

| PR ou ticket | Travail à vérifier sur sa branche | Résultat attendu |
|---|---|---|
| [#307](https://github.com/superealabs/Genesis/issues/307) | Restaurer les six sources manquantes, corriger `TS7006` dans `GenesisDropdown.vue`, l'icône, la copie du JAR et l'empaquetage. Effectuer l'installation de la section 5. | Un VSIX produit sans fichier récupéré d'un ancien paquet. |
| [#305](https://github.com/superealabs/Genesis/issues/305) | Comparer chaque méthode, URL, paramètre, statut et forme JSON à `rest-contracts-before.json`. Faire approuver les ajouts légitimes parmi les huit écarts. Provoquer une suppression de route et un renommage JSON dans un test pour vérifier l'alarme. | 55 → 63 si les huit changements sont approuvés. |
| [#270](https://github.com/superealabs/Genesis/pull/270) | Décrire `scriptValidation` dans `databases.json` et partager un analyseur lexical Core entre IntelliJ, CLI et API. Distinguer commentaires, littéraux, identifiants délimités et mots-clés. | 63 routes. Les neuf cas PostgreSQL et leurs variantes dialectales passent. |
| [#271](https://github.com/superealabs/Genesis/pull/271) | [#296](https://github.com/superealabs/Genesis/issues/296) utilise le verrou, le dossier temporaire et les contrôles de collision de `GenerationExecutionService` pour `/api/generator/script/launch`. [#297](https://github.com/superealabs/Genesis/issues/297) ferme les connexions et réinitialise sélections et relations dans `GenerationContextStore`. [#298](https://github.com/superealabs/Genesis/issues/298) reprend les vraies projections des vues. | 63 → 67. Lancer deux générations concurrentes, interrompre une publication puis passer de script A à B, à JDBC et à nouveau au script. Aucun mélange ni résultat partiel. |
| [#273](https://github.com/superealabs/Genesis/pull/273) | [#303](https://github.com/superealabs/Genesis/issues/303) valide la sortie après `clean()`. [#304](https://github.com/superealabs/Genesis/issues/304) borne connexion et lecture dans `LlmApiClient` et masque les détails du fournisseur. Utiliser WireMock local avec SQL valide, texte libre, Markdown vide, refus, réponse lente et erreur 500. | 67 → 69. Les erreurs sont explicites et distinctes des avertissements. Aucun appel payant en CI. |
| [#272](https://github.com/superealabs/Genesis/pull/272) | [#301](https://github.com/superealabs/Genesis/issues/301) distingue filtre absent, vide, table inconnue et sélection précise. [#302](https://github.com/superealabs/Genesis/issues/302) invalide ou revalide `uiType` au changement de source ou quand deux colonnes homonymes changent de type. | 69 → 75. Le formulaire ne contient que les champs demandés. Vérifier la persistance puis le rechargement. |
| [#274](https://github.com/superealabs/Genesis/pull/274) | [#299](https://github.com/superealabs/Genesis/issues/299) préserve un `schema.sql` modifié et réserve atomiquement les noms en mode ajout. [#300](https://github.com/superealabs/Genesis/issues/300) publie le script une seule fois dans le lot de structure de `/api/generator/launch`. | 75. Contrôler le ZIP et le dossier, générer deux fois, tester l'échec et l'absence du script en JDBC. |
| `fix/model_llm` | Examiner le seul apport de `04a9a673` et vérifier modèle, configuration sans clé, simulation de succès et d'indisponibilité. | Contrat inchangé. Tester le choix du modèle depuis le client. |

Les neuf exemples de [#270](https://github.com/superealabs/Genesis/pull/270) doivent couvrir les six constructions à refuser en PostgreSQL (`INT UNSIGNED`, `INT IDENTITY`, `keycode VARCHAR2`, `CREATE TEMPORARY TABLE … NUMBER`, `ALTER TABLE … NUMBER`, `DOUBLE` isolé) et les trois cas à accepter (`DEFAULT 'AUTO_INCREMENT'`, `"full name"`, `macaddr8`). Exécuter les exemples contrôlés dans une base jetable du dialecte concerné. Comparer la décision du parseur à celle du serveur.

**Avant `integration/genesis-vsc_and_genesis-api → dev`**, reprendre le `dev` qui contient Spring MVC. Fusionner `framework_frontend.yaml` entrée par entrée, préserver options et contrats des trois SPA et vérifier qu'aucun ancien moteur ne revient. Écarter des changements publiés les journaux `hs_err_pid*` et `replay_pid*`, `tatus`, `text.txt` et le fichier parasite dont le nom commence par `.java contient aussi`. Vérifier les exclusions Git. Installer les deux extensions, générer par les deux sources et comparer les options exposées, le plan, les fichiers et le comportement des applications.

### 3.5. Extraire la vitrine sans réintroduire son ancienne copie de l'API

- [ ] Sur une nouvelle branche issue du `dev` intégrant l'API, reprendre uniquement `git restore --source=origin/feat/integration_site_vitrine -- genesis-sdk-web/genesis-web-site-vitrine/`. Contrôler avec `git status --short --untracked-files=all` puis la liste des fichiers indexés. Ne pas ramener le SDK parent, les modifications racine ou une configuration de déploiement privée.
- [ ] Dans `Siteback/Siteback/.../AdminService.java`, rétablir l'enregistrement des jetons de confirmation et de session, actuellement commenté vers les lignes 133–134. Corriger le calcul d'expiration de session vers la ligne 183 avec `dureeSession()`. Vérifier aussi `/admin/parametres` et la séparation entre durée du code et durée de session.
- [ ] Tester Siteback avec Spring Boot Test, une horloge contrôlée et un serveur SMTP local. Rejouer connexion, mauvais code, code expiré, usage unique, session valide puis expirée, déconnexion et accès non autorisé. Aucun code ou jeton dans les traces.
- [ ] Construire Nuxt 4 avec le gestionnaire du fichier de verrouillage. Sous Playwright, passer du français à l'anglais, utiliser le Playground avec la vraie API de `dev`, charger le script, changer un champ et télécharger le ZIP. Décompresser, scanner, compiler et démarrer le projet. Faire travailler deux sessions en parallèle et vérifier l'isolation des projets.
- [ ] Vérifier les routes derrière Nginx, les origines autorisées, les ressources et le téléchargement dans Compose puis en prévisualisation de la configuration Render. Fusionner la PR du site quand le parcours fonctionne sans lancer un déploiement public.

### 3.6. Terminer les reprises et simplifier le dashboard

Après examen des trois branches historiques, intégrer chaque correction utile avec son scénario de comparaison. Traiter ensuite [#293](https://github.com/superealabs/Genesis/issues/293) et [#294](https://github.com/superealabs/Genesis/issues/294) dans deux PR distinctes. Pour [#293](https://github.com/superealabs/Genesis/issues/293), séparer `DashboardVisualComponent`, `DataProvider` et `DataPanelTree`, déplacer JDBC hors du thread d'interface IntelliJ et vérifier l'annulation d'une requête lente. Pour [#294](https://github.com/superealabs/Genesis/issues/294), terminer `SpringMvcDashboardGenerator`, limiter jOOQ au module qui en a besoin et contrôler le graphe de dépendances. Refaire les neuf visualisations et comparer les requêtes, les fichiers et les temps de réponse après chaque PR.

<a id="matrice"></a>

## 4. Quelles combinaisons exécuter après chaque fusion ?

D'après le bilan des stagiaires, le classeur de 96 lignes comptait 14 cas en attente de confirmation, 7 en cours et 75 non testés. Il croisait par exemple une SPA et un serveur Eureka, tout en omettant les backends seuls. Conserver ce fichier comme historique. Calculer désormais les cas à partir du catalogue réel et publier les résultats par commit.

### 4.1. Compter les parcours de base

Les quatre SGBD sont PostgreSQL 16, MySQL 8.4, SQL Server 2022 et Oracle 19c. Les deux entrées sont la **connexion JDBC** et le **script SQL du même dialecte**. Les deux clients sont **IntelliJ** et **VS Code**. Chaque ligne inclut la génération depuis le client, la compilation, le démarrage et la vérification des données.

| Famille cible | Variantes de génération | Calcul | Parcours visés |
|---|---|---|---:|
| Spring Boot REST | Maven ou Gradle × aucun frontend, Vue 3, React ou Angular | 4 bases × 2 builds × 4 choix × 2 entrées × 2 IDE | 128 |
| ASP.NET Core REST | Aucun frontend, Vue 3, React ou Angular | 4 × 1 × 4 × 2 × 2 | 64 |
| Spring MVC et Thymeleaf | Maven ou Gradle, dashboard désactivé | 4 × 2 × 2 × 2 | 32 |
| ASP.NET Core MVC et Razor | Sans SPA, dashboard désactivé | 4 × 1 × 2 × 2 | 16 |
| Spring MVC et Thymeleaf avec dashboard | Maven ou Gradle, neuf visualisations testées par parcours | 4 × 2 × 2 × 2 | 32 |
| **Total cible avant options et versions** | **192 REST et 80 MVC** | **240 sans dashboard et 32 avec** | **272** |

**272 est une cible de couverture.** La disponibilité actuelle de ces 272 parcours reste à mesurer. Par exemple, la génération du dashboard est raccordée à Spring MVC sur `spring-mvc`. L'existence d'un fournisseur de métadonnées REST, d'un test .NET ou d'un écran IntelliJ ne suffit pas à annoncer la même fonctionnalité dans VS Code. Inscrire les manques comme écarts de parité. Si l'équipe conserve une fonctionnalité de `feat/dashboard-backend`, ajouter immédiatement toutes ses combinaisons compatibles au total et aux deux clients.

En mode script, couper la connexion JDBC du générateur pendant l'analyse et la génération. Fournir ensuite la vraie base peuplée à l'application produite. Si l'aperçu du dashboard requiert une connexion, tester le message d'indisponibilité hors ligne puis faire la comparaison sur une connexion de contrôle séparée. La génération hors ligne doit rester vérifiable indépendamment de l'aperçu.

### 4.2. Décrire les options et les exclusions dans le dépôt

Créer `tests/matrix/combinations.yaml` et un générateur de cas qui lit les catalogues de Genesis. Attribuer à chaque combinaison un identifiant stable, par exemple `pg16-script-vscode-spring-gradle-vue-jwt-git-docker`. Conserver les versions exactes dans le rapport. Refuser toute valeur exposée par un client qui n'a pas de règle et signaler les nouvelles options au moment de la PR.

| Dimension | Valeurs à croiser et contraintes |
|---|---|
| Sécurité | Aucune, JWT pour REST, session pour Spring MVC après intégration, cookie pour .NET MVC. Couvrir les rôles et l'expiration. |
| Cache | Aucun, EhCache pour Spring REST, mémoire pour .NET REST, cache Nest ou Redis pour NestJS selon les choix disponibles. Vérifier lecture, modification et invalidation. |
| Formulaires | Valeurs par défaut, configuration manuelle, relation simple, deux champs vers la même table, carte, fichier Base64, montant et texte enrichi. Employer une petite table complémentaire si Bibliothèque ne porte pas le type. |
| Environnement et publication | Paramètres par défaut et surchargés, Git désactivé, dépôt unique ou dépôts séparés quand un frontend existe, Docker désactivé ou activé. Inclure Git et Docker actifs ensemble. |
| Cycle du projet | Création, réouverture, ajout de table, régénération sans changement et avec modification manuelle. Tester génération globale et par lots, arrêt puis reprise. |
| Versions | Versions encore proposées aux utilisateurs, nouvelles cibles de la section 7, versions des pilotes et fournisseurs compatibles. Contrôler aussi la réouverture des configurations historiques. |

Calculer d'abord le produit des options compatibles. Conserver pour chaque exclusion la règle, son origine et un test prouvant que le choix est absent ou refusé proprement. Par exemple, exclure une SPA additionnelle pour Thymeleaf. Une erreur de compilation, un pilote manquant ou l'absence d'un écran promis ne sont jamais une exclusion automatique.

### 4.3. Ne laisser aucun autre générateur sans essai

| Générateur ou client | Campagne complémentaire |
|---|---|
| NestJS Web API et Django API | Chacun sur les quatre SGBD, les deux entrées et les deux IDE, avec backend seul puis chaque SPA. Vérifier les pilotes, la connexion, les routes, les relations et la navigation. |
| Django MVT | Même couverture SGBD, source et IDE, avec pages serveur, formulaires et écriture. Vérifier les imports et la portée des blocs Python. |
| Eureka Server et API Gateway | Générer les variantes de build disponibles, démarrer un service de démonstration, vérifier enregistrement, découverte, routage et erreur quand le service s'arrête. Ne pas demander une base à ces serveurs. |
| CLI | Rejouer une sélection équivalente JDBC et script quand le mode existe. Comparer le contexte filtré, les fichiers et les résultats au Core et aux deux IDE. |
| Playground | Générer un ZIP depuis le navigateur sur le vrai contrat API, contrôler son contenu et le démarrer pour chaque technologie annoncée sur le site. |

**Corriger d'abord l'identification de Django.** Sur le `dev` testé, Django API et Django MVT déclarent tous deux `id=7`. Le registre chargé renvoie Django MVT pour 7. La constante `Django_mvt` vaut 6, identifiant aussi utilisé par Spring MVC. Ajouter un contrôle d'unicité au chargement et une migration des profils sauvegardés selon le langage et le type de projet. En cas d'ambiguïté, demander un choix explicite dans les clients. Vérifier les anciens profils et la correspondance entre Core, API et assistants avant de comptabiliser un test Django.

Les générateurs marqués `isProd: false` ont un rapport de qualification distinct. Toute régression d'un comportement antérieurement validé bloque la PR qui l'introduit. Pour les fonctions expérimentales incomplètes, enregistrer un ticket et garder la mention expérimentale jusqu'à la réussite de leurs campagnes. Aucun résultat de cette famille ne doit disparaître du bilan final.

### 4.4. Quand attendre et quand continuer ?

| Moment | Campagne | Condition pour avancer |
|---|---|---|
| Avant la première fusion | Lancer la référence sur le `dev` intact, inventorier les capacités, archiver les échecs par scénario et ouvrir leurs correctifs. | Chaque défaut connu a un cas reproductible, un responsable et une étape de correction. |
| À chaque PR, y compris vers une branche intermédiaire | Sur le résultat de fusion, exécuter L0 à L3 disponibles, tous les cas du périmètre modifié, les parcours des anciennes branches et une sélection L4–L5 couvrant chaque paire d'options compatibles. | Aucun nouvel échec, aucune perte de cas. Vérifier le rapport de couverture des paires. Un changement commun au moteur, aux noms SQL ou au contrat impose toute la matrice de base disponible avant fusion. |
| **Après chaque fusion dans `dev`** | **Sur le SHA fusionné, rejouer L0 à L5 sur toute la matrice de base disponible**, les scénarios métier cumulatifs de la section 6, les deux IDE dès leur arrivée, les régressions historiques et les paires d'options. Étendre le périmètre à chaque nouvelle capacité. | **Attendre la fin avant la prochaine fusion.** Aucune régression tolérée. Chaque fonctionnalité qui vient d'entrer doit fonctionner. Une correction ne peut pas laisser son propre cas en échec. |
| La nuit, avant promotion de chaque grande branche et avant `dev → main` | Produit exhaustif des options et versions compatibles de la cible, qualification des autres générateurs et installations propres des deux extensions. | Comparer cas attendus et exécutés. Avant livraison, 100 % des cas retenus pour la version stable doivent réussir, y compris les combinaisons à plus de deux options. |

Publier le nombre de cas **prévus, réussis, échoués, bloqués par l'environnement, manquants et exclus avec justification**. Un test non lancé reste visible. Pendant la construction des outils, les parcours encore sans automate se font selon la même fiche de recette avec preuves manuelles. Si une plateforme attendue manque, rétablir l'environnement ou compléter le parcours avant de valider l'étape. Répartir les travaux par SGBD puis par client et framework. Mesurer les temps réels avant d'annoncer un délai de CI.

<a id="outils"></a>

## 5. Automatiser les tests du Core jusqu'à l'application générée

### 5.1. Retrouver les tests réellement disponibles sur chaque branche

L'inventaire de 46 fichiers du bilan est un point de départ. Les sous-totaux de sa catégorie A donnent 12 + 11 + 13, soit 36 pour 35 annoncés. Le relevé Git des chemins Java et TypeScript sous `src/test/` sur `dev`, `spring-mvc`, `feat/dashboard-backend`, `feat/optim-engine`, la branche API et les sources de [#308](https://github.com/superealabs/Genesis/pull/308) et [#274](https://github.com/superealabs/Genesis/pull/274) donne **49 chemins distincts**, dont des utilitaires et des tests factices. Le `dev` actuel en a 17, tous dans Core. Il serait trompeur de rendre « 35 classes vertes » obligatoire dès le premier jour.

- [ ] **À conserver et exécuter là où les modules existent.** Partir des tests moteur, script, formulaires, Vue, injection, extraction .NET et chaînes de caractères. Ajouter les tests adaptatifs, de schéma PostgreSQL, de JWT, de listes et de ports dès leur intégration. Inventorier les tests dashboard de `spring-mvc` et de `feat/dashboard-backend` par nom et contenu pour éviter les doublons.
- [ ] **API.** Activer notamment `GitIntegrationTest`, la planification, les configurations, la concurrence, l'isolation des frontends, la publication et les tests de métadonnées. Rétablir le contrat via [#305](https://github.com/superealabs/Genesis/issues/305). Vérifier que les rapports JUnit couvrent les classes prévues et que le test du contrat a réellement été exécuté.
- [ ] **À rendre portables.** Remplacer les quatre `TableMetadataTest…` qui impriment les résultats par des assertions paramétrées sur les vrais moteurs. Utiliser `@TempDir` et les bases éphémères pour `GenesisCoreTest` et `FrontEndTest`.
- [ ] **À transformer en scénarios utiles.** Faire de `SyncTest`, `PostGenerationTest` et `MergeTest` des tests de réouverture et de préservation des modifications. Remplacer l'exemple de `extension.test.ts` par le pilotage de l'extension. Un utilitaire comme `TestUtils` ne compte pas comme test.

Sur le `dev` relevé, le lanceur POSIX `gradlew` manque. Utiliser Gradle 9.5.1 avec JDK 21 puis rétablir le wrapper complet dans sa propre PR. Le premier bloc ci-dessous est utilisable sur `dev`. Le second requiert la branche API ou sa fusion.

```sh
gradle :genesis-core:test --tests 'engine.GenesisTemplateEngineTest' --tests 'frontend.VueParentChildFormTest'
```

```sh
gradle :genesis-api:bootJar
gradle :genesis-api:test --tests '*RestContractRegressionTest'
```

### 5.2. Charger la même Bibliothèque sur quatre serveurs réels

Conserver le dump PostgreSQL comme origine. Préparer un export déterministe par table, en UTF-8, avec convention explicite pour NULL, chaîne vide, décimaux, dates, booléens, textes multilignes et caractères accentués. Documenter les différences inévitables, notamment la chaîne vide côté Oracle. Versionner le script d'export, les DDL par dialecte, les scripts de chargement et les contrôles adaptés. Les trois déclinaisons hors PostgreSQL restent à construire.

| Serveur | Installation et chargement proposés | Contrôles spécifiques |
|---|---|---|
| PostgreSQL 16 | Testcontainers PostgreSQL ou instance dédiée. `pg_restore` du dump contrôlé. | Schémas, casse, séquences, vues, contraintes, filtres de date et droits de lecture. |
| MySQL 8.4 | Testcontainers MySQL, DDL MySQL puis import en masse avec un compte de test limité. | `AUTO_INCREMENT`, précision des montants, collations, accents, booléens et modes SQL. |
| SQL Server 2022 | Conteneur SQL Server sur hôte compatible ou instance dédiée. DDL puis `bcp` avec conservation des identifiants. | `IDENTITY`, `dbo`, `nvarchar`, `datetime2`, pagination et restauration des compteurs. |
| Oracle 19c | Instance 19c autorisée avec schéma jetable par exécution ou PDB dédiée. SQL*Loader puis copie contrôlée avec Data Pump si disponible. | `NUMBER`, `VARCHAR2`, `CLOB`, `DATE`, fuseaux, séquences, droits sur les vues dictionnaire et identifiants délimités. |

Épingler versions de serveur, images et pilotes JDBC réellement utilisés. Restaurer les identifiants, charger dans l'ordre des dépendances et réactiver puis valider les contraintes. Contrôler 35 tables, 6 vues, 46 relations, les 282 246 lignes, les neuf règles, les totaux et des empreintes de lignes ordonnées. Vérifier qu'une insertion obtient un identifiant inédit. Créer une copie isolée par scénario d'écriture. Les tests de lecture peuvent partager un état immuable. Aucune base mémoire ne remplace la validation du dialecte.

### 5.3. Arrêter le scénario au premier palier en défaut

Chaque combinaison conserve ses propres résultats. Si elle échoue, arrêter ses paliers dépendants et laisser les autres combinaisons terminer. Les paliers ci-dessous décrivent la CI à mettre en place.

| Palier | Outils et actions | Preuve attendue |
|---|---|---|
| L0 · Compiler Genesis | GitHub Actions, JDK 21, Gradle, JUnit 5, TypeScript, Vitest. Construire les modules présents et leurs paquets. Exécuter les tests de rendu. Réserver le benchmark complet au moteur et aux campagnes dédiées. | Tests JUnit réellement exécutés, versions et empreintes des paquets. Un paquet absent arrête le client correspondant. |
| L1 · Lire le schéma | Testcontainers ou serveurs dédiés, JDBC et analyse de chaque DDL hors ligne. Produire deux descriptions structurées indépendantes. | Comparer noms physiques, ordre des colonnes, types et précision, nullabilité, identifiants, relations, alias des vues et schémas. Expliquer les seules différences propres au dialecte. |
| L2 · Préparer la génération | Spring Boot Test, MockMvc, WireMock et JUnit. Rejouer contrats, profils, conflits d'écriture, choix des tables, formulaires, SQL, IA et plan du dashboard. | Deux utilisateurs et deux profils ne partagent ni données ni répertoire. Le plan et la liste des fichiers correspondent aux choix. |
| L3 · Piloter les clients | Tests des messages puis installation réelle des extensions selon la section 5.4. Comparer les contextes sans secrets, les sélections, les options, les erreurs et l'annulation. | Captures des écrans clés et scénario terminé sur chaque IDE. Un appel direct au Core reste un test de diagnostic. |
| L4 · Construire le résultat | Répertoire neuf par combinaison. Comparer arborescence et fichiers à la référence approuvée. Analyser les secrets, compiler et exécuter les tests embarqués selon la section 5.5. | Aucune perte de fichier ou balise Genesis résiduelle. Journaux de compilation, chemin et template lié si la provenance est connue. |
| L5 · Utiliser l'application | Démarrer sur ports libres, attendre une réponse applicative bornée dans le temps, tester en HTTP avec REST Assured ou HttpClient et en navigateur avec Playwright. | Données, erreurs, droits et navigation conformes au SQL indépendant. Captures et traces nettoyées. Arrêt des services et libération des ports même en cas d'échec. |

### 5.4. Prouver que les deux extensions installées fonctionnent

**VS Code.** Pour [#307](https://github.com/superealabs/Genesis/issues/307), reconstituer et versionner `request.ts`, `RecentHandler.ts`, `RecentStorageService.ts`, `RepositoryHandler.ts`, `Repository.service.ts` et `recent.service.ts`. Vérifier la casse des imports. Typer les trois gestionnaires `MouseEvent`. Aligner Vite et TypeScript, corriger la règle CSS signalée, les commandes et champs du manifeste, le chargement à la demande et l'icône `resources/genesis-icon.png`.

Le script npm racine vise notamment un dossier `genesis-web` absent et un script `build` inexistant dans `genesis-vsc`. Après les correctifs, automatiser cet ordre depuis la racine du dépôt avec Node, npm et `@vscode/vsce` épinglés. Faire de la copie du JAR une étape du packaging contrôlée par empreinte.

```sh
set -eu
gradle :genesis-api:bootJar
(cd genesis-sdk-web/genesis-web-types-shared && npm ci && npm run build)
(cd genesis-sdk-web/genesis-web-core && npm ci && npm run build)
(cd genesis-sdk-web/genesis-vsc && npm ci && npm run build:webview && npm run package)
mkdir -p genesis-sdk-web/genesis-vsc/bin
cp genesis-api/build/libs/genesis-api-1.0.0.jar genesis-sdk-web/genesis-vsc/bin/
(cd genesis-sdk-web/genesis-vsc && npx --no-install vsce package --out genesis.vsix)
```

- [ ] Avec Mocha et [`@vscode/test-electron`](https://code.visualstudio.com/api/working-with-extensions/testing-extension), tester l'activation, le routage des messages et les appels au vrai JAR sur l'interface de boucle locale. Envoyer deux requêtes de même type, inverser les réponses et vérifier leur `requestId`. Tester délai de 30 s, réponse tardive et indisponibilité de l'API Git.
- [ ] Inspecter le VSIX puis l'installer avec `code --install-extension` et des dossiers `--user-data-dir` et `--extensions-dir` neufs. Ouvrir Genesis, parcourir les écrans JDBC et script, revenir en arrière, modifier les options et générer. Contrôler le thème, la CSP avec nonce, les récents dédupliqués et limités à cinq, leur remise à zéro par catégorie et globale.
- [ ] Vérifier fermeture, réouverture et arrêt du processus JAR quand le dernier client le libère, `watchConfiguration()` et `scheduleShutdown()` compris. Pour l'interface réelle, expérimenter [Playwright sur Electron](https://playwright.dev/docs/api/class-electron) sur la version épinglée. Si un écran ne se laisse pas piloter, conserver une recette manuelle filmée ou illustrée sur le VSIX installé.

**IntelliJ.** Construire `gradle :genesis-intellij:buildPlugin`. Vérifier le ZIP avec Plugin Verifier sur les versions IDE annoncées. Utiliser l'IDE 2026.1.3 configuré dans le dépôt et contrôler aussi les bornes de compatibilité `251` à `262.*`.

- [ ] Avec IntelliJ Platform Test Framework, tester les étapes de l'assistant, leur validation, le retour arrière et le contexte produit. Tester la reprise d'un projet existant et l'annulation pendant la découverte SQL.
- [ ] Installer le ZIP dans un profil vierge. Piloter l'IDE avec Starter et Driver sur un exécuteur graphique. Le plugin Gradle IntelliJ du dépôt est en 2.16.0. Le [guide JetBrains des tests d'intégration](https://plugins.jetbrains.com/docs/intellij/integration-tests-intro.html) décrit la tâche `testUi` fournie à partir de 2.20.0. Configurer une suite séparée ou valider la mise à jour du plugin avant de s'appuyer sur cette tâche.
- [ ] Choisir réellement la source, les tables et vues, les relations, les formulaires, le dashboard, Git et Docker. Vérifier l'aperçu jOOQ, générer, ouvrir le projet puis le régénérer. Un essai `runIde` seul ne couvre pas l'installation du ZIP.

### 5.5. Compiler puis démarrer chaque famille générée

| Projet produit | Commandes proposées dans le projet | Contrôle après démarrage |
|---|---|---|
| Spring REST et MVC | `mvn -B verify` ou `gradle test bootJar` selon le build généré, en privilégiant le wrapper complet lorsqu'il existe. Puis `java -jar <jar>`. | Connexion réelle, requêtes JPA, HTTP, pages Thymeleaf, sessions et routes de données du dashboard. |
| ASP.NET Core REST et MVC | `dotnet restore`, `dotnet build --no-restore`, `dotnet test --no-build` lorsqu'une suite existe, `dotnet run --no-build --project <projet>`. | Connexion EF Core, relations, précision des montants, JWT, cookies, vues Razor et pagination. Exécuter les scénarios HTTP externes même sans projet de tests. |
| Vue 3, React et Angular | Avec verrou npm, `npm ci` puis `npm run build` et vérification TypeScript adaptée au projet. Servir les fichiers compilés et brancher le vrai backend. | Playwright dans Chromium pour les parcours principaux. Ajouter Firefox et WebKit à la campagne complète. Vérifier erreurs console, URL de l'API, CORS et rechargement d'une route profonde. |
| NestJS | Installer selon le verrou, compiler, exécuter les tests et lancer le point d'entrée produit. | Connexion au SGBD choisi, JWT, cache, HTTP et SPA. |
| Django API et MVT | Environnement Python isolé, dépendances figées, `python -m compileall .`, `python manage.py check` et `python manage.py test`, puis serveur local de test. | Portée Python, accès à la base existante, CRUD, pages MVT ou API. Vérifier que le schéma initial est préservé. |

En l'absence de fichier de verrouillage, prévoir sa génération contrôlée et une seconde installation propre avant de qualifier le build de reproductible. Pour chaque lancement, désactiver toute recréation automatique du schéma de référence. Consigner le pilote effectivement chargé et les versions des outils.

<a id="parcours"></a>

## 6. Quels gestes refaire pour détecter les régressions ?

Conserver chaque scénario dans la campagne de `dev` dès l'arrivée de sa fonctionnalité. Comparer la dernière version validée et le candidat à données, date et options identiques. Chaque comparaison doit porter sur un résultat visible ou une donnée persistée.

### 6.1. Lire, modifier et régénérer un projet

| Parcours | Actions | Résultat vérifiable |
|---|---|---|
| Catalogue et vues | Charger les 41 listes quand le générateur les expose, consulter deux pages, trier sur deux valeurs identiques avec identifiant de départage, filtrer, ouvrir le détail et exporter. | 3 040 titres au catalogue et 105 763 prêts avant modification. Vérifier données, bornes de pages, accents, doublons, colonnes du CSV et total filtré. En MVC, lire les pages et la pagination affichée. |
| Écritures | Rejouer `fonction`, puis créer une catégorie rattachée à un parent, changer ce parent, tester une référence absente, un doublon et une suppression interdite. Refaire le transfert de [#308](https://github.com/superealabs/Genesis/pull/308). | Vérifier chaque changement par SQL indépendant, les erreurs attendues et l'absence de modification partielle. Ne pas proposer d'écriture sur une vue en lecture seule. |
| Formulaires et SPA | Sous Vue, Angular et React, configurer les types de champ, modifier des listes liées, passer aux détails, trier, rechercher et revenir à la page initiale. Sous Vue, basculer entre liste et cartes. | Valeurs et identifiants corrects après rechargement, champs masqués respectés, montant décimal intact, coordonnées cohérentes et fichier identique après décodage. |
| Sécurité et cache | Essayer anonyme, rôle autorisé, rôle refusé, expiration, déconnexion et deuxième utilisateur. Lire deux fois puis modifier et relire. | Pas de lecture interdite par appel direct, aucune donnée d'un autre utilisateur, aucune valeur périmée après écriture. |
| Régénération et lots | Modifier manuellement un fichier généré et un fichier libre. Ajouter une table, relancer avec un second profil, interrompre un lot puis recommencer. | Diff minimal et expliqué, fichiers libres préservés, conflits signalés, aucun écrasement silencieux. Recompiler et rejouer le CRUD après fusion des fichiers. |

### 6.2. Tester Git, Docker et `.env` ensemble

**Git ([#193](https://github.com/superealabs/Genesis/pull/193)).** Utiliser des dépôts nus locaux créés avec `git init --bare` dans un dossier temporaire et une identité de test limitée à ce dossier. Simuler l'API de création de dépôt distant avec WireMock. Couvrir Git désactivé, dépôt unique et dépôts backend/frontend séparés, dépôt privé et dépôt existant. Vérifier le premier commit, l'envoi vers le distant de test, le reclonage et la compilation depuis ce clone. Refaire la génération sans modification. Provoquer une divergence distante puis une indisponibilité du service. L'assistant doit expliquer l'échec et préserver les fichiers et l'historique. Vérifier les URL des remotes et tout l'historique de test pour les secrets.

**Docker ([#232](https://github.com/superealabs/Genesis/pull/232)).** Tester backend seul, frontend seul si proposé, puis les deux. Utiliser un nom de projet Compose unique par essai, des ports libres et des volumes jetables. Vérifier les versions d'images sélectionnées, les chemins des contextes de build, les adresses accessibles depuis le navigateur et les noms de services internes. Pour les projets qui génèrent un fichier Compose, adapter ce script dans le clone de test en remplaçant les deux commentaires par les appels du banc HTTP et navigateur.

```sh
set -eu
export COMPOSE_PROJECT_NAME="genesis_test_$$_$(date +%s)"
trap 'docker compose down --volumes --remove-orphans' EXIT
docker compose config --quiet
docker compose build
docker compose up --detach --wait --wait-timeout 180
docker compose ps
# Exécuter ici les tests HTTP et navigateur de la section 6.1.
docker compose restart
# Attendre la disponibilité de l'application et relire les données écrites.
```

Réserver le nettoyage aux ressources de ce scénario, sans volume externe partagé. Tester aussi un port occupé, une base momentanément indisponible et un redémarrage. Si le générateur produit seulement un Dockerfile, utiliser `docker build` puis `docker run` sur un réseau de test et exécuter les mêmes vérifications. Une construction d'image réussie ne suffit pas pour conclure.

**Environnement ([#309](https://github.com/superealabs/Genesis/pull/309)).** Utiliser un mot de passe et un jeton fictifs reconnaissables. Essayer valeur absente, fichier local, surcharge par variable d'environnement et caractère spécial. Vérifier la priorité documentée dans l'application réellement démarrée. Contrôler `.env.example`, `.gitignore` et `.dockerignore`. Rechercher les valeurs dans le contexte, les fichiers suivis, les commits, les ZIP, les journaux, les artefacts CI et les couches Docker. Seul le mécanisme local prévu pour le secret peut le contenir. Répéter après régénération et depuis les deux assistants.

### 6.3. Vérifier les chiffres du dashboard du SQL au navigateur

Pour [#284](https://github.com/superealabs/Genesis/issues/284), écrire des requêtes de contrôle indépendantes des générateurs sous `tests/fixtures/bibliotheque/expected/`. Conserver les paramètres et les résultats par dialecte. Comparer **SQL de contrôle → aperçu jOOQ → réponse du projet généré → affichage navigateur**. Vérifier clés, type des valeurs, lignes manquantes, doublons, NULL, totaux et ordre quand il est demandé. Comparer les montants en centimes. Pour les graphiques, confronter les séries affichées aux données reçues.

| Visualisations | Exemple à configurer | Résultat à contrôler |
|---|---|---|
| Indicateur et tableau | Impayés, puis détail paginé des amendes | 2 159 soldes ouverts pour 3 764 €. La somme des pages doit retrouver le total. |
| Barres verticales et horizontales | Prêts par bibliothèque, puis ouvrages les plus empruntés | Six sites. Comparer rang, égalités et valeurs à la requête triée. |
| Secteurs et anneau | Répartition des exemplaires | 8 429 disponibles, 3 478 prêtés et 333 en réparation, soit 12 240 exemplaires. |
| Courbe | Fréquentation par période | Comparer chaque période à `v_frequentation`, y compris une période vide. |
| Carte | Sites avec coordonnées vérifiées, ou jeu géographique complémentaire | Contrôler le nombre de points, la latitude, la longitude, les libellés et les valeurs absentes. |
| Nuage de points | Capacité de salle et inscriptions par animation | Comparer les couples de valeurs à la requête sur les animations sans perdre les points superposés. |

Ajouter les retards à date fixe et à date courante de la section 1. Répéter avec dashboard désactivé et vérifier que les écrans, routes et ressources associées ne sont plus générés.

| Correction | Test qui doit empêcher le retour du défaut |
|---|---|
| [#281](https://github.com/superealabs/Genesis/issues/281) · choisir le chemin de jointure | Sur un petit schéma où la région d'une vente peut venir du client ou du magasin, imposer le choix, sauvegarder et rouvrir. Les deux choix donnent des résultats distincts. Invalider un chemin devenu impossible et borner les cycles. |
| [#282](https://github.com/superealabs/Genesis/issues/282) · conserver les colonnes homonymes | Sélectionner `vente.id` et `client.id`. Vérifier deux alias stables et deux valeurs distinctes du plan à la page affichée. |
| [#283](https://github.com/superealabs/Genesis/issues/283) · conserver les types | Comparer `>`, `BETWEEN`, `IN`, `HAVING` et les valeurs nulles sur dates, booléens et décimaux. Vérifier le typage des paramètres jOOQ et JPA. |
| [#285](https://github.com/superealabs/Genesis/issues/285) · distinguer absence et erreur | Produire un résultat normal, un ensemble vide et une erreur de requête. Seul le composant concerné passe en erreur, sans afficher le SQL. |
| [#286](https://github.com/superealabs/Genesis/issues/286) · limiter le coût | Compter les requêtes avant et après changement de page. Charger seulement la page active, paginer côté serveur, imposer limite et délai, tester l'annulation. |
| [#287](https://github.com/superealabs/Genesis/issues/287) · afficher les bons choix | Partager la règle de compatibilité entre l'assistant et le générateur. Changer de framework en revenant en arrière puis recharger un ancien profil. Aucune configuration incompatible ne doit subsister. |
| [#288](https://github.com/superealabs/Genesis/issues/288) · rendre les libellés comme texte | Saisir `Ventes <em>test</em>` dans titre, légende, préfixe et suffixe. Contrôler le texte et le DOM dans Chromium, y compris les infobulles. |
| [#290](https://github.com/superealabs/Genesis/issues/290) · appliquer les droits côté serveur | Tester vue et routes de données directement avec et sans sécurité, anonyme et deux rôles. Sur refus, vérifier qu'aucune requête métier n'a été exécutée. |

<a id="versions"></a>

## 7. Monter les versions sans casser les projets déjà générés

**Cibles proposées pour les essais** — Java 25 LTS, Spring Boot 4.1.x et .NET 10 LTS. Garder les réglages actuels pendant les premières intégrations. Préparer les essais en parallèle, puis faire évoluer chaque famille par PR distincte. Choisir et figer les correctifs exacts au moment de la PR après examen des dépendances. Les numéros ci-dessous indiquent les trajectoires à tester.

| Composant | Point de départ relevé | Étapes de migration et contrôles |
|---|---|---|
| Java et Gradle | `languages.json` propose 17, 21 et 23, avec 21 par défaut. Genesis utilise JDK 21 et Gradle 9.5.1. | Ajouter Java 25 aux projets compatibles. Distinguer la JVM qui lance Gradle, le niveau de bytecode et la JVM de l'IDE. Maintenir une compilation compatible 21 des composants qui l'exigent. Tester les wrappers des **projets générés** et les images Docker. Java 25 figure parmi les [versions LTS Oracle](https://www.oracle.com/java/technologies/java-se-support-roadmap.html) et [Gradle prend en charge son exécution à partir de 9.1](https://docs.gradle.org/current/userguide/compatibility.html). |
| Spring Boot généré | REST et MVC proposent 3.2.12 et 3.3.6. | Passer d'abord à 3.5.x, corriger les dépréciations, franchir 4.0.x puis qualifier 4.1.x avec JDK 21 et 25. Vérifier starters, Spring Security, Jackson, Hibernate, validation, OpenAPI, pagination, Thymeleaf, jOOQ et Spring Cloud pour Eureka et Gateway. Suivre le [guide de migration 4.0](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.0-Migration-Guide) et les [prérequis 4.1](https://docs.spring.io/spring-boot/4.1/system-requirements.html) pour Maven et Gradle. |
| API embarquée et Siteback | `genesis-api` déclare le plugin Spring Boot 4.0.8. Siteback utilise le parent 3.3.6. | Mettre chacun à niveau séparément. Pour l'API, conserver les contrats JSON, la planification et le lancement depuis le VSIX. Pour Siteback, rejouer authentification, sessions, paramètres et Playground. |
| ASP.NET Core REST et MVC | REST propose 6 à 9 et MVC 6 à 8. Les deux utilisent 8 par défaut. | Ajouter SDK .NET 10, `net10.0`, ASP.NET Core et EF Core 10 dans les projets, Dockerfiles et tests. Vérifier les [durées de support .NET](https://dotnet.microsoft.com/en-us/platform/support/policy/dotnet-core) et les [changements EF Core 10](https://learn.microsoft.com/en-us/ef/core/what-is-new/ef-core-10.0/whatsnew). |

**Avant de proposer .NET 10 par défaut**, contrôler la [compatibilité des fournisseurs EF Core](https://learn.microsoft.com/en-us/ef/core/providers/) et des versions réellement restaurées pour chaque SGBD. Tester Npgsql, le fournisseur SQL Server de Microsoft, Oracle et le fournisseur MySQL retenu par le projet. Vérifier restauration NuGet, mapping des vues, dates, montants, pagination et CRUD. Si une combinaison manque de fournisseur compatible, signaler le blocage et conserver la version fonctionnelle pendant la résolution. Ne pas proposer silencieusement un autre SGBD.

Pour chaque montée de version, générer deux projets avec les mêmes choix, l'un sur l'ancienne pile et l'autre sur la nouvelle. Comparer les résultats HTTP et métier, le format des configurations et les fichiers modifiés. Rouvrir un ancien projet dans les deux IDE, le régénérer sans migration forcée, puis tester une migration choisie. Une PR distincte change la valeur par défaut après réussite sur les quatre bases. Documenter les versions en fin de support, leur migration et la marche arrière.

<a id="livraison"></a>

## 8. Quand ouvrir la PR de `dev` vers `main` ?

### Ce que chaque PR doit laisser à l'équipe

Joindre une fiche de recette courte. Générer en CI `test-reports/<run>/<cas>/diagnostic.json`, un récapitulatif Markdown et les rapports JUnit. Le fichier indique le premier palier en échec, les résultats attendus et obtenus, la commande de reproduction, les versions, l'empreinte des données et les chemins des preuves expurgées. Si le template responsable reste inconnu, indiquer le fichier produit et le dernier composant identifié.

- [ ] **Changement** — ticket, fonctionnalité, branche cible, SHA de base, SHA source et SHA testé.
- [ ] **Fusion** — conflits rencontrés, décisions prises et comportement de chaque branche conservé.
- [ ] **Avant et après** — scénario initial, résultat après correction, parcours antérieurs rejoués, nombres de cas par statut et raisons des exclusions.
- [ ] **Recette** — base et date, client, framework, frontend, options et versions. Joindre commandes, résultats SQL et HTTP, captures des deux IDE et du navigateur selon le cas.
- [ ] **Retour arrière** — dernier SHA validé, PR à annuler, compatibilité des configurations et tests à refaire.

### Dernière revue de `dev`

1. **Rapprocher `main` et `dev`.** Examiner les commits propres à `main` dès le démarrage et traiter sans attendre les correctifs de sécurité nécessaires. Avant la livraison, recalculer l'écart et préparer sur une branche issue de `dev` la fusion de `main`. Résoudre les dépendances et les deux conflits connus, contrôler les fichiers de verrouillage, faire relire puis intégrer par PR dans `dev`. Vérifier `git merge-base --is-ancestor origin/main origin/dev` sur les références actualisées.
2. **Geler le candidat.** Relier les 18 branches à une PR, une équivalence démontrée ou une décision d'archivage. Revoir les 28 tickets retenus et les anomalies supplémentaires de cette V2. Lier chacun à sa correction et à sa preuve. Ne clôturer aucun ticket sur la seule base du numéro de commit.
3. **Refaire la recette sur un clone vierge.** Construire la CLI, le JAR, le VSIX, le ZIP IntelliJ et la vitrine. Exécuter la matrice exhaustive, y compris Git, Docker, dashboard, scripts, formulaires et versions. Aucune anomalie métier inexpliquée, aucun secret publié, aucune rupture du contrat et aucun cas stable manquant. Faire reproduire les parcours critiques par un second développeur.
4. **Ouvrir une seule PR `dev → main`.** Joindre le rapport, les versions, les limites expérimentales et le plan de retour arrière. Relancer les contrôles sur le résultat de fusion avec `main` à jour. Si `main` avance, remettre `dev` à niveau par PR et revalider le candidat avant de fusionner.
5. **Après la fusion**, vérifier l'arbre livré sur `main`, reconstruire les paquets, comparer leurs contenus à ceux du candidat et refaire une installation des deux extensions suivie d'une génération. Poser le tag stable sur ce commit validé. Conserver les rapports, rapprocher à nouveau `dev` de `main` si nécessaire et nettoyer seulement les branches dont la reprise ou l'archivage a été confirmé.

**La stabilisation est terminée lorsque l'équipe peut repartir de `main`, installer Genesis dans chacun des deux IDE et reproduire les parcours annoncés avec les mêmes données et les mêmes résultats que sur `dev`.**

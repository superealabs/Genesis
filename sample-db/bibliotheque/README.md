# Bibliothèque · Base de test pour Genesis

Ce jeu de **282 246 lignes fictives** décrit six bibliothèques, leurs collections, les prêts, les réservations, les animations et les paiements. Chaque développeur peut restaurer sa propre copie PostgreSQL et rejouer les mêmes tests après une fusion dans `dev`.

Le [modèle des données](./MCD.html) s'ouvre localement dans un navigateur. Il répartit les 35 tables et les 46 relations sur quatre schémas.

## 1. Préparer PostgreSQL 16

Sur une instance **locale de test**, utiliser un rôle PostgreSQL avec droit de connexion et de création de base. Aucun droit de superutilisateur n'est nécessaire. Si ce rôle ne peut pas créer de base, demander une base vide dont il est propriétaire et passer directement à `pg_restore`.

Ouvrir un terminal à la racine de Genesis. Les outils PostgreSQL 16 doivent être dans le `PATH`. La restauration a été testée avec la version 16.16.

```sh
cd sample-db/bibliotheque
pg_restore --version
psql --version
```

Renseigner l'hôte, le port et le rôle de test. Remplacer `mon_role` par le nom de son compte local et ajuster le port au besoin. Saisir le mot de passe à l'invite de PostgreSQL. Le rôle et le mot de passe de l'auteur du dump ne sont pas nécessaires.

**macOS ou Linux** · Bash ou Zsh

```sh
export PGHOST=127.0.0.1
export PGPORT=5432
export PGUSER=mon_role
```

**Windows** · PowerShell

```powershell
$env:PGHOST = "127.0.0.1"
$env:PGPORT = "5432"
$env:PGUSER = "mon_role"
```

Vérifier la connexion avant de continuer.

```sh
psql -X -d postgres -c "SELECT current_user, inet_server_addr(), inet_server_port(), version()"
```

## 2. Restaurer dans une base neuve

Utiliser le même terminal. Exécuter les commandes une par une et **s'arrêter à la première erreur**. Si `biblio_recette` existe déjà, choisir un autre nom pour toute la procédure, par exemple `biblio_recette_02`. Ne jamais restaurer dans une base partagée ou contenant du travail à conserver.

```sh
createdb -T template0 -E UTF8 biblio_recette
pg_restore --single-transaction --no-owner --no-privileges -d biblio_recette bibliotheque.dump
psql -X -v ON_ERROR_STOP=1 -d biblio_recette -f controles.sql
```

Le dump contient la structure, les données, les séquences, les index et les vues. La restauration s'effectue en une transaction et attribue les objets au rôle qui l'exécute. **Ne pas importer `schema.sql` en plus du dump.** Ce fichier sert à tester le mode script de Genesis.

### Ce qu'on doit retrouver avant toute écriture

| Contrôle | Résultat attendu |
|---|---|
| Inventaire du schéma `public` | 35 tables, 6 vues, 46 clés étrangères et 282 246 lignes hors vues |
| Règles métier | 9 lignes avec `anomalies = 0` et aucun ouvrage incomplet |
| Catalogue | 3 040 ouvrages, 4 240 éditions et 12 240 exemplaires |
| Stock | 8 429 disponibles, 3 478 en prêt et 333 en réparation |
| Prêts | 105 763 prêts et 1 005 retards à la date fixe du 13 décembre 2026 |
| Impayés | 2 159 soldes ouverts pour 3 764 € |

Comparer la sortie à [l'exécution du 18 décembre 2026](./resultats.txt). Le script s'arrête si l'inventaire diffère. Vérifier aussi que chacune des neuf règles indique zéro anomalie.

**Le nombre de retards varie avec la date du serveur.** `v_retards` utilise `CURRENT_DATE`. Les 1 005 retards de [validation.csv](./validation.csv) correspondent au 13 décembre 2026. Pour comparer l'application à la base aujourd'hui, utiliser `retards_du_jour` à la fin de `controles.sql`.

### Variante à clés primaires composées

`cles-composees.dump` contient **les mêmes données** que `bibliotheque.dump`, mais trois tables d'association perdent leur colonne `id` au profit d'une clé primaire composée. Elle sert à tester les clés composées ([#279](https://github.com/superealabs/Genesis/issues/279)) et la génération d'un CRUD sur ce type de table.

| Table | Clé primaire, variante simple | Clé primaire, variante composée |
|---|---|---|
| `ouvrage_auteur` | `id` | `(ouvrage_id, auteur_id)`, `(ouvrage_id, rang)` reste unique |
| `indexation` | `id` | `(ouvrage_id, mot_cle_id)` |
| `participation` | `id` | `(animation_id, adherent_id)` |

Restaurer dans une autre base neuve, avec les mêmes contrôles :

```sh
createdb -T template0 -E UTF8 biblio_cles
pg_restore --single-transaction --no-owner --no-privileges -d biblio_cles cles-composees.dump
psql -X -v ON_ERROR_STOP=1 -d biblio_cles -f controles.sql
```

Les résultats attendus sont ceux du tableau ci-dessus : mêmes 35 tables, 6 vues, 46 clés étrangères et 282 246 lignes, même effectif table par table, neuf règles à zéro anomalie.

## 3. Générer un premier projet

Dans l'assistant Genesis de la branche à tester, créer un projet dans un dossier vide, hors du dépôt. Pour reproduire la recette REST, utiliser les paramètres suivants.

| Écran | Valeurs |
|---|---|
| Base | PostgreSQL, connexion JDBC, hôte, port et rôle de l'étape 1, base `biblio_recette` et schéma `public` |
| Projet | Spring Boot WEB API REST 3.3.6, Maven, Java 21, groupe `org.demo`, nom `bibliotheque`, port HTTP `8080` ou autre port libre |
| Persistance | **Hibernate DDL Auto = `none`** pour conserver les tables et les données |
| Sélection | Toutes les 35 tables et les 6 vues, structure du projet, Model, DAO, Service, Controller |
| Options | Désactiver frontend, sécurité, cache, cloud, Git et Docker pour ce premier essai |

Avec le Core de `dev` testé le 18 décembre, si l'appel direct échoue dans `FrontendGenerationModel` sur un port nul, renseigner provisoirement `frontendPort="5173"` dans le contexte en gardant le frontend désactivé. Repartir dans un dossier vide. Les assistants peuvent déjà fournir ce port.

**Ne pas publier le projet généré tel quel.** Sur le Core testé, `genesis-context.json` contient le mot de passe JDBC en clair. Utiliser des identifiants réservés à la base locale. Garder `.env`, le contexte, les journaux et les archives générées en dehors de Git et des pièces jointes.

Depuis le répertoire du `pom.xml` généré, vérifier le JDK utilisé par Maven puis lancer le backend avec sa configuration locale.

```sh
mvn -version
mvn -B -DskipTests package
java -jar target/bibliotheque-0.0.1-SNAPSHOT.jar --server.address=127.0.0.1
```

Adapter le nom du JAR si la version a changé. Le paramètre `-DskipTests` permet d'isoler la compilation du projet généré. Laisser le serveur démarré pour l'étape suivante.

## 4. Tester les 41 listes en lecture seule

Ouvrir [les prêts](http://127.0.0.1:8080/bibliotheque/prets?page=0&size=2) dans le navigateur. Sur une copie neuve, on attend HTTP 200, deux objets dans `data.content` et `data.page.totalElements = 105763`. Adapter le port HTTP si nécessaire.

Pour vérifier toutes les listes, ouvrir un autre terminal dans `sample-db/bibliotheque` et y reprendre les trois variables de connexion de l'étape 1. Python 3.9 ou plus récent et `psql` suffisent. Sous Windows, remplacer `python3` par `py -3` si nécessaire.

```sh
python3 tester_api.py --base biblio_recette --port 8080
```

`--port` désigne le port **HTTP** de l'application. PostgreSQL utilise `PGPORT`. Le script lit les routes du CSV et recalcule les 41 totaux SQL en une requête. Il vérifie le statut HTTP, la taille de la première page et le total paginé de chaque liste. Il renvoie un code de sortie non nul en cas d'échec. Le résultat attendu est **41/41 listes conformes**.

Le test cible le format du backend Spring REST sans authentification ci-dessus. Il ne vérifie ni le détail des valeurs ni les écritures. Arrêter le serveur avec `Ctrl+C` une fois les essais terminés.

## 5. Rejouer un scénario sur sa branche

- **Écriture.** Sur sa copie personnelle, créer une `fonction` de test, la relire, modifier son libellé puis la supprimer. Vérifier qu'une dernière consultation renvoie 404. Refaire les contrôles SQL après nettoyage.
- **Relations.** Comparer les propositions de Genesis aux 46 contraintes SQL, en particulier `categorie.parent_id` et les références vers `type_animation`, `format_livre`, `ligne_commande` et `mot_cle`. Le Core testé en proposait 41. Consigner tout écart.
- **Mode script.** Charger [schema.sql](./schema.sql) dans Genesis en sélectionnant PostgreSQL. Comparer les projections à JDBC. Les vues `v_catalogue`, `v_frequentation`, `v_impayes`, `v_popularite`, `v_retards` et `v_stock` ont respectivement 4, 6, 3, 4, 8 et 7 colonnes. Une seule colonne `id` signale le défaut suivi dans [#298](https://github.com/superealabs/Genesis/issues/298).
- **Interface et options.** Refaire le parcours sur la plateforme concernée, changer une option à la fois puis essayer les combinaisons de la [roadmap](../../docs/ROADMAP-STABILISATION.md). Comparer les valeurs affichées à la même copie PostgreSQL.
- **Après un essai destructif.** Reprendre l'étape 2 sous un nouveau nom et modifier la connexion du projet ainsi que `--base`. Ne jamais réutiliser les identifiants d'un environnement partagé.

Pour signaler une régression, noter le SHA de Genesis, l'IDE et sa version, le mode JDBC ou script, les options, la date SQL, le résultat attendu et le résultat obtenu. Joindre uniquement des traces sans secrets.

## Dépannage rapide

| Symptôme | À vérifier |
|---|---|
| `pg_restore` ne reconnaît pas l'archive | Vérifier la version du client et l'intégrité du dump. Depuis ce dossier, utiliser `shasum -a 256 -c SHA256SUMS` sur macOS ou `sha256sum -c SHA256SUMS` sous Linux. Sous PowerShell, comparer `Get-FileHash bibliotheque.dump -Algorithm SHA256` au manifeste. |
| Connexion refusée ou rôle inconnu | Refaire la requête de l'étape 1 et vérifier le service, le port PostgreSQL et le compte local. |
| Relation déjà présente | S'arrêter et reprendre sur une base vierge. Le dump inclut déjà le schéma. |
| HTTP 404 ou écart de nombre de lignes | Vérifier le nom `bibliotheque`, le port HTTP et la sélection des 41 objets. Confirmer que le backend et `psql` pointent vers la même base. |

# Annexe C · Glossaire

[Retour à la feuille de route](../../ROADMAP-STABILISATION.md)

Les termes sont regroupés par thème. Les mots anglais courants dans l'outillage sont gardés tels quels, avec leur sens ici.

## Git et GitHub

| Terme | Sens dans ce dossier |
|---|---|
| **Branche partagée** | `main`, `dev`, `spring-mvc`, `integration/genesis-vsc_and_genesis-api`. Modifiables uniquement par PR fusionnée. |
| **Branche de travail** | Branche courte d'une personne, pour une seule PR. Supprimée après fusion. |
| **Branche d'intégration** | Branche partagée temporaire qui regroupe plusieurs travaux interdépendants avant leur arrivée dans `dev` (`spring-mvc`, branche API). |
| **PR (Pull Request)** | Demande de fusion d'une branche dans une autre, avec relecture et CI. |
| **PR en brouillon (*draft*)** | PR ouverte pour montrer l'avancement, pas encore prête à relire. |
| **PR empilée** | PR dont la branche part d'une autre PR non fusionnée (#270 → #271 → …). |
| **PR de synchronisation** | PR qui fusionne `dev` dans une branche d'intégration pour la mettre à jour. |
| **Commit de fusion** (*merge commit*) | Commit à deux parents qui réunit deux historiques et conserve l'ascendance. |
| **Squash** | Fusion qui réduit tous les commits d'une PR à un seul commit sur la cible. |
| **Rebase** | Réécriture de commits sur une autre base. Autorisé sur sa propre branche de travail, interdit sur une branche partagée. |
| **Ascendance**, `merge-base` | Le dernier commit commun à deux branches. `git merge-base --is-ancestor A B` vérifie que A est contenu dans B. |
| `git merge-tree` | Simule une fusion sans toucher aux fichiers et liste les conflits. |
| `git cherry` | Liste les commits d'une branche absents d'une autre, en reconnaissant les commits rejoués à l'identique. |
| `cherry-pick -x` | Recopie un commit sur une autre branche en notant son origine. |
| `rerere` | Option Git qui mémorise la résolution d'un conflit et la réapplique s'il revient. |
| `revert` | Commit qui annule un commit précédent sans réécrire l'historique. `-m 1` pour annuler un commit de fusion. |
| **Tag d'archive** | Étiquette `archive/…` posée sur une branche avant sa suppression, pour pouvoir la retrouver. |
| **Ruleset** | Ensemble de règles GitHub qui protège des branches : PR obligatoire, approbations, checks, interdiction du force-push. |
| **Code owner** | Personne désignée dans `CODEOWNERS` pour relire les changements d'un dossier. Son approbation est exigée. |
| **Check obligatoire** | Résultat de CI exigé pour fusionner. Ici, un seul : `CI / gate`. |
| **Merge queue** | File d'attente GitHub qui teste chaque PR sur la dernière version de la cible et fusionne une PR à la fois. |
| `Closes #n` / `Refs #n` | Mots-clés de description de PR. `Closes` ferme l'issue à la fusion dans la branche par défaut. `Refs` crée seulement un lien. |
| **Milestone** | Regroupement d'issues et de PR par jalon (J0 à J8). |

## Intégration continue

| Terme | Sens |
|---|---|
| **CI** | Exécution automatique des contrôles à chaque PR et à chaque fusion. |
| **Workflow** | Fichier `.github/workflows/*.yml` qui décrit des tâches GitHub Actions. |
| **Runner** | Machine qui exécute les tâches. *Hébergé* : fourni par GitHub. *Auto-hébergé* : machine fournie par l'équipe. Genesis n'en utilise pas (décision D-02). |
| **Runner éphémère** | Runner qui ne sert qu'à une tâche puis se réinitialise. |
| **Environnement GitHub** | Cible protégée (`publication`) dont l'utilisation demande une approbation humaine. |
| **Gate** | Tâche finale qui échoue si une tâche précédente a échoué. C'est le seul check obligatoire. |
| **Campagne** | Ensemble de cas exécutés à un moment donné : sur PR, après fusion, de nuit, pour une version candidate. |
| **Artefact** | Fichier produit par la CI et conservé (rapports, diagnostics, paquets). |
| **Version candidate** (*release candidate*) | SHA gelé et tagué `v1.1.0-rc.n`, qualifié avant livraison. |

## Tests

| Terme | Sens |
|---|---|
| **Palier (L0 à L5)** | Étape de vérification : build, schéma, préparation API, clients IDE, génération et compilation, application en marche. |
| **Cas** | Une combinaison testée, identifiée par un nom stable (`pg16-jdbc-intellij-springrest-maven-vue`). |
| **Matrice** | L'ensemble des cas, calculé à partir de `combinations.yaml`. |
| **Parité JDBC / script** | Égalité entre la description du schéma lue par connexion et celle lue dans le script SQL. |
| **Test d'approbation** (*golden test*) | Comparaison des fichiers générés à une version approuvée et versionnée. |
| **Provenance** | Lien entre un fichier généré et le template qui l'a produit. |
| **Cliquet** | Liste d'écarts connus qui ne peut que diminuer : un nouvel écart fait échouer, un écart corrigé doit être retiré de la liste. |
| **Couverture par paires** (*pairwise*) | Sélection de cas telle que chaque paire de valeurs de deux options apparaît au moins une fois. Par triplets : chaque triplet. |
| **Cas affecté** | Cas concerné par les fichiers modifiés dans une PR, d'après `impact.yaml`. |
| **Testcontainers** | Bibliothèque qui démarre de vrais serveurs (PostgreSQL, MySQL…) dans Docker pendant un test. |
| **Fixture** | Petit jeu de données conçu pour un cas précis. |
| **Test instable** (*flaky*) | Test qui échoue parfois sans changement de code. Placé en quarantaine. |
| **Quarantaine** | Tag qui retire un test instable des checks bloquants, avec un responsable et un délai. |
| **`diagnostic.json`** | Fiche écrite par chaque cas : palier en échec, fichier, template, commande de reproduction. |

## Genesis

| Terme | Sens |
|---|---|
| **Bibliothèque** | Base de démonstration fictive (35 tables, 6 vues, 282 246 lignes) utilisée par tous les tests réalistes. |
| **Contexte de génération** | Choix de l'utilisateur sérialisés (`genesis-context.json`). Entrée du Core, quelle que soit l'interface. |
| **Branche API** | `integration/genesis-vsc_and_genesis-api`. |
| **VSIX** | Paquet installable de l'extension VS Code. |
| **bootJar** | JAR exécutable de `genesis-api`, embarqué dans le VSIX. |
| **IPC** | Messages échangés entre la webview VS Code et l'extension, puis entre l'extension et l'API. |
| **CSP et nonce** | Politique de sécurité du contenu de la webview. Le *nonce* n'autorise que les scripts prévus. |
| **`isProd`** | Indicateur d'un générateur prêt pour la production (`true`) ou expérimental (`false`). |
| **Plugin Verifier** | Outil JetBrains qui vérifie la compatibilité du plugin avec les versions d'IntelliJ. |
| **Xvfb** | Écran virtuel qui permet de lancer VS Code ou IntelliJ sans écran physique en CI. |

# Genesis — Feuille de route de stabilisation

Au 13 décembre 2026, il reste 28 tickets ouverts (13 P1, 13 P2 et 2 P3) et 6 PR en cours.

**On commence par le projet Bibliothèque.** Un développeur qui vient de cloner Genesis doit pouvoir compiler l’API, installer l’extension VS Code et générer un backend Spring qui fonctionne, sans récupérer de fichiers sur le poste d’origine.

Chaque évolution passe par `dev`. Une fois l’ensemble testé, on fusionne **`dev` dans `main`** et on publie la version stable.

## 0. Compiler Genesis depuis un clone neuf et générer Bibliothèque

### Reconstruire l’extension VS Code

- [ ] Dans une copie séparée de `integration/genesis-vsc_and_genesis-api` (83d248a3), comparer le correctif du pack de démonstration aux sources du dépôt. Rétablir les fichiers manquants sans toucher au pack ni aux travaux locaux.
- [ ] Documenter les versions nécessaires et l’ordre de compilation. Construire l’API avec le JDK 21, puis les types partagés, les composants Vue, la webview et l’extension. Produire le JAR et le VSIX à partir du dépôt seul.
- [ ] Installer le VSIX dans un profil vierge. Ouvrir la webview, choisir un framework, se connecter à la base, générer le projet et l’ouvrir. Contrôler le démarrage de l’API, son port et son arrêt. Ajouter une politique de sécurité du contenu (CSP) à la webview et corriger la règle CSS signalée.

### Tester l’API à chaque PR

- [ ] [#305](https://github.com/superealabs/Genesis/issues/305) — Avant d’ajouter les nouvelles routes, examiner les 8 écarts entre les 55 routes du contrat REST et les 63 observées. Documenter les ajouts légitimes et s’assurer que le test échoue si une route disparaît.
- [ ] Automatiser la compilation, les tests Core et API, la construction du VSIX et un premier essai de génération. Le contrôle GitHub `submit-gradle` ne couvre pas à lui seul ce parcours.

### Comparer le résultat au premier essai

Le guide du jeu de test Bibliothèque se trouve en local dans `sample-db/bibliotheque/README.md` et reste à versionner séparément.

| Étape | Résultat obtenu avec les clés simples |
|---|---|
| Sélection | 35 tables et 6 vues |
| Génération | 41 lots, 164 tâches et 332 fichiers |
| Compilation | Le backend Spring compile avec Maven |
| Consultation | Les 41 listes répondent en HTTP 200 avec les mêmes totaux que les requêtes SQL |

- [ ] Restaurer la base de test et refaire ce parcours. Conserver l’identifiant du commit, le journal de génération, la liste des fichiers, les résultats Maven et les totaux SQL. Expliquer chaque écart avec le tableau.
- [ ] Restaurer `cles-composees.dump` dans une autre base et reproduire l’échec de compilation. Conserver ce test avec les clés composées jusqu’à la correction.

## 1. Corriger le code généré pour les clés composées et les relations

- [ ] Sur `ouvrage_auteur`, `indexation` et `participation`, suivre les deux parties de la clé primaire du modèle jusqu’aux routes REST, en passant par le DAO, le service et le contrôleur. Compiler le backend, puis créer, lire, modifier et supprimer un enregistrement dans une base jetable. Suivre ce défaut séparément de [#279](https://github.com/superealabs/Genesis/issues/279), qui porte sur les jointures du dashboard.
- [ ] Expliquer pourquoi l’assistant propose 45 relations pour 46 clés étrangères. Examiner en particulier `categorie.parent_id` et tester le parcours des sous-catégories sans boucle infinie.
- [ ] [#292](https://github.com/superealabs/Genesis/issues/292) — Créer deux schémas PostgreSQL contenant des tables de même nom. Contrôler que les tables, les vues et les clés correspondent bien au schéma choisi et conservent leurs noms SQL.

### Éviter de livrer des mots de passe avec le projet

- [ ] [#289](https://github.com/superealabs/Genesis/issues/289) — Supprimer le mot de passe administrateur commun aux applications générées. Éviter aussi d’écrire le mot de passe JDBC dans le projet. Pour Bibliothèque, cette correction avait dû être faite à la main.
- [ ] Utiliser des identifiants fictifs et rechercher toute trace de ces valeurs dans les fichiers livrés et les journaux. Examiner les alertes de dépendances sur la branche à publier.

Avant de poursuivre, les deux variantes de Bibliothèque doivent compiler et leurs relations doivent correspondre au schéma SQL. Rejouer les tests sur chaque branche qui reprend les corrections du Core.

## 2. Accélérer le rendu sans casser les conditions ni l’indentation

Sur le lot local de 250 fichiers, le prototype corrigé a généré le projet environ 3,1 fois plus vite que le moteur de `spring-mvc`. Il reste à intégrer ce correctif et à mesurer le gain sur le commit retenu.

- [ ] [#306](https://github.com/superealabs/Genesis/issues/306) — Ouvrir une PR de `feat/optim-engine` vers `dev` limitée au moteur. Reprendre la gestion des conditions imbriquées de la branche API/VS Code et celle des fins de ligne LF et CRLF de [#277](https://github.com/superealabs/Genesis/pull/277). Dans les boucles imbriquées, contrôler l’indentation à chaque itération et la portée des instructions Python.
- [ ] [#291](https://github.com/superealabs/Genesis/issues/291) — Garder les mêmes générateurs et templates pour isoler l’effet du moteur. Comparer les 1 908 cas et expliquer les 278 écarts déjà observés avec `dev`. Rejouer les 198 scénarios et comparer les 250 fichiers générés.
- [ ] Une fois les différences de contenu expliquées, mesurer les performances selon les seuils de [#306](https://github.com/superealabs/Genesis/issues/306). Joindre les résultats et l’identifiant du commit à la PR.
- [ ] Intégrer le moteur validé dans `dev`, puis dans la branche API/VS Code. Résoudre séparément les conflits du moteur et de `.gitignore`. Régénérer Bibliothèque. Garder [#291](https://github.com/superealabs/Genesis/issues/291) ouvert jusqu’aux essais Spring MVC de l’étape 4.

## 3. Générer un projet depuis un script SQL dans VS Code

Chaque PR reprend les changements de la précédente. Voici l’ordre de fusion à suivre.

**[#270](https://github.com/superealabs/Genesis/pull/270) → [#271](https://github.com/superealabs/Genesis/pull/271) → [#273](https://github.com/superealabs/Genesis/pull/273) → [#272](https://github.com/superealabs/Genesis/pull/272) → [#274](https://github.com/superealabs/Genesis/pull/274)**

Elles ciblent toutes la branche d’intégration API/VS Code. Après chaque fusion, mettre à jour les branches suivantes et relire les changements restants pour éviter de réintroduire du code déjà corrigé.

- [ ] **[#270](https://github.com/superealabs/Genesis/pull/270) — Reconnaître le dialecte SQL.** Reprendre les [neuf cas en échec](https://github.com/superealabs/Genesis/pull/270#issuecomment-7670111851). Partager l’analyse du SQL entre les outils, isoler les règles propres à chaque base et signaler les cas où le dialecte reste incertain. Tester PostgreSQL, MySQL, SQL Server et Oracle, puis l’assistant IntelliJ. Ouvrir un ticket dédié si nécessaire.
- [ ] **[#271](https://github.com/superealabs/Genesis/pull/271) — Changer de source dans l’assistant.** Passer du script A au script B, puis à JDBC et de nouveau au mode script. Contrôler la sélection et les relations à chaque étape ([#297](https://github.com/superealabs/Genesis/issues/297)). Tester une vue sans colonne `id` ([#298](https://github.com/superealabs/Genesis/issues/298)).
- [ ] **[#271](https://github.com/superealabs/Genesis/pull/271) — Protéger les fichiers pendant la génération** ([#296](https://github.com/superealabs/Genesis/issues/296)). Réutiliser le verrou, le répertoire temporaire et les contrôles de collision du lancement standard. Simuler deux lancements simultanés, puis une panne. En cas d’échec, le dossier de destination doit rester intact.
- [ ] **[#273](https://github.com/superealabs/Genesis/pull/273) — Contrôler les réponses de l’IA.** Après nettoyage, refuser les réponses sans SQL exploitable ([#303](https://github.com/superealabs/Genesis/issues/303)). Simuler un fournisseur lent ou en erreur pour tester les délais et le filtrage des messages renvoyés ([#304](https://github.com/superealabs/Genesis/issues/304)).
- [ ] **[#272](https://github.com/superealabs/Genesis/pull/272) — Adapter les formulaires au schéma sélectionné.** Distinguer une demande sans filtre d’une demande portant sur une table inconnue ([#301](https://github.com/superealabs/Genesis/issues/301)). Quand le schéma change, réexaminer les choix enregistrés pour chaque colonne ([#302](https://github.com/superealabs/Genesis/issues/302)).
- [ ] **[#274](https://github.com/superealabs/Genesis/pull/274) — Sauvegarder le script sans écraser les modifications.** Préserver les éditions manuelles et donner un nom unique à chaque ajout ([#299](https://github.com/superealabs/Genesis/issues/299)). Publier le script une seule fois par génération depuis VS Code ([#300](https://github.com/superealabs/Genesis/issues/300)). En mode JDBC ou après un échec, aucun script ne doit être créé.
- [ ] Compléter [#305](https://github.com/superealabs/Genesis/issues/305) à chaque PR. Les 4 routes du mode script, les 2 de l’IA et les 6 des formulaires portent le total attendu à 75. Comparer aussi les paramètres et les réponses de chaque route.

Pour terminer, refaire les deux parcours depuis le VSIX reconstruit, d’abord avec JDBC, puis avec un script. Une erreur doit être visible dans l’interface et ne laisser aucun projet partiellement publié.

## 4. Retrouver les mêmes chiffres dans IntelliJ, Spring MVC et la base

### Réunir les changements du dashboard

- [ ] [#295](https://github.com/superealabs/Genesis/issues/295) — [#277](https://github.com/superealabs/Genesis/pull/277) a déjà intégré le commit `29310678` dans `spring-mvc`. La PR [#276](https://github.com/superealabs/Genesis/pull/276) propose ce même commit à `feat/optim-engine`. Après la fusion du moteur, choisir une seule voie d’intégration, mettre à jour la cible de la PR et résoudre les huit conflits. Attendre la fin des essais avant de fusionner.
- [ ] [#284](https://github.com/superealabs/Genesis/issues/284) — Écrire une requête SQL indépendante pour chaque cas métier. Comparer son résultat à l’aperçu jOOQ dans IntelliJ et au projet Spring généré. Couvrir plusieurs relations vers une même table, des chemins de longueurs différentes, les clés composées et les résultats vides.

### Corriger les jointures et les filtres

Pour un chiffre d’affaires par région, la région du client et celle du magasin peuvent donner deux résultats différents. Le choix de l’utilisateur doit déterminer la jointure et rester enregistré à la réouverture du dashboard.

- [ ] Conserver les noms SQL physiques ([#280](https://github.com/superealabs/Genesis/issues/280)) et utiliser toutes les colonnes de chaque clé étrangère composée ([#279](https://github.com/superealabs/Genesis/issues/279)).
- [ ] Quand plusieurs chemins sont possibles, demander lequel utiliser et mémoriser la réponse ([#281](https://github.com/superealabs/Genesis/issues/281)). Tester les deux calculs par région sur des données qui permettent de les distinguer.
- [ ] Donner un alias unique aux colonnes homonymes ([#282](https://github.com/superealabs/Genesis/issues/282)) et appliquer les mêmes types de filtres dans l’aperçu et dans Spring MVC ([#283](https://github.com/superealabs/Genesis/issues/283)).

### Tester l’affichage, les accès et les résultats

- [ ] Distinguer une requête en erreur d’un résultat vide ([#285](https://github.com/superealabs/Genesis/issues/285)). Charger les graphiques à la demande et limiter les requêtes ([#286](https://github.com/superealabs/Genesis/issues/286)). Afficher l’étape Dashboard uniquement pour les générateurs compatibles ([#287](https://github.com/superealabs/Genesis/issues/287)).
- [ ] Échapper les titres et les options selon leur emplacement dans le HTML ([#288](https://github.com/superealabs/Genesis/issues/288)). Pour chaque rôle, tester l’accès depuis l’interface et par URL directe, avec ou sans authentification selon la configuration ([#290](https://github.com/superealabs/Genesis/issues/290)). Refaire les contrôles de [#289](https://github.com/superealabs/Genesis/issues/289).
- [ ] Pour [#284](https://github.com/superealabs/Genesis/issues/284), comparer les clés, les valeurs, les doublons et les totaux. Au 13 décembre 2026, Bibliothèque comptait **1 005 retards et 2 159 impayés pour 3 764 €**. Si une vue utilise la date du jour, exécuter la requête de comparaison à la même date.
- [ ] Pour [#291](https://github.com/superealabs/Genesis/issues/291), compiler les projets Spring avec Maven et Gradle, avec et sans dashboard. Dans le navigateur, essayer les formulaires avec clés étrangères, les pages de détail, le tri, les listes, les cartes et le dashboard. Tester aussi les fichiers Vue, .NET et Python concernés.

## 5. Tout intégrer dans `dev`, puis fusionner `dev` dans `main`

- [ ] Une fois les tests métier réussis, répartir le découpage des composants IntelliJ ([#293](https://github.com/superealabs/Genesis/issues/293)) et l’isolation de jOOQ ([#294](https://github.com/superealabs/Genesis/issues/294)) dans deux PR distinctes. Refaire les mêmes essais après chacune.
- [ ] Regrouper progressivement dans `dev` le moteur, l’API, VS Code, le dashboard, les corrections et les refactorisations. Comparer les branches avant chaque fusion. Lors du premier relevé, 82 commits de `dev` manquaient à `main` et 53 commits de `main` manquaient à `dev`. Actualiser ces chiffres, préserver les mises à jour de dépendances de `main` et examiner les différences de configuration.
- [ ] Cloner le commit final de `dev` et installer la CLI, l’extension VS Code et le plugin IntelliJ. Générer, compiler et démarrer les applications. Tester la navigation, les écritures sur une base jetable et la régénération. Essayer séparément Git et Docker si la livraison les inclut.
- [ ] Publier une préversion à partir du commit testé de `dev`. Documenter les versions, les écarts acceptés, les résultats des tests et la procédure de retour arrière.
- [ ] Ouvrir la PR finale **`dev` → `main`**. Tester le résultat de la fusion avec `main` à jour. Si un défaut apparaît, le corriger dans `dev` et relancer les tests avant de fusionner.
- [ ] Sur `main`, confirmer que toutes les évolutions validées dans `dev` sont présentes et que les tests passent. Créer le tag stable sur ce commit de `main`. Pour fermer chaque ticket, joindre la PR et les résultats qui confirment la correction.

**Quand publier la version stable ?** Tous les P1 de la version doivent être résolus. Une perte de fichier, un secret dans les livrables, un défaut de droits ou un écart métier inexpliqué bloque la publication. Les deux P3 peuvent être traités après la première préversion, mais ils restent à terminer pour solder les 28 tickets.

## Ce qui peut avancer en parallèle

Pendant la reconstruction de l’extension, préparer les tests SQL de [#270](https://github.com/superealabs/Genesis/pull/270) et les requêtes de comparaison de [#284](https://github.com/superealabs/Genesis/issues/284). Une fois les problèmes de clés et de relations corrigés, les tests API indépendants peuvent avancer pendant les essais du moteur.

Intégrer les changements du Core un par un. Pour chaque étape, noter le commit, la commande exécutée, le résultat et ce qui reste à tester.

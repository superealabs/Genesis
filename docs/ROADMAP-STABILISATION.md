# Genesis — Feuille de route de stabilisation

Proposition du 13 décembre 2026 • 28 issues ouvertes (13 P1, 13 P2, 2 P3) • 6 PR ouvertes

**Objectif final — Toutes les évolutions → `dev` → `main`.** Chaque chantier doit être intégré et testé dans `dev` avant la fusion finale de `dev` dans `main`.

**Première livraison attendue** — Un autre développeur peut partir d’un clone propre, construire l’API et le VSIX, générer le backend Bibliothèque, le compiler et vérifier ses résultats sans récupérer de fichier sur le poste d’origine.

## 0. Rendre la référence reproductible

- [ ] Partir de `integration/genesis-vsc_and_genesis-api` (83d248a3) dans une copie isolée. Conserver le checkout utilisateur et le pack de démonstration. Comparer le patch du pack au dépôt. Rétablir les sources manquantes et les ressources nécessaires, documenter les versions et l’ordre de compilation (types → Vue → webview → extension, API sous JDK 21).
- [ ] Produire un VSIX et son JAR à partir du dépôt seul. Installer dans un profil vierge et tester la webview, la sélection du framework, la connexion, la génération et l’ouverture du résultat. Vérifier le démarrage, le port et l’arrêt de l’API. Traiter l’absence de CSP de la webview et le signalement CSS.
- [ ] [#305](https://github.com/superealabs/Genesis/issues/305) — Sur la base seule, examiner les 8 écarts du contrat REST (55 routes attendues, 63 observées). Accepter explicitement les ajouts légitimes. Vérifier que le test détecte encore un retrait. Les 12 routes suivantes arrivent avec les PR correspondantes.
- [ ] Automatiser compilation, tests Core et API, construction du VSIX et recette minimale sur chaque PR. Le seul contrôle GitHub affiché actuellement, `submit-gradle`, ne démontre pas ces résultats.
- [ ] Rejouer la référence Bibliothèque (jeu de test local, guide dans `sample-db/bibliotheque/README.md`, à versionner séparément) sur une base de test restaurée. Conserver le SHA, le journal de génération, la liste de fichiers, les résultats Maven et les totaux SQL. Référence antérieure à clés simples — 35 tables, 6 vues, 41 lots, 164 tâches, 332 fichiers, 41 listes HTTP 200 avec totaux conformes. Un écart de volume doit être expliqué.
- [ ] Reproduire en test séparé l’échec de compilation avec `cles-composees.dump`. Garder ce cas visible jusqu’à correction, sans convertir les clés en identifiants simples pour faire passer le test.

**Sortie** — Construction propre et recette à clés simples vertes. Défauts restants reproduits par des tests ciblés. Le pack déjà livré ne remplace pas ce contrôle.

## 1. Corriger les défauts transversaux avant diffusion

- [ ] Suivre séparément le CRUD à clés primaires composées. Vérifier modèle, DAO, service, contrôleur et routes par identifiant sur ouvrage_auteur, indexation et participation. Compiler puis lire, créer, modifier et supprimer dans une copie jetable. [#279](https://github.com/superealabs/Genesis/issues/279) concerne les jointures du dashboard, ce qui ne couvre pas ce défaut.
- [ ] Examiner la relation récursive categorie.parent_id absente de la sélection. Tester une hiérarchie sans boucle infinie et expliquer les 45 relations proposées pour 46 clés étrangères.
- [ ] [#292](https://github.com/superealabs/Genesis/issues/292) — Tester la découverte PostgreSQL avec deux schémas contenant des tables homonymes. Vérifier tables, vues et clés, puis la correspondance des noms physiques.
- [ ] [#289](https://github.com/superealabs/Genesis/issues/289) — Éliminer le mot de passe administrateur universel. Traiter également l’écriture du secret JDBC dans les fichiers générés, qui avait été corrigée manuellement dans le pack. Vérifier les artefacts et les journaux avec des données fictives. Examiner les alertes de dépendances sur la branche réellement livrée.

**Sortie** — Les deux variantes Bibliothèque compilent et les contrôles de relations sont justes. Aucun secret de test embarqué dans les livrables. Les corrections sont testées sur les branches qui consomment le code concerné.

## 2. Stabiliser le moteur indépendamment du dashboard

- [ ] [#306](https://github.com/superealabs/Genesis/issues/306) — Préparer une PR moteur seule vers `dev` depuis `feat/optim-engine`. Garder les conditions imbriquées d’API/VSC et la gestion LF/CRLF de [#277](https://github.com/superealabs/Genesis/pull/277). Tester l’indentation des itérations imbriquées et la portée Python.
- [ ] [#291](https://github.com/superealabs/Genesis/issues/291) — Comparer les sorties à générateurs constants. Distinguer les changements du moteur de ceux des templates. Vérifier les 1 908 cas, qualifier les 278 écarts historiques avec dev, rejouer les 198 scénarios et les 250 fichiers. Appliquer les seuils de [#306](https://github.com/superealabs/Genesis/issues/306) après validation du contenu.
- [ ] Reporter le moteur validé sur l’intégration API/VSC. Vérifier les conflits du moteur et de `.gitignore`, puis la recette Bibliothèque. Ne pas fermer [#291](https://github.com/superealabs/Genesis/issues/291) avant la recette MVC finale.

**Sortie** — Aucune différence de rendu inexpliquée, mesures reproductibles sur le SHA retenu. Le prototype corrigé mesuré à environ 3,1× sur un lot local reste à intégrer.

## 3. Terminer la pile SQL et VS Code

Ordre des dépendances Git : [#270](https://github.com/superealabs/Genesis/pull/270) → [#271](https://github.com/superealabs/Genesis/pull/271) → [#273](https://github.com/superealabs/Genesis/pull/273) → [#272](https://github.com/superealabs/Genesis/pull/272) → [#274](https://github.com/superealabs/Genesis/pull/274). Les cinq PR ciblent actuellement la même intégration. Après chaque fusion, actualiser les branches suivantes et vérifier que le diff ne réintroduit pas le code précédent.

- [ ] [#270](https://github.com/superealabs/Genesis/pull/270) — Reprendre les [neuf cas en échec](https://github.com/superealabs/Genesis/pull/270#issuecomment-7670111851). Mutualiser l’analyse, séparer règles de dialecte et analyse SQL, gérer les cas indéterminés. Tester PostgreSQL, MySQL, SQL Server et Oracle, puis l’assistant IntelliJ. Ouvrir un suivi dédié si nécessaire.
- [ ] [#271](https://github.com/superealabs/Genesis/pull/271) — [#297](https://github.com/superealabs/Genesis/issues/297) puis [#298](https://github.com/superealabs/Genesis/issues/298) puis [#296](https://github.com/superealabs/Genesis/issues/296). Tester script A → B → JDBC → script, vues sans id, relations et sélection. Partager verrou, préparation temporaire, collisions et publication avec le lancement standard. Vérifier deux lancements concurrents et une panne sans modification de la destination.
- [ ] [#273](https://github.com/superealabs/Genesis/pull/273) — [#303](https://github.com/superealabs/Genesis/issues/303) et [#304](https://github.com/superealabs/Genesis/issues/304). Valider le SQL nettoyé, les délais et les erreurs filtrées avec un fournisseur simulé.
- [ ] [#272](https://github.com/superealabs/Genesis/pull/272) — [#301](https://github.com/superealabs/Genesis/issues/301) et [#302](https://github.com/superealabs/Genesis/issues/302). Vérifier les filtres absents ou inconnus et la revalidation des formulaires lors d’un changement de schéma.
- [ ] [#274](https://github.com/superealabs/Genesis/pull/274) — [#299](https://github.com/superealabs/Genesis/issues/299) avant [#300](https://github.com/superealabs/Genesis/issues/300). Préserver les éditions manuelles, garantir des noms uniques pour les ajouts et publier le script une seule fois par génération VS Code. Aucun fichier indu en JDBC ou après échec.
- [ ] Terminer [#305](https://github.com/superealabs/Genesis/issues/305) au fil des PR. Vérifier les ajouts attendus de 4, 2 et 6 routes, les paramètres et les réponses. Le total de 75 est un repère sur la pile examinée, pas un critère suffisant.

**Sortie** — Deux parcours complets depuis le VSIX reconstruit, JDBC et script. Contrats validés, fichiers préservés, erreurs explicites et aucune publication partielle silencieuse.

## 4. Intégrer et valider le dashboard

- [ ] [#295](https://github.com/superealabs/Genesis/issues/295) — [#277](https://github.com/superealabs/Genesis/pull/277) est déjà fusionnée dans `spring-mvc`. [#276](https://github.com/superealabs/Genesis/pull/276) reprend le même sommet 29310678 vers `feat/optim-engine`. Choisir un seul chemin vers le moteur validé. Actualiser la cible après la PR moteur et résoudre les huit conflits recensés. Garder le résultat en revue jusqu’à la fin des contrôles.
- [ ] [#284](https://github.com/superealabs/Genesis/issues/284) — Écrire d’abord les comparaisons SQL de référence → aperçu jOOQ → projet Spring généré. Inclure plusieurs relations vers une même table, chemins de longueurs différentes, clés composées et résultats vides.
- [ ] [#280](https://github.com/superealabs/Genesis/issues/280) → [#279](https://github.com/superealabs/Genesis/issues/279) → [#281](https://github.com/superealabs/Genesis/issues/281) → [#282](https://github.com/superealabs/Genesis/issues/282) → [#283](https://github.com/superealabs/Genesis/issues/283). Préserver les noms physiques, utiliser toutes les colonnes de la FK composite, faire choisir et mémoriser le chemin métier ambigu, garantir des alias uniques et aligner les types des filtres. Vérifier que la région du client et celle du magasin donnent bien des agrégats distincts.
- [ ] [#285](https://github.com/superealabs/Genesis/issues/285), [#286](https://github.com/superealabs/Genesis/issues/286), [#287](https://github.com/superealabs/Genesis/issues/287) — Distinguer erreur et absence de données, borner les requêtes, charger à la demande et proposer uniquement les générateurs compatibles.
- [ ] [#288](https://github.com/superealabs/Genesis/issues/288) et [#290](https://github.com/superealabs/Genesis/issues/290) — Échappement adapté au contexte et matrice de droits. Tester accès direct et interface pour chaque rôle, avec et sans authentification selon la configuration. Revalider [#289](https://github.com/superealabs/Genesis/issues/289).
- [ ] Terminer [#284](https://github.com/superealabs/Genesis/issues/284) et [#291](https://github.com/superealabs/Genesis/issues/291). Comparer les résultats par clé, valeurs, doublons et totaux. Dans le navigateur, contrôler formulaires FK, détails, tri, listes, cartes et dashboard. Compiler Spring Maven et Gradle avec et sans dashboard. Tester aussi les sorties Vue, .NET et Python concernées.

**Sortie** — Les résultats de l’aperçu et de l’application concordent avec le SQL indépendant. Pour Bibliothèque au 13/12/2026, les contrôles datés donnent 1 005 retards et 2 159 impayés pour 3 764 €. La vue liée à la date courante doit être comparée à une requête portant sur la même date.

## 5. Converger vers une version stable

- [ ] [#293](https://github.com/superealabs/Genesis/issues/293) et [#294](https://github.com/superealabs/Genesis/issues/294) — Isoler les refactorisations IntelliJ et jOOQ dans des PR séparées une fois les tests métier verts. Rejouer la même recette après chacune.
- [ ] Fusionner progressivement dans `dev` toutes les évolutions validées, y compris le moteur, l’intégration API/VS Code, le dashboard, les corrections et les refactorisations. Comparer explicitement `dev`, l’intégration API/VSC, le dashboard validé et `main`. Au pointage, dev et main ont respectivement 82 et 53 commits absents de l’autre. Préserver les mises à jour de dépendances de main et examiner les différences de configuration.
- [ ] Refaire la recette depuis un clone propre sur le commit final de `dev`. Installer CLI, extension VS Code et plugin IntelliJ, tester génération, compilation, démarrage, navigation, écritures sur base jetable et régénération. Vérifier séparément les intégrations Git et Docker si livrées.
- [ ] Documenter les versions, écarts acceptés, preuves et procédure de retour arrière. Publier la préversion depuis le commit testé de `dev`.
- [ ] Ouvrir la PR finale `dev` → `main`. Vérifier le résultat de fusion avec `main` à jour. Si une correction est nécessaire, l’intégrer dans `dev` et rejouer les contrôles avant de fusionner la PR.
- [ ] Vérifier sur `main` que toutes les évolutions validées de `dev` sont présentes et que les contrôles passent. Créer le tag stable sur ce commit de `main`. Fermer chaque ticket avec sa PR et ses résultats vérifiés.

**Règle de livraison** — Aucun P1 ouvert sur le périmètre livré, aucune perte de fichier, aucun secret embarqué, aucun défaut de droits ou écart métier inexpliqué. Les deux P3 peuvent suivre la première préversion, mais restent à terminer pour solder les 28 tickets.

## Organisation proposée

Limiter les modifications simultanées du Core. Pendant la phase 0, préparer les tests SQL de [#270](https://github.com/superealabs/Genesis/pull/270) et les références métier de [#284](https://github.com/superealabs/Genesis/issues/284). Après la phase 1, avancer sur les tests API indépendants pendant la validation du moteur. Intégrer les changements partagés un par un et consigner pour chaque étape le SHA, la commande, le résultat et les limites de couverture.

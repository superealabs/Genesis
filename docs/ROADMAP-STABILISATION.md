# Genesis · Feuille de route de stabilisation (V3)

**Mise à jour du 20 décembre 2026** · Responsable : Nomena Vahatriniaina (`Nomena-1918`) · Remplace la [V2 du 18 décembre](https://github.com/superealabs/Genesis/blob/e508dad3/docs/ROADMAP-STABILISATION.md)

## En bref

De juillet à décembre 2026, cinq personnes ont fait évoluer Genesis sur une quinzaine de branches parallèles. Cette feuille de route explique **comment tout ramener dans `dev`, puis dans `main`, sans rien casser**, et **comment construire en même temps une CI qui le prouve à chaque étape**.

Le travail est découpé en **neuf jalons (J0 à J8)**. Chaque jalon a un critère de sortie vérifiable : on ne passe pas au suivant tant qu'il n'est pas atteint. Chaque changement passe par une Pull Request numérotée (PR-01, PR-02…) décrite dans le [plan des PR](stabilisation/03-plan-des-pull-requests.md).

Si tu découvres le projet, lis cette page en entier (10 minutes), puis les [règles de contribution](stabilisation/01-regles-de-contribution.md). Le reste se consulte au moment où tu travailles sur le sujet.

---

## 1. Où en est-on au 20 décembre 2026 ?

| Sujet | État vérifié | Conséquence |
|---|---|---|
| `dev` | `54ac8a9f`. Contient Git, Docker, formulaires `uiType`, mode script (Core/IntelliJ), `.env` ([#309](https://github.com/superealabs/Genesis/pull/309)) et la base d'essai Bibliothèque ([#311](https://github.com/superealabs/Genesis/pull/311)). | C'est la base de départ. Ce qui y fonctionne doit continuer de fonctionner. |
| `main` | `9ec7fc99`. 53 commits absents de `dev` (surtout des montées de dépendances Dependabot), 92 commits de `dev` absents de `main`. | `main` doit d'abord être réintégré dans `dev` (PR-07), puis ne plus recevoir que `dev`. |
| Branches distantes | 18 branches, dont 13 à intégrer, 1 doublon et 3 historiques. | Fiche par branche dans l'[inventaire](stabilisation/02-inventaire-des-branches.md). |
| PR ouvertes | 7 : [#270](https://github.com/superealabs/Genesis/pull/270)–[#274](https://github.com/superealabs/Genesis/pull/274) (chaîne SQL), [#276](https://github.com/superealabs/Genesis/pull/276) (doublon), [#308](https://github.com/superealabs/Genesis/pull/308) (plusieurs FK vers une même table). | Aucune n'est fusionnable en l'état, sauf #276 qui doit être fermée. |
| Issues ouvertes | 29 : [#279](https://github.com/superealabs/Genesis/issues/279) à [#307](https://github.com/superealabs/Genesis/issues/307). Toutes sont dans le périmètre de cette version. | Chaque issue est reliée à une PR dans la [table de traçabilité](stabilisation/annexes/A-tracabilite.md). |
| **CI** | **Aucune.** Le dépôt ne contient aucun workflow GitHub Actions, seulement `dependabot.yml`. | Rien ne vérifie automatiquement une PR aujourd'hui. Le jalon J0 la crée. |
| **Protection des branches** | **Aucune.** Le seul ruleset (« Master Branch ») est désactivé et ne vise que les tags. Le dépôt est public et compte 15 administrateurs. | N'importe quel administrateur peut pousser directement sur `dev` ou `main`. Le jalon J0 l'interdit. |
| Build | Le lanceur `gradlew` manque sur `dev` (seul `gradlew.bat` est présent). `genesis-api` n'est pas déclaré dans `settings.gradle.kts` de `dev`. | Corrigé par PR-02 et PR-67. |
| Versions | Projet racine `0.0.1`, `plugin.xml` `1.0.1`, JetBrains Marketplace `1.0.3`, VSIX `0.0.1`, JAR API `1.0.0`. | Une seule source de version pour la livraison (décision D-08). |

Les trois documents de départ (V2 de cette roadmap, bilan des stagiaires, plan d'implémentation) contiennent des chiffres qui ne concordent pas avec Git. Les corrections sont listées dans l'[annexe B](stabilisation/annexes/B-ecarts-entre-documents.md). **En cas de désaccord, le code, Git et GitHub font foi, puis ce dossier** (décision D-11).

---

## 2. Trois règles sans exception

1. **Rien n'arrive sur une branche partagée sans PR relue et CI verte.** Les branches partagées sont `main`, `dev`, `spring-mvc` et `integration/genesis-vsc_and_genesis-api`. Pas de push direct, même pour un administrateur, même pour « une petite correction ». Sur ta propre branche de travail, tu pousses librement.
2. **Une PR traite un seul sujet.** Une correction, une fusion de branche ou une montée de version : jamais deux à la fois. Si tu découvres un autre problème en cours de route, ouvre une issue et une autre PR.
3. **Quand `dev` est rouge, on s'arrête.** Si la campagne lancée après une fusion échoue, plus aucune fusion n'a lieu vers `dev` tant que la cause n'est pas corrigée ou la PR annulée (*revert*). Le détail figure dans les [règles de contribution](stabilisation/01-regles-de-contribution.md#8-que-faire-quand-dev-casse-).

---

## 3. La feuille de route en un coup d'œil

Trois couloirs avancent en parallèle. Seul le couloir `dev` décide de l'ordre d'arrivée.

```mermaid
flowchart LR
  subgraph DEV["Couloir dev (ordre des fusions)"]
    J0["J0 · Socle<br/>gouvernance + CI L0"] --> J1["J1 · Core fiable<br/>4 SGBD, noms SQL, FK, secrets"]
    J1 --> J2["J2 · Moteur optimisé<br/>#306 + tests d'approbation"]
    J2 --> J3M["J3 · Fusion spring-mvc → dev"]
    J3M --> J4M["J4 · Fusion branche API → dev"]
    J4M --> J5["J5 · Site vitrine"]
    J5 --> J6["J6 · Historique et refactorings"]
    J6 --> J7["J7 · Montées de version"]
    J7 --> J8["J8 · Livraison dev → main"]
  end
  subgraph MVC["Couloir spring-mvc"]
    M1["Port du dashboard REST/.NET<br/>depuis feat/dashboard-backend"] --> M2["Synchronisation avec dev<br/>(après J2)"] --> M3["Correctifs dashboard<br/>#279–#291"]
  end
  subgraph API["Couloir branche API"]
    A1["VSIX reproductible #307<br/>contrat REST #305"] --> A2["Chaîne SQL #270 → #274<br/>+ fix/model_llm"] --> A3["Synchronisation avec dev<br/>(après J3)"]
  end
  J0 -.-> M1
  J0 -.-> A1
  M3 --> J3M
  A3 --> J4M
```

Les couloirs `spring-mvc` et API démarrent dès que J0 est terminé, sans attendre J1 et J2. Ils ne fusionnent dans `dev` qu'à leur tour, après s'être synchronisés avec la dernière version de `dev`.

---

## 4. Les jalons

Chaque jalon correspond à un *milestone* GitHub du même nom. Le détail de chaque PR (contenu, tests, responsable, critère de fin) est dans le [plan des PR](stabilisation/03-plan-des-pull-requests.md).

| Jalon | Objectif | Peut commencer quand | Terminé quand (critère vérifiable) | PR |
|---|---|---|---|---|
| **J0 · Socle** | Rendre les règles applicables et poser la première CI. | Maintenant. | Rulesets actifs sur les 4 branches partagées. Le check `CI / gate` est obligatoire et vert sur `dev`. `main` est réintégré dans `dev`. Une photographie de référence de `dev` est archivée. | PR-01 à PR-09, PR-07b |
| **J1 · Core fiable** | Corriger sur `dev` ce qui fausse déjà la génération et charger Bibliothèque sur les 4 SGBD. | J0 terminé. | L1 vert sur PostgreSQL 16, MySQL 8.4, SQL Server 2022 et Oracle (Free 23ai en CI, 19c réel contrôlé sur le Mac de Nomena). Parité JDBC/script sans écart non expliqué. Aucun secret dans les artefacts générés. Le premier parcours L4–L5 (Spring REST, PostgreSQL, backend seul) est vert. | PR-10 à PR-26 |
| **J2 · Moteur** | Corriger la perte d'indentation dans les boucles, puis intégrer le moteur optimisé ([#306](https://github.com/superealabs/Genesis/issues/306)) sans autre changement des sorties. | J1 terminé. | L'indentation des boucles est conservée et le Python généré passe `py_compile`. Les tests d'approbation sont identiques, sauf différences approuvées une à une. Gain mesuré ≥ 1,5× selon le protocole de #306. | PR-30 à PR-33 |
| **J3 · Spring MVC et dashboard** | Réunir Spring MVC, le dashboard MVC, REST et .NET sur `spring-mvc`, corriger #279–#291, puis fusionner dans `dev`. | Port du dashboard : après J0. Synchronisation : après J2. | Les 9 visualisations donnent les mêmes chiffres en SQL, dans l'aperçu jOOQ, dans la réponse HTTP et à l'écran, pour Spring MVC, Spring REST et .NET REST, Maven et Gradle, sur les 4 SGBD. PR-55 fusionnée. | A-3.1, PR-40 à PR-55 |
| **J4 · API, VS Code et SQL** | Rendre le VSIX reproductible, intégrer la chaîne SQL, puis fusionner la branche API dans `dev`. | Travail sur la branche : après J0. Fusion dans `dev` : après J3. | VSIX construit par la CI depuis un checkout neuf, installé dans un profil vierge, génération JDBC et script réussie. Contrat REST de 75 routes vert. PR-67 fusionnée. | PR-60 à PR-67, #270–#274 |
| **J5 · Site vitrine** | Extraire le site et le Playground sans l'ancienne copie de l'API. | J4 terminé. | Le Playground produit un ZIP avec l'API de `dev`. Ce ZIP compile et démarre. La 2FA de Siteback passe ses tests. | PR-70 |
| **J6 · Historique et refactorings** | Archiver les anciennes branches, livrer [#293](https://github.com/superealabs/Genesis/issues/293) et [#294](https://github.com/superealabs/Genesis/issues/294). | J5 terminé (J6.1 peut commencer plus tôt). | 3 tags d'archive posés. #293 et #294 fusionnées sans changement des fichiers générés. Plus aucun affichage console de diagnostic dans Core (PR-83). | A-6.1, PR-80 à PR-83 |
| **J7 · Versions** | Proposer Java 25, Spring Boot 4.1 et .NET 10 sans casser les anciens projets. | J6 terminé. Les essais préparatoires peuvent commencer plus tôt. | Chaque nouvelle pile est verte sur les 4 SGBD. Un ancien projet se rouvre et se régénère sans migration forcée. | PR-90 à PR-96 |
| **J8 · Livraison** | Livrer `dev` dans `main` et publier la version. | J7 terminé. | Campagne complète à 100 % sur le candidat. PR `dev → main` fusionnée. Tag `v1.1.0` posé. Paquets publiés et réinstallés. | PR-100, PR-101 |

**Pourquoi cet ordre ?**

- J1 avant J2 : on corrige d'abord les métadonnées SQL avec l'ancien moteur, pour qu'un écart observé ensuite ne puisse venir que du moteur.
- Dans J2, la correction de l'indentation **bloque la fusion** du moteur optimisé : `stripLeading()` retire l'indentation au début de chaque tour de boucle et peut rendre le Python généré invalide. L'appel est déjà présent dans `dev` et `feat/optim-engine` en hérite ; `spring-mvc` ne l'a plus. Détail dans [PR-31](stabilisation/03-plan-des-pull-requests.md).
- J2 avant J3 : `spring-mvc` et la branche API modifient elles aussi `GenesisTemplateEngine.java`. En livrant le moteur d'abord, on résout ce conflit une seule fois, dans des conditions contrôlées.
- J3 avant J4 : `spring-mvc` touche 10 fichiers du Core que la branche API touche aussi. La branche API, plus volumineuse (332 commits), se synchronise une seule fois, sur un `dev` qui contient déjà Spring MVC.

---

## 5. Qui fait quoi

Les stages sont terminés. Les quatre stagiaires ont confirmé le 20 décembre 2026 qu'ils restent disponibles fin 2026 et en 2027, **bénévolement, 1 à 2 heures par jour en moyenne**. Les responsables ci-dessous ont été choisis d'après les travaux de chacun.

**Ce que ce rythme implique** :
- les tailles du plan (S : 1 jour, M : 2 à 4 jours, L : 1 à 2 semaines) comptent des journées pleines. À 1 ou 2 heures par jour, une PR de taille S prend environ une semaine à un stagiaire ;
- une PR de taille L confiée à un stagiaire est découpée en PR plus petites au moment de la commencer, ou réalisée en binôme avec Nomena ;
- aucune échéance n'est imposée aux stagiaires : les jalons avancent à leur rythme, et le chemin critique (CI, moteur, fusions) reste chez Nomena ;
- une PR bloquée plus de deux semaines sans nouvelle revient à Nomena, sans reproche.

| Personne | Compte GitHub | Périmètre | PR pressenties |
|---|---|---|---|
| **Nomena Vahatriniaina** | `Nomena-1918` | Mainteneur. Gouvernance, CI, moteur, métadonnées SQL, livraison. Relit toutes les PR qui touchent `genesis-core`. | PR-01 à PR-09, PR-07b, PR-10, PR-15b, PR-17, PR-18, PR-21, PR-23, PR-25, PR-30 à PR-33, PR-80, PR-90, PR-95, PR-100, PR-101 |
| **Vanille Anderson** | `VanilleSoa` | Spring MVC, dashboard MVC, `genesis-api`, Oracle. | PR-13, PR-15, PR-16, PR-18b, PR-19, PR-40, PR-42, PR-46 à PR-48, PR-50 à PR-52, PR-54, PR-55, PR-64, PR-91, PR-92, PR-94a |
| **Myah Rakoto Andrianohavy** | `AlphaTech23` | Dashboard commun, IntelliJ, REST/.NET, multi-FK, secrets, SQL Server. | PR-12, PR-14, PR-22, PR-26, PR-40b, PR-41, PR-43 à PR-45, PR-49, PR-53, PR-81, PR-82, PR-93 |
| **Ny Antema Ranaivosolohery** | `WesleyRS-creator` | `genesis-sdk-web`, extension VS Code. | PR-60 à PR-63, PR-66, PR-67 |
| **Tokiniaina Randriamampianina** | `tookNyAina0907` | Mode script, IA, formulaires API, MySQL, site vitrine. | PR-11, PR-20, PR-24, #270 à #274, PR-83, PR-65, PR-70, PR-94b |

**Relecture.** L'auteur d'une PR ne la relit jamais lui-même. Les PR des stagiaires sont relues par Nomena. Celles de Nomena sont relues par le stagiaire le plus proche du sujet. Le fichier `CODEOWNERS` désigne automatiquement les relecteurs (voir l'[annexe D](stabilisation/annexes/D-modeles-github.md)).

---

## 6. Décisions prises le 20 décembre 2026

| N° | Décision | Pourquoi |
|---|---|---|
| D-01 | **Tout le périmètre est livré avant `main`** : les 29 issues (y compris [#279](https://github.com/superealabs/Genesis/issues/279)), le dashboard REST/.NET, le site vitrine et les montées de version. | La V2 excluait #279. Le bilan et le plan l'incluaient. Arbitrage de Nomena. |
| D-02 | **CI hybride.** Toute l'automatisation (PR, après fusion, nuit, tests d'interface des IDE) tourne sur les runners gratuits de GitHub, avec Oracle Database Free 23ai comme substitut d'Oracle. **Oracle 19c réel tourne sur le Mac de Nomena** (M3 Pro, Docker, image ARM64 construite localement et jamais publiée), lancé à la main sur les PR étiquetées `oracle-19c` et à la fin de J1, J7 et J8. Voir la [CI, section 1.1](stabilisation/05-integration-continue.md#11-oracle-19c-sur-le-mac-de-nomena). | Aucune image Oracle 19c n'est utilisable librement sur un runner GitHub. Le Mac évite d'acheter et d'administrer une machine dédiée. Il n'est pas enregistré comme runner, ce qui serait risqué sur un dépôt public. |
| D-03 | **Fusion par « squash » pour les correctifs, par commit de fusion pour les intégrations.** | Un « squash » d'une branche d'intégration casse son ascendance : chaque synchronisation suivante referait les mêmes conflits. Voir les [règles](stabilisation/01-regles-de-contribution.md#5-comment-fusionner-). |
| D-04 | **`spring-mvc` et `integration/genesis-vsc_and_genesis-api` restent des branches d'intégration jusqu'à leur fusion dans `dev`**, puis sont supprimées. Aucune nouvelle branche d'intégration longue n'est créée. | Elles regroupent déjà beaucoup de travail interdépendant. Les recréer coûterait plus cher que de les terminer. |
| D-05 | **Les anciennes branches (`dev-apj-project`, `dev-frontend-merge-django`, `fix-dev-frontend-merge-python`) sont archivées par tag**, puis supprimées avec l'accord de Nomena. Un correctif générique éventuel est repris par une PR neuve. | Elles sont en retard de 419 à 1 149 commits sur `dev`. |
| D-06 | **Pas de reformatage global du code avant J8.** | Reformater maintenant provoquerait des conflits dans toutes les branches encore ouvertes. |
| D-07 | **Le suivi des tâches se fait dans GitHub** (milestones J0–J8, Project « Stabilisation »), pas dans des cases à cocher de ce document. | Un document Markdown ne dit pas qui travaille sur quoi aujourd'hui. Ce dossier décrit le *plan*, GitHub donne l'*état*. |
| D-08 | **Une seule source de version** (`gradle.properties`) pour Core, CLI, API, plugin IntelliJ et VSIX. Version livrée : `1.1.0`. | Cinq numéros différents circulent aujourd'hui. `1.1.0` suit la dernière version publiée (`1.0.3`) et signale l'ajout de fonctions. |
| D-09 | **Aucun problème ne reste hors du registre.** Tout constat vérifié est inscrit dans l'[annexe A](stabilisation/annexes/A-tracabilite.md#5-ne-rien-laisser-filer-décision-d-09), ouvert en issue et relié à une PR ou au milestone `1.2`. Un problème remarqué pendant une autre PR n'y est pas corrigé en passant. | Les constats restés dans une conversation, un commentaire de PR ou la mémoire de quelqu'un finissent oubliés. |
| D-10 | **SLF4J est la seule interface de journalisation.** Core ne dépend que de `slf4j-api`. Chaque application choisit l'implémentation : `slf4j-simple` pour la CLI, celle de la plateforme pour IntelliJ, Logback (fourni par Spring Boot) pour l'API. Un contrôle de CI empêche tout nouvel affichage console dans Core (PR-25), puis les affichages existants sont remplacés en J6 (PR-83). | Une bibliothèque qui impose une implémentation entre en conflit avec celle de l'application qui l'utilise. Migrer les 83 affichages avant la fusion des branches d'intégration créerait des conflits. |
| D-11 | **Le code fait foi.** Quand un document (bilan des stagiaires, plan d'implémentation, V2, ce dossier) contredit le code, c'est le code qui a raison. Les documents de départ restent indicatifs : on ne les corrige pas, on s'appuie sur ce qui est vérifié dans le dépôt. | Arbitrage de Nomena du 20 décembre 2026. |

## 7. Questions tranchées le 20 décembre 2026

Les six questions de la V3 ont reçu une réponse de Nomena. **Aucune question n'est ouverte à ce jour.** Une nouvelle question s'ajoute ici avec le numéro suivant, une recommandation et une échéance.

| N° | Question | Décision | Appliquée par |
|---|---|---|---|
| Q-01 | Faut-il passer la branche par défaut du dépôt de `main` à `dev` pendant la stabilisation ? | **Oui.** GitHub ne ferme automatiquement une issue (`Closes #…`) qu'à la fusion dans la branche par défaut. Dependabot, les nouveaux clones et les nouvelles PR viseront aussi `dev`. On repasse à `main` après J8. | R-2, **fait le 20 décembre 2026**. Retour en J8 |
| Q-02 | Le dashboard doit-il être configurable depuis VS Code ? | **Non pour 1.1.0.** Aucun écran ni aucune route de l'API ne gère le dashboard. C'est une limite connue, suivie par N-11 dans le milestone `1.2`. | N-11 |
| Q-03 | Faut-il réduire le nombre d'administrateurs du dépôt (15 au 20 décembre) ? | **Oui.** Administrateurs : **Nomena** (`Nomena-1918`) et **Ny Antema** (`WesleyRS-creator`), ainsi que `FanantenanaR`, qui le reste en tant que propriétaire de l'organisation (accepté). Les autres stagiaires passent en `maintain` : Vanille (`VanilleSoa`), Myah (`AlphaTech23`) et Tokiniaina (`tookNyAina0907`). Tous les autres contributeurs passent en `write`. Les deux comptes en lecture seule restent en `read`. Un administrateur peut désactiver les rulesets, un `maintain` ne le peut pas. | R-8 (J0) |
| Q-04 | Faut-il activer la *merge queue* de GitHub sur `dev` ? | **Oui, dès que la CI sur PR dépasse 20 minutes.** Elle teste chaque PR sur le `dev` le plus récent et sérialise les fusions, ce qui applique la règle « une fusion à la fois ». | [Annexe D, section 3](stabilisation/annexes/D-modeles-github.md#3-rulesets), à partir de J1 |
| Q-05 | Qui fournit la machine auto-hébergée ? | **Pas de machine dédiée.** Oracle 19c tourne sur le Mac de Nomena, le reste sur GitHub. | D-02 |
| Q-06 | Que signifie « tester toutes les combinaisons » ? Le produit complet des options (sécurité × cache × Git × Docker × versions…) dépasse plusieurs milliers de cas par fusion. | **Les 328 parcours de base sont exécutés en entier jusqu'à L5.** Les options sont croisées par paires sur chaque PR, par triplets chaque nuit et à la version candidate. Les interactions connues (Git × Docker × `.env`) sont croisées en entier. Voir la [stratégie de tests](stabilisation/04-strategie-de-tests.md#72-réduire-sans-perdre-de-couverture). | PR-23, `nuit.yml`, PR-100 |

---

## 8. Comment lire ce dossier

| Document | À lire quand… |
|---|---|
| [01 · Règles de contribution](stabilisation/01-regles-de-contribution.md) | Avant ta première PR. Branches, nommage, cycle de vie d'une PR, fusion, conflits, retour arrière. |
| [02 · Inventaire des branches](stabilisation/02-inventaire-des-branches.md) | Avant de toucher une branche existante. Ce qu'elle contient, ce qu'elle doit contenir, ce qu'on en fait. |
| [03 · Plan des PR](stabilisation/03-plan-des-pull-requests.md) | Quand tu prends une PR. Contenu, tests exigés, responsable, dépendances, critère de fin. |
| [04 · Stratégie de tests](stabilisation/04-strategie-de-tests.md) | Quand tu écris un test ou que tu cherches pourquoi la CI est rouge. Paliers L0–L5, Bibliothèque, matrice des combinaisons. |
| [05 · Intégration continue](stabilisation/05-integration-continue.md) | Quand tu modifies un workflow ou que tu dois relancer une campagne. Runners, workflows, checks obligatoires, sécurité. |
| [06 · Montées de version](stabilisation/06-montees-de-version.md) | Au jalon J7. |
| [07 · Livraison vers `main`](stabilisation/07-livraison-vers-main.md) | Au jalon J8. Liste de contrôle de la version candidate. |
| [Annexe A · Traçabilité](stabilisation/annexes/A-tracabilite.md) | Pour savoir quelle PR ferme quelle issue. |
| [Annexe B · Écarts entre documents](stabilisation/annexes/B-ecarts-entre-documents.md) | Si un chiffre du bilan des stagiaires ou de la V2 te semble faux. |
| [Annexe C · Glossaire](stabilisation/annexes/C-glossaire.md) | Si un terme Git ou CI ne t'est pas familier. |
| [Annexe D · Modèles GitHub](stabilisation/annexes/D-modeles-github.md) | Pour J0 : modèle de PR, CODEOWNERS, rulesets, libellés. |

**Mise à jour de ce dossier.** On le modifie quand le *plan* change (nouvelle décision, nouvel ordre, nouvelle PR), toujours par PR. On ne le modifie pas pour signaler qu'une tâche avance : cette information vit dans GitHub.

**La stabilisation est terminée** quand une personne qui n'a jamais travaillé sur Genesis peut cloner `main`, installer le plugin IntelliJ ou l'extension VS Code depuis les paquets publiés, générer un projet sur sa propre base et obtenir les mêmes résultats que la CI.

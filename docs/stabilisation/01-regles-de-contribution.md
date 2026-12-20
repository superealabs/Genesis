# 01 · Règles de contribution

[Retour à la feuille de route](../ROADMAP-STABILISATION.md)

Ce document s'adresse à toute personne qui ouvre ou relit une PR sur Genesis pendant la stabilisation. Il répond à six questions : sur quelle branche travailler, comment la nommer, comment écrire la PR, comment la relire, comment la fusionner et que faire quand quelque chose casse.

Les termes techniques (*merge-base*, *squash*, *ruleset*…) sont expliqués dans le [glossaire](annexes/C-glossaire.md).

---

## 1. Deux sortes de branches

| Sorte | Branches | Qui peut pousser | Durée de vie |
|---|---|---|---|
| **Partagées** | `main`, `dev`, `spring-mvc`, `integration/genesis-vsc_and_genesis-api` | Personne directement. Uniquement par PR fusionnée. | `main` et `dev` : permanentes. `spring-mvc` et la branche API : jusqu'à leur fusion dans `dev` (J3 et J4). |
| **De travail** | Toutes les autres | Leur auteur. Un collègue seulement avec son accord. | Le temps d'une PR. Supprimée automatiquement après fusion. |

Les quatre branches partagées sont protégées par un *ruleset* GitHub (voir l'[annexe D](annexes/D-modeles-github.md#3-rulesets)). Une tentative de push direct est refusée par le serveur, y compris pour un administrateur hors liste de contournement.

**Où viser sa PR ?**

| Ton changement concerne… | Branche cible |
|---|---|
| Le Core, IntelliJ, la CLI, les templates communs, la CI, la documentation | `dev` |
| Spring MVC, le dashboard (MVC, REST, .NET) ou ses écrans IntelliJ, **avant J3** | `spring-mvc` |
| `genesis-api`, `genesis-sdk-web`, l'extension VS Code, la chaîne SQL #270–#274, **avant J4** | `integration/genesis-vsc_and_genesis-api` |
| Une montée de dépendance | `dev`. Dependabot est suspendu jusqu'à J8 (#322) : les montées se font à la main, dans les PR prévues (PR-09, J7). |
| `main` | Jamais, sauf la PR finale `dev → main` (J8) et un correctif de sécurité urgent validé par Nomena. |

Après J3, le travail Spring MVC et dashboard vise `dev`. Après J4, c'est aussi le cas de l'API et de VS Code.

---

## 2. Créer sa branche de travail

**Nommage** : `<type>/<numéro d'issue>-<sujet-court>`, en minuscules et sans accents.

| Type | Pour… | Exemple |
|---|---|---|
| `fix` | corriger un défaut | `fix/280-noms-sql-physiques` |
| `feat` | ajouter une fonctionnalité | `feat/306-moteur-optimise` |
| `test` | ajouter ou réparer des tests, des données d'essai | `test/bibliotheque-mysql84` |
| `ci` | modifier les workflows | `ci/palier-l1-sgbd` |
| `build` | Gradle, npm, empaquetage | `build/gradle-wrapper` |
| `docs` | documentation seule | `docs/roadmap-v3` |
| `sync` | synchroniser une branche partagée avec une autre | `sync/dev-vers-spring-mvc-j2` |
| `chore` | ménage sans effet fonctionnel | `chore/retirer-fichiers-parasites` |

Sans issue, on omet le numéro. Une PR sans issue est acceptable pour `docs`, `ci`, `build` et `chore`. Pour `fix` et `feat`, il faut d'abord ouvrir une issue.

**Toujours partir de la cible à jour** :

```sh
git fetch origin --prune
git switch --no-track -c fix/280-noms-sql-physiques origin/dev
```

`--no-track` est obligatoire : sans lui, la branche distante par défaut de ta branche devient `dev`, et un simple `git push` (ou le bouton « Push » d'un IDE) enverrait ton travail directement sur `dev`. C'est arrivé le 20 décembre 2026. Au premier envoi, publie ta branche sous son propre nom : `git push -u origin fix/280-noms-sql-physiques`.

Ne crée jamais une branche à partir d'une autre branche de travail, sauf pour une PR empilée volontairement (section 6.3).

---

## 3. Écrire ses commits

- **Un message en français, à l'infinitif**, comme l'historique récent : « Conserver les noms SQL physiques dans TableMetadata ». Une première ligne de 72 caractères maximum. Si utile, une ligne vide puis un paragraphe qui explique *pourquoi*.
- **Des commits qui se lisent seuls.** Évite « wip », « fix », « encore ». Si ton historique est brouillon, réorganise-le sur ta branche avant de demander la relecture (`git rebase -i origin/dev`). Tu peux le faire **uniquement sur ta propre branche**.
- **Rien d'étranger au sujet.** Vérifie `git status` et `git diff --cached` avant chaque commit. Ces fichiers ont déjà pollué l'historique : `hs_err_pid*.log`, `replay_pid*.log`, `tatus`, `text.txt`, `.java contient aussi des changements Git.`. PR-05 les ajoute au `.gitignore`.
- **Aucun secret.** Pas de mot de passe, de jeton, de clé d'API ou de fichier `.env`, même « de test ». La CI lance `gitleaks` sur chaque PR. GitHub bloque aussi les secrets connus au moment du push (*push protection*).
- **Pas de gros binaire non prévu.** Les seules exceptions sont les données d'essai validées (`sample-db/…`, avec leur empreinte SHA-256) et les wrappers Gradle.

---

## 4. Ouvrir la PR

### 4.1. Ouvrir tôt, en brouillon

Ouvre la PR en brouillon (*draft*) dès le premier commit poussé. La CI tourne et les autres voient que le sujet est pris.

```sh
git push -u origin fix/280-noms-sql-physiques
gh pr create --draft --base dev --title "PR-17 · Conserver les noms SQL physiques (#280)" --fill
```

### 4.2. Titre

`PR-<n° du plan> · <Verbe à l'infinitif + objet> (#<issue>)`. Le numéro du plan relie la PR au [plan des PR](03-plan-des-pull-requests.md). Pour une PR hors plan, on omet le préfixe.

### 4.3. Description

Le modèle `.github/pull_request_template.md` (annexe D) s'affiche à la création. Il demande :

1. **Contexte** : le problème en deux phrases, l'issue liée.
2. **Changement** : ce qui est modifié et ce qui ne l'est volontairement pas.
3. **Preuve** : le test qui échouait avant et réussit après. Joindre le lien du run CI sur le commit *avant* correction, ou la sortie du test.
4. **Effet sur les projets générés** : aucun, ou le diff des tests d'approbation (voir la [stratégie de tests](04-strategie-de-tests.md#6-tests-dapprobation-des-fichiers-générés)) avec une explication par fichier modifié.
5. **Compatibilité** : un ancien `genesis-context.json` ou un ancien profil se relit-il encore ?
6. **Pour les PR de fusion ou de synchronisation** : liste des conflits, décision prise pour chacun et comportement conservé de chaque côté.

### 4.4. Mots-clés de fermeture

- PR vers la branche par défaut : `Closes #280` ferme l'issue à la fusion.
- PR vers une autre branche : écrire `Refs #280`. GitHub ne ferme pas les issues dans ce cas. Les numéros sont ensuite repris en `Closes` dans la PR qui fusionne la branche d'intégration dans `dev` (PR-55, PR-67).

La branche par défaut étant `dev` pendant la stabilisation (décision Q-01), `Closes` fonctionne pour toutes les PR vers `dev`.

### 4.5. Taille

Vise **moins de 400 lignes modifiées**, hors fichiers de test, données d'essai et sorties attendues. Au-delà, découpe ou explique pourquoi c'est impossible. Les PR de fusion (PR-41, PR-55, PR-67) font exception : elles sont relues par fichier en conflit, pas ligne par ligne.

### 4.6. Passer en « prête à relire »

Seulement quand :

- tous les checks obligatoires sont verts ;
- la description est complète ;
- tu as relu toi-même ton diff sur GitHub, fichier par fichier.

Ensuite : `gh pr ready <numéro>`.

---

## 5. Comment fusionner ?

### 5.1. La bonne méthode selon la PR

| PR | Méthode | Pourquoi |
|---|---|---|
| Correctif, fonctionnalité, test, CI, documentation depuis une branche de travail | **Squash and merge** | Un commit propre par sujet sur la cible. Facile à annuler. |
| Synchronisation (`sync/dev-vers-…`), fusion d'une branche d'intégration dans `dev`, réintégration de `main` dans `dev`, `dev → main` | **Create a merge commit** | Préserve l'ascendance. Sans elle, Git ne sait pas que les commits sont déjà intégrés et refait les mêmes conflits à la synchronisation suivante. |
| Chaîne empilée #270 → #271 → #273 → #272 → #274 | **Create a merge commit** | Chaque PR contient les commits de la précédente. Un « squash » dupliquerait ces commits dans la PR suivante. |

**Rebase and merge** est désactivé dans les réglages du dépôt pendant la stabilisation.

### 5.2. Qui clique sur « Merge » ?

- **Sans merge queue** : Nomena, ou la personne qu'il désigne pour le jalon. Avant de fusionner, elle vérifie qu'aucune campagne d'après-fusion ne tourne et que `dev` est vert.
- **Avec merge queue (Q-04)** : l'auteur ajoute sa PR à la file après approbation. GitHub teste la PR sur le `dev` le plus récent et fusionne une PR à la fois.

### 5.3. Conditions minimales (imposées par le ruleset)

- au moins **une approbation** d'une autre personne que l'auteur, dont un *code owner* du code modifié ;
- approbation invalidée si de nouveaux commits arrivent ;
- toutes les conversations résolues ;
- check **`CI / gate`** vert sur le dernier commit ;
- branche à jour avec la cible (ou passage par la merge queue).

### 5.4. Après la fusion

1. GitHub supprime la branche de travail (réglage « Automatically delete head branches »).
2. Sur `dev`, la campagne d'après-fusion démarre seule (voir l'[intégration continue](05-integration-continue.md#4-les-workflows)). **Aucune autre fusion vers `dev` avant qu'elle soit verte.**
3. L'auteur vérifie que les issues liées sont fermées, ou les ferme à la main avec un lien vers la PR et le run vert.

---

## 6. Synchroniser des branches et résoudre des conflits

### 6.1. Avant toute PR de synchronisation ou de fusion : mesurer

```sh
git fetch origin --prune
cible=origin/spring-mvc
source=origin/dev
git rev-list --left-right --count "$cible...$source"   # commits propres à chaque côté
git merge-tree --write-tree --name-only "$cible" "$source" | awk 'NR==1{next} /^$/{exit} {print}'   # fichiers en conflit
```

`merge-tree` simule la fusion sans rien toucher. Recopie la liste des fichiers en conflit dans la description de la PR.

### 6.2. Faire la synchronisation

```sh
git config rerere.enabled true          # Git mémorise tes résolutions et les réapplique
git switch --no-track -c sync/dev-vers-spring-mvc-j2 origin/spring-mvc
git merge --no-ff origin/dev            # s'arrête sur les conflits
git diff --name-only --diff-filter=U    # liste des fichiers à résoudre
```

Pour chaque fichier :

1. Lis les deux versions (`git show :2:<fichier>` pour la tienne, `git show :3:<fichier>` pour celle de `dev`).
2. **Conserve les deux comportements**, sauf si l'un remplace explicitement l'autre. Dans ce cas, note-le dans la PR.
3. Compile et lance les tests des deux côtés avant de valider la fusion.

```sh
git add <fichiers résolus>
git diff --cached --check              # pas d'espaces parasites ni de marqueurs <<<<<<<
git commit                             # message : « Synchroniser spring-mvc avec dev (J2) »
git push -u origin sync/dev-vers-spring-mvc-j2
gh pr create --base spring-mvc --title "PR-42 · Synchroniser spring-mvc avec dev après J2" --fill
```

**Ne fais jamais `git rebase` ni `git push --force` sur une branche partagée.** Les rulesets l'interdisent de toute façon.

### 6.3. Les PR empilées (#270 à #274)

Les cinq branches de Tokiniaina s'empilent : chacune contient la précédente. L'ordre de fusion dans la branche API est **#270 → #271 → #273 → #272 → #274 → `fix/model_llm`**. C'est l'ordre réel des commits : `feat/api_forms_config` (#272) part de `feat/api_scriptIA_generation` (#273).

1. Corrige #270 sur sa propre branche, fais-la approuver, fusionne-la par commit de fusion.
2. Sur la branche suivante, fusionne la branche API à jour (`git merge origin/integration/genesis-vsc_and_genesis-api`). Le diff de la PR suivante ne montre alors plus que son propre apport. Vérifie-le avant de demander la relecture.
3. Recommence pour chaque PR de la pile.

Un correctif sur une PR empilée se fait **dans la PR concernée**, jamais dans une PR plus haute de la pile.

### 6.4. Corriger la PR de quelqu'un d'autre

- Si l'auteur est disponible, il corrige lui-même à partir de tes commentaires.
- Sinon, avec son accord écrit dans la PR, tu pousses sur sa branche (option « Allow edits by maintainers »).
- Sans réponse sous cinq jours ouvrés, Nomena peut reprendre la PR : nouvelle branche à partir de celle de l'auteur, nouvelle PR qui cite l'ancienne, fermeture de l'ancienne avec un lien. Les commits d'origine gardent leur auteur.

---

## 7. Relire une PR

### 7.1. Délais

Première relecture sous **deux jours ouvrés**. Si tu ne peux pas, dis-le dans la PR et propose un autre relecteur.

### 7.2. Ce que vérifie le relecteur

| Question | Comment |
|---|---|
| La PR traite-t-elle un seul sujet ? | Le titre, la description et le diff racontent la même chose. |
| Le test prouve-t-il la correction ? | Il échoue sur la cible sans le correctif. Demande le run, ou fais `git stash` du correctif et relance le test. |
| Les projets générés changent-ils ? | Si oui, chaque différence des tests d'approbation est expliquée et voulue. |
| Ce qui marchait marche-t-il encore ? | Pas de test supprimé, désactivé ou affaibli sans raison écrite. Le nombre de tests exécutés ne baisse pas (le rapport CI l'affiche). |
| Un ancien projet se rouvre-t-il ? | Toute modification de `genesis-context.json`, d'un profil ou d'un YAML de configuration prévoit la lecture de l'ancien format. |
| Y a-t-il un secret, un chemin personnel ou un fichier parasite ? | `gitleaks` signale les secrets. Pour les chemins comme `/home/…` ou `/Users/…` et les fichiers parasites, il faut lire le diff. |
| La sécurité est-elle préservée ? | Échappement HTML, contrôles d'accès côté serveur, absence de détails techniques dans les messages d'erreur. Les observations sensibles vont à Nomena avant toute discussion publique. |

### 7.3. Écrire ses commentaires

Préfixe chaque commentaire :

- `bloquant :` à corriger avant fusion ;
- `suggestion :` amélioration facultative ;
- `question :` demande d'explication, pas forcément de changement.

On approuve quand il ne reste aucun `bloquant`. On commente le code, jamais la personne.

---

## 8. Que faire quand `dev` casse ?

Une campagne d'après-fusion rouge sur `dev` est un **incident** : on arrête la chaîne.

1. **Geler.** La personne qui constate l'échec ouvre une issue avec le libellé `dev-rouge`, le lien du run et le SHA. Plus aucune fusion vers `dev` (la merge queue est mise en pause s'il y en a une).
2. **Isoler.** Relance le palier en échec sur le SHA précédent. S'il passe, la dernière PR fusionnée est en cause.
3. **Corriger ou annuler sous un jour ouvré.** Au-delà, on annule :

   ```sh
   git switch --no-track -c fix/revert-pr-17 origin/dev
   git revert <sha-du-squash>               # PR fusionnée par squash
   git revert -m 1 <sha-du-merge>           # PR fusionnée par commit de fusion
   ```

   Pour `-m 1`, vérifie d'abord que le premier parent est bien l'ancien `dev` : `git show --format=%P -s <sha>`.
4. **Rouvrir proprement.** La PR annulée revient plus tard sous une nouvelle PR, avec le test qui aurait détecté le problème.
5. **Dégeler** quand la campagne complète est de nouveau verte. Ferme l'issue `dev-rouge` avec le lien du run.

Le même principe s'applique à `spring-mvc` et à la branche API, avec une sévérité moindre : on ne fusionne pas dans une branche d'intégration rouge.

**Test instable** : un test qui échoue sans changement de code n'est jamais relancé en boucle pour passer. On ouvre une issue `test-instable`, on le place en quarantaine (`@Tag("quarantaine")`) avec un responsable, et on le corrige sous deux semaines. Voir la [stratégie de tests](04-strategie-de-tests.md#9-tests-instables).

---

## 9. Définition de « terminé » pour une PR

Une PR peut être fusionnée quand **toutes** ces conditions sont réunies :

- [ ] Elle ne traite qu'un sujet et porte le numéro du plan (ou s'en passe pour une PR hors plan).
- [ ] Le test qui reproduit le défaut ou prouve la fonctionnalité est dans la PR et tourne en CI.
- [ ] `CI / gate` est vert sur le dernier commit.
- [ ] Les différences des tests d'approbation sont expliquées ou absentes.
- [ ] Aucun test n'a été supprimé ou désactivé sans justification acceptée par le relecteur.
- [ ] La compatibilité des anciens contextes et profils est testée quand le format change.
- [ ] La documentation utilisateur est à jour si un comportement visible change.
- [ ] Un *code owner* a approuvé et toutes les conversations sont résolues.
- [ ] Les issues liées sont citées (`Closes` ou `Refs`).

---

## 10. Issues

- **Une issue par problème**, avec un titre à l'infinitif (« Conserver les noms SQL physiques… ») comme les issues #279–#307.
- **Contenu minimal** : constat reproductible (commandes, SHA), comportement attendu, critères de validation sous forme de cases à cocher. Les modèles `.github/ISSUE_TEMPLATE/` de l'annexe D le guident.
- **Libellés** : un `type:` (bug, amélioration, dette, sécurité), une `priorité:` (P1, P2, P3), un `module:` et le milestone du jalon. La liste complète est dans l'[annexe D](annexes/D-modeles-github.md#4-libellés).
- **Faille de sécurité** : ne l'expose pas dans une issue publique. Signale-la directement à Nomena, ou par une *security advisory* privée du dépôt.

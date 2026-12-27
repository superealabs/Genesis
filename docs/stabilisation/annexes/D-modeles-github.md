# Annexe D · Modèles et réglages GitHub

[Retour à la feuille de route](../../ROADMAP-STABILISATION.md)

Contenus prêts à copier pour le jalon J0 : les sections 1, 2 et 5 dans PR-05, les sections 3, 4 et 6 dans les réglages R-1 et R-6. Les comptes GitHub cités ont été vérifiés le 20 décembre 2026. Rôles cibles après R-8 (décision Q-03) : `Nomena-1918` et `WesleyRS-creator` administrateurs, ainsi que `FanantenanaR`, propriétaire de l'organisation ; `VanilleSoa`, `AlphaTech23` et `tookNyAina0907` en `maintain`. Le rôle d'écriture suffit pour être *code owner*.

---

## 1. `.github/pull_request_template.md`

```markdown
<!-- Titre : PR-<n° du plan> · <Verbe à l'infinitif + objet> (#issue) -->

## Contexte
<!-- Le problème en deux phrases. -->
Closes #   <!-- ou Refs # si la cible n'est pas la branche par défaut -->

## Changement
<!-- Ce qui change. Ce qui ne change volontairement pas. -->

## Preuve
- [ ] Test qui échouait avant le changement : <!-- nom du test, lien du run rouge -->
- [ ] Run vert : <!-- lien -->

## Effet sur les projets générés
- [ ] Aucun : tests d'approbation inchangés
- [ ] Oui : chaque différence est expliquée ci-dessous

## Compatibilité
- [ ] Un ancien `genesis-context.json` ou un ancien profil se relit encore (ou sans objet)

## Pour une PR de fusion ou de synchronisation
<!-- Fichiers en conflit, décision pour chacun, comportement conservé de chaque côté. -->

## Vérifications de l'auteur
- [ ] Un seul sujet
- [ ] Aucun secret, chemin personnel ni fichier parasite
- [ ] J'ai relu mon diff sur GitHub, fichier par fichier
```

## 2. `.github/CODEOWNERS`

La dernière règle qui correspond l'emporte. L'approbation d'un seul des propriétaires listés suffit. **Chaque règle nomme au moins deux personnes** : l'auteur d'une PR ne peut pas l'approuver, et une règle à un seul propriétaire bloquerait ses propres PR. Version en place : PR-05.

```text
*                                                       @Nomena-1918 @WesleyRS-creator @VanilleSoa
/.github/                                               @Nomena-1918 @WesleyRS-creator
/docs/                                                  @Nomena-1918 @VanilleSoa
/sample-db/                                             @Nomena-1918 @VanilleSoa
/genesis-core/                                          @Nomena-1918 @VanilleSoa
/genesis-core/src/main/java/org/labs/genesis/dashboard/ @AlphaTech23 @VanilleSoa
/genesis-core/src/test/java/dashboard/                  @AlphaTech23 @VanilleSoa
/genesis-core/src/main/java/org/labs/genesis/connexion/ScriptDatabaseChecker.java @tookNyAina0907 @Nomena-1918
/genesis-intellij/                                      @AlphaTech23 @Nomena-1918
/genesis-cli/                                           @Nomena-1918 @tookNyAina0907
/genesis-api/                                           @VanilleSoa @Nomena-1918
/genesis-sdk-web/                                       @WesleyRS-creator @Nomena-1918
/genesis-sdk-web/genesis-web-site-vitrine/              @tookNyAina0907 @Nomena-1918
/genesis-e2e/                                           @Nomena-1918 @VanilleSoa
```

Une personne qui n'est plus disponible est retirée de ce fichier par PR, sinon les PR de son dossier attendraient indéfiniment sa relecture.

## 3. Rulesets

### 3.1. `dev`, `spring-mvc` et branche API

Fichier `ruleset-branches-partagees.json`, appliqué par `gh api -X POST repos/superealabs/Genesis/rulesets --input ruleset-branches-partagees.json` :

```json
{
  "name": "Branches partagées",
  "target": "branch",
  "enforcement": "active",
  "conditions": {
    "ref_name": {
      "include": [
        "refs/heads/dev",
        "refs/heads/spring-mvc",
        "refs/heads/integration/genesis-vsc_and_genesis-api"
      ],
      "exclude": []
    }
  },
  "bypass_actors": [],
  "rules": [
    { "type": "deletion" },
    { "type": "non_fast_forward" },
    {
      "type": "pull_request",
      "parameters": {
        "required_approving_review_count": 1,
        "dismiss_stale_reviews_on_push": true,
        "require_code_owner_review": true,
        "require_last_push_approval": true,
        "required_review_thread_resolution": true,
        "allowed_merge_methods": ["merge", "squash"]
      }
    },
    {
      "type": "required_status_checks",
      "parameters": {
        "strict_required_status_checks_policy": true,
        "required_status_checks": [{ "context": "gate" }]
      }
    },
    {
      "type": "code_scanning",
      "parameters": {
        "code_scanning_tools": [
          { "tool": "CodeQL", "security_alerts_threshold": "high_or_higher", "alerts_threshold": "errors" }
        ]
      }
    }
  ]
}
```

- **`"bypass_actors": []`** : personne ne contourne, pas même un administrateur. Une exception par rôle viserait tous les administrateurs, y compris le propriétaire de l'organisation. En cas d'urgence réelle, Nomena passe le ruleset en `disabled`, agit, le réactive, puis consigne l'événement dans une issue.
- **Suppression de `spring-mvc` et de la branche API** après leur fusion : désactiver la règle `deletion` pour elles, ou les retirer de `include` juste avant.
- **Merge queue (Q-04)** : ajouter à `dev` la règle `{ "type": "merge_queue", … }` et le déclencheur `merge_group` (déjà présent dans `ci.yml`). Dans ce cas, `strict_required_status_checks_policy` peut repasser à `false`.
- **Nom du check** : le contexte est le nom de la tâche (`gate`). L'interface l'affiche « CI / gate ».

### 3.2. `main`

Mêmes règles, avec `include: ["refs/heads/main"]`. On y ajoute un garde-fou qui refuse toute PR vers `main` ne venant pas de `dev` ou d'une branche `hotfix/…` de ce dépôt. C'est une tâche de `ci.yml`, ajoutée aux `needs` de `gate` (ignorée hors de `main`). Pas de merge queue sur `main` : `merge_group` ne donne pas la branche source.

```yaml
  garde-main:
    name: garde-main
    if: github.event_name == 'pull_request' && github.base_ref == 'main'
    runs-on: ubuntu-24.04
    steps:
      - env:
          HEAD_REF: ${{ github.head_ref }}
          HEAD_REPO: ${{ github.event.pull_request.head.repo.full_name }}
        run: |
          if [ "$HEAD_REPO" != "$GITHUB_REPOSITORY" ]; then
            echo "Vers main, seules les branches de ce dépôt sont autorisées (reçu : $HEAD_REPO)"; exit 1
          fi
          case "$HEAD_REF" in
            dev|hotfix/*) echo "Source autorisée : $HEAD_REF" ;;
            *) echo "Vers main, seules dev et hotfix/* sont autorisées (reçu : $HEAD_REF)"; exit 1 ;;
          esac
```

### 3.3. Tags

Le ruleset désactivé « Master Branch », qui vise les tags, est remplacé par un ruleset **actif** sur `refs/tags/v*` et `refs/tags/archive/*`. Ses règles sont `deletion` et `non_fast_forward` : un tag de version ou d'archive ne se déplace ni ne se supprime.

## 4. Libellés

```sh
r=superealabs/Genesis
gh label create "type: anomalie"      -R $r -c d73a4a -d "Comportement incorrect"
gh label create "type: amélioration"  -R $r -c a2eeef -d "Nouvelle capacité ou amélioration"
gh label create "type: dette"         -R $r -c cfd3d7 -d "Refactoring, nettoyage, outillage"
gh label create "type: sécurité"      -R $r -c b60205 -d "Secret, contrôle d'accès, injection"
gh label create "priorité: P1"        -R $r -c b60205 -d "Bloque un parcours ou fausse un résultat"
gh label create "priorité: P2"        -R $r -c fbca04 -d "Dégrade un parcours"
gh label create "priorité: P3"        -R $r -c 0e8a16 -d "Confort, maintenabilité"
gh label create "module: core"        -R $r -c 1d76db
gh label create "module: intellij"    -R $r -c 1d76db
gh label create "module: api"         -R $r -c 1d76db
gh label create "module: vscode"      -R $r -c 1d76db
gh label create "module: cli"         -R $r -c 1d76db
gh label create "module: templates"   -R $r -c 1d76db
gh label create "module: dashboard"   -R $r -c 1d76db
gh label create "module: ci"          -R $r -c 1d76db
gh label create "module: vitrine"     -R $r -c 1d76db
gh label create "dev-rouge"           -R $r -c b60205 -d "La campagne d'après-fusion de dev a échoué : fusions gelées"
gh label create "nuit-rouge"          -R $r -c e99695 -d "La campagne nocturne a échoué"
gh label create "test-instable"       -R $r -c f9d0c4 -d "Test en quarantaine"
gh label create "bloquant-livraison"  -R $r -c 5319e7 -d "Doit être corrigé avant dev → main"
gh label create "fusion"              -R $r -c c5def5 -d "PR de synchronisation ou de fusion de branche"
gh label create "oracle-19c"          -R $r -c f9a03f -d "Contrôle Oracle 19c réel requis avant approbation"
```

Les libellés existants `bug` et `enhancement` des issues #279–#294 sont remplacés par leurs équivalents `type:`. La priorité, déjà présente dans le titre (`[P1]`…), est aussi posée en libellé pour permettre le filtrage.

## 5. Modèles d'issue

### 5.1. `.github/ISSUE_TEMPLATE/anomalie.yml`

```yaml
name: Anomalie
description: Un comportement incorrect de Genesis ou d'un projet généré
labels: ["type: anomalie"]
body:
  - type: textarea
    id: constat
    attributes:
      label: Constat
      description: Ce qui se passe, avec le SHA testé et la commande ou le parcours qui le reproduit.
    validations: { required: true }
  - type: textarea
    id: attendu
    attributes:
      label: Comportement attendu
    validations: { required: true }
  - type: dropdown
    id: point-entree
    attributes:
      label: Point d'entrée
      options: [IntelliJ, VS Code, CLI, API, Playground, Core directement]
  - type: input
    id: combinaison
    attributes:
      label: Combinaison
      description: "SGBD, source, framework, build, frontend, options. Exemple : pg16-jdbc-springrest-maven-vue-jwt"
  - type: textarea
    id: criteres
    attributes:
      label: Critères de validation
      description: Cases à cocher. Chacune doit devenir un test.
      value: "- [ ] "
    validations: { required: true }
```

### 5.2. `.github/ISSUE_TEMPLATE/config.yml`

```yaml
blank_issues_enabled: false
contact_links:
  - name: Signaler une faille de sécurité
    url: https://github.com/superealabs/Genesis/security/advisories/new
    about: Ne publiez pas de faille dans une issue publique.
```

Un modèle `amelioration.yml` sur le même principe (besoin, proposition, critères de validation) complète le dossier.

## 6. Milestones et Project

```sh
r=superealabs/Genesis
for m in "J0 · Socle" "J1 · Core fiable" "J2 · Moteur" "J3 · Spring MVC et dashboard" \
         "J4 · API, VS Code et SQL" "J5 · Site vitrine" "J6 · Historique et refactorings" \
         "J7 · Versions" "J8 · Livraison" "1.2"; do
  gh api repos/$r/milestones -f title="$m"
done
```

**Project « Stabilisation »** (GitHub Projects, vue tableau) :

- colonnes : À faire, En cours, En relecture, Fusionné, Vérifié après fusion ;
- champs : Jalon, Responsable, Taille (S/M/L), Identifiant du plan (PR-xx).

Une carte ne passe en « Vérifié après fusion » que lorsque la campagne d'après-fusion correspondante est verte.

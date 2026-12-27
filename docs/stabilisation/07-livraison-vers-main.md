# 07 · Livraison vers `main` (jalon J8)

[Retour à la feuille de route](../ROADMAP-STABILISATION.md)

La livraison suit trois temps :

1. **Geler** un candidat sur `dev`.
2. **Qualifier** ce candidat sans le modifier.
3. **Livrer** exactement ce qui a été qualifié.

---

## 1. Conditions d'entrée

- J0 à J7 sont terminés : leurs critères de sortie sont atteints et vérifiés.
- Les 18 branches de l'[inventaire](02-inventaire-des-branches.md) sont soit fusionnées, soit archivées par tag. Il ne reste que `main` et `dev`.
- Les 29 issues #279 à #307 et les issues N-01 à N-27, N-29 et N-32 à N-35 sont fermées, sauf celles du milestone `1.2` (N-11, N-20 à N-23), chacune avec un lien vers la PR et le run vert qui la prouvent. Une issue n'est jamais fermée sur la seule base d'un numéro de commit. Les rares issues reportées à 1.2 sont explicitement déplacées dans le milestone `1.2`, avec l'accord de Nomena.
- `dev` est vert sur la dernière campagne d'après-fusion et sur la dernière campagne de nuit.

## 2. Geler le candidat

1. **PR-100** sur `dev` :
   - version `1.1.0` dans `gradle.properties`, source unique (D-08), reprise par le Core, la CLI, l'API, `plugin.xml` et le manifeste VSIX ;
   - `CHANGELOG.md` rédigé par fonctionnalité, avec les limites connues (par exemple Q-02) et les générateurs qui restent expérimentaux (`isProd: false`) ;
   - si `main` a reçu un commit depuis PR-07, nouvelle réintégration de `main` dans `dev`.
2. Annoncer le **gel** : pendant la qualification, seules les PR qui corrigent un défaut trouvé par la qualification sont fusionnées dans `dev` (libellé `bloquant-livraison`).
3. Poser le tag `v1.1.0-rc.1` sur le SHA de `dev` après fusion de PR-100. Chaque correctif de qualification donne un nouveau candidat (`rc.2`, `rc.3`…), qualifié de nouveau en entier.

## 3. Qualifier le candidat

Tout est exécuté **sur le SHA du tag candidat**, depuis un clone neuf.

- [ ] **Paquets** : `livraison.yml` (en mode brouillon) construit la CLI, le JAR API, le VSIX et le ZIP IntelliJ, plus la vitrine. Empreintes SHA-256 publiées.
- [ ] **Matrice complète** : tout le catalogue retenu pour 1.1.0, paliers L0 à L5, les deux sources, Oracle 19c réel compris (contrôle sur le Mac de Nomena), options en triplets, générateurs `isProd: false`. Résultat attendu : **100 % des cas retenus réussis** et 0 cas « manquant ». Les cas exclus doivent tous avoir une justification et un test de refus.
- [ ] **Installation propre** : profils vierges d'IntelliJ et de VS Code, installation **depuis les paquets du candidat** (pas depuis les sources), parcours JDBC et script jusqu'à l'application démarrée.
- [ ] **Second développeur** : une personne qui n'a pas fait les fusions rejoue trois parcours critiques sur sa propre machine, en suivant uniquement la documentation : Spring REST + Vue sur PostgreSQL depuis VS Code, Spring MVC + dashboard sur Oracle depuis IntelliJ, .NET REST + Angular sur SQL Server en mode script.
- [ ] **Sécurité** : aucun secret dans les paquets, les projets générés, les journaux ni les artefacts. Aucune alerte CodeQL élevée ou critique ouverte. Aucune dépendance vulnérable de sévérité élevée sans justification.
- [ ] **Compatibilité** : un projet généré par la version précédente (1.0.3) se rouvre et se régénère dans les deux IDE.
- [ ] **Contrat REST** : 75 routes, identiques au fichier de contrat.

## 4. Livrer

1. **PR-101 `dev → main`**, par commit de fusion. Sa description contient :
   - le lien vers le rapport de qualification du candidat ;
   - les versions des outils et des SGBD ;
   - les empreintes des paquets ;
   - les limites connues ;
   - le plan de retour arrière.
   
   Relecteurs : Nomena et un second relecteur.
2. Vérifier avant de fusionner que le SHA de tête de `dev` est **exactement** celui du dernier candidat qualifié. Si `dev` a avancé, on qualifie un nouveau candidat.
3. Après la fusion :
   - poser le tag signé `v1.1.0` sur le commit de `main` ;
   - `livraison.yml` reconstruit les paquets, puis on vérifie que leurs empreintes de contenu correspondent à celles du candidat ;
   - publier sur le JetBrains Marketplace et le Visual Studio Marketplace via l'environnement `publication` (approbation manuelle) ;
   - réinstaller depuis les Marketplaces dans des profils vierges et générer un projet.
4. Repasser la branche par défaut sur `main` (décision Q-01). Fermer les milestones J0 à J8.
5. **Réactiver Dependabot**, suspendu depuis le 21 décembre 2026 (#322) : restaurer `.github/dependabot.yml` (`git checkout faaafe9d -- .github/dependabot.yml`, en vérifiant que `target-branch` vise toujours la bonne branche) et rétablir les mises à jour de sécurité (`gh api -X PUT repos/superealabs/Genesis/automated-security-fixes`).

## 5. Retour arrière

| Situation | Action |
|---|---|
| Défaut grave découvert sur `main` avant publication sur les Marketplaces | `git revert -m 1 <sha de la fusion>` par PR sur `main`, puis correction sur `dev` et nouveau candidat |
| Défaut grave après publication | Republier la version 1.0.3 sur les Marketplaces si elles le permettent, sinon publier rapidement `1.1.1`. Branche `hotfix/1.1.1` issue de `main`, PR vers `main`, puis réintégration de `main` dans `dev` |
| Configuration utilisateur incompatible | Le lecteur de configuration de 1.1.0 doit déjà accepter les anciens formats (testé en section 3). Sinon, `1.1.1` corrige la lecture, sans migration forcée |

## 6. Après la livraison

- Supprimer les branches dont la fusion ou l'archivage est confirmé.
- Introduire le formateur de code (D-06) dans un commit isolé, référencé dans `.git-blame-ignore-revs`.
- Ouvrir le milestone `1.2` avec les limites connues : dashboard dans VS Code (Q-02), générateurs expérimentaux à faire passer en production, dette technique de Core (N-20 à N-23).
- Faire le bilan de la CI : durées réelles, tests instables, charge du contrôle Oracle 19c manuel. Ajuster les campagnes.

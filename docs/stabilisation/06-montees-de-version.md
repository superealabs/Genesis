# 06 · Montées de version (jalon J7)

[Retour à la feuille de route](../ROADMAP-STABILISATION.md)

**Objectif** : proposer Java 25, Spring Boot 4.1 et .NET 10 dans les projets générés, mettre à niveau `genesis-api` et Siteback, **sans casser les projets déjà générés** et sans rien imposer à un utilisateur qui rouvre un ancien projet.

**Règle** : une PR par famille. Les nouvelles versions sont d'abord *proposées*. Elles ne deviennent valeur par défaut que dans PR-95, après réussite complète sur les 4 SGBD. Les essais préparatoires peuvent commencer dès J3 sur une branche jetable, mais aucune PR de J7 n'est fusionnée avant la fin de J6.

---

## 1. Point de départ relevé sur `dev`

| Composant | Aujourd'hui | Cible proposée |
|---|---|---|
| Java des projets générés | `languages.json` propose 17, 21 et 23. Défaut : 21. | Ajouter **25** (LTS). Défaut à 25 après PR-95. |
| Outillage de Genesis | JDK 21, Gradle 9.5.1 | Inchangé pour 1.1.0. Gradle sait exécuter Java 25 depuis 9.1. |
| Spring Boot des projets REST et MVC | 3.2.12 et 3.3.6 | **3.5.x**, puis **4.0.x**, puis **4.1.x** |
| `genesis-api` | Plugin Spring Boot 4.0.8 | Dernier correctif 4.1.x |
| Siteback (site vitrine) | Parent Spring Boot 3.3.6 | 3.5.x, puis 4.x si les dépendances le permettent |
| ASP.NET Core REST | 6 à 9, défaut 8 | Ajouter **.NET 10** (LTS), EF Core 10 |
| ASP.NET Core MVC | 6 à 8, défaut 8 | Ajouter **.NET 10** |

Avant chaque PR, vérifier les versions exactes et les dates de fin de support dans les sources officielles : [feuille de route Java d'Oracle](https://www.oracle.com/java/technologies/java-se-support-roadmap.html), [compatibilité Gradle](https://docs.gradle.org/current/userguide/compatibility.html), [guide de migration Spring Boot 4.0](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.0-Migration-Guide), [prérequis Spring Boot 4.1](https://docs.spring.io/spring-boot/4.1/system-requirements.html), [politique de support .NET](https://dotnet.microsoft.com/en-us/platform/support/policy/dotnet-core), [nouveautés EF Core 10](https://learn.microsoft.com/en-us/ef/core/what-is-new/ef-core-10.0/whatsnew) et [fournisseurs EF Core](https://learn.microsoft.com/en-us/ef/core/providers/).

---

## 2. Les PR

### PR-90 · Proposer Java 25 · Nomena / Vanille

- Ajouter 25 dans `languages.json`, sans changer le défaut.
- Distinguer trois choses souvent confondues : la JVM qui lance Gradle ou Maven, le niveau de bytecode cible et la JVM de l'IDE.
- Mettre à jour les wrappers et images Docker des **projets générés** pour qu'ils acceptent 25.
- **Tests** : matrice de base Spring REST et Spring MVC en Java 25 sur les 4 SGBD. Ancien projet Java 21 rouvert et régénéré sans changement de version.

### PR-91 · Spring Boot 3.5.x · Vanille / Myah

- Étape intermédiaire recommandée avant 4.0 : elle fait apparaître les dépréciations à corriger.
- Corriger les avertissements de dépréciation dans les templates.
- **Tests** : matrice Spring REST, Spring MVC et dashboard, Maven et Gradle.

### PR-92 · Spring Boot 4.0.x puis 4.1.x · Vanille / Nomena

- À vérifier template par template : starters, Spring Security, Jackson, Hibernate, Bean Validation, springdoc-openapi, pagination, Thymeleaf et son Layout Dialect, jOOQ pour l'aperçu, Spring Cloud pour Eureka et Gateway.
- Garder 3.5.x proposé tant que 4.x n'a pas réussi toute la matrice.
- **Tests** : matrice complète Spring, avec JDK 21 et 25. Comparaison HTTP et métier entre un projet 3.5 et un projet 4.1 générés avec les mêmes choix.

### PR-93 · .NET 10 et EF Core 10 · Myah / Vanille

- `net10.0`, ASP.NET Core 10, EF Core 10 dans les projets, Dockerfiles et tests.
- **Avant d'en faire un choix proposé**, vérifier pour chaque SGBD qu'un fournisseur EF Core compatible existe et se restaure : Npgsql, Microsoft SQL Server, Oracle et le fournisseur MySQL retenu par le projet. **Si un fournisseur manque, la combinaison reste en .NET 8.** On le signale dans l'assistant, sans proposer en silence un autre SGBD.
- **Tests** : restauration NuGet, mapping des vues, dates, montants, pagination et CRUD, sur les 4 SGBD.

### PR-94a · Dépendances de `genesis-api` · Vanille / Ny Antema

- Montée de version du JAR embarqué dans le VSIX.
- **Tests** : contrat REST inchangé (75 routes), planification multi-profil, lancement depuis le VSIX installé.

### PR-94b · Siteback · Tokiniaina / Vanille

- **Tests** : authentification 2FA, sessions, paramètres d'administration, Playground de bout en bout.

### PR-95 · Changer les valeurs par défaut · Nomena / Vanille

- Uniquement après réussite de PR-90 à PR-93 sur les 4 SGBD.
- Un ancien profil garde sa version d'origine. Seuls les nouveaux projets reçoivent la nouvelle valeur par défaut.
- Documenter dans `CHANGELOG.md` les versions en fin de support, la migration d'un projet existant et le retour arrière.

---

## 3. Méthode commune à toutes les montées

1. **Deux projets jumeaux** : générer le même projet avec l'ancienne et la nouvelle pile (mêmes choix, même base). Comparer les réponses HTTP, les données affichées, le format des configurations et la liste des fichiers modifiés.
2. **Ancien projet** : rouvrir un projet généré avec la version précédente dans IntelliJ et dans VS Code, puis le régénérer **sans migration forcée**. Tester ensuite une migration choisie explicitement.
3. **Aucune surprise** : une combinaison qui fonctionnait doit continuer de fonctionner avec sa version d'origine, même si la nouvelle version échoue pour cette combinaison.

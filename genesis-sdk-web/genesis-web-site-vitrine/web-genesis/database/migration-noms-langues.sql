-- Noms traduits de la navbar et des pages, rangés dans t_content.files (aucune colonne ajoutée, t_navbar inchangée).
--   files = { "contents": [ { "langue": "FR", "file": "…", "nom": "Équipe", "navbar": "À propos" },
--                           { "langue": "EN", "file": "…", "nom": "Team",   "navbar": "About" } ] }
-- Langues du site : FR et EN (MLG retirée). À exécuter sur chaque base (site_genesis en local, genesis_r3rz sur Render).

BEGIN;

UPDATE t_content SET files = '{"contents": [{"langue": "FR", "file": "/upload/navbar/FR/docs-quick-start.html", "nom": "Démarrage rapide", "navbar": "Documentation"}, {"langue": "EN", "file": "/upload/navbar/EN/docs-quick-start.html", "nom": "Quick start", "navbar": "Docs"}]}' WHERE route = '/docs/quick-start';
UPDATE t_content SET files = '{"contents": [{"langue": "FR", "file": "/upload/navbar/FR/docs-vs-ia.html", "nom": "Genesis vs IA", "navbar": "Documentation"}, {"langue": "EN", "file": "/upload/navbar/EN/docs-vs-ia.html", "nom": "Genesis vs AI", "navbar": "Docs"}]}' WHERE route = '/docs/vs-ia';
UPDATE t_content SET files = '{"contents": [{"langue": "FR", "file": "/upload/navbar/FR/docs-guide.html", "nom": "Guide", "navbar": "Documentation"}, {"langue": "EN", "file": "/upload/navbar/EN/docs-guide.html", "nom": "Guide", "navbar": "Docs"}]}' WHERE route = '/docs/guide';
UPDATE t_content SET files = '{"contents": [{"langue": "FR", "file": "", "nom": "Générer un projet", "navbar": "Tester"}, {"langue": "EN", "file": "", "nom": "Generate a project", "navbar": "Playground"}]}' WHERE route = '/playground';
UPDATE t_content SET files = '{"contents": [{"langue": "FR", "file": "/upload/navbar/FR/ecosystem-structure-genesis.html", "nom": "Structure du code Genesis", "navbar": "Écosystème"}, {"langue": "EN", "file": "/upload/navbar/EN/ecosystem-structure-genesis.html", "nom": "Genesis code structure", "navbar": "Ecosystem"}]}' WHERE route = '/ecosystem/structure-genesis';
UPDATE t_content SET files = '{"contents": [{"langue": "FR", "file": "/upload/navbar/FR/ecosystem-structure-projet.html", "nom": "Structure du projet généré", "navbar": "Écosystème"}, {"langue": "EN", "file": "/upload/navbar/EN/ecosystem-structure-projet.html", "nom": "Generated project structure", "navbar": "Ecosystem"}]}' WHERE route = '/ecosystem/structure-projet';
UPDATE t_content SET files = '{"contents": [{"langue": "FR", "file": "/upload/navbar/FR/ecosystem-frameworks.html", "nom": "Liste des frameworks", "navbar": "Écosystème"}, {"langue": "EN", "file": "/upload/navbar/EN/ecosystem-frameworks.html", "nom": "Framework list", "navbar": "Ecosystem"}]}' WHERE route = '/ecosystem/frameworks';
UPDATE t_content SET files = '{"contents": [{"langue": "FR", "file": "/upload/navbar/FR/about-team.html", "nom": "Équipe", "navbar": "À propos"}, {"langue": "EN", "file": "/upload/navbar/EN/about-team.html", "nom": "Team", "navbar": "About"}]}' WHERE route = '/about/team';
UPDATE t_content SET files = '{"contents": [{"langue": "FR", "file": "/upload/navbar/FR/about-release.html", "nom": "Versions", "navbar": "À propos"}, {"langue": "EN", "file": "/upload/navbar/EN/about-release.html", "nom": "Releases", "navbar": "About"}]}' WHERE route = '/about/release';
UPDATE t_content SET files = '{"contents": [{"langue": "FR", "file": "/upload/navbar/FR/about-charte-graphique.html", "nom": "Charte graphique", "navbar": "À propos"}, {"langue": "EN", "file": "/upload/navbar/EN/about-charte-graphique.html", "nom": "Brand guidelines", "navbar": "About"}]}' WHERE route = '/about/charte-graphique';

DELETE FROM t_langue WHERE nom = 'MLG';

COMMIT;

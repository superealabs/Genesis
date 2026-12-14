-- Réinitialisation des données du site vitrine.
-- On GARDE : t_admin, t_admin_connecte, t_acces_admin, t_trace_modif_admin, t_parametrage_duree, t_status.
-- On VIDE puis on REMPLIT : t_langue (code, nom et drapeau de FR et EN), t_navbar, t_content (fichier, nom de la page et nom de la navbar en FR et EN, dans files), t_equipe, t_charte_graphique.
-- Tout se fait dans une transaction : en cas d'erreur, rien n'est modifié.

BEGIN;

TRUNCATE t_content, t_navbar, t_equipe, t_charte_graphique, t_langue RESTART IDENTITY;

INSERT INTO t_langue (code, nom, drapeau) VALUES
  ('FR', 'Français', '/assets/img/drapeaux/fr.svg'),
  ('EN', 'English',  '/assets/img/drapeaux/en.svg');



INSERT INTO t_navbar (nom, ordre) VALUES ('Docs', 1);
INSERT INTO t_navbar (nom, ordre) VALUES ('Playground', 2);
INSERT INTO t_navbar (nom, ordre) VALUES ('Ecosystem', 3);
INSERT INTO t_navbar (nom, ordre) VALUES ('About', 4);

INSERT INTO t_content (nom, route, files, ordre, navbar_id) VALUES ('Quick start', '/docs/quick-start', '{"contents": [{"langue": "FR", "file": "/upload/navbar/FR/docs-quick-start.html", "nom": "Démarrage rapide", "navbar": "Documentation"}, {"langue": "EN", "file": "/upload/navbar/EN/docs-quick-start.html", "nom": "Quick start", "navbar": "Docs"}]}', 1, (SELECT id FROM t_navbar WHERE nom = 'Docs'));
INSERT INTO t_content (nom, route, files, ordre, navbar_id) VALUES ('Vs IA', '/docs/vs-ia', '{"contents": [{"langue": "FR", "file": "/upload/navbar/FR/docs-vs-ia.html", "nom": "Genesis vs IA", "navbar": "Documentation"}, {"langue": "EN", "file": "/upload/navbar/EN/docs-vs-ia.html", "nom": "Genesis vs AI", "navbar": "Docs"}]}', 2, (SELECT id FROM t_navbar WHERE nom = 'Docs'));
INSERT INTO t_content (nom, route, files, ordre, navbar_id) VALUES ('Guide', '/docs/guide', '{"contents": [{"langue": "FR", "file": "/upload/navbar/FR/docs-guide.html", "nom": "Guide", "navbar": "Documentation"}, {"langue": "EN", "file": "/upload/navbar/EN/docs-guide.html", "nom": "Guide", "navbar": "Docs"}]}', 3, (SELECT id FROM t_navbar WHERE nom = 'Docs'));
INSERT INTO t_content (nom, route, files, ordre, navbar_id) VALUES ('Générer un projet', '/playground', '{"contents": [{"langue": "FR", "file": "", "nom": "Générer un projet", "navbar": "Tester"}, {"langue": "EN", "file": "", "nom": "Generate a project", "navbar": "Playground"}]}', 1, (SELECT id FROM t_navbar WHERE nom = 'Playground'));
INSERT INTO t_content (nom, route, files, ordre, navbar_id) VALUES ('Structure du code Genesis', '/ecosystem/structure-genesis', '{"contents": [{"langue": "FR", "file": "/upload/navbar/FR/ecosystem-structure-genesis.html", "nom": "Structure du code Genesis", "navbar": "Écosystème"}, {"langue": "EN", "file": "/upload/navbar/EN/ecosystem-structure-genesis.html", "nom": "Genesis code structure", "navbar": "Ecosystem"}]}', 1, (SELECT id FROM t_navbar WHERE nom = 'Ecosystem'));
INSERT INTO t_content (nom, route, files, ordre, navbar_id) VALUES ('Structure du projet généré', '/ecosystem/structure-projet', '{"contents": [{"langue": "FR", "file": "/upload/navbar/FR/ecosystem-structure-projet.html", "nom": "Structure du projet généré", "navbar": "Écosystème"}, {"langue": "EN", "file": "/upload/navbar/EN/ecosystem-structure-projet.html", "nom": "Generated project structure", "navbar": "Ecosystem"}]}', 2, (SELECT id FROM t_navbar WHERE nom = 'Ecosystem'));
INSERT INTO t_content (nom, route, files, ordre, navbar_id) VALUES ('Liste des frameworks', '/ecosystem/frameworks', '{"contents": [{"langue": "FR", "file": "/upload/navbar/FR/ecosystem-frameworks.html", "nom": "Liste des frameworks", "navbar": "Écosystème"}, {"langue": "EN", "file": "/upload/navbar/EN/ecosystem-frameworks.html", "nom": "Framework list", "navbar": "Ecosystem"}]}', 3, (SELECT id FROM t_navbar WHERE nom = 'Ecosystem'));
INSERT INTO t_content (nom, route, files, ordre, navbar_id) VALUES ('Équipe', '/about/team', '{"contents": [{"langue": "FR", "file": "/upload/navbar/FR/about-team.html", "nom": "Équipe", "navbar": "À propos"}, {"langue": "EN", "file": "/upload/navbar/EN/about-team.html", "nom": "Team", "navbar": "About"}]}', 1, (SELECT id FROM t_navbar WHERE nom = 'About'));
INSERT INTO t_content (nom, route, files, ordre, navbar_id) VALUES ('Releases', '/about/release', '{"contents": [{"langue": "FR", "file": "/upload/navbar/FR/about-release.html", "nom": "Versions", "navbar": "À propos"}, {"langue": "EN", "file": "/upload/navbar/EN/about-release.html", "nom": "Releases", "navbar": "About"}]}', 2, (SELECT id FROM t_navbar WHERE nom = 'About'));
INSERT INTO t_content (nom, route, files, ordre, navbar_id) VALUES ('Charte graphique', '/about/charte-graphique', '{"contents": [{"langue": "FR", "file": "/upload/navbar/FR/about-charte-graphique.html", "nom": "Charte graphique", "navbar": "À propos"}, {"langue": "EN", "file": "/upload/navbar/EN/about-charte-graphique.html", "nom": "Brand guidelines", "navbar": "About"}]}', 3, (SELECT id FROM t_navbar WHERE nom = 'About'));

INSERT INTO t_equipe (nom, prenom, poste, email, photo, github, linkedin) VALUES ('Toky', NULL, 'Contributeur·rice', NULL, NULL, 'https://github.com/Toky20', NULL);
INSERT INTO t_equipe (nom, prenom, poste, email, photo, github, linkedin) VALUES ('Chan', 'Alex', 'Contributeur·rice', NULL, NULL, 'https://github.com/ChanAlex2357', NULL);
INSERT INTO t_equipe (nom, prenom, poste, email, photo, github, linkedin) VALUES ('Nomena', 'Vahatriniaina', 'Contributeur·rice', NULL, NULL, 'https://github.com/Nomena-1918', NULL);
INSERT INTO t_equipe (nom, prenom, poste, email, photo, github, linkedin) VALUES ('Voarisoa', 'Marinah', 'Contributeur·rice', NULL, NULL, NULL, NULL);
INSERT INTO t_equipe (nom, prenom, poste, email, photo, github, linkedin) VALUES ('Tahiana', NULL, 'Contributeur·rice', NULL, NULL, 'https://github.com/tahianarak', NULL);
INSERT INTO t_equipe (nom, prenom, poste, email, photo, github, linkedin) VALUES ('Wesley', NULL, 'Contributeur·rice', NULL, NULL, 'https://github.com/WesleyRS-creator', NULL);
INSERT INTO t_equipe (nom, prenom, poste, email, photo, github, linkedin) VALUES ('Sergiana', NULL, 'Contributeur·rice', NULL, NULL, 'https://github.com/sergianafr', NULL);
INSERT INTO t_equipe (nom, prenom, poste, email, photo, github, linkedin) VALUES ('Thomis', 'Rasolomandimby', 'Contributeur·rice', NULL, NULL, NULL, NULL);
INSERT INTO t_equipe (nom, prenom, poste, email, photo, github, linkedin) VALUES ('SoaSoa', NULL, 'Contributeur·rice', NULL, NULL, NULL, NULL);
INSERT INTO t_equipe (nom, prenom, poste, email, photo, github, linkedin) VALUES ('Myah', 'Ny Aintso', 'Contributeur·rice', NULL, NULL, NULL, NULL);
INSERT INTO t_equipe (nom, prenom, poste, email, photo, github, linkedin) VALUES ('Toky', 'Ny Aina', 'Contributeur·rice', NULL, NULL, 'https://github.com/tookNyAina0907', NULL);
INSERT INTO t_equipe (nom, prenom, poste, email, photo, github, linkedin) VALUES ('Eriq', NULL, 'Contributeur·rice', NULL, NULL, 'https://github.com/Eriq606', NULL);

INSERT INTO t_charte_graphique (file, version, date_ajout) VALUES ('/upload/icon/charte_graphique-V2.pdf', 'V2', CURRENT_DATE);

COMMIT;

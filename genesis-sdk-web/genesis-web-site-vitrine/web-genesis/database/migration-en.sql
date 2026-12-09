-- Pages en anglais : ajoute le fichier EN à chaque page de t_content (sans toucher au fichier FR).
-- Les fichiers sont dans public/upload/navbar/EN/. À lancer une seule fois ; relancer ne crée pas de doublon.

INSERT INTO t_langue (nom) SELECT 'EN' WHERE NOT EXISTS (SELECT 1 FROM t_langue WHERE nom = 'EN');

WITH en(route, file) AS (VALUES
  ('/docs/quick-start',            '/upload/navbar/EN/docs-quick-start.html'),
  ('/docs/vs-ia',                  '/upload/navbar/EN/docs-vs-ia.html'),
  ('/docs/guide',                  '/upload/navbar/EN/docs-guide.html'),
  ('/ecosystem/structure-genesis', '/upload/navbar/EN/ecosystem-structure-genesis.html'),
  ('/ecosystem/structure-projet',  '/upload/navbar/EN/ecosystem-structure-projet.html'),
  ('/ecosystem/frameworks',        '/upload/navbar/EN/ecosystem-frameworks.html'),
  ('/about/team',                  '/upload/navbar/EN/about-team.html'),
  ('/about/release',               '/upload/navbar/EN/about-release.html'),
  ('/about/charte-graphique',      '/upload/navbar/EN/about-charte-graphique.html')
)
UPDATE t_content c
SET files = jsonb_set(
      COALESCE(c.files, '{"contents": []}'::jsonb), '{contents}',
      COALESCE(c.files->'contents', '[]'::jsonb) || jsonb_build_array(jsonb_build_object('langue', 'EN', 'file', en.file)))
FROM en
WHERE c.route = en.route
  AND NOT EXISTS (SELECT 1 FROM jsonb_array_elements(COALESCE(c.files->'contents', '[]'::jsonb)) x WHERE x->>'langue' = 'EN');

-- Vérification : chaque page doit avoir une ligne FR et une ligne EN
SELECT route, jsonb_path_query_array(files, '$.contents[*].langue') AS langues FROM t_content ORDER BY id;

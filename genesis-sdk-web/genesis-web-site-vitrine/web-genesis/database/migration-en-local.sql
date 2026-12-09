-- Pages en anglais pour une base dont les routes sont différentes (ex. /Docs/Guide, /about/equipe).
-- Pour chaque page, on prend le nom de son fichier FR (sans le préfixe de date « 1794...- »)
-- et on ajoute le fichier EN du même nom, s'il fait partie des pages traduites.
WITH fr AS (
  SELECT c.id,
         regexp_replace(regexp_replace(x->>'file', '^.*/', ''), '^[0-9]+-', '') AS nom
  FROM t_content c, jsonb_array_elements(c.files->'contents') x
  WHERE x->>'langue' = 'FR'
)
UPDATE t_content c
SET files = jsonb_set(c.files, '{contents}',
      (c.files->'contents') || jsonb_build_array(jsonb_build_object('langue', 'EN', 'file', '/upload/navbar/EN/' || fr.nom)))
FROM fr
WHERE c.id = fr.id
  AND fr.nom IN ('docs-quick-start.html','docs-vs-ia.html','docs-guide.html','ecosystem-structure-genesis.html',
                 'ecosystem-structure-projet.html','ecosystem-frameworks.html','about-team.html',
                 'about-release.html','about-charte-graphique.html')
  AND NOT EXISTS (SELECT 1 FROM jsonb_array_elements(c.files->'contents') y WHERE y->>'langue' = 'EN');

SELECT route, jsonb_path_query_array(files, '$.contents[*].langue') AS langues,
       jsonb_path_query_array(files, '$.contents[*].file') AS fichiers
FROM t_content ORDER BY id;

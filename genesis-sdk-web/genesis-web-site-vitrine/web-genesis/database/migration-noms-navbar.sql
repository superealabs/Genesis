-- Noms traduits des rubriques du menu (t_navbar.noms, JSONB), saisis dans le BackOffice (formulaire navbar).
--   noms = { "contents": [ { "langue": "FR", "nom": "À propos" }, { "langue": "EN", "nom": "About" } ] }
-- À exécuter sur chaque base : site_genesis en local, et la base de Render. Peut être relancé sans risque.

BEGIN;

ALTER TABLE t_navbar ADD COLUMN IF NOT EXISTS noms JSONB;

-- Remplit noms (s'il est vide) à partir des noms déjà rangés dans les pages : champ « navbar » de t_content.files
WITH noms_pages AS (
  SELECT DISTINCT ON (c.navbar_id, f->>'langue')
         c.navbar_id, f->>'langue' AS langue, f->>'navbar' AS nom
  FROM t_content c, jsonb_array_elements(c.files->'contents') f
  WHERE coalesce(f->>'navbar', '') <> ''
  ORDER BY c.navbar_id, f->>'langue', c.ordre
)
UPDATE t_navbar n
SET noms = jsonb_build_object('contents',
             (SELECT jsonb_agg(jsonb_build_object('langue', p.langue, 'nom', p.nom) ORDER BY p.langue)
              FROM noms_pages p WHERE p.navbar_id = n.id))
WHERE n.noms IS NULL
  AND EXISTS (SELECT 1 FROM noms_pages p WHERE p.navbar_id = n.id);

COMMIT;

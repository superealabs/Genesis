-- t_langue : code (FR, EN…), nom affiché (Français, English…) et drapeau (chemin de l'image).
-- L'ancienne colonne « nom » contenait le code : elle est renommée en « code », puis on ajoute « nom » et « drapeau ».
-- À exécuter sur chaque base : site_genesis en local, et la base de Render. Peut être relancé sans risque.

BEGIN;

DO $$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                 WHERE table_name = 't_langue' AND column_name = 'code') THEN
    ALTER TABLE t_langue RENAME COLUMN nom TO code;
    ALTER TABLE t_langue ADD COLUMN nom VARCHAR(50);
  END IF;
END $$;

ALTER TABLE t_langue ADD COLUMN IF NOT EXISTS drapeau VARCHAR(255);

UPDATE t_langue SET
  nom = COALESCE(nom, CASE code WHEN 'FR' THEN 'Français' WHEN 'EN' THEN 'English' WHEN 'MLG' THEN 'Malagasy' ELSE code END),
  drapeau = COALESCE(drapeau, CASE code
    WHEN 'FR'  THEN '/assets/img/drapeaux/fr.svg'
    WHEN 'EN'  THEN '/assets/img/drapeaux/en.svg'
    WHEN 'MLG' THEN '/assets/img/drapeaux/mlg.svg' END);

ALTER TABLE t_langue ALTER COLUMN nom SET NOT NULL;

COMMIT;

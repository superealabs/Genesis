-- Migration d'une base existante vers la version 2 (multilingue + administration).
-- À lancer UNE fois sur une base créée avec l'ancien schema.sql (colonne t_content.fichier).
-- Une base neuve n'en a pas besoin : schema.sql et data.sql contiennent déjà tout.
--
--   Docker : docker compose exec -T db psql -U genesis -d site_genesis < ../web-genesis/database/migration-v2.sql
--   Local  : psql -U postgres -d site_genesis -f migration-v2.sql
--
-- Les fichiers HTML doivent aussi passer de public/upload/navbar/ à public/upload/navbar/FR/ (voir README).

BEGIN;

CREATE TABLE IF NOT EXISTS t_langue (
    id   SERIAL PRIMARY KEY,
    nom  VARCHAR(10) NOT NULL UNIQUE
);
INSERT INTO t_langue (nom) VALUES ('FR'), ('EN'), ('MLG') ON CONFLICT (nom) DO NOTHING;

-- t_content.fichier (texte) → t_content.files (JSON, un fichier par langue)
ALTER TABLE t_content ADD COLUMN IF NOT EXISTS files JSONB NOT NULL DEFAULT '{"contents": []}';
DO $$
BEGIN
  IF EXISTS (SELECT 1 FROM information_schema.columns
              WHERE table_name = 't_content' AND column_name = 'fichier') THEN
    UPDATE t_content
       SET files = jsonb_build_object('contents', jsonb_build_array(jsonb_build_object(
             'langue', 'FR',
             'file', regexp_replace(fichier, '^/upload/navbar/', '/upload/navbar/FR/'))))
     WHERE fichier IS NOT NULL AND fichier <> '';
    ALTER TABLE t_content DROP COLUMN fichier;
  END IF;
END $$;

CREATE TABLE IF NOT EXISTS t_status (
    id   SERIAL PRIMARY KEY,
    nom  VARCHAR(30) NOT NULL UNIQUE
);
INSERT INTO t_status (nom) VALUES
  ('EN_ATTENTE'), ('CONNECTE'), ('DECONNECTE'), ('EXPIRE'),
  ('AJOUT'), ('MODIFICATION'), ('SUPPRESSION')
ON CONFLICT (nom) DO NOTHING;

CREATE TABLE IF NOT EXISTS t_admin (
    id     SERIAL PRIMARY KEY,
    email  VARCHAR(150) NOT NULL UNIQUE,
    mdp    VARCHAR(100) NOT NULL
);

CREATE TABLE IF NOT EXISTS t_admin_connecte (
    id                  SERIAL PRIMARY KEY,
    admin_id            INT NOT NULL REFERENCES t_admin(id) ON DELETE CASCADE,
    date                TIMESTAMP NOT NULL DEFAULT NOW(),
    status_id           INT NOT NULL REFERENCES t_status(id),
    token_confirmation  VARCHAR(64) UNIQUE,
    token_session       VARCHAR(64) UNIQUE,
    date_expiration     TIMESTAMP NOT NULL
);

CREATE TABLE IF NOT EXISTS t_trace_modif_admin (
    id           SERIAL PRIMARY KEY,
    admin_id     INT REFERENCES t_admin(id) ON DELETE SET NULL,
    date         TIMESTAMP NOT NULL DEFAULT NOW(),
    page_modif   VARCHAR(50) NOT NULL,
    id_content_or_equipe INT,
    status_id    INT NOT NULL REFERENCES t_status(id),
    description  VARCHAR(500)
);
CREATE INDEX IF NOT EXISTS idx_trace_date ON t_trace_modif_admin (date DESC);

CREATE TABLE IF NOT EXISTS t_acces_admin (
    id        SERIAL PRIMARY KEY,
    commande  VARCHAR(50) NOT NULL
);

COMMIT;

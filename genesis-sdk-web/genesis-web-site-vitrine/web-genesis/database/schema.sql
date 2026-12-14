-- Tables de la base du backend Siteback (PostgreSQL, base « site_genesis »).
-- Même structure que les entités de Siteback.
-- Les frameworks, langages, bases de données et leur disponibilité viennent de genesis-api :
-- pas de tables t_framework, t_type_framework ou t_database ici.
-- Puis exécuter data.sql pour les données initiales.

-- ─── Contenu du site ───

CREATE TABLE t_langue (
    id      SERIAL PRIMARY KEY,
    code    VARCHAR(10)  NOT NULL UNIQUE,     -- FR, EN, MLG : adresse /fr/…, t_content.files.langue
    nom     VARCHAR(50)  NOT NULL,            -- Français, English, Malagasy : affiché dans le sélecteur
    drapeau VARCHAR(255)                      -- /assets/img/drapeaux/fr.svg ou image envoyée depuis le BackOffice
);

CREATE TABLE t_equipe (
    id        SERIAL PRIMARY KEY,
    nom       VARCHAR(100) NOT NULL,
    prenom    VARCHAR(100),
    poste     VARCHAR(100),
    email     VARCHAR(150) UNIQUE,
    photo     VARCHAR(255),
    github    VARCHAR(255),
    linkedin  VARCHAR(255)
);

-- nom : nom technique (Docs, Playground…) ; noms : nom affiché par langue, comme t_content.files
--   { "contents": [ { "langue": "FR", "nom": "Documentation" }, { "langue": "EN", "nom": "Docs" } ] }
CREATE TABLE t_navbar (
    id     SERIAL PRIMARY KEY,
    nom    VARCHAR(100) NOT NULL UNIQUE,
    noms   JSONB,
    ordre  INT NOT NULL DEFAULT 0
);

-- files : un fichier HTML par langue
--   { "contents": [ { "langue": "FR", "file": "/upload/navbar/FR/docs-guide.html" }, ... ] }
CREATE TABLE t_content (
    id         SERIAL PRIMARY KEY,
    nom        VARCHAR(150) NOT NULL,
    noms       JSONB,
    route      VARCHAR(255) NOT NULL UNIQUE,
    files      JSONB NOT NULL DEFAULT '{"contents": []}',
    ordre      INT NOT NULL DEFAULT 0,
    navbar_id  INT NOT NULL REFERENCES t_navbar(id)
);

CREATE TABLE t_charte_graphique (
    id          SERIAL PRIMARY KEY,
    file        VARCHAR(255) NOT NULL,
    version     VARCHAR(20),
    date_ajout  DATE DEFAULT CURRENT_DATE
);

-- ─── Administration ───

-- Statuts des connexions (EN_ATTENTE, CONNECTE, DECONNECTE, EXPIRE)
-- et des modifications (AJOUT, MODIFICATION, SUPPRESSION)
CREATE TABLE t_status (
    id   SERIAL PRIMARY KEY,
    nom  VARCHAR(30) NOT NULL UNIQUE
);

-- mdp : empreinte BCrypt, jamais le mot de passe en clair
CREATE TABLE t_admin (
    id     SERIAL PRIMARY KEY,
    email  VARCHAR(150) NOT NULL UNIQUE,
    mdp    VARCHAR(100) NOT NULL
);

-- Une ligne par demande de connexion.
-- token_confirmation : empreinte du lien envoyé par email ; token_session : empreinte de la clé gardée par le navigateur
CREATE TABLE t_admin_connecte (
    id                  SERIAL PRIMARY KEY,
    admin_id            INT NOT NULL REFERENCES t_admin(id) ON DELETE CASCADE,
    date                TIMESTAMP NOT NULL DEFAULT NOW(),
    status_id           INT NOT NULL REFERENCES t_status(id),
    token_confirmation  VARCHAR(64) UNIQUE,
    token_session       VARCHAR(64) UNIQUE,
    date_expiration     TIMESTAMP NOT NULL
);

-- Historique des modifications faites depuis l'administration
CREATE TABLE t_trace_modif_admin (
    id           SERIAL PRIMARY KEY,
    admin_id     INT REFERENCES t_admin(id) ON DELETE SET NULL,
    date         TIMESTAMP NOT NULL DEFAULT NOW(),
    page_modif   VARCHAR(50) NOT NULL,        -- table modifiée : t_content ou t_equipe (ou t_navbar...)
    id_content_or_equipe INT,                 -- id de la ligne dans la table page_modif
    status_id    INT NOT NULL REFERENCES t_status(id),
    description  VARCHAR(500)
);
CREATE INDEX idx_trace_date ON t_trace_modif_admin (date DESC);

-- Raccourci clavier qui ouvre l'administration (ex. Ctrl+Shift+G). Jamais renvoyé au navigateur.
CREATE TABLE t_acces_admin (
    id        SERIAL PRIMARY KEY,
    commande  VARCHAR(50) NOT NULL
);
-- Durées et limites de la connexion admin, modifiables en base (au lieu des constantes de AdminService.java)
-- À lancer une fois sur une base existante (local ou Docker). Peut être relancé sans risque.

CREATE TABLE IF NOT EXISTS t_parametrage_duree (
    id       SERIAL PRIMARY KEY,
    code     VARCHAR(50)  NOT NULL UNIQUE,   -- nom lu par Siteback (ne pas le changer)
    libelle  VARCHAR(150) NOT NULL,          -- explication pour l'administrateur
    valeur   INTEGER      NOT NULL CHECK (valeur > 0),
    unite    VARCHAR(10)  NOT NULL CHECK (unite IN ('SECONDES', 'MINUTES', 'HEURES', 'NOMBRE'))
);

INSERT INTO t_parametrage_duree (code, libelle, valeur, unite) VALUES
    ('DUREE_CODE',    'Durée de validité du code reçu par email',           10, 'MINUTES'),
    ('DUREE_SESSION', 'Durée de la session admin après le code',             8, 'HEURES'),
    ('DELAI_RENVOI',  'Délai minimum avant de pouvoir renvoyer un code',    60, 'SECONDES'),
    ('ESSAIS_MAX',    'Nombre de codes incorrects avant d''annuler la demande', 5, 'NOMBRE')
ON CONFLICT (code) DO NOTHING;

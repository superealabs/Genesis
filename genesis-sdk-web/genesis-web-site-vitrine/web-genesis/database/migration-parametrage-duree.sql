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

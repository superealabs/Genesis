# Déployer le site Genesis sur un VPS (Docker)

Tout tourne dans Docker avec **une seule commande**. Le site ne prend **qu'un port local** sur le VPS (`127.0.0.1:8080` par défaut). Le Nginx (ou Traefik) déjà utilisé pour les autres sites du VPS envoie le nom de domaine vers ce port.

```
Internet ──HTTPS──▶ Nginx du VPS (déjà en place) ──▶ 127.0.0.1:8080
                                                        │
                    ┌─────────────── réseau Docker « genesis-site » ───────────────┐
                    │  gateway (nginx) ── /             → web (Nuxt, :3000)        │
                    │                  ── /siteback/     → siteback (:9000)        │
                    │                  ── /genesis-api/  → genesis-api (:8081)     │
                    │                                     db (PostgreSQL 16)       │
                    └──────────────────────────────────────────────────────────────┘
```
PostgreSQL, Siteback et genesis-api **ne sont pas joignables depuis Internet**. Seule la passerelle l'est, et seulement via le Nginx du VPS.

---

## 1. Ce qu'il faut sur le VPS

- Docker et Docker Compose v2 : `docker compose version`.
- Environ **3 Go de RAM libres** : deux applications Java, Nuxt et PostgreSQL.
- Un nom de domaine (ou un sous-domaine) qui pointe vers le VPS.
- Le projet **Genesis** complet : le site est dedans, à côté du design system qu'il utilise :
  ```
  /srv/genesis/Genesis/
  ├── genesis-core/, genesis-api/          (moteur de génération)
  └── genesis-sdk-web/
      ├── genesis-web-core/                (design system partagé avec genesis-vsc)
      ├── genesis-web-types-shared/
      └── genesis-web-site-vitrine/
          ├── web-genesis/                 (site Nuxt)
          ├── Siteback/                    (API du contenu)
          └── deploy/                      (ce dossier)
              └── genesis-api/genesis-api.jar   (à copier : voir ci-dessous)
  ```
- Le **jar de genesis-api**, compilé sur ton PC puis copié dans `deploy/genesis-api/` :
  ```powershell
  cd D:\stage genesis\Genesis
  .\gradlew.bat :genesis-api:bootJar
  Copy-Item (Get-ChildItem genesis-api\build\libs\*.jar | Where-Object Name -notlike '*-plain*').FullName `
            genesis-sdk-web\genesis-web-site-vitrine\deploy\genesis-api\genesis-api.jar
  ```
  Vérifie avant que `genesis-core.properties` ne contient pas ta clé Groq (`api.key=` vide) : elle serait dans le jar.
  Sur le site, l'assistant IA utilise la clé API de chaque visiteur (`GENESIS_LLM_REQUIRE_USER_KEY=true`), jamais celle du serveur.

## 2. Premier lancement

```bash
cd /srv/genesis/Genesis/genesis-sdk-web/genesis-web-site-vitrine/deploy

# 1) Configuration
cp .env.example .env
nano .env                       # mot de passe PostgreSQL, port libre, ADMIN_*, MAIL_* (ou GMAIL_*)

# 2) Construction et démarrage (la première fois : 5 à 10 minutes)
docker compose up -d --build

# 3) Vérification
docker compose ps
curl -I http://127.0.0.1:8080/
```

Au premier lancement :
- PostgreSQL crée la base et exécute `web-genesis/database/schema.sql`, puis `data.sql` ;
- le volume `uploads` reçoit les pages HTML, les images et la charte présentes dans `web-genesis/public/upload/` ;
- Siteback crée le premier admin (`ADMIN_EMAIL`, `ADMIN_PASSWORD`) et le raccourci d'accès (`ADMIN_COMMANDE`).

### Ouvrir l'administration

Il n'y a pas de lien vers l'administration. Sur n'importe quelle page du site, tapez le raccourci
(`ADMIN_COMMANDE`, par défaut **Ctrl+Shift+G**) : le site demande au backend s'il est correct, puis ouvre `/admin`.

1. Entrez l'email et le mot de passe de l'admin.
2. Double vérification : Siteback envoie, depuis le compte email de Genesis (Gmail API, ou SMTP `MAIL_USERNAME`),
   un **code à 6 chiffres** à l'adresse de l'admin (`t_admin.email`), avec la date et l'adresse IP. Le code est valable
   10 minutes, sert une seule fois, et peut être renvoyé (au plus une fois par minute).
3. L'admin tape le code sur le site : la session s'ouvre (8 heures). Après 5 codes faux, la demande passe à `EXPIRE`
   et il faut recommencer depuis le mot de passe.

Chaque étape est enregistrée dans `t_admin_connecte` avec sa date : `EN_ATTENTE`, `CONNECTE`, puis `DECONNECTE` (ou `EXPIRE`).
Pour ajouter un admin : `INSERT INTO t_admin (email, mdp) VALUES ('x@y.com', crypt('MotDePasse', gen_salt('bf', 10)));`
(après `CREATE EXTENSION IF NOT EXISTS pgcrypto;`).

Sans Gmail API ni `MAIL_HOST`, le code est écrit dans les logs (développement seulement) : `docker compose logs siteback | grep "Code de connexion"`.

### Envoyer les emails avec la Gmail API

Gratuit, sans mot de passe d'application ni validation en deux étapes. À faire une seule fois, connecté au
compte qui envoie les emails (ex. `genesisproject981@gmail.com`).

1. **Projet** : sur <https://console.cloud.google.com>, créez un projet (ex. « Genesis Site »).
2. **Activer l'API** : menu *API et services → Bibliothèque*, cherchez **Gmail API**, cliquez *Activer*.
3. **Application OAuth** : menu *Google Auth Platform* (ou *Écran de consentement OAuth*) → *Commencer* :
   nom de l'application (ex. « Genesis Site Vitrine »), email d'assistance = le compte Genesis,
   audience **Externe**, email de contact, acceptez les conditions, *Créer*.
4. **Publier** (important) : *Audience → Publier l'application* pour passer en **En production**.
   En « Test », le refresh token expire au bout de 7 jours et les emails s'arrêtent.
5. **Accès aux données** : *Ajouter ou supprimer des niveaux d'accès*, ajoutez
   `https://www.googleapis.com/auth/gmail.send`, enregistrez.
6. **Client** : *Clients → Créer un client*, type **Application Web**, nom « Siteback »,
   URI de redirection autorisé : `https://developers.google.com/oauthplayground`. *Créer*, puis notez le
   **Client ID** et le **Client secret** (le secret n'est affiché qu'une fois).
7. **Refresh token** avec l'OAuth Playground : ouvrez <https://developers.google.com/oauthplayground>,
   roue ⚙ en haut à droite → cochez **Use your own OAuth credentials** → collez le Client ID et le secret.
   (Avec les identifiants par défaut du Playground, le token serait révoqué au bout de 24 heures.)
8. *Step 1* : dans le champ *Input your own scopes*, tapez `https://www.googleapis.com/auth/gmail.send`,
   puis *Authorize APIs*. Connectez-vous avec le compte Genesis. Google affiche « Google n'a pas validé cette
   application » : *Paramètres avancés* → *Accéder à … (non sécurisé)* → *Continuer*. C'est normal : c'est votre propre application.
9. *Step 2* : *Exchange authorization code for tokens*, puis copiez le **Refresh token** (commence souvent par `1//`).
10. Dans `.env` :
    ```
    GMAIL_CLIENT_ID=xxxxxxxx.apps.googleusercontent.com
    GMAIL_CLIENT_SECRET=GOCSPX-xxxxxxxx
    GMAIL_REFRESH_TOKEN=1//xxxxxxxx
    GMAIL_FROM="Genesis <genesisproject981@gmail.com>"
    ```
11. `docker compose up -d --build siteback`, puis `docker compose logs siteback | grep Gmail` doit afficher
    « Codes de vérification envoyés par la Gmail API ».

Ces trois valeurs donnent le droit d'envoyer des emails au nom du compte : ne les commitez jamais (elles restent dans `.env`).
Pour les révoquer : <https://myaccount.google.com/permissions> → votre application → *Supprimer l'accès*.
Erreur `invalid_grant` dans les logs = refresh token expiré ou révoqué : refaites les étapes 7 à 9.

### Mettre à jour une base existante (version 2 : langues + administration)

Si la base a été créée avec l'ancien `schema.sql` (colonne `t_content.fichier`), lancez une fois :

```bash
docker compose exec -T db psql -U genesis -d site_genesis < ../web-genesis/database/migration-v2.sql
# Les pages HTML passent dans un dossier par langue (FR)
docker compose exec web sh -c 'mkdir -p public/upload/navbar/FR && mv public/upload/navbar/*.html public/upload/navbar/FR/ 2>/dev/null; ls public/upload/navbar/FR'
docker compose restart siteback web
```

## 3. Brancher le domaine (Nginx du VPS)

Copie `nginx/vps-exemple.conf` dans le Nginx du VPS, puis remplace le domaine et le port :
```bash
sudo cp nginx/vps-exemple.conf /etc/nginx/sites-available/genesis.conf
sudo nano /etc/nginx/sites-available/genesis.conf      # server_name et port 8080
sudo ln -s /etc/nginx/sites-available/genesis.conf /etc/nginx/sites-enabled/
sudo nginx -t && sudo systemctl reload nginx
sudo certbot --nginx -d genesis.exemple.com            # HTTPS
```
Si le VPS utilise **Traefik** ou **Caddy** à la place de Nginx, il suffit de faire pointer le domaine vers `127.0.0.1:8080` de la même façon. Demande à ton chef de projet ce qu'il utilise.

## 4. Reprendre le contenu de ton PC (facultatif)

Par défaut, le site démarre avec les données de `data.sql`. Pour reprendre **tes** navbars, pages, équipe et charte :

```bash
# Sur ton PC (PowerShell) : exporter la base
pg_dump -U postgres -d site_genesis --data-only --no-owner --no-privileges -f site_genesis_data.sql

# Sur le VPS : vider les données de départ puis importer
docker compose exec -T db psql -U genesis -d site_genesis -c "TRUNCATE t_content, t_navbar, t_equipe, t_charte_graphique RESTART IDENTITY CASCADE;"
docker compose exec -T db psql -U genesis -d site_genesis < site_genesis_data.sql

# Copier tes fichiers envoyés (pages HTML, photos, charte) dans le volume
docker compose cp ../web-genesis/public/upload/. web:/app/public/upload/
docker compose exec -u root web chown -R node:node /app/public/upload
```
`genesis` est l'utilisateur `POSTGRES_USER` de `.env`.

## 5. Ce qui est protégé

| Adresse | Accès |
|---|---|
| `/` et toutes les pages, `/playground` | libre |
| `/admin` | pas de lien : **raccourci clavier** vérifié par Siteback, puis **email + mot de passe**, puis **code à 6 chiffres reçu par email** |
| `/siteback/admin/login` | **5 essais par minute** et par adresse IP |
| `/siteback/…` en lecture (GET) | libre (le site en a besoin) |
| `/siteback/…` en écriture (POST, PUT, DELETE), `/siteback/admin/traces` | **admin connecté** (clé vérifiée en base par Siteback) |
| `/api/upload`, `PUT /api/content-file` | **admin connecté** (le serveur Nuxt demande à Siteback) |
| `/api/folders` (choix d'un dossier du serveur) | **bloqué**. Le Playground ne propose que le .zip |
| `/api/generate` (.zip du Playground) | libre, **10 par minute** et par adresse IP, **une génération à la fois** |
| `/genesis-api/…` routes du Playground | libre |
| `/genesis-api/…` connexion à une base, SQL, Git, écriture sur disque, génération directe | **bloqué** (403) |
| Assistant IA (`generate-sql`) | **10 par minute** et par adresse IP |

Chaque ajout, modification ou suppression faite dans l'admin est enregistrée dans `t_trace_modif_admin`
(onglet **Historique**, avec filtres par table, action, admin et dates).

## 6. Mises à jour

```bash
cd /srv/genesis/Genesis && git pull      # ou recopier les fichiers
cd genesis-sdk-web/genesis-web-site-vitrine/deploy
docker compose up -d --build
```
La base (`pgdata`) et les fichiers envoyés (`uploads`) sont des **volumes** : ils sont gardés.
Une page modifiée dans le dépôt (`public/upload/navbar/…`) **n'écrase donc pas** celle du serveur. Le contenu se modifie depuis `/admin`.

## 7. Sauvegardes

```bash
# Base
docker compose exec -T db pg_dump -U genesis site_genesis > sauvegarde-$(date +%F).sql
# Pages, images, charte
docker run --rm -v genesis-site_uploads:/u -v "$PWD":/b alpine tar czf /b/uploads-$(date +%F).tar.gz -C /u .
```
À mettre dans un cron quotidien, et à copier hors du VPS.

## 8. Commandes utiles

```bash
docker compose logs -f web            # logs du site (aussi : siteback, genesis-api, db, gateway)
docker compose restart siteback
docker compose down                   # arrête tout (les volumes restent)
docker compose exec db psql -U genesis site_genesis
```

## 9. En cas de problème

| Symptôme | Cause probable |
|---|---|
| `bind: address already in use` sur 8080 | Le port est pris par un autre site : change `HTTP_PORT` dans `.env` et dans le Nginx du VPS |
| Pages vides, « Siteback injoignable » | `docker compose logs siteback` : mot de passe PostgreSQL faux, ou base pas encore prête |
| Le Playground affiche « genesis-api injoignable » | `docker compose logs genesis-api` : le jar manque dans `deploy/genesis-api/`, ou il a planté au démarrage |
| L'Assistant IA répond « Renseignez votre propre clé API » | normal : chaque visiteur colle sa clé API (Groq) dans le champ « Clé API » de l'assistant |
| L'admin n'enregistre pas les fichiers | Droits du volume : `docker compose exec -u root web chown -R node:node /app/public/upload` |
| `502 Bad Gateway` juste après le démarrage | Les applications Java démarrent en 20 à 40 secondes : attends un peu |

## Fichiers de ce dossier

| Fichier | Rôle |
|---|---|
| `docker-compose.yml` | Les 5 services, leurs variables et leurs volumes |
| `.env.example` | Modèle de `.env` (port, PostgreSQL, dossier Genesis, clé IA) |
| `nginx/default.conf` | Passerelle : routes, blocages, limites (connexion admin, génération, IA) |
| `nginx/vps-exemple.conf` | Bloc à mettre dans le Nginx du VPS |
| `.gitignore` | Ne pas versionner `.env` |

Les images sont construites à partir de `web-genesis/Dockerfile` (contexte : `genesis-sdk-web`, pour avoir genesis-web-core), `Siteback/Siteback/Dockerfile` et `deploy/genesis-api/Dockerfile` (il copie seulement `genesis-api.jar`, pas de Gradle dans Docker).

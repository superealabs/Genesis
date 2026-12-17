--
-- PostgreSQL database dump
--

\restrict AhBTvAYRJcbdXst7ojJZhxMVNybdhkZ8KAdZEgmvOsmOZpcDAaPWLzWYMiDgtDf

-- Dumped from database version 16.16 (Postgres.app)
-- Dumped by pg_dump version 16.16 (Postgres.app)

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- Name: abonnement; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.abonnement (
    id integer NOT NULL,
    adherent_id integer NOT NULL,
    formule_id integer NOT NULL,
    debut date NOT NULL,
    fin date NOT NULL,
    CONSTRAINT abonnement_check CHECK ((fin >= debut))
);


--
-- Name: abonnement_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.abonnement_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: abonnement_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.abonnement_id_seq OWNED BY public.abonnement.id;


--
-- Name: adherent; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.adherent (
    id integer NOT NULL,
    ville_id integer NOT NULL,
    bibliotheque_id integer NOT NULL,
    prenom character varying(60) NOT NULL,
    nom character varying(70) NOT NULL,
    naissance date NOT NULL,
    adresse text NOT NULL,
    courriel character varying(150),
    inscription date NOT NULL,
    CONSTRAINT adherent_check CHECK ((inscription > naissance))
);


--
-- Name: adherent_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.adherent_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: adherent_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.adherent_id_seq OWNED BY public.adherent.id;


--
-- Name: amende; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.amende (
    id integer NOT NULL,
    pret_id integer NOT NULL,
    emission date NOT NULL,
    montant numeric(8,2) NOT NULL,
    CONSTRAINT amende_montant_check CHECK ((montant > (0)::numeric))
);


--
-- Name: amende_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.amende_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: amende_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.amende_id_seq OWNED BY public.amende.id;


--
-- Name: animation; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.animation (
    id integer NOT NULL,
    salle_id integer NOT NULL,
    employe_id integer NOT NULL,
    type_animation_id integer NOT NULL,
    debut timestamp without time zone NOT NULL,
    fin timestamp without time zone NOT NULL,
    CONSTRAINT animation_check CHECK ((fin > debut))
);


--
-- Name: animation_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.animation_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: animation_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.animation_id_seq OWNED BY public.animation.id;


--
-- Name: auteur; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.auteur (
    id integer NOT NULL,
    prenom text NOT NULL,
    nom text NOT NULL,
    naissance date NOT NULL,
    pseudonyme text
);


--
-- Name: auteur_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.auteur_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: auteur_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.auteur_id_seq OWNED BY public.auteur.id;


--
-- Name: avis; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.avis (
    id integer NOT NULL,
    adherent_id integer NOT NULL,
    ouvrage_id integer NOT NULL,
    note smallint NOT NULL,
    publication date NOT NULL,
    commentaire text,
    CONSTRAINT avis_note_check CHECK (((note >= 1) AND (note <= 5)))
);


--
-- Name: avis_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.avis_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: avis_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.avis_id_seq OWNED BY public.avis.id;


--
-- Name: bibliotheque; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.bibliotheque (
    id integer NOT NULL,
    ville_id integer NOT NULL,
    nom character varying(100) NOT NULL,
    adresse text NOT NULL,
    ouverture date NOT NULL
);


--
-- Name: bibliotheque_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.bibliotheque_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: bibliotheque_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.bibliotheque_id_seq OWNED BY public.bibliotheque.id;


--
-- Name: carte; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.carte (
    id integer NOT NULL,
    adherent_id integer NOT NULL,
    numero character varying(16) NOT NULL,
    delivree_le date NOT NULL
);


--
-- Name: carte_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.carte_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: carte_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.carte_id_seq OWNED BY public.carte.id;


--
-- Name: categorie; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.categorie (
    id integer NOT NULL,
    libelle character varying(80) NOT NULL,
    parent_id integer
);


--
-- Name: categorie_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.categorie_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: categorie_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.categorie_id_seq OWNED BY public.categorie.id;


--
-- Name: commande; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.commande (
    id integer NOT NULL,
    bibliotheque_id integer NOT NULL,
    fournisseur_id integer NOT NULL,
    commandee_le date NOT NULL,
    livree_le date,
    CONSTRAINT commande_check CHECK ((livree_le >= commandee_le))
);


--
-- Name: commande_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.commande_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: commande_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.commande_id_seq OWNED BY public.commande.id;


--
-- Name: editeur; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.editeur (
    id integer NOT NULL,
    nom character varying(100) NOT NULL,
    ville text NOT NULL
);


--
-- Name: editeur_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.editeur_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: editeur_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.editeur_id_seq OWNED BY public.editeur.id;


--
-- Name: edition; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.edition (
    id integer NOT NULL,
    ouvrage_id integer NOT NULL,
    editeur_id integer NOT NULL,
    langue_id integer NOT NULL,
    format_id integer NOT NULL,
    isbn character(13) NOT NULL,
    annee smallint NOT NULL,
    pages integer NOT NULL,
    prix numeric(8,2) NOT NULL,
    CONSTRAINT edition_pages_check CHECK ((pages > 0)),
    CONSTRAINT edition_prix_check CHECK ((prix >= (0)::numeric))
);


--
-- Name: edition_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.edition_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: edition_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.edition_id_seq OWNED BY public.edition.id;


--
-- Name: employe; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.employe (
    id integer NOT NULL,
    bibliotheque_id integer NOT NULL,
    fonction_id integer NOT NULL,
    prenom character varying(60) NOT NULL,
    nom character varying(70) NOT NULL,
    courriel text NOT NULL,
    embauche date NOT NULL
);


--
-- Name: employe_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.employe_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: employe_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.employe_id_seq OWNED BY public.employe.id;


--
-- Name: exemplaire; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.exemplaire (
    id integer NOT NULL,
    ligne_commande_id integer NOT NULL,
    rayon_id integer NOT NULL,
    code_barres character varying(20) NOT NULL,
    etat character varying(20) NOT NULL
);


--
-- Name: exemplaire_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.exemplaire_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: exemplaire_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.exemplaire_id_seq OWNED BY public.exemplaire.id;


--
-- Name: fonction; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.fonction (
    id integer NOT NULL,
    libelle character varying(100) NOT NULL
);


--
-- Name: fonction_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.fonction_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: fonction_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.fonction_id_seq OWNED BY public.fonction.id;


--
-- Name: format_livre; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.format_livre (
    id integer NOT NULL,
    libelle character varying(100) NOT NULL
);


--
-- Name: format_livre_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.format_livre_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: format_livre_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.format_livre_id_seq OWNED BY public.format_livre.id;


--
-- Name: formule; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.formule (
    id integer NOT NULL,
    libelle character varying(100) NOT NULL
);


--
-- Name: formule_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.formule_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: formule_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.formule_id_seq OWNED BY public.formule.id;


--
-- Name: fournisseur; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.fournisseur (
    id integer NOT NULL,
    libelle character varying(100) NOT NULL
);


--
-- Name: fournisseur_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.fournisseur_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: fournisseur_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.fournisseur_id_seq OWNED BY public.fournisseur.id;


--
-- Name: indexation; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.indexation (
    ouvrage_id integer NOT NULL,
    mot_cle_id integer NOT NULL,
    id integer NOT NULL
);


--
-- Name: indexation_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.indexation_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: indexation_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.indexation_id_seq OWNED BY public.indexation.id;


--
-- Name: langue; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.langue (
    id integer NOT NULL,
    code character(2) NOT NULL,
    nom text NOT NULL
);


--
-- Name: langue_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.langue_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: langue_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.langue_id_seq OWNED BY public.langue.id;


--
-- Name: ligne_commande; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.ligne_commande (
    id integer NOT NULL,
    commande_id integer NOT NULL,
    edition_id integer NOT NULL,
    quantite integer NOT NULL,
    prix_unitaire numeric(8,2) NOT NULL,
    CONSTRAINT ligne_commande_prix_unitaire_check CHECK ((prix_unitaire > (0)::numeric)),
    CONSTRAINT ligne_commande_quantite_check CHECK ((quantite > 0))
);


--
-- Name: ligne_commande_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.ligne_commande_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: ligne_commande_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.ligne_commande_id_seq OWNED BY public.ligne_commande.id;


--
-- Name: mot_cle; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.mot_cle (
    id integer NOT NULL,
    libelle character varying(100) NOT NULL
);


--
-- Name: mot_cle_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.mot_cle_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: mot_cle_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.mot_cle_id_seq OWNED BY public.mot_cle.id;


--
-- Name: notification; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.notification (
    id integer NOT NULL,
    pret_id integer NOT NULL,
    envoi date NOT NULL,
    objet character varying(80) NOT NULL
);


--
-- Name: notification_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.notification_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: notification_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.notification_id_seq OWNED BY public.notification.id;


--
-- Name: ouvrage; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.ouvrage (
    id integer NOT NULL,
    titre character varying(200) NOT NULL,
    categorie_id integer NOT NULL,
    annee_creation smallint NOT NULL,
    jeunesse boolean NOT NULL
);


--
-- Name: ouvrage_auteur; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.ouvrage_auteur (
    ouvrage_id integer NOT NULL,
    auteur_id integer NOT NULL,
    rang smallint NOT NULL,
    id integer NOT NULL
);


--
-- Name: ouvrage_auteur_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.ouvrage_auteur_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: ouvrage_auteur_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.ouvrage_auteur_id_seq OWNED BY public.ouvrage_auteur.id;


--
-- Name: ouvrage_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.ouvrage_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: ouvrage_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.ouvrage_id_seq OWNED BY public.ouvrage.id;


--
-- Name: paiement; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.paiement (
    id integer NOT NULL,
    amende_id integer NOT NULL,
    paye_le date NOT NULL,
    montant numeric(8,2) NOT NULL,
    mode_paiement character varying(25) NOT NULL,
    CONSTRAINT paiement_montant_check CHECK ((montant > (0)::numeric))
);


--
-- Name: paiement_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.paiement_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: paiement_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.paiement_id_seq OWNED BY public.paiement.id;


--
-- Name: participation; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.participation (
    animation_id integer NOT NULL,
    adherent_id integer NOT NULL,
    inscription date NOT NULL,
    present boolean NOT NULL,
    id integer NOT NULL
);


--
-- Name: participation_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.participation_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: participation_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.participation_id_seq OWNED BY public.participation.id;


--
-- Name: pret; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.pret (
    id integer NOT NULL,
    exemplaire_id integer NOT NULL,
    adherent_id integer NOT NULL,
    employe_id integer NOT NULL,
    debut date NOT NULL,
    echeance date NOT NULL,
    retour date,
    CONSTRAINT pret_check CHECK ((echeance > debut)),
    CONSTRAINT pret_check1 CHECK ((retour >= debut))
);


--
-- Name: pret_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.pret_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: pret_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.pret_id_seq OWNED BY public.pret.id;


--
-- Name: prolongation; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.prolongation (
    id integer NOT NULL,
    pret_id integer NOT NULL,
    demandee_le date NOT NULL,
    ancienne_echeance date NOT NULL,
    nouvelle_echeance date NOT NULL,
    CONSTRAINT prolongation_check CHECK ((nouvelle_echeance > ancienne_echeance))
);


--
-- Name: prolongation_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.prolongation_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: prolongation_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.prolongation_id_seq OWNED BY public.prolongation.id;


--
-- Name: rayon; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.rayon (
    id integer NOT NULL,
    bibliotheque_id integer NOT NULL,
    categorie_id integer NOT NULL,
    cote character varying(12) NOT NULL
);


--
-- Name: rayon_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.rayon_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: rayon_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.rayon_id_seq OWNED BY public.rayon.id;


--
-- Name: reparation; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.reparation (
    id integer NOT NULL,
    exemplaire_id integer NOT NULL,
    debut date NOT NULL,
    fin date,
    motif text NOT NULL,
    CONSTRAINT reparation_check CHECK ((fin >= debut))
);


--
-- Name: reparation_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.reparation_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: reparation_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.reparation_id_seq OWNED BY public.reparation.id;


--
-- Name: reservation; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.reservation (
    id integer NOT NULL,
    adherent_id integer NOT NULL,
    ouvrage_id integer NOT NULL,
    bibliotheque_id integer NOT NULL,
    demande date NOT NULL,
    retrait date,
    statut character varying(20) NOT NULL,
    pret_id integer,
    CONSTRAINT reservation_check CHECK ((retrait >= demande)),
    CONSTRAINT reservation_check1 CHECK (((((statut)::text = 'Retirée'::text) AND (pret_id IS NOT NULL) AND (retrait IS NOT NULL)) OR (((statut)::text = 'En attente'::text) AND (retrait IS NULL) AND (pret_id IS NULL))))
);


--
-- Name: reservation_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.reservation_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: reservation_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.reservation_id_seq OWNED BY public.reservation.id;


--
-- Name: salle; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.salle (
    id integer NOT NULL,
    bibliotheque_id integer NOT NULL,
    nom text NOT NULL,
    capacite smallint NOT NULL,
    CONSTRAINT salle_capacite_check CHECK ((capacite > 0))
);


--
-- Name: salle_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.salle_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: salle_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.salle_id_seq OWNED BY public.salle.id;


--
-- Name: type_animation; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.type_animation (
    id integer NOT NULL,
    libelle character varying(100) NOT NULL
);


--
-- Name: type_animation_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.type_animation_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: type_animation_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.type_animation_id_seq OWNED BY public.type_animation.id;


--
-- Name: v_catalogue; Type: VIEW; Schema: public; Owner: -
--

CREATE VIEW public.v_catalogue AS
SELECT
    NULL::integer AS id,
    NULL::character varying(200) AS titre,
    NULL::character varying(80) AS categorie,
    NULL::text AS auteurs;


--
-- Name: v_frequentation; Type: VIEW; Schema: public; Owner: -
--

CREATE VIEW public.v_frequentation AS
SELECT
    NULL::integer AS id,
    NULL::timestamp without time zone AS debut,
    NULL::character varying(100) AS libelle,
    NULL::smallint AS capacite,
    NULL::bigint AS inscrits,
    NULL::bigint AS presents;


--
-- Name: v_impayes; Type: VIEW; Schema: public; Owner: -
--

CREATE VIEW public.v_impayes AS
SELECT
    NULL::integer AS id,
    NULL::integer AS adherent_id,
    NULL::numeric AS solde;


--
-- Name: v_popularite; Type: VIEW; Schema: public; Owner: -
--

CREATE VIEW public.v_popularite AS
SELECT
    NULL::integer AS id,
    NULL::character varying(200) AS titre,
    NULL::bigint AS emprunts,
    NULL::bigint AS lecteurs;


--
-- Name: v_stock; Type: VIEW; Schema: public; Owner: -
--

CREATE VIEW public.v_stock AS
 SELECT x.id,
    x.code_barres,
    e.isbn,
    e.ouvrage_id,
    r.bibliotheque_id,
    r.cote,
        CASE
            WHEN (p.id IS NOT NULL) THEN 'En prêt'::text
            WHEN (rep.id IS NOT NULL) THEN 'En réparation'::text
            ELSE 'Disponible'::text
        END AS statut
   FROM (((((public.exemplaire x
     JOIN public.ligne_commande l ON ((l.id = x.ligne_commande_id)))
     JOIN public.edition e ON ((e.id = l.edition_id)))
     JOIN public.rayon r ON ((r.id = x.rayon_id)))
     LEFT JOIN public.pret p ON (((p.exemplaire_id = x.id) AND (p.retour IS NULL))))
     LEFT JOIN public.reparation rep ON (((rep.exemplaire_id = x.id) AND (rep.fin IS NULL))));


--
-- Name: v_retards; Type: VIEW; Schema: public; Owner: -
--

CREATE VIEW public.v_retards AS
 SELECT p.id,
    p.adherent_id,
    a.nom,
    a.prenom,
    p.echeance,
    (CURRENT_DATE - p.echeance) AS jours_retard,
    o.titre,
    s.code_barres
   FROM (((public.pret p
     JOIN public.adherent a ON ((a.id = p.adherent_id)))
     JOIN public.v_stock s ON ((s.id = p.exemplaire_id)))
     JOIN public.ouvrage o ON ((o.id = s.ouvrage_id)))
  WHERE ((p.retour IS NULL) AND (p.echeance < CURRENT_DATE));


--
-- Name: ville; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.ville (
    id integer NOT NULL,
    nom character varying(80) NOT NULL,
    code_postal character varying(5) NOT NULL
);


--
-- Name: ville_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.ville_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: ville_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.ville_id_seq OWNED BY public.ville.id;


--
-- Name: abonnement id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.abonnement ALTER COLUMN id SET DEFAULT nextval('public.abonnement_id_seq'::regclass);


--
-- Name: adherent id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.adherent ALTER COLUMN id SET DEFAULT nextval('public.adherent_id_seq'::regclass);


--
-- Name: amende id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.amende ALTER COLUMN id SET DEFAULT nextval('public.amende_id_seq'::regclass);


--
-- Name: animation id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.animation ALTER COLUMN id SET DEFAULT nextval('public.animation_id_seq'::regclass);


--
-- Name: auteur id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.auteur ALTER COLUMN id SET DEFAULT nextval('public.auteur_id_seq'::regclass);


--
-- Name: avis id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.avis ALTER COLUMN id SET DEFAULT nextval('public.avis_id_seq'::regclass);


--
-- Name: bibliotheque id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.bibliotheque ALTER COLUMN id SET DEFAULT nextval('public.bibliotheque_id_seq'::regclass);


--
-- Name: carte id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.carte ALTER COLUMN id SET DEFAULT nextval('public.carte_id_seq'::regclass);


--
-- Name: categorie id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.categorie ALTER COLUMN id SET DEFAULT nextval('public.categorie_id_seq'::regclass);


--
-- Name: commande id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.commande ALTER COLUMN id SET DEFAULT nextval('public.commande_id_seq'::regclass);


--
-- Name: editeur id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.editeur ALTER COLUMN id SET DEFAULT nextval('public.editeur_id_seq'::regclass);


--
-- Name: edition id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.edition ALTER COLUMN id SET DEFAULT nextval('public.edition_id_seq'::regclass);


--
-- Name: employe id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.employe ALTER COLUMN id SET DEFAULT nextval('public.employe_id_seq'::regclass);


--
-- Name: exemplaire id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.exemplaire ALTER COLUMN id SET DEFAULT nextval('public.exemplaire_id_seq'::regclass);


--
-- Name: fonction id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.fonction ALTER COLUMN id SET DEFAULT nextval('public.fonction_id_seq'::regclass);


--
-- Name: format_livre id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.format_livre ALTER COLUMN id SET DEFAULT nextval('public.format_livre_id_seq'::regclass);


--
-- Name: formule id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.formule ALTER COLUMN id SET DEFAULT nextval('public.formule_id_seq'::regclass);


--
-- Name: fournisseur id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.fournisseur ALTER COLUMN id SET DEFAULT nextval('public.fournisseur_id_seq'::regclass);


--
-- Name: indexation id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.indexation ALTER COLUMN id SET DEFAULT nextval('public.indexation_id_seq'::regclass);


--
-- Name: langue id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.langue ALTER COLUMN id SET DEFAULT nextval('public.langue_id_seq'::regclass);


--
-- Name: ligne_commande id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.ligne_commande ALTER COLUMN id SET DEFAULT nextval('public.ligne_commande_id_seq'::regclass);


--
-- Name: mot_cle id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.mot_cle ALTER COLUMN id SET DEFAULT nextval('public.mot_cle_id_seq'::regclass);


--
-- Name: notification id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.notification ALTER COLUMN id SET DEFAULT nextval('public.notification_id_seq'::regclass);


--
-- Name: ouvrage id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.ouvrage ALTER COLUMN id SET DEFAULT nextval('public.ouvrage_id_seq'::regclass);


--
-- Name: ouvrage_auteur id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.ouvrage_auteur ALTER COLUMN id SET DEFAULT nextval('public.ouvrage_auteur_id_seq'::regclass);


--
-- Name: paiement id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.paiement ALTER COLUMN id SET DEFAULT nextval('public.paiement_id_seq'::regclass);


--
-- Name: participation id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.participation ALTER COLUMN id SET DEFAULT nextval('public.participation_id_seq'::regclass);


--
-- Name: pret id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pret ALTER COLUMN id SET DEFAULT nextval('public.pret_id_seq'::regclass);


--
-- Name: prolongation id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.prolongation ALTER COLUMN id SET DEFAULT nextval('public.prolongation_id_seq'::regclass);


--
-- Name: rayon id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.rayon ALTER COLUMN id SET DEFAULT nextval('public.rayon_id_seq'::regclass);


--
-- Name: reparation id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.reparation ALTER COLUMN id SET DEFAULT nextval('public.reparation_id_seq'::regclass);


--
-- Name: reservation id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.reservation ALTER COLUMN id SET DEFAULT nextval('public.reservation_id_seq'::regclass);


--
-- Name: salle id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.salle ALTER COLUMN id SET DEFAULT nextval('public.salle_id_seq'::regclass);


--
-- Name: type_animation id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.type_animation ALTER COLUMN id SET DEFAULT nextval('public.type_animation_id_seq'::regclass);


--
-- Name: ville id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.ville ALTER COLUMN id SET DEFAULT nextval('public.ville_id_seq'::regclass);


--
-- Name: abonnement abonnement_adherent_id_debut_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.abonnement
    ADD CONSTRAINT abonnement_adherent_id_debut_key UNIQUE (adherent_id, debut);


--
-- Name: abonnement abonnement_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.abonnement
    ADD CONSTRAINT abonnement_pkey PRIMARY KEY (id);


--
-- Name: adherent adherent_courriel_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.adherent
    ADD CONSTRAINT adherent_courriel_key UNIQUE (courriel);


--
-- Name: adherent adherent_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.adherent
    ADD CONSTRAINT adherent_pkey PRIMARY KEY (id);


--
-- Name: amende amende_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.amende
    ADD CONSTRAINT amende_pkey PRIMARY KEY (id);


--
-- Name: amende amende_pret_id_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.amende
    ADD CONSTRAINT amende_pret_id_key UNIQUE (pret_id);


--
-- Name: animation animation_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.animation
    ADD CONSTRAINT animation_pkey PRIMARY KEY (id);


--
-- Name: animation animation_salle_id_debut_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.animation
    ADD CONSTRAINT animation_salle_id_debut_key UNIQUE (salle_id, debut);


--
-- Name: auteur auteur_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.auteur
    ADD CONSTRAINT auteur_pkey PRIMARY KEY (id);


--
-- Name: avis avis_adherent_id_ouvrage_id_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.avis
    ADD CONSTRAINT avis_adherent_id_ouvrage_id_key UNIQUE (adherent_id, ouvrage_id);


--
-- Name: avis avis_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.avis
    ADD CONSTRAINT avis_pkey PRIMARY KEY (id);


--
-- Name: bibliotheque bibliotheque_nom_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.bibliotheque
    ADD CONSTRAINT bibliotheque_nom_key UNIQUE (nom);


--
-- Name: bibliotheque bibliotheque_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.bibliotheque
    ADD CONSTRAINT bibliotheque_pkey PRIMARY KEY (id);


--
-- Name: carte carte_adherent_id_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.carte
    ADD CONSTRAINT carte_adherent_id_key UNIQUE (adherent_id);


--
-- Name: carte carte_numero_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.carte
    ADD CONSTRAINT carte_numero_key UNIQUE (numero);


--
-- Name: carte carte_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.carte
    ADD CONSTRAINT carte_pkey PRIMARY KEY (id);


--
-- Name: categorie categorie_libelle_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.categorie
    ADD CONSTRAINT categorie_libelle_key UNIQUE (libelle);


--
-- Name: categorie categorie_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.categorie
    ADD CONSTRAINT categorie_pkey PRIMARY KEY (id);


--
-- Name: commande commande_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.commande
    ADD CONSTRAINT commande_pkey PRIMARY KEY (id);


--
-- Name: editeur editeur_nom_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.editeur
    ADD CONSTRAINT editeur_nom_key UNIQUE (nom);


--
-- Name: editeur editeur_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.editeur
    ADD CONSTRAINT editeur_pkey PRIMARY KEY (id);


--
-- Name: edition edition_isbn_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.edition
    ADD CONSTRAINT edition_isbn_key UNIQUE (isbn);


--
-- Name: edition edition_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.edition
    ADD CONSTRAINT edition_pkey PRIMARY KEY (id);


--
-- Name: employe employe_courriel_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.employe
    ADD CONSTRAINT employe_courriel_key UNIQUE (courriel);


--
-- Name: employe employe_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.employe
    ADD CONSTRAINT employe_pkey PRIMARY KEY (id);


--
-- Name: exemplaire exemplaire_code_barres_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.exemplaire
    ADD CONSTRAINT exemplaire_code_barres_key UNIQUE (code_barres);


--
-- Name: exemplaire exemplaire_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.exemplaire
    ADD CONSTRAINT exemplaire_pkey PRIMARY KEY (id);


--
-- Name: fonction fonction_libelle_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.fonction
    ADD CONSTRAINT fonction_libelle_key UNIQUE (libelle);


--
-- Name: fonction fonction_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.fonction
    ADD CONSTRAINT fonction_pkey PRIMARY KEY (id);


--
-- Name: format_livre format_livre_libelle_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.format_livre
    ADD CONSTRAINT format_livre_libelle_key UNIQUE (libelle);


--
-- Name: format_livre format_livre_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.format_livre
    ADD CONSTRAINT format_livre_pkey PRIMARY KEY (id);


--
-- Name: formule formule_libelle_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.formule
    ADD CONSTRAINT formule_libelle_key UNIQUE (libelle);


--
-- Name: formule formule_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.formule
    ADD CONSTRAINT formule_pkey PRIMARY KEY (id);


--
-- Name: fournisseur fournisseur_libelle_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.fournisseur
    ADD CONSTRAINT fournisseur_libelle_key UNIQUE (libelle);


--
-- Name: fournisseur fournisseur_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.fournisseur
    ADD CONSTRAINT fournisseur_pkey PRIMARY KEY (id);


--
-- Name: indexation indexation_ouvrage_id_mot_cle_id_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.indexation
    ADD CONSTRAINT indexation_ouvrage_id_mot_cle_id_key UNIQUE (ouvrage_id, mot_cle_id);


--
-- Name: indexation indexation_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.indexation
    ADD CONSTRAINT indexation_pkey PRIMARY KEY (id);


--
-- Name: langue langue_code_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.langue
    ADD CONSTRAINT langue_code_key UNIQUE (code);


--
-- Name: langue langue_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.langue
    ADD CONSTRAINT langue_pkey PRIMARY KEY (id);


--
-- Name: ligne_commande ligne_commande_commande_id_edition_id_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.ligne_commande
    ADD CONSTRAINT ligne_commande_commande_id_edition_id_key UNIQUE (commande_id, edition_id);


--
-- Name: ligne_commande ligne_commande_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.ligne_commande
    ADD CONSTRAINT ligne_commande_pkey PRIMARY KEY (id);


--
-- Name: mot_cle mot_cle_libelle_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.mot_cle
    ADD CONSTRAINT mot_cle_libelle_key UNIQUE (libelle);


--
-- Name: mot_cle mot_cle_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.mot_cle
    ADD CONSTRAINT mot_cle_pkey PRIMARY KEY (id);


--
-- Name: notification notification_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.notification
    ADD CONSTRAINT notification_pkey PRIMARY KEY (id);


--
-- Name: ouvrage_auteur ouvrage_auteur_ouvrage_id_auteur_id_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.ouvrage_auteur
    ADD CONSTRAINT ouvrage_auteur_ouvrage_id_auteur_id_key UNIQUE (ouvrage_id, auteur_id);


--
-- Name: ouvrage_auteur ouvrage_auteur_ouvrage_id_rang_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.ouvrage_auteur
    ADD CONSTRAINT ouvrage_auteur_ouvrage_id_rang_key UNIQUE (ouvrage_id, rang);


--
-- Name: ouvrage_auteur ouvrage_auteur_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.ouvrage_auteur
    ADD CONSTRAINT ouvrage_auteur_pkey PRIMARY KEY (id);


--
-- Name: ouvrage ouvrage_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.ouvrage
    ADD CONSTRAINT ouvrage_pkey PRIMARY KEY (id);


--
-- Name: paiement paiement_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.paiement
    ADD CONSTRAINT paiement_pkey PRIMARY KEY (id);


--
-- Name: participation participation_animation_id_adherent_id_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.participation
    ADD CONSTRAINT participation_animation_id_adherent_id_key UNIQUE (animation_id, adherent_id);


--
-- Name: participation participation_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.participation
    ADD CONSTRAINT participation_pkey PRIMARY KEY (id);


--
-- Name: pret pret_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pret
    ADD CONSTRAINT pret_pkey PRIMARY KEY (id);


--
-- Name: prolongation prolongation_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.prolongation
    ADD CONSTRAINT prolongation_pkey PRIMARY KEY (id);


--
-- Name: rayon rayon_bibliotheque_id_cote_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.rayon
    ADD CONSTRAINT rayon_bibliotheque_id_cote_key UNIQUE (bibliotheque_id, cote);


--
-- Name: rayon rayon_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.rayon
    ADD CONSTRAINT rayon_pkey PRIMARY KEY (id);


--
-- Name: reparation reparation_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.reparation
    ADD CONSTRAINT reparation_pkey PRIMARY KEY (id);


--
-- Name: reservation reservation_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.reservation
    ADD CONSTRAINT reservation_pkey PRIMARY KEY (id);


--
-- Name: reservation reservation_pret_id_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.reservation
    ADD CONSTRAINT reservation_pret_id_key UNIQUE (pret_id);


--
-- Name: salle salle_bibliotheque_id_nom_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.salle
    ADD CONSTRAINT salle_bibliotheque_id_nom_key UNIQUE (bibliotheque_id, nom);


--
-- Name: salle salle_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.salle
    ADD CONSTRAINT salle_pkey PRIMARY KEY (id);


--
-- Name: type_animation type_animation_libelle_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.type_animation
    ADD CONSTRAINT type_animation_libelle_key UNIQUE (libelle);


--
-- Name: type_animation type_animation_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.type_animation
    ADD CONSTRAINT type_animation_pkey PRIMARY KEY (id);


--
-- Name: ville ville_code_postal_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.ville
    ADD CONSTRAINT ville_code_postal_key UNIQUE (code_postal);


--
-- Name: ville ville_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.ville
    ADD CONSTRAINT ville_pkey PRIMARY KEY (id);


--
-- Name: abonnement_formule_id_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX abonnement_formule_id_idx ON public.abonnement USING btree (formule_id);


--
-- Name: adherent_bibliotheque_id_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX adherent_bibliotheque_id_idx ON public.adherent USING btree (bibliotheque_id);


--
-- Name: adherent_ville_id_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX adherent_ville_id_idx ON public.adherent USING btree (ville_id);


--
-- Name: animation_employe_id_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX animation_employe_id_idx ON public.animation USING btree (employe_id);


--
-- Name: animation_type_animation_id_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX animation_type_animation_id_idx ON public.animation USING btree (type_animation_id);


--
-- Name: avis_ouvrage_id_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX avis_ouvrage_id_idx ON public.avis USING btree (ouvrage_id);


--
-- Name: bibliotheque_ville_id_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX bibliotheque_ville_id_idx ON public.bibliotheque USING btree (ville_id);


--
-- Name: categorie_parent_id_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX categorie_parent_id_idx ON public.categorie USING btree (parent_id);


--
-- Name: commande_bibliotheque_id_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX commande_bibliotheque_id_idx ON public.commande USING btree (bibliotheque_id);


--
-- Name: commande_fournisseur_id_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX commande_fournisseur_id_idx ON public.commande USING btree (fournisseur_id);


--
-- Name: edition_editeur_id_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX edition_editeur_id_idx ON public.edition USING btree (editeur_id);


--
-- Name: edition_format_id_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX edition_format_id_idx ON public.edition USING btree (format_id);


--
-- Name: edition_langue_id_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX edition_langue_id_idx ON public.edition USING btree (langue_id);


--
-- Name: edition_ouvrage_id_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX edition_ouvrage_id_idx ON public.edition USING btree (ouvrage_id);


--
-- Name: employe_bibliotheque_id_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX employe_bibliotheque_id_idx ON public.employe USING btree (bibliotheque_id);


--
-- Name: employe_fonction_id_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX employe_fonction_id_idx ON public.employe USING btree (fonction_id);


--
-- Name: exemplaire_ligne_commande_id_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX exemplaire_ligne_commande_id_idx ON public.exemplaire USING btree (ligne_commande_id);


--
-- Name: exemplaire_rayon_id_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX exemplaire_rayon_id_idx ON public.exemplaire USING btree (rayon_id);


--
-- Name: indexation_mot_cle_id_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX indexation_mot_cle_id_idx ON public.indexation USING btree (mot_cle_id);


--
-- Name: ligne_commande_edition_id_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX ligne_commande_edition_id_idx ON public.ligne_commande USING btree (edition_id);


--
-- Name: notification_pret_id_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX notification_pret_id_idx ON public.notification USING btree (pret_id);


--
-- Name: ouvrage_auteur_auteur_id_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX ouvrage_auteur_auteur_id_idx ON public.ouvrage_auteur USING btree (auteur_id);


--
-- Name: ouvrage_categorie_id_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX ouvrage_categorie_id_idx ON public.ouvrage USING btree (categorie_id);


--
-- Name: ouvrage_recherche; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX ouvrage_recherche ON public.ouvrage USING gin (to_tsvector('french'::regconfig, (titre)::text));


--
-- Name: paiement_amende_id_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX paiement_amende_id_idx ON public.paiement USING btree (amende_id);


--
-- Name: participation_adherent_id_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX participation_adherent_id_idx ON public.participation USING btree (adherent_id);


--
-- Name: pret_actif; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX pret_actif ON public.pret USING btree (exemplaire_id) WHERE (retour IS NULL);


--
-- Name: pret_adherent_id_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX pret_adherent_id_idx ON public.pret USING btree (adherent_id);


--
-- Name: pret_employe_id_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX pret_employe_id_idx ON public.pret USING btree (employe_id);


--
-- Name: pret_historique; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX pret_historique ON public.pret USING btree (exemplaire_id, debut);


--
-- Name: pret_retard; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX pret_retard ON public.pret USING btree (echeance) WHERE (retour IS NULL);


--
-- Name: prolongation_pret_id_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX prolongation_pret_id_idx ON public.prolongation USING btree (pret_id);


--
-- Name: rayon_categorie_id_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX rayon_categorie_id_idx ON public.rayon USING btree (categorie_id);


--
-- Name: reparation_exemplaire_id_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX reparation_exemplaire_id_idx ON public.reparation USING btree (exemplaire_id);


--
-- Name: reservation_adherent_id_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX reservation_adherent_id_idx ON public.reservation USING btree (adherent_id);


--
-- Name: reservation_bibliotheque_id_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX reservation_bibliotheque_id_idx ON public.reservation USING btree (bibliotheque_id);


--
-- Name: reservation_ouvrage_id_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX reservation_ouvrage_id_idx ON public.reservation USING btree (ouvrage_id);


--
-- Name: v_catalogue _RETURN; Type: RULE; Schema: public; Owner: -
--

CREATE OR REPLACE VIEW public.v_catalogue AS
 SELECT o.id,
    o.titre,
    c.libelle AS categorie,
    string_agg(((a.prenom || ' '::text) || a.nom), ', '::text ORDER BY oa.rang) AS auteurs
   FROM (((public.ouvrage o
     JOIN public.categorie c ON ((c.id = o.categorie_id)))
     JOIN public.ouvrage_auteur oa ON ((oa.ouvrage_id = o.id)))
     JOIN public.auteur a ON ((a.id = oa.auteur_id)))
  GROUP BY o.id, c.libelle;


--
-- Name: v_frequentation _RETURN; Type: RULE; Schema: public; Owner: -
--

CREATE OR REPLACE VIEW public.v_frequentation AS
 SELECT a.id,
    a.debut,
    t.libelle,
    s.capacite,
    count(p.adherent_id) AS inscrits,
    count(*) FILTER (WHERE p.present) AS presents
   FROM (((public.animation a
     JOIN public.type_animation t ON ((t.id = a.type_animation_id)))
     JOIN public.salle s ON ((s.id = a.salle_id)))
     LEFT JOIN public.participation p ON ((p.animation_id = a.id)))
  GROUP BY a.id, t.libelle, s.capacite;


--
-- Name: v_impayes _RETURN; Type: RULE; Schema: public; Owner: -
--

CREATE OR REPLACE VIEW public.v_impayes AS
 SELECT f.id,
    p.adherent_id,
    (f.montant - COALESCE(sum(v.montant), (0)::numeric)) AS solde
   FROM ((public.amende f
     JOIN public.pret p ON ((p.id = f.pret_id)))
     LEFT JOIN public.paiement v ON ((v.amende_id = f.id)))
  GROUP BY f.id, p.adherent_id
 HAVING (f.montant > COALESCE(sum(v.montant), (0)::numeric));


--
-- Name: v_popularite _RETURN; Type: RULE; Schema: public; Owner: -
--

CREATE OR REPLACE VIEW public.v_popularite AS
 SELECT o.id,
    o.titre,
    count(p.id) AS emprunts,
    count(DISTINCT p.adherent_id) AS lecteurs
   FROM ((public.ouvrage o
     LEFT JOIN public.v_stock s ON ((s.ouvrage_id = o.id)))
     LEFT JOIN public.pret p ON ((p.exemplaire_id = s.id)))
  GROUP BY o.id;


--
-- Name: abonnement abonnement_adherent_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.abonnement
    ADD CONSTRAINT abonnement_adherent_id_fkey FOREIGN KEY (adherent_id) REFERENCES public.adherent(id);


--
-- Name: abonnement abonnement_formule_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.abonnement
    ADD CONSTRAINT abonnement_formule_id_fkey FOREIGN KEY (formule_id) REFERENCES public.formule(id);


--
-- Name: adherent adherent_bibliotheque_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.adherent
    ADD CONSTRAINT adherent_bibliotheque_id_fkey FOREIGN KEY (bibliotheque_id) REFERENCES public.bibliotheque(id);


--
-- Name: adherent adherent_ville_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.adherent
    ADD CONSTRAINT adherent_ville_id_fkey FOREIGN KEY (ville_id) REFERENCES public.ville(id);


--
-- Name: amende amende_pret_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.amende
    ADD CONSTRAINT amende_pret_id_fkey FOREIGN KEY (pret_id) REFERENCES public.pret(id);


--
-- Name: animation animation_employe_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.animation
    ADD CONSTRAINT animation_employe_id_fkey FOREIGN KEY (employe_id) REFERENCES public.employe(id);


--
-- Name: animation animation_salle_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.animation
    ADD CONSTRAINT animation_salle_id_fkey FOREIGN KEY (salle_id) REFERENCES public.salle(id);


--
-- Name: animation animation_type_animation_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.animation
    ADD CONSTRAINT animation_type_animation_id_fkey FOREIGN KEY (type_animation_id) REFERENCES public.type_animation(id);


--
-- Name: avis avis_adherent_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.avis
    ADD CONSTRAINT avis_adherent_id_fkey FOREIGN KEY (adherent_id) REFERENCES public.adherent(id);


--
-- Name: avis avis_ouvrage_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.avis
    ADD CONSTRAINT avis_ouvrage_id_fkey FOREIGN KEY (ouvrage_id) REFERENCES public.ouvrage(id);


--
-- Name: bibliotheque bibliotheque_ville_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.bibliotheque
    ADD CONSTRAINT bibliotheque_ville_id_fkey FOREIGN KEY (ville_id) REFERENCES public.ville(id);


--
-- Name: carte carte_adherent_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.carte
    ADD CONSTRAINT carte_adherent_id_fkey FOREIGN KEY (adherent_id) REFERENCES public.adherent(id);


--
-- Name: categorie categorie_parent_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.categorie
    ADD CONSTRAINT categorie_parent_id_fkey FOREIGN KEY (parent_id) REFERENCES public.categorie(id);


--
-- Name: commande commande_bibliotheque_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.commande
    ADD CONSTRAINT commande_bibliotheque_id_fkey FOREIGN KEY (bibliotheque_id) REFERENCES public.bibliotheque(id);


--
-- Name: commande commande_fournisseur_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.commande
    ADD CONSTRAINT commande_fournisseur_id_fkey FOREIGN KEY (fournisseur_id) REFERENCES public.fournisseur(id);


--
-- Name: edition edition_editeur_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.edition
    ADD CONSTRAINT edition_editeur_id_fkey FOREIGN KEY (editeur_id) REFERENCES public.editeur(id);


--
-- Name: edition edition_format_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.edition
    ADD CONSTRAINT edition_format_id_fkey FOREIGN KEY (format_id) REFERENCES public.format_livre(id);


--
-- Name: edition edition_langue_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.edition
    ADD CONSTRAINT edition_langue_id_fkey FOREIGN KEY (langue_id) REFERENCES public.langue(id);


--
-- Name: edition edition_ouvrage_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.edition
    ADD CONSTRAINT edition_ouvrage_id_fkey FOREIGN KEY (ouvrage_id) REFERENCES public.ouvrage(id);


--
-- Name: employe employe_bibliotheque_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.employe
    ADD CONSTRAINT employe_bibliotheque_id_fkey FOREIGN KEY (bibliotheque_id) REFERENCES public.bibliotheque(id);


--
-- Name: employe employe_fonction_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.employe
    ADD CONSTRAINT employe_fonction_id_fkey FOREIGN KEY (fonction_id) REFERENCES public.fonction(id);


--
-- Name: exemplaire exemplaire_ligne_commande_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.exemplaire
    ADD CONSTRAINT exemplaire_ligne_commande_id_fkey FOREIGN KEY (ligne_commande_id) REFERENCES public.ligne_commande(id);


--
-- Name: exemplaire exemplaire_rayon_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.exemplaire
    ADD CONSTRAINT exemplaire_rayon_id_fkey FOREIGN KEY (rayon_id) REFERENCES public.rayon(id);


--
-- Name: indexation indexation_mot_cle_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.indexation
    ADD CONSTRAINT indexation_mot_cle_id_fkey FOREIGN KEY (mot_cle_id) REFERENCES public.mot_cle(id);


--
-- Name: indexation indexation_ouvrage_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.indexation
    ADD CONSTRAINT indexation_ouvrage_id_fkey FOREIGN KEY (ouvrage_id) REFERENCES public.ouvrage(id);


--
-- Name: ligne_commande ligne_commande_commande_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.ligne_commande
    ADD CONSTRAINT ligne_commande_commande_id_fkey FOREIGN KEY (commande_id) REFERENCES public.commande(id);


--
-- Name: ligne_commande ligne_commande_edition_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.ligne_commande
    ADD CONSTRAINT ligne_commande_edition_id_fkey FOREIGN KEY (edition_id) REFERENCES public.edition(id);


--
-- Name: notification notification_pret_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.notification
    ADD CONSTRAINT notification_pret_id_fkey FOREIGN KEY (pret_id) REFERENCES public.pret(id);


--
-- Name: ouvrage_auteur ouvrage_auteur_auteur_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.ouvrage_auteur
    ADD CONSTRAINT ouvrage_auteur_auteur_id_fkey FOREIGN KEY (auteur_id) REFERENCES public.auteur(id);


--
-- Name: ouvrage_auteur ouvrage_auteur_ouvrage_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.ouvrage_auteur
    ADD CONSTRAINT ouvrage_auteur_ouvrage_id_fkey FOREIGN KEY (ouvrage_id) REFERENCES public.ouvrage(id);


--
-- Name: ouvrage ouvrage_categorie_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.ouvrage
    ADD CONSTRAINT ouvrage_categorie_id_fkey FOREIGN KEY (categorie_id) REFERENCES public.categorie(id);


--
-- Name: paiement paiement_amende_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.paiement
    ADD CONSTRAINT paiement_amende_id_fkey FOREIGN KEY (amende_id) REFERENCES public.amende(id);


--
-- Name: participation participation_adherent_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.participation
    ADD CONSTRAINT participation_adherent_id_fkey FOREIGN KEY (adherent_id) REFERENCES public.adherent(id);


--
-- Name: participation participation_animation_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.participation
    ADD CONSTRAINT participation_animation_id_fkey FOREIGN KEY (animation_id) REFERENCES public.animation(id);


--
-- Name: pret pret_adherent_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pret
    ADD CONSTRAINT pret_adherent_id_fkey FOREIGN KEY (adherent_id) REFERENCES public.adherent(id);


--
-- Name: pret pret_employe_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pret
    ADD CONSTRAINT pret_employe_id_fkey FOREIGN KEY (employe_id) REFERENCES public.employe(id);


--
-- Name: pret pret_exemplaire_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pret
    ADD CONSTRAINT pret_exemplaire_id_fkey FOREIGN KEY (exemplaire_id) REFERENCES public.exemplaire(id);


--
-- Name: prolongation prolongation_pret_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.prolongation
    ADD CONSTRAINT prolongation_pret_id_fkey FOREIGN KEY (pret_id) REFERENCES public.pret(id);


--
-- Name: rayon rayon_bibliotheque_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.rayon
    ADD CONSTRAINT rayon_bibliotheque_id_fkey FOREIGN KEY (bibliotheque_id) REFERENCES public.bibliotheque(id);


--
-- Name: rayon rayon_categorie_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.rayon
    ADD CONSTRAINT rayon_categorie_id_fkey FOREIGN KEY (categorie_id) REFERENCES public.categorie(id);


--
-- Name: reparation reparation_exemplaire_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.reparation
    ADD CONSTRAINT reparation_exemplaire_id_fkey FOREIGN KEY (exemplaire_id) REFERENCES public.exemplaire(id);


--
-- Name: reservation reservation_adherent_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.reservation
    ADD CONSTRAINT reservation_adherent_id_fkey FOREIGN KEY (adherent_id) REFERENCES public.adherent(id);


--
-- Name: reservation reservation_bibliotheque_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.reservation
    ADD CONSTRAINT reservation_bibliotheque_id_fkey FOREIGN KEY (bibliotheque_id) REFERENCES public.bibliotheque(id);


--
-- Name: reservation reservation_ouvrage_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.reservation
    ADD CONSTRAINT reservation_ouvrage_id_fkey FOREIGN KEY (ouvrage_id) REFERENCES public.ouvrage(id);


--
-- Name: reservation reservation_pret_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.reservation
    ADD CONSTRAINT reservation_pret_id_fkey FOREIGN KEY (pret_id) REFERENCES public.pret(id);


--
-- Name: salle salle_bibliotheque_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.salle
    ADD CONSTRAINT salle_bibliotheque_id_fkey FOREIGN KEY (bibliotheque_id) REFERENCES public.bibliotheque(id);


--
-- PostgreSQL database dump complete
--

\unrestrict AhBTvAYRJcbdXst7ojJZhxMVNybdhkZ8KAdZEgmvOsmOZpcDAaPWLzWYMiDgtDf

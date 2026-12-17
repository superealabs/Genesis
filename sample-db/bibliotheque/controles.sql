-- À exécuter sur la copie fraîchement restaurée, avant tout essai d'écriture.
BEGIN TRANSACTION ISOLATION LEVEL REPEATABLE READ READ ONLY;
SET LOCAL search_path = pg_catalog, public;

-- Compter les lignes réelles, sans les vues ni les estimations de PostgreSQL.
DO $$
DECLARE
    nom text;
    effectif bigint;
    lignes bigint := 0;
    tables integer := 0;
    vues integer;
    relations integer;
BEGIN
    FOR nom IN SELECT tablename FROM pg_tables WHERE schemaname = 'public' LOOP
        EXECUTE format('SELECT count(*) FROM public.%I', nom) INTO effectif;
        lignes := lignes + effectif;
        tables := tables + 1;
    END LOOP;
    SELECT count(*) INTO vues FROM pg_views WHERE schemaname = 'public';
    SELECT count(*) INTO relations FROM pg_constraint
    WHERE connamespace = 'public'::regnamespace AND contype = 'f';

    RAISE NOTICE '% tables, % vues, % clés étrangères, % lignes', tables, vues, relations, lignes;
    IF (tables, vues, relations, lignes) <> (35, 6, 46, 282246) THEN
        RAISE EXCEPTION 'Import incomplet ou base déjà modifiée. Vérifiez le nom et restaurez dans une base vide.';
    END IF;
END $$;

-- Jeu de référence du 13 décembre 2026. Chaque anomalie doit être à zéro.
select 'Prêts simultanés' controle, count(*) anomalies from (
    select debut, lag(coalesce(retour,'infinity'::date)) over(partition by exemplaire_id order by debut) precedent from pret
) t where debut < precedent
union all select 'Prêt sans abonnement', count(*) from pret p where not exists (
    select 1 from abonnement a where a.adherent_id=p.adherent_id and p.debut between a.debut and a.fin)
union all select 'Réparation pendant un prêt',count(*) from reparation r join pret p using(exemplaire_id)
where daterange(r.debut,r.fin) && daterange(p.debut,p.retour)
union all select 'Réservation incohérente',count(*) from reservation r join pret p on p.id=r.pret_id join v_stock s on s.id=p.exemplaire_id
where (p.adherent_id,p.debut,s.ouvrage_id,s.bibliotheque_id)<>(r.adherent_id,r.retrait,r.ouvrage_id,r.bibliotheque_id)
union all select 'Montant incorrect',count(*) from amende a join pret p on p.id=a.pret_id where a.montant<>(p.retour-p.echeance)*0.25
union all select 'Paiement excessif ou anticipé',count(*) from (select a.id from amende a join paiement p on p.amende_id=a.id group by a.id having sum(p.montant)>a.montant or min(p.paye_le)<a.emission) t
union all select 'Salle surchargée', count(*) from v_frequentation where inscrits>capacite
union all select 'Date incohérente',count(*) from pret where retour>date '2026-12-13' or debut>date '2026-12-13'
union all select 'Stock incorrect',count(*) from (select l.id from ligne_commande l left join exemplaire e on e.ligne_commande_id=l.id group by l.id having count(e.id)<>l.quantite) t;
select statut,count(*) from v_stock group by statut order by statut collate "C";
select count(*) retards_reference from pret where retour is null and echeance<date '2026-12-13';
select count(*) amendes_impayees,sum(solde) total_euros from v_impayes;
select * from v_popularite order by emprunts desc,id limit 5;
select count(*) cles_etrangeres from pg_constraint where connamespace='public'::regnamespace and contype='f';
select count(*) ouvrages_incomplets from ouvrage o where not exists(select 1 from ouvrage_auteur a where a.ouvrage_id=o.id)
or not exists(select 1 from v_stock s where s.ouvrage_id=o.id);

-- Cette valeur varie avec la date du serveur, contrairement au contrôle du 13/12/2026.
SELECT CURRENT_DATE AS date_serveur, count(*) AS retards_du_jour FROM v_retards;
COMMIT;

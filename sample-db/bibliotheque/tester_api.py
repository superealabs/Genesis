"""Comparer les listes du projet Spring REST local aux données PostgreSQL, sans écriture."""

import argparse
import csv
import http.client
import json
import re
import subprocess
import sys
from pathlib import Path


def lire_routes():
    with Path(__file__).with_name("validation.csv").open(encoding="utf-8", newline="") as fichier:
        routes = {ligne["objet"]: ligne["route"] for ligne in csv.DictReader(fichier)}
    if len(routes) != 41 or len(set(routes.values())) != 41:
        raise ValueError("Le fichier validation.csv doit décrire 41 objets et routes distincts.")
    for objet, route in routes.items():
        if not re.fullmatch(r"[a-z_]+", objet) or not re.fullmatch(r"/[a-z]+", route):
            raise ValueError("Nom SQL ou chemin incorrect dans validation.csv.")
    return routes


def compter_lignes(base, routes):
    # Un seul instantané SQL, y compris pour v_retards qui dépend de CURRENT_DATE.
    requete = " UNION ALL ".join(
        f"SELECT '{objet}', COUNT(*) FROM public.{objet}" for objet in routes
    )
    sortie = subprocess.check_output(
        ["psql", "-X", "-qAt", "-v", "ON_ERROR_STOP=1", "-d", base],
        input=requete + ";\n",
        text=True,
    )
    return {nom: int(n) for nom, n in (ligne.split("|") for ligne in sortie.splitlines())}


def verifier_page(port, route, attendu):
    connexion = http.client.HTTPConnection("127.0.0.1", port, timeout=10)
    try:
        connexion.request("GET", f"/bibliotheque{route}?page=0&size=2")
        reponse = connexion.getresponse()
        if reponse.status != 200:
            raise ValueError(f"HTTP {reponse.status}, attendu 200")
        donnees = json.load(reponse)["data"]
        total = donnees["page"]["totalElements"]
        lignes = donnees["content"]
        if not isinstance(lignes, list) or len(lignes) != min(2, attendu) or total != attendu:
            raise ValueError(f"page ou total incorrect (API {total}, SQL {attendu})")
    finally:
        connexion.close()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--base", default="biblio_recette", help="nom de la base PostgreSQL")
    parser.add_argument("--port", default=8080, type=int, help="port HTTP du projet généré")
    args = parser.parse_args()
    if not re.fullmatch(r"[a-zA-Z0-9_]+", args.base) or not 1 <= args.port <= 65535:
        parser.error("Vérifiez le nom de la base et le port HTTP.")
    try:
        routes = lire_routes()
        totaux = compter_lignes(args.base, routes)
    except (OSError, ValueError, subprocess.CalledProcessError) as erreur:
        print(f"Lecture des références impossible. Vérifiez psql, la base et le CSV. {erreur}", file=sys.stderr)
        return 1

    succes = 0
    for objet, route in routes.items():
        try:
            verifier_page(args.port, route, totaux[objet])
        except ConnectionRefusedError:
            print(f"Backend inaccessible sur 127.0.0.1 au port {args.port}.", file=sys.stderr)
            return 1
        except (OSError, http.client.HTTPException, ValueError, TypeError, KeyError) as erreur:
            print(f"ÉCHEC {route} — {erreur}", file=sys.stderr)
        else:
            succes += 1
            print(f"OK {route} — {totaux[objet]} lignes")
    print(f"{succes}/{len(routes)} listes conformes")
    return 0 if succes == len(routes) else 1


if __name__ == "__main__":
    sys.exit(main())

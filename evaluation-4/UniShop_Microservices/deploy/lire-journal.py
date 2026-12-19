#!/usr/bin/env python
"""Extrait et met en forme les lignes de saga du journal du service commande.

Utilisation :
    docker compose logs --no-color --no-log-prefix commande-service | py -X utf8 deploy/lire-journal.py
    docker compose logs --no-color --no-log-prefix commande-service | py -X utf8 deploy/lire-journal.py 18

Le script conserve uniquement les lignes émises par CommandeService, ProduitClient
et StockClient, puis affiche l'heure, le niveau, la classe et le message.
Le nombre optionnel en argument limite l'affichage aux N dernières lignes.
"""
import re
import sys

LIGNE = re.compile(
    r"^\S+T(\d{2}:\d{2}:\d{2})\S*\s+(\w+)\s+\d+\s+---\s+\[[^\]]+\]\s+\[[^\]]+\]\s+(\S+)\s+:?\s+(.*)$"
)


def nom_court(classe):
    for suffixe in ("CommandeService", "ProduitClient", "StockClient"):
        if classe.endswith("." + suffixe):
            return suffixe
    return None


def main():
    limite = None
    if len(sys.argv) > 1:
        try:
            limite = int(sys.argv[1])
        except ValueError:
            limite = None
    lignes = []
    for brute in sys.stdin:
        ligne = brute.rstrip("\r\n")
        correspondance = LIGNE.match(ligne)
        if not correspondance:
            continue
        heure, niveau, classe, message = correspondance.groups()
        nom = nom_court(classe)
        if nom is None:
            continue
        lignes.append(f"{heure}  {niveau:<5} {nom:<16} {message}")
    if limite is not None and limite > 0:
        lignes = lignes[-limite:]
    for ligne in lignes:
        print(ligne)


if __name__ == "__main__":
    main()

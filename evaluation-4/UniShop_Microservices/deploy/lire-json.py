#!/usr/bin/env python
"""Affiche un JSON lu sur l'entrée standard, indenté et en UTF-8.

Outil de démonstration utilisé dans les captures de terminal :
    curl -s http://localhost:8088/api/produits | py -X utf8 deploy/lire-json.py
"""
import json
import sys


def main():
    brut = sys.stdin.buffer.read().decode("utf-8", errors="replace").strip()
    if not brut:
        print("(réponse vide)")
        return
    try:
        valeur = json.loads(brut)
    except json.JSONDecodeError:
        print(brut)
        return
    print(json.dumps(valeur, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()

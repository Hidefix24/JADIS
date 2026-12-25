"""Génère la bibliothèque d'histoires du jour depuis Wikipédia (« ce jour-là »).

Usage :
    python tools/generer_contenu.py 12   # un seul mois (1-12)
    python tools/generer_contenu.py      # les 12 mois

Le résultat brut est écrit dans tools/catalogue-brut.json.
Lancer ensuite python tools/reviser.py pour publier les textes.
"""

import calendar
import json
import re
import sys
import time
import urllib.error
import urllib.request
from datetime import date
from pathlib import Path

API = "https://api.wikimedia.org/feed/v1/wikipedia/fr/onthisday"
UA = "MemoPerso/0.1 (application personnelle hors ligne; contenu de Wikipédia FR)"
SORTIE = Path(__file__).resolve().parent.parent / "app" / "src" / "main" / "assets" / "anecdotes.json"
IMAGES = SORTIE.parent / "images"
BRUT = Path(__file__).with_name("catalogue-brut.json")
MAX_PAR_JOUR = 20
ATTENTES = (0, 10, 30, 90)  # secondes avant chaque nouvelle tentative

# Domaines inspirés des catégories de MEMO, avec nos propres mots-clés.
DOMAINES = [
    ("Guerres & Conflits", ("guerre", "bataille", "militaire", "armée", "siège", "attentat", "combat", "bombardement", "invasion")),
    ("Politique & Société", ("politique", "président", "roi", "reine", "empereur", "gouvernement", "assemblée", "loi ", "révolution", "indépendance", "empire", "ministre", "traité", "sultan", "chancelier")),
    ("Science & Nature", ("science", "physicien", "chimiste", "astronome", "biologiste", "météorite", "séisme", "éruption", "espèce", "médecin", "mathématicien", "télescope", "atome", "électron", "vaccin", "botaniste")),
    ("Inventions & Tech", ("invente", "brevet", "ingénieur", "machine", "avion", "automobile", "ordinateur", "internet", "radio", "télévision", "téléphone", "premier vol", "lancement", "satellite", "locomotive")),
    ("Culture & Arts", ("film", "chanson", "album", "musique", "peintre", "écrivain", "poète", "théâtre", "roman", "opéra", "cinéma", "acteur", "actrice", "artiste", "bande dessinée", "sculpteur", "compositeur")),
    ("Sport", ("sport", "football", "olympique", "champion", "match", "tournoi", "course", "jeux olympiques", "tennis", "cyclisme", "boxe", "rugby")),
    ("Exploits & Records", ("record", "exploit", "expédition", "traversée", "premier homme", "première femme", "sommet", "pôle", "tour du monde", "naufrage", "ascension")),
    ("Médias & Pop", ("télévision", "radio", "presse", "journal", "émission", "série", "jeu vidéo", "publicité", "magazine")),
]


def recuperer(url):
    for attente in ATTENTES:
        if attente:
            time.sleep(attente)
        req = urllib.request.Request(url, headers={"User-Agent": UA})
        try:
            with urllib.request.urlopen(req, timeout=30) as r:
                return json.load(r)
        except urllib.error.HTTPError as e:
            if e.code not in (429, 503):
                raise
            print(f"  … {e.code}, nouvelle tentative", file=sys.stderr)
    raise RuntimeError(f"refus répété de l'API : {url}")


def apercu(texte, maxi=280):
    texte = (texte or "").strip()
    if len(texte) <= maxi:
        return texte
    coupe = texte[:maxi]
    point = max(coupe.rfind(". "), coupe.rfind("! "), coupe.rfind("? "))
    return coupe[: point + 1] if point > 80 else coupe.rstrip() + "…"


def raccourcir(texte, limite=1200):
    texte = (texte or "").strip()
    if len(texte) <= limite:
        return texte
    coupe = texte[:limite]
    point = coupe.rfind(". ")
    return (coupe[: point + 1] if point > 200 else coupe).strip()


def nettoyer(texte, annee):
    texte = (texte or "").strip()
    if annee is not None:
        texte = re.sub(rf"^{annee}\s*[–-]\s*", "", texte)
    if texte:
        texte = texte[0].upper() + texte[1:]
    return texte


def domaine(titre, description):
    texte = f"{titre} {description or ''}".lower()
    for nom, mots in DOMAINES:
        if any(m in texte for m in mots):
            return nom
    return "Histoire"


def telecharger_image(url, nom):
    if not url:
        return None
    chemin = IMAGES / f"{nom}.jpg"
    if chemin.exists():
        return chemin.name
    IMAGES.mkdir(parents=True, exist_ok=True)
    try:
        req = urllib.request.Request(url, headers={"User-Agent": UA})
        with urllib.request.urlopen(req, timeout=30) as r:
            chemin.write_bytes(r.read())
        time.sleep(0.2)
        return chemin.name
    except Exception as e:
        print(f"  ! image {nom}: {e}", file=sys.stderr)
        return None


def choisir_page(entree):
    pages = entree.get("pages") or [{}]
    mots = set(re.findall(r"\w{4,}", entree["text"].lower()))
    def pertinence(page):
        titre = page.get("title", "").replace("_", " ").lower()
        description = (page.get("description") or "").lower()
        lieu = re.search(r"\b(pays|ville|commune|capitale|province|île)\b", description)
        return (bool(page.get("extract")), not lieu, str(entree["year"]) in titre,
                len(mots.intersection(re.findall(r"\w{4,}", titre))))
    return max(pages, key=pertinence)


def jour(mois, j, anciennes):
    anecdotes = []
    par_titre = {(a["year"], a["title"]): a for a in anciennes}
    vus = set()
    for genre in ("selected", "events"):
        try:
            donnees = recuperer(f"{API}/{genre}/{mois:02d}/{j:02d}")
        except Exception as e:
            print(f"  ! {mois:02d}-{j:02d} {genre}: {e}", file=sys.stderr)
            continue
        for entree in donnees.get(genre, []):
            annee = entree.get("year")
            texte = nettoyer(entree.get("text"), annee)
            if not texte or annee is None or annee > date.today().year:
                continue
            cle = (annee, texte[:50].lower())
            if cle in vus:
                continue
            vus.add(cle)
            page = choisir_page(entree)
            titre_page = page.get("title")
            description = page.get("description")
            extrait = raccourcir(page.get("extract"))
            url = ((page.get("content_urls") or {}).get("desktop") or {}).get("page")
            miniature = (page.get("thumbnail") or {}).get("source")
            ancienne = par_titre.get((annee, texte))
            if anciennes and not ancienne:
                continue
            identifiant = ancienne["id"] if ancienne else f"{mois:02d}-{j:02d}-{len(anecdotes) + 1:02d}"
            if ancienne and (not extrait or ancienne["page"] == titre_page):
                continue
            texte_court = apercu(extrait) if extrait else texte
            suite = extrait if extrait and len(extrait) > len(texte_court) else None
            anecdotes.append(
                {
                    "id": identifiant,
                    "dateKey": f"{mois:02d}-{j:02d}",
                    "year": annee,
                    "title": texte,
                    "text": texte_court,
                    "suite": suite,
                    "domain": domaine(texte, description),
                    "image": telecharger_image(miniature, identifiant + ("-bis" if ancienne else "")),
                    "page": titre_page,
                    "url": url,
                }
            )
            if len(anecdotes) >= MAX_PAR_JOUR:
                break
        if len(anecdotes) >= MAX_PAR_JOUR:
            break
        time.sleep(1)
    mises_a_jour = {a["id"]: a for a in anecdotes}
    return [mises_a_jour.get(a["id"], a) for a in anciennes] if anciennes else anecdotes


def main():
    mois_demande = int(sys.argv[1]) if len(sys.argv) > 1 else None
    mois_liste = [mois_demande] if mois_demande else list(range(1, 13))
    # on repart de l'existant et on remplace jour par jour ; un jour vide garde l'ancienne version
    jours = {}
    if BRUT.exists():
        contenu = json.loads(BRUT.read_text(encoding="utf-8"))
        for a in contenu.get("anecdotes", []):
            jours.setdefault(a["dateKey"], []).append(a)

    def ecrire():
        toutes = [a for k in sorted(jours) for a in jours[k]]
        SORTIE.parent.mkdir(parents=True, exist_ok=True)
        tmp = BRUT.with_suffix(".tmp")
        tmp.write_text(
            json.dumps(
                {
                    "version": 2,
                    "source": "Wikipédia FR - « ce jour-là » (api.wikimedia.org)",
                    "genere": date.today().isoformat(),
                    "anecdotes": toutes,
                },
                ensure_ascii=False,
                indent=1,
            ),
            encoding="utf-8",
        )
        tmp.replace(BRUT)

    for mois in mois_liste:
        nb_jours = calendar.monthrange(2024, mois)[1]  # année bissextile pour couvrir le 29/02
        for j in range(1, nb_jours + 1):
            date_key = f"{mois:02d}-{j:02d}"
            nouvelles = jour(mois, j, jours.get(date_key, []))
            if len(nouvelles) == MAX_PAR_JOUR:
                jours[date_key] = nouvelles
            print(f"{date_key}: {len(jours.get(date_key, []))}", flush=True)
            ecrire()
    print(f"{sum(len(v) for v in jours.values())} anecdotes -> {BRUT}")


if __name__ == "__main__":
    main()

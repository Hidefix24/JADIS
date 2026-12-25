"""Révision hors ligne. python tools/reviser.py [catalogue brut]"""
import csv
import json
import re
import sys
from collections import Counter, defaultdict
from datetime import date, timedelta
from pathlib import Path

from generer_contenu import BRUT, SORTIE, domaine

OUTILS = Path(__file__).parent
BILAN = OUTILS.parent / "REVISION.csv"
LIEU = re.compile(r"^(?:.{0,110}?\b(?:est|sont|était|furent|désigne) (?:un |une |des |la |le |l.))?(?:pays |[ÉE]tat (?:souverain|insulaire|situé|fédéral)|ville |capitale |commune |île |région |province |continent |département |archipel )", re.I)
INDEX = re.compile(r"^(?:Liste |Chronologie |Portail|Histoire du vol spatial|\d{4} (?:en|dans)|[A-Z].* par année)", re.I)


def propre(s):
    s = re.sub(r" *\((?:photo|image|illustration|portrait|carte|photo ci-contre)\)", "", s or "", flags=re.I)
    return " ".join(s.split()).replace(" .", ".").replace(" ,", ",").replace(",.", ".").lstrip(": ")


def decouper(s):
    # Ne jamais reprendre le début dans la partie dépliée.
    fin = re.search(r"(?<=[.!?]) (?=[A-ZÀ-Ü«])", s[95:])
    if fin and len(s) - fin.end() - 95 > 40:
        return s[:95+fin.start()], s[95+fin.end():]
    return s, None


def index_articles(fiches):
    index = defaultdict(dict)
    for f in fiches:
        page = (f["page"] or "").replace("_", " ")
        if not page or INDEX.search(page) or LIEU.search(f["suite"] or f["text"]):
            continue
        if " (" in page:
            continue
        nom = page
        if len(nom) < 7 or len(nom.split()) < 2:
            continue
        mot = max(nom.lower().split(), key=len)
        index[mot][page] = f.copy()
    return index


def article_lie(index, titre, an):
    candidats = []
    for mot in re.findall(r"[\w-]+", titre.lower()):
        for nom, f in index.get(mot, {}).items():
            if not re.search(r"\b"+re.escape(nom)+r"\b", titre, re.I) or (re.search(r"\d{4}", nom) and str(an) not in nom):
                continue
            if re.match(r"^(Élections?|Référendum|Attentats?|Bataille|Séisme|Incendie)", nom) and an != f["year"]:
                continue
            candidats.append((len(nom), f))
    return max(candidats, key=lambda x:x[0])[1] if candidats else None


def reviser(d):
    fiches = d["anecdotes"]
    corrections = json.loads((OUTILS / "fiches.json").read_text("utf8"))
    corrections.update(json.loads((OUTILS / "decembre.json").read_text("utf8")))
    corrections.update(json.loads((OUTILS / "seize.json").read_text("utf8")))
    regles = [(re.compile(m, re.I), t) for fichier in sorted(OUTILS.glob("contexte_*.json"))
              for m, t in json.loads(fichier.read_text("utf8"))]
    freq = Counter(f["page"] for f in fiches)
    index = index_articles(fiches)
    bilan = []
    deja_lus = defaultdict(set)
    for f in fiches:
        titre = f["title"] = propre(f["title"])
        page = (f["page"] or "").replace("_", " ")
        extrait = propre(f["suite"] or f["text"])
        if f["id"] in corrections:
            an, titre, intro, suite, url = corrections[f["id"]]
            if an != f["year"]:
                f["id"] += "-v3"
            if an != f["year"] or f["id"] == "12-15-01":
                f.update(image=None, domain=domaine(titre, intro))
            if f["id"] == "12-15-01":
                # Illustration de la tour conservée après suppression du doublon.
                f["image"] = "12-15-18.jpg"
            f.update(year=an, title=titre, text=intro, suite=suite, page=None, url=url)
            statut = "Réécriture"
        else:
            annuaire = INDEX.search(page) or LIEU.search(extrait)
            repete = freq[f["page"]] > 1
            contextes = [t for m,t in regles if m.search(titre)]
            contexte = next((t for t in contextes if t not in deja_lus[f["dateKey"]]), None)
            if not page or annuaire or repete or extrait == titre:
                article = article_lie(index, titre, f["year"])
                if article and article["page"] != f["page"] and not contexte:
                    extrait = propre(article["suite"] or article["text"])
                    f.update(page=article["page"], url=article["url"], image=article["image"])
                    statut = "Article lié"
                elif contextes:
                    extrait, statut = contexte or contextes[0], "Repère thématique"
                    deja_lus[f["dateKey"]].add(extrait)
                elif annuaire or not page or extrait == titre or freq[f["page"]] > 6:
                    extrait, statut = "", "À documenter"
                else:
                    statut = "Contexte partagé"
            else:
                statut = "Extrait"
            if statut in ("À documenter", "Repère thématique"):
                f.update(page=None, url=None)
            if statut == "Repère thématique":
                f["text"], f["suite"] = "Repère · " + extrait, None
            else:
                f["text"], f["suite"] = decouper(extrait)
        bilan.append((f["id"], statut, f["year"], f["title"], f["text"], f["suite"]))
    fiches.sort(key=lambda f: (f["dateKey"], not f["text"]))
    return bilan


def verifier(fiches):
    jours = {(date(2024, 1, 1) + timedelta(days=i)).strftime("%m-%d"):20 for i in range(366)}
    assert Counter(f["dateKey"] for f in fiches) == jours
    assert len(set(f["id"] for f in fiches)) == len(fiches)
    assert {f["dateKey"] for f in fiches if f["text"]} == set(jours)
    for f in fiches:
        assert f["title"] and f["year"] <= date.today().year, f["id"]
        assert not f["suite"] or (f["text"] and not f["suite"].startswith(f["text"])), f["id"]
        assert f["text"] != f["title"], f["id"]
        assert not f["image"] or (SORTIE.parent / "images" / f["image"]).is_file(), f["id"]


if __name__ == "__main__":
    source = Path(sys.argv[1]) if len(sys.argv)>1 else BRUT
    d = json.loads(source.read_text("utf8"))
    if d["version"] != 2:
        sys.exit("Utiliser le catalogue brut version 2 comme entrée.")
    bilan = reviser(d)
    verifier(d["anecdotes"])
    d.update(version=3, source="Wikipédia FR, compléments éditoriaux et sources indiquées dans les fiches")
    with BILAN.open("w", encoding="utf-8-sig", newline="") as out:
        w = csv.writer(out, delimiter=";")
        w.writerow(["Fiche", "Traitement", "Année", "Événement", "Texte", "Suite"])
        w.writerows(bilan)
    print(Counter(r[1] for r in bilan))
    tmp = SORTIE.with_suffix(".tmp")
    tmp.write_text(json.dumps(d, ensure_ascii=False, indent=1), encoding="utf8")
    tmp.replace(SORTIE)


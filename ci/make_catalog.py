#!/usr/bin/env python3
"""Builds the Islamic library catalogue from the OpenITI corpus metadata (open data, mostly CC BY-NC-SA).
Usage: make_catalog.py <OpenITI_metadata.tsv> <out.json>"""
import csv, json, re, sys

rows = list(csv.reader(open(sys.argv[1], encoding="utf-8"), delimiter="\t"))
H = rows[0]
ix = {k: H.index(k) for k in ("version_uri", "date", "author_ar", "title_ar", "id", "status", "char_length", "local_path", "tags", "language")}

RULES = [  # (category, markers) — first match wins
    ("tafsir", ["_TAFSIR", "التفاسير", "كتب التفاسير", "تفسير"]),
    ("quran", ["_QURAN", "علوم القرآن", "GAL@quran"]),
    ("sharh", ["_SHARH", "شروح الحديث"]),
    ("hadith", ["_HADITH", "GAL@hadith", "كتب الحديث", "الأجزاء الحديثية", "متون الحديث", "علوم الحديث", "مصطح"]),
    ("aqeeda", ["_CAQAID", "العقيدة", "العقائد", "_MILAL", "عقدية", "GAL@dogmatics"]),
    ("fiqh", ["_FIQH", "_USUL", "فقه", "الفقه", "GAL@fiqh", "أصول الفقه"]),
    ("sira", ["_SIRA", "السيرة", "سيرة", "_SHAMAIL"]),
    ("tarikh", ["_TARIKH", "_TABAQAT", "GAL@history", "التراجم والطبقات", "التاريخ", "كتب التاريخ", "الطبقات والتراجم", "تواريخ"]),
    ("lugha", ["_NAHW", "_SARF", "النحو", "_MACAJIM", "GAL@philology", "المعاجم", "الغريب"]),
    ("adab", ["_ADAB", "_SHICR", "الأدب", "_BALAGHA", "دواوين", "GAL@poetry", "GAL@prose"]),
    ("dawa", ["_AKHLAQ", "_SULUK", "_RAQAIQ", "_ADHKAR", "الرقاق", "الأخلاق", "الدعوة", "الرقائق", "التزكية"]),
    ("fatawa", ["_MASAIL", "_BUHUTH", "فتاوى", "بحوث", "مسائل"]),
]

def cat_of(tags):
    for c, marks in RULES:
        if any(m in tags for m in marks):
            return c
    return "other"

def clean_title(t):
    parts = [p.strip() for p in t.split(" :: ") if p.strip()]
    t = parts[0] if parts else ""
    if " = " in t:
        t = t.split(" = ")[-1].strip()
    return t[:110]

def clean_author(a):
    parts = [p.strip() for p in a.split(" :: ") if p.strip()]
    if not parts:
        return ""
    short = [p for p in parts if len(p) <= 45]
    a = min(short, key=len) if short else parts[0]
    a = re.sub(r"\s*\(المتوفى.*?\)", "", a)
    return a.split("،")[0].strip()[:60]

best = {}
for r in rows[1:]:
    if len(r) <= ix["tags"] or r[ix["language"]] != "ara":
        continue
    uri = r[ix["version_uri"]]
    book = uri.rsplit(".", 1)[0]
    shamela = "Shamela" in uri
    score = (2 if shamela else 0) + (1 if r[ix["status"]] == "pri" else 0)
    cur = best.get(book)
    if cur is None or score > cur[0]:
        best[book] = (score, r)

out = []
for book, (score, r) in best.items():
    tags = r[ix["tags"]]
    sub = ""
    for t in tags.split(" :: "):
        if t.startswith(("Shamela@", "JK@", "ShamAY@", "Sham@")):
            sub = t.split("@", 1)[1]
            break
    try:
        d = int(r[ix["date"]])
    except ValueError:
        d = 0
    try:
        z = int(r[ix["char_length"]])
    except ValueError:
        z = 0
    if z < 3000 or z > 12_000_000 or r[ix["version_uri"]].startswith("MS"):
        continue
    title = clean_title(r[ix["title_ar"]])
    if not title:
        continue
    sid = r[ix["id"]]
    out.append({"i": r[ix["version_uri"]], "t": title, "a": clean_author(r[ix["author_ar"]]), "d": d,
                "c": cat_of(tags), "s": sub[:60], "z": z, "p": r[ix["local_path"]],
                "w": int(sid[7:]) if sid.startswith("Shamela") and sid[7:].isdigit() else 0})
out.sort(key=lambda b: (b["d"], b["t"]))
json.dump(out, open(sys.argv[2], "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
import collections
print(len(out), collections.Counter(b["c"] for b in out))

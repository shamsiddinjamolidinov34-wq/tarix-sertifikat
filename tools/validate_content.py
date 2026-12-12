#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Tarix ilovasi kontent validatori.

  python3 -I tools/validate_content.py                 barcha mavzular + umumiy hisobot
  python3 -I tools/validate_content.py --file PATH     bitta mavzu fayli
  python3 -I tools/validate_content.py --write-index   xato bo'lmasa content/index.json yozadi
"""
import json
import os
import re
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
CONTENT = os.path.normpath(os.path.join(HERE, "..", "app", "src", "main", "assets", "content"))
TOPICS = os.path.join(CONTENT, "topics")
PERIODS = ("ancient", "medieval", "modern", "newest")
PARTS = ("U", "W", "R")
BAD = set("‘’ʻʼ“”`´′")
CYR = re.compile("[Ѐ-ӿ]")
ID_RE = re.compile(r"^[uwr]\d{1,2}-\d{2}$")
QID_RE = re.compile(r"^([uwr]\d{1,2}-\d{2})-(\d{2})$")


def squash(s):
    return re.sub(r"\s+", " ", s.strip().lower())


def is_int(x):
    return isinstance(x, int) and not isinstance(x, bool)


def check_topic(path):
    errs, warns = [], []
    E, W = errs.append, warns.append
    try:
        with open(path, encoding="utf-8") as f:
            d = json.load(f)
    except Exception as ex:
        return ["JSON o'qilmadi: %s" % ex], [], None
    if not isinstance(d, dict):
        return ["Ildiz obyekt emas"], [], None
    tid = os.path.splitext(os.path.basename(path))[0]

    def T(where, s, lo=1, hi=400):
        if not isinstance(s, str):
            E("%s: matn emas" % where)
            return False
        if s != s.strip():
            E("%s: boshida/oxirida bo'sh joy" % where)
        if not (lo <= len(s) <= hi):
            E("%s: uzunligi %d (kerak %d-%d)" % (where, len(s), lo, hi))
        if any(c in BAD for c in s):
            E("%s: taqiqlangan tirnoq/apostrof (faqat ASCII ' va «» ishlating): %s" % (where, s[:40]))
        if CYR.search(s):
            E("%s: kirill harflari bor" % where)
        if "  " in s:
            E("%s: ketma-ket ikki bo'sh joy" % where)
        return True

    if d.get("id") != tid or not ID_RE.match(tid):
        E("id fayl nomiga teng va u10-01 ko'rinishida bo'lishi kerak")
    T("title", d.get("title"), 5, 110)
    book = d.get("book")
    if not isinstance(book, str) or book != tid.split("-")[0]:
        E("book id prefiksiga (masalan u10) teng bo'lishi kerak")
    elif d.get("part") != book[0].upper():
        E("part kitob kodiga mos bo'lishi kerak (u->U, w->W, r->R)")
    T("src", d.get("src"), 10, 400)
    if d.get("part") not in PARTS:
        E("part U, W yoki R bo'lishi kerak")
    if d.get("period") not in PERIODS:
        E("period ancient/medieval/modern/newest bo'lishi kerak")
    if not is_int(d.get("order")):
        E("order butun son bo'lishi kerak")

    words = 0
    ls = d.get("lesson")
    if not isinstance(ls, list) or not (3 <= len(ls) <= 9):
        E("lesson: 3-9 ta bo'lim kerak")
    else:
        for i, sec in enumerate(ls):
            if not isinstance(sec, dict):
                E("lesson[%d] obyekt emas" % i)
                continue
            T("lesson[%d].h" % i, sec.get("h"), 3, 90)
            ps = sec.get("p")
            if not isinstance(ps, list) or not (1 <= len(ps) <= 6):
                E("lesson[%d].p: 1-6 paragraf kerak" % i)
                continue
            for j, p in enumerate(ps):
                if T("lesson[%d].p[%d]" % (i, j), p, 30, 700):
                    n = len(p.split())
                    words += n
                    if n > 95:
                        W("lesson[%d].p[%d]: paragraf uzun (%d so'z)" % (i, j, n))
        if words < 200:
            W("dars matni qisqa: %d so'z (tavsiya 300+)" % words)

    def listof(key, lo, hi, fn):
        arr = d.get(key)
        if not isinstance(arr, list) or not (lo <= len(arr) <= hi):
            E("%s: %d-%d ta element kerak" % (key, lo, hi))
            return 0
        for i, it in enumerate(arr):
            if not isinstance(it, dict):
                E("%s[%d] obyekt emas" % (key, i))
                continue
            fn(i, it)
        return len(arr)

    def f_date(i, it):
        y = it.get("y")
        if not is_int(y) or not (-5000 <= y <= 2100):
            E("dates[%d].y butun son (-5000..2100) bo'lishi kerak" % i)
        T("dates[%d].t" % i, it.get("t"), 6, 200)
        if "l" in it:
            T("dates[%d].l" % i, it["l"], 2, 40)

    def f_nd(key):
        def fn(i, it):
            T("%s[%d].n" % (key, i), it.get("n"), 2, 70)
            T("%s[%d].d" % (key, i), it.get("d"), 10, 260)
        return fn

    nd = listof("dates", 5, 16, f_date)
    npe = listof("people", 2, 12, f_nd("people"))
    nte = listof("terms", 4, 14, f_nd("terms"))

    qs = d.get("q")
    ns = nm = no = nopg = 0
    seen_ids, seen_stems = set(), set()
    pos = [0, 0, 0, 0]
    longest = 0
    cats = {"S": 0, "I": 0, "M": 0}
    diffs = {1: 0, 2: 0, 3: 0}
    if not isinstance(qs, list) or not qs:
        E("q: bo'sh yoki ro'yxat emas")
        qs = []
    for i, q in enumerate(qs):
        if not isinstance(q, dict):
            E("q[%d] obyekt emas" % i)
            continue
        qid = q.get("id")
        w = "q[%d](%s)" % (i, qid)
        m = QID_RE.match(qid) if isinstance(qid, str) else None
        if not m or m.group(1) != tid:
            E("%s: id '%s-NN' ko'rinishida bo'lishi kerak" % (w, tid))
        elif qid in seen_ids:
            E("%s: takroriy id" % w)
        seen_ids.add(qid)
        t, c, df = q.get("t"), q.get("c"), q.get("d")
        if c not in cats:
            E("%s: c S/I/M bo'lishi kerak" % w)
        if df not in diffs:
            E("%s: d 1/2/3 bo'lishi kerak" % w)
        T(w + ".q", q.get("q"), 8, 340)
        T(w + ".e", q.get("e"), 8, 340)
        pg = q.get("pg")
        if pg is None:
            nopg += 1
        elif not is_int(pg) or not (1 <= pg <= 700):
            E("%s: pg butun son (1..700) bo'lishi kerak" % w)
        if isinstance(q.get("q"), str):
            st = squash(q["q"])
            if st in seen_stems:
                E("%s: takroriy savol matni" % w)
            seen_stems.add(st)
        if t == "s":
            ns += 1
            o, a = q.get("o"), q.get("a")
            if not (isinstance(o, list) and len(o) == 4):
                E("%s: aynan 4 ta variant kerak" % w)
                continue
            ok = True
            for k, s in enumerate(o):
                if not T("%s.o[%d]" % (w, k), s, 1, 170):
                    ok = False
            if not ok:
                continue
            if len({squash(s) for s in o}) != 4:
                E("%s: variantlar takrorlanmoqda" % w)
            if not (is_int(a) and 0 <= a <= 3):
                E("%s: a 0..3 bo'lishi kerak" % w)
                continue
            pos[a] += 1
            if len(o[a]) > max(len(x) for k2, x in enumerate(o) if k2 != a):
                longest += 1
            if c in cats:
                cats[c] += 1
            if df in diffs:
                diffs[df] += 1
        elif t == "m":
            nm += 1
            l, r, a = q.get("l"), q.get("r"), q.get("a")
            if not (isinstance(l, list) and 3 <= len(l) <= 5):
                E("%s: l 3-5 ta bo'lishi kerak" % w)
                continue
            if not (isinstance(r, list) and len(l) + 1 <= len(r) <= 7):
                E("%s: r soni l dan kamida 1 ta ko'p, ko'pi bilan 7 ta bo'lishi kerak" % w)
                continue
            for k, s in enumerate(l):
                T("%s.l[%d]" % (w, k), s, 2, 140)
            for k, s in enumerate(r):
                T("%s.r[%d]" % (w, k), s, 1, 100)
            if len({squash(x) for x in r if isinstance(x, str)}) != len(r):
                E("%s: r da takror bor" % w)
            if not (isinstance(a, list) and len(a) == len(l) and all(is_int(x) and 0 <= x < len(r) for x in a)
                    and len(set(a)) == len(a)):
                E("%s: a har bir l uchun r dagi noyob indeks bo'lishi kerak" % w)
        elif t == "o":
            no += 1
            p = q.get("p")
            if not (isinstance(p, list) and 1 <= len(p) <= 3):
                E("%s: p 1-3 qism bo'lishi kerak" % w)
                continue
            if len(p) != 2:
                W("%s: odatda 2 qism (a, b) bo'ladi" % w)
            for k, part in enumerate(p):
                if not isinstance(part, dict):
                    E("%s.p[%d] obyekt emas" % (w, k))
                    continue
                T("%s.p[%d].q" % (w, k), part.get("q"), 6, 260)
                ks = part.get("k")
                if not (isinstance(ks, list) and 1 <= len(ks) <= 8):
                    E("%s.p[%d].k: 1-8 ta javob kerak" % (w, k))
                    continue
                for kk, s in enumerate(ks):
                    T("%s.p[%d].k[%d]" % (w, k, kk), s, 1, 70)
        else:
            E("%s: t s/m/o bo'lishi kerak" % w)

    if ns < 10:
        E("bitta javobli savollar juda kam: %d (kamida 10, tavsiya 12-14)" % ns)
    elif ns < 12:
        W("bitta javobli savollar: %d (tavsiya 12-14)" % ns)
    if nm < 1:
        W("moslashtirish topshiriqlari yo'q (tavsiya 1-2)")
    if no < 2:
        W("ochiq topshiriqlar: %d (tavsiya 2-3)" % no)
    if qs and nopg > len(qs) * 0.3:
        W("savollarning %d tasida pg (bet raqami) yo'q" % nopg)
    if ns >= 8:
        mx = max(pos)
        if mx / float(ns) > 0.5:
            E("to'g'ri javob joylashuvi nomutanosib %s (A,B,C,D)" % pos)
        elif mx / float(ns) > 0.4:
            W("to'g'ri javob joylashuvi biroz nomutanosib %s" % pos)
        if longest / float(ns) > 0.5:
            W("to'g'ri javob ko'pincha eng uzun variant (%d/%d) - variantlar uzunligini tenglang" % (longest, ns))
        if cats["I"] < 3:
            W("ijtimoiy-iqtisodiy (I) savollar kam: %d" % cats["I"])
        if cats["M"] < 3:
            W("madaniy (M) savollar kam: %d" % cats["M"])

    stats = {"id": tid, "book": d.get("book"), "title": d.get("title"), "part": d.get("part"), "period": d.get("period"),
             "order": d.get("order"), "s": ns, "m": nm, "o": no, "cats": cats, "diffs": diffs,
             "words": words, "dates": nd, "people": npe, "terms": nte}
    return errs, warns, stats


def report(name, errs, warns, st):
    print("== %s" % name)
    for e in errs:
        print("  XATO:", e)
    for w in warns:
        print("  ogohlantirish:", w)
    if st:
        print("  bitta=%d moslash=%d ochiq=%d | S/I/M=%s | qiyinlik=%s | so'z=%d | sana=%s odam=%s atama=%s" % (
            st["s"], st["m"], st["o"], st["cats"], st["diffs"], st["words"], st["dates"], st["people"], st["terms"]))
    if not errs:
        print("  OK")


def main(argv):
    if "--file" in argv:
        p = argv[argv.index("--file") + 1]
        e, w, st = check_topic(p)
        report(p, e, w, st)
        return 1 if e else 0
    if not os.path.isdir(TOPICS):
        print("topics papkasi topilmadi:", TOPICS)
        return 1
    files = sorted(f for f in os.listdir(TOPICS) if f.endswith(".json"))
    total_err = 0
    all_stats = []
    for f in files:
        e, w, st = check_topic(os.path.join(TOPICS, f))
        report(f, e, w, st)
        total_err += len(e)
        if st and not e:
            all_stats.append(st)
    seen = {}
    for st in all_stats:
        key = (st["book"], st["order"])
        if key in seen:
            print("XATO: order takrorlanmoqda %s: %s va %s" % (key, seen[key], st["id"]))
            total_err += 1
        seen[key] = st["id"]
    tot = {"S": 0, "I": 0, "M": 0}
    ts = tm = to = 0
    for st in all_stats:
        ts += st["s"]
        tm += st["m"]
        to += st["o"]
        for k in tot:
            tot[k] += st["cats"][k]
    print("\nJAMI: %d mavzu | bitta javobli=%d (S/I/M=%s) | moslashtirish=%d | ochiq=%d" % (
        len(all_stats), ts, tot, tm, to))
    if len(all_stats) and (tot["S"] < 60 or tot["I"] < 20 or tot["M"] < 20 or tm < 8 or to < 15):
        print("ogohlantirish: bank imtihon (20 S + 6 I + 6 M, 3 moslash., 10 ochiq) uchun yetarli xilma-xillik bermasligi mumkin")
    if "--write-index" in argv:
        if total_err:
            print("Xatolar bor: index.json yozilmadi")
            return 1
        all_stats.sort(key=lambda s: (PARTS.index(s["part"]), int(re.sub(r"\D", "", s["book"]) or 0), s["order"]))
        idx = {"v": 1, "topics": [s["id"] for s in all_stats]}
        with open(os.path.join(CONTENT, "index.json"), "w", encoding="utf-8") as fh:
            json.dump(idx, fh, ensure_ascii=False)
        print("index.json yozildi:", idx["topics"])
    return 1 if total_err else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))

"""Validates every topic's question bank in app/src/main/assets/topics/<topic>/."""
import json, sys, collections, pathlib, re

TOPICS = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/topics"
ok = True
index = json.loads((TOPICS / "index.json").read_text())["topics"]
dirs = sorted(p.name for p in TOPICS.iterdir() if p.is_dir())
if sorted(index) != dirs:
    ok = False; print(f"ERROR: topics/index.json {sorted(index)} does not match folders {dirs}")
for tdir in sorted(p for p in TOPICS.iterdir() if p.is_dir()):
    meta = json.loads((tdir / "topic.json").read_text())
    codes = {d["code"]: d for d in meta["domains"]}
    wsum = sum(d["weight"] for d in meta["domains"])
    print(f"== {tdir.name}: {meta['title']} ({meta.get('exam','')}) domain weights sum {wsum}")
    if wsum != 100:
        ok = False; print("  ERROR: domain weights must sum to 100")
    seen = {}
    total = collections.Counter()
    sets = sorted(tdir.glob("set*.json"), key=lambda f: int(re.findall(r"\d+", f.name)[0]))
    if not sets:
        ok = False; print("  ERROR: no set*.json papers")
    nums = [int(re.findall(r"\d+", f.name)[0]) for f in sets]
    if nums != list(range(1, len(nums) + 1)):
        ok = False; print(f"  ERROR: papers must be numbered set1..setN without gaps, found {nums}")
    for f in sets:
        data = json.loads(f.read_text())
        qs = data["questions"]
        dom = collections.Counter(q["d"] for q in qs)
        total.update(dom)
        multi = sum(len(q["a"]) > 1 for q in qs)
        print(f"  {f.name}: {len(qs)} questions, multi-answer {multi}, domains {dict(sorted(dom.items()))}")
        if len(qs) < 50:
            ok = False; print("    ERROR: fewer than 50 questions")
        for i, q in enumerate(qs, 1):
            errs = []
            if q["d"] not in codes: errs.append(f"unknown domain {q['d']}")
            if len(q["o"]) != len(q["e"]): errs.append("options/explanations mismatch")
            if len(q["o"]) < 3: errs.append("too few options")
            if not q["a"] or any(a >= len(q["o"]) or a < 0 for a in q["a"]): errs.append("bad answer index")
            if len(set(q["a"])) != len(q["a"]): errs.append("duplicate answers")
            n = len(q["a"])
            if n > 1 and f"Choose {['','ONE','TWO','THREE'][n]}" not in q["q"]:
                errs.append("multi-answer question missing 'Choose N'")
            if n == 1 and re.search(r"Choose (TWO|THREE)", q["q"]): errs.append("says Choose N but has one answer")
            if len(set(o.strip().lower() for o in q["o"])) != len(q["o"]): errs.append("duplicate options")
            if any(not e.strip() for e in q["e"]): errs.append("empty explanation")
            key = re.sub(r"\W+", " ", q["q"].lower()).strip()
            if key in seen: errs.append(f"duplicate of {seen[key]}")
            seen[key] = f"{f.name}#{i}"
            if errs:
                ok = False; print(f"    Q{i}: {', '.join(errs)}")
    n = sum(total.values())
    if n:
        mix = ", ".join(f"{c} {100*total[c]//n}% (target {codes[c]['weight']}%)" for c in codes)
        print(f"  overall {n} questions: {mix}")
print("OK" if ok else "FAILED")
sys.exit(0 if ok else 1)

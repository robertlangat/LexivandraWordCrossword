#!/usr/bin/env python3
"""Expand a Hunspell (SCOWL-derived) en_US dictionary into a flat, lowercase
word list used by Lexivandra for offline bonus-word validation.

Usage: python3 tools/build_wordlist.py /usr/share/hunspell/en_US.aff \
           /usr/share/hunspell/en_US.dic app/src/main/assets/words/words.txt

Words listed in tools/extra_words.txt are added afterwards. Only words of 3-8 plain ASCII letters are kept. Proper nouns (capitalised
entries), abbreviations and a small blocklist of offensive terms are removed.
"""
import os
import re
import sys

MIN_LEN, MAX_LEN = 3, 8
# Words we never want to celebrate as "bonus words" in a relaxing family game.
BLOCKLIST = {
    "anal", "anus", "arse", "ass", "asses", "bitch", "bitches", "bitchy", "boob", "boobs",
    "butt", "butts", "clit", "cock", "cocks", "coon", "coons", "crap", "cum", "cunt", "cunts",
    "damn", "dick", "dicks", "dildo", "dyke", "dykes", "fag", "fags", "fart", "farts",
    "fuck", "fucks", "fucked", "fucker", "gook", "gooks", "homo", "homos", "jap", "japs",
    "jizz", "kike", "kikes", "nazi", "nazis", "negro", "nigga", "nigger", "orgasm", "orgy",
    "penis", "piss", "pissed", "porn", "porno", "prick", "pricks", "pussy", "rape", "raped",
    "rapes", "rapist", "semen", "sex", "sexy", "shit", "shits", "slut", "sluts", "spic",
    "spics", "tit", "tits", "titty", "turd", "turds", "twat", "vagina", "wank", "whore",
    "whores", "wop", "wops", "hell", "bastard", "bloody", "bugger", "screw", "spunk", "boner",
    "horny", "pubic", "pube", "pubes", "bong", "crack", "heroin", "kill", "kills", "killed",
    "murder", "suicide", "cocaine", "opium", "drunk",
    # abbreviations that slip through the Hunspell affix expansion
    "retd", "recd", "adv", "astr", "masc", "rte", "ert", "sri", "edh", "derv", "ersh", "sher",
    "eds", "hrs", "shr", "mfg", "pkg", "ptas", "tbsp", "yds", "abbr", "acct", "amt", "approx",
    "apr", "aug", "dept", "esp", "etc", "feb", "inc", "jan", "jul", "jun", "mar", "nov", "oct",
    "sept", "tues", "thurs", "wed", "ave", "blvd", "corp", "govt", "ltd", "min", "misc", "mts",
    "orig", "pres", "prof", "pvt", "sgt", "sym", "univ", "vol", "vols", "yrs", "esq", "dist", "gay", "gays", "lesbian", "queer", "retard", "retards", "tranny",
}


def parse_aff(path):
    rules = {}
    with open(path, encoding="utf-8") as f:
        lines = f.read().splitlines()
    i = 0
    while i < len(lines):
        parts = lines[i].split()
        if len(parts) == 4 and parts[0] in ("PFX", "SFX") and parts[2] in ("Y", "N"):
            kind, flag, cross, count = parts[0], parts[1], parts[2] == "Y", int(parts[3])
            entries = []
            for j in range(1, count + 1):
                p = lines[i + j].split()
                strip = "" if p[2] == "0" else p[2]
                add = "" if p[3] == "0" else p[3].split("/")[0]
                cond = p[4] if len(p) > 4 else "."
                pattern = ("^" + cond) if kind == "PFX" else (cond + "$")
                entries.append((strip, add, re.compile(pattern)))
            rules[flag] = (kind, cross, entries)
            i += count + 1
        else:
            i += 1
    return rules


def apply(rule, word):
    kind, _, entries = rule
    out = []
    for strip, add, cond in entries:
        if not cond.search(word):
            continue
        if kind == "SFX":
            if strip and not word.endswith(strip):
                continue
            base = word[: len(word) - len(strip)] if strip else word
            out.append(base + add)
        else:
            if strip and not word.startswith(strip):
                continue
            base = word[len(strip):] if strip else word
            out.append(add + base)
    return out


def main(aff, dic, out_path):
    rules = parse_aff(aff)
    words = set()
    with open(dic, encoding="utf-8") as f:
        next(f)
        for line in f:
            line = line.strip()
            if not line:
                continue
            word, _, flags = line.partition("/")
            if not word or not word[0].islower():
                continue  # skip proper nouns and numerals
            forms = {word}
            sfx = [rules[c] for c in flags if c in rules and rules[c][0] == "SFX"]
            pfx = [rules[c] for c in flags if c in rules and rules[c][0] == "PFX"]
            suffixed = []
            for r in sfx:
                suffixed += [(w, r[1]) for w in apply(r, word)]
            forms.update(w for w, _ in suffixed)
            for p in pfx:
                forms.update(apply(p, word))
                if p[1]:
                    for w, cross in suffixed:
                        if cross:
                            forms.update(apply(p, w))
            for w in forms:
                if re.fullmatch(r"[a-z]*[aeiouy][a-z]*", w) and MIN_LEN <= len(w) <= MAX_LEN and w not in BLOCKLIST:
                    words.add(w)
    extra = os.path.join(os.path.dirname(os.path.abspath(__file__)), "extra_words.txt")
    if os.path.exists(extra):
        with open(extra, encoding="utf-8") as f:
            words.update(l.strip() for l in f if l.strip() and not l.startswith("#"))
    with open(out_path, "w", encoding="utf-8") as f:
        f.write("\n".join(sorted(words)) + "\n")
    print(f"wrote {len(words)} words to {out_path}")


if __name__ == "__main__":
    main(*sys.argv[1:4])

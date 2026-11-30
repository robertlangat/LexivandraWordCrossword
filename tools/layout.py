#!/usr/bin/env python3
"""Authoring helper: lays out a list of answer words as an interlocking
crossword that follows Lexivandra's grid rules (words only touch where they
cross, every run of 2+ letters is an answer, the layout is connected).

Usage: python3 tools/layout.py SPEC_JSON OUT_DIR
The Kotlin PuzzleValidator is the source of truth; this script only proposes
coordinates so authors do not have to place words by hand.
"""
import json
import random
import sys
from collections import Counter

MAX_ROWS, MAX_COLS = 11, 10


def cells_of(word, r, c, d):
    return [((r + i, c) if d == "down" else (r, c + i)) for i in range(len(word))]


def can_place(grid, word, r, c, d):
    dr, dc = (1, 0) if d == "down" else (0, 1)
    before = (r - dr, c - dc)
    after = (r + dr * len(word), c + dc * len(word))
    if before in grid or after in grid:
        return False
    crossings = 0
    for i, (rr, cc) in enumerate(cells_of(word, r, c, d)):
        if (rr, cc) in grid:
            letter, dirs = grid[(rr, cc)]
            if letter != word[i] or d in dirs:
                return False
            crossings += 1
        else:
            # perpendicular neighbours must be empty for non-crossing cells
            n1 = (rr + dc, cc + dr)
            n2 = (rr - dc, cc - dr)
            if n1 in grid or n2 in grid:
                return False
    return crossings > 0 or not grid


def place(grid, word, r, c, d):
    for i, cell in enumerate(cells_of(word, r, c, d)):
        if cell in grid:
            grid[cell][1].add(d)
        else:
            grid[cell] = [word[i], {d}]


def bounds(grid):
    rs = [p[0] for p in grid]
    cs = [p[1] for p in grid]
    return min(rs), max(rs), min(cs), max(cs)


def try_layout(words, rng):
    grid = {}
    placed = []
    order = [words[0]] + sorted(words[1:], key=lambda w: (-len(w), rng.random()))
    first = order[0]
    d0 = "across"
    place(grid, first, 0, 0, d0)
    placed.append((first, 0, 0, d0))
    pending = order[1:]
    stuck = 0
    while pending:
        progress = False
        for w in list(pending):
            options = []
            for (rr, cc), (letter, dirs) in list(grid.items()):
                for i, ch in enumerate(w):
                    if ch != letter:
                        continue
                    for d in ("across", "down"):
                        if d in dirs:
                            continue
                        r0 = rr - i if d == "down" else rr
                        c0 = cc if d == "down" else cc - i
                        if can_place(grid, w, r0, c0, d):
                            test = dict(grid)
                            for cell in cells_of(w, r0, c0, d):
                                test[cell] = None
                            a, b, x, y = bounds(test)
                            h, wd = b - a + 1, y - x + 1
                            if h > MAX_ROWS or wd > MAX_COLS:
                                continue
                            crosses = sum(1 for cell in cells_of(w, r0, c0, d) if cell in grid)
                            score = h * wd - 6 * crosses + abs(h - wd) * 2 + rng.random() * 3
                            options.append((score, r0, c0, d))
            if options:
                options.sort()
                _, r0, c0, d = options[0]
                place(grid, w, r0, c0, d)
                placed.append((w, r0, c0, d))
                pending.remove(w)
                progress = True
        if not progress:
            return None
    a, b, x, y = bounds(grid)
    result = [(w, r - a, c - x, d) for (w, r, c, d) in placed]
    return result, b - a + 1, y - x + 1, grid


def runs_ok(placed, rows, cols):
    grid = {}
    for w, r, c, d in placed:
        for i, cell in enumerate(cells_of(w, r, c, d)):
            grid[cell] = w[i]
    words = {(w, r, c, d) for w, r, c, d in placed}
    for d in ("across", "down"):
        for line in range(rows if d == "across" else cols):
            run, start = "", None
            for k in range((cols if d == "across" else rows) + 1):
                cell = (line, k) if d == "across" else (k, line)
                ch = grid.get(cell)
                if ch:
                    if not run:
                        start = cell
                    run += ch
                else:
                    if len(run) >= 2 and (run, start[0], start[1], d) not in words:
                        return False
                    run = ""
    return True


def best_layout(words, seed, attempts=4000):
    rng = random.Random(seed)
    best = None
    for _ in range(attempts):
        res = try_layout(words, rng)
        if not res:
            continue
        placed, h, w, _ = res
        if not runs_ok(placed, h, w):
            continue
        score = h * w + abs(h - w) * 3
        if best is None or score < best[0]:
            best = (score, placed, h, w)
    return best


def main(spec_path, out_dir):
    spec = json.load(open(spec_path))
    number = 0
    for dest in spec["destinations"]:
        levels = []
        for i, lv in enumerate(dest["levels"]):
            number += 1
            letters = lv["letters"].upper()
            words = [w.upper() for w in lv["words"]]
            for w in words:
                assert not (Counter(w) - Counter(letters)), (w, letters)
            current = list(words)
            best = None
            while best is None and len(current) >= 2:
                best = best_layout(current, seed=number * 7919)
                if best is None:
                    print(f"  level {number}: dropping {current[-1]}")
                    current = current[:-1]
            _, placed, h, w = best
            dropped = [x for x in words if x not in [p[0] for p in placed]]
            if dropped:
                print(f"level {number} ({letters}) dropped {dropped}")
            level = {
                "id": f"{dest['id']}-{i + 1:02d}",
                "number": number,
                "letters": letters,
                "rows": h,
                "cols": w,
                "reward": lv.get("reward", 10 + number // 3 * 2),
                "words": [
                    {"word": wd, "row": r, "col": c, "dir": d}
                    for (wd, r, c, d) in sorted(placed, key=lambda p: (p[1], p[2]))
                ],
            }
            for key in ("note", "fact"):
                if key in lv:
                    level[key] = lv[key]
            levels.append(level)
            print(f"{level['id']}: {letters} {h}x{w} {len(placed)} words")
        with open(f"{out_dir}/{dest['id']}.json", "w") as f:
            json.dump({"destination": dest["id"], "levels": levels}, f, indent=1)
            f.write("\n")


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])

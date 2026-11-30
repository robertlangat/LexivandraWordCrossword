# Adding destinations and levels

All puzzle content lives in `app/src/main/assets/content/` and is loaded at
runtime, so new levels need no code changes.

```
content/
  destinations.json      # ordered list of destinations (the journey order)
  levels/<id>.json       # the levels for one destination
  glossary.json          # word -> short definition for the vocabulary journal
words/
  words.txt              # offline word list for bonus words (one per line)
```

## Level format

```json
{
  "id": "kenya-04",
  "number": 4,
  "letters": "LION",
  "rows": 4,
  "cols": 4,
  "reward": 12,
  "words": [
    {"word": "LION", "row": 0, "col": 0, "dir": "across"},
    {"word": "OIL",  "row": 0, "col": 2, "dir": "down"}
  ],
  "fact": "Optional short, accurate fact shown on the completion page.",
  "note": "Optional travel-journal line shown on the completion page."
}
```

* `letters` are the wheel tiles. Repeat a letter to give the wheel two tiles
  with that letter (e.g. `BALLOON` has two L and two O tiles).
* `row`/`col` are zero-based coordinates of the first letter; `dir` is
  `across` or `down`.
* `number` is informational; the game numbers levels by their order in the
  journey.
* Wheels may have 3–8 tiles and grids up to 12×12.

## Destination format

```json
{
  "id": "kenya",
  "name": "Kenya",
  "subtitle": "Savanna & Swahili Coast",
  "levelFile": "levels/kenya.json",
  "theme": {"sky": "#F2B66D", "ground": "#B9783F", "accent": "#2F8F83", "ink": "#3A2418"},
  "chapterFact": "Shown when the last level of the destination is completed.",
  "phrase": {"text": "KARIBU SANA", "meaning": "...", "levels": [2, 4, 6, 8, 10]}
}
```

`phrase.levels` are 1-based positions within the destination. The phrase's
letters are split evenly between those levels and revealed as each is
completed. Destination artwork is drawn in code in
`ui/components/DestinationArt.kt`; a new destination id falls back to a plain
landscape until you add a drawing function for it.

## Authoring workflow

1. Pick wheel letters and a list of answers in `tools/levels_spec.json`.
2. Let the layout helper place them in an interlocking grid:

   ```
   python3 tools/layout.py tools/levels_spec.json app/src/main/assets/content/levels
   ```

   It writes one file per destination and reports any word it could not fit.
   (You can also hand-place words; the helper is only a convenience.)
3. Add a definition for each new answer to `content/glossary.json`.
4. If an answer is a real word missing from the word list, add it to
   `tools/extra_words.txt` and rebuild the list:

   ```
   python3 tools/build_wordlist.py /usr/share/hunspell/en_US.aff \
       /usr/share/hunspell/en_US.dic app/src/main/assets/words/words.txt
   ```
5. Run the validator: `./gradlew :core:validatePuzzles` (or `./gradlew :core:test`).

The validator fails the build if a level has words outside the grid,
mismatched crossings, words overlapping in the same direction, a disconnected
layout, duplicate answers, letters that touch without forming an answer, an
answer that cannot be built from the wheel tiles, or an answer missing from the
word list. Missing glossary definitions are reported too.

Note: never change a shipped level's `id`; saved progress is keyed by it.

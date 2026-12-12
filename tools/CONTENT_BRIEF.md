# CONTENT BRIEF v2: textbook-grounded topics for "Tarix: Milliy sertifikat"

SOURCE RULE (strict). Use ONLY the assigned official school history textbook of the Republic of Uzbekistan
(its PDF text). Every fact in lesson, dates, people, terms and questions must be stated in that textbook.
Do NOT add facts from memory or from other websites. If the book gives a different date or number than you expect,
FOLLOW THE BOOK. If a fact is not in the book, leave it out. Paraphrase in your own words (no long copied passages).
The app owner is a history teacher who will check your work against the book, so be exact.

## How to read the book
1. WebFetch the reader page of your book (below); ask for "the direct PDF download URL exactly as in the page source".
2. WebFetch that PDF URL with offset 0, then 100000, 200000, ... until the note says the end is reached
   (about 3 calls per book; each call covers 100000 characters). In EVERY call ask for exhaustive, faithful notes for the
   chapters inside that chunk: per paragraph (mavzu): printed page numbers; every date with its event; every person with
   role; every term with a paraphrased definition; numbers/statistics; causes, course, results; and for every date or number
   an exact short quote (max 12 words) in «...». Ask for up to 2500 words per call (if a mavzu looks thin, re-fetch that chunk
   with a prompt focused on it). Make independent calls in parallel in ONE message (all chunk offsets together; several
   topic files per message) and keep your own reasoning brief. Also read the imprint page (usually p. 2): authors,
   publisher, publication year, ISBN, page count.
3. Group the book's consecutive chapters into the topics listed below and write one file per topic.

## File location and schema
`/home/claude/tarix-sertifikat/app/src/main/assets/content/topics/<id>.json`, id = `<book>-<NN>` (e.g. `u10-03`).
Write each file in 2-3 steps (a Write with the skeleton and the first questions, then Edit to append more questions using
the LAST question's unique `"id": "..."` text as anchor), so no single tool call is too long.
```json
{
 "id": "u10-03", "book": "u10", "part": "U", "period": "modern", "order": 3,
 "title": "Birinchi jahon urushi va 1916-yil qo'zg'oloni",
 "src": "10-sinf O'zbekiston tarixi, 7-8-mavzular (60-75-betlar)",
 "lesson": [{"h": "Bo'lim sarlavhasi", "p": ["Qisqa paragraf.", "Yana bir paragraf."]}],
 "dates": [{"y": 1916, "t": "Jizzaxda qo'zg'olon boshlandi"}],
 "people": [{"n": "Shaxs nomi", "d": "Kimligi, bir-ikki gap."}],
 "terms": [{"n": "Atama", "d": "Qisqa izoh."}],
 "q": [
  {"id": "u10-03-01", "t": "s", "c": "S", "d": 1, "pg": 62, "q": "Savol?", "o": ["A", "B", "C", "D"], "a": 2, "e": "Izoh."},
  {"id": "u10-03-13", "t": "m", "c": "S", "d": 2, "pg": 64, "q": "Mos keltiring.", "l": ["chap 1", "chap 2", "chap 3", "chap 4"],
   "r": ["o'ng 1", "o'ng 2", "o'ng 3", "o'ng 4", "o'ng 5", "o'ng 6"], "a": [2, 0, 4, 1], "e": "Izoh."},
  {"id": "u10-03-15", "t": "o", "c": "S", "d": 2, "pg": 70, "q": "Umumiy topshiriq matni.",
   "p": [{"q": "Hodisa yilini yozing.", "k": ["1916", "1916-yil"]}, {"q": "Qo'zg'olon boshlangan shaharni yozing.", "k": ["Jizzax"]}],
   "e": "Izoh."}
 ]
}
```
- `book`: u10 / u11 (u = O'zbekiston tarixi, w = Jahon tarixi, r = Dunyo dinlari + grade). `part`: U / W / R.
  `period`: ancient | medieval | modern | newest (modern = up to 1917, newest = from 1917). `order`: 1.. inside the book.
- `src`: book + mavzu titles/numbers + page range, so the teacher can find the place in the book.
- `pg`: printed page number where the fact is found (omit only when unsure). Required for most questions.
- lesson: 4-6 sections, each 2-3 short paragraphs (<= 70 words each), 300-500 words total, covering political,
  socio-economic and cultural life as the book does. dates: 6-12 (`y` integer, BCE negative; `t` without the year).
  people: 4-8. terms: 5-10 (use the book's own terms, definitions paraphrased).
- Question ids `<topicId>-NN` (01, 02, ...). `c`: S siyosiy tarix, I ijtimoiy-iqtisodiy, M madaniy hayot.
  `d`: 1 easy recall, 2 link two facts, 3 hard (compare, cause-effect, chronology).
- Single (`t: "s"`): exactly 4 plain options (the app adds A-D), `a` = 0-based correct index.
- Matching (`t: "m"`): 4 left items, 6 right options (2 distractors), `a[i]` = index in `r` for left i, all different.
- Open (`t: "o"`): exactly 2 parts (a, b); `k` = 1-6 accepted short answers (name, term, year; include common variants such as
  with/without "-yil", full and short names). The app ignores case, apostrophe style and hyphens.

## Counts per topic
12-14 single (S >= 5, I >= 2, M >= 2 when the chapter has such material; difficulty about 40% d1, 40% d2, 20% d3;
correct index spread evenly over A-D, the correct option NOT systematically the longest), 1-2 matching, 2-3 open.

## Orthography and style
Latin Uzbek, plain ASCII apostrophe ' for o', g' and tutuq (o'zbek, g'oya, ma'no, ta'lim); the book uses typographic
marks: convert them. NO typographic quotes (‘ ’ ʻ ʼ “ ” `), use «...». No Cyrillic, emoji, markdown, line breaks in strings.
Text is read aloud by TTS: sentences <= 25 words, few parentheses. Years "1916-yil"; centuries "19-asr" (not Roman numerals);
BCE "e.a. 329-yil". Questions: self-contained, ONE correct option, four options of similar form and length, plausible
distractors from the same period/category; no "hammasi to'g'ri", "to'g'ri javob yo'q", "A va B", no negative stems.
Do not test one fact twice. Explanation `e` <= 40 words, states the answer plus one reason.

## Validate and report
`python3 -I /home/claude/tarix-sertifikat/tools/validate_content.py --file <file>` until OK (0 errors).
Edit only your own files. Final reply, concise: imprint data (authors, publisher, year, ISBN, pages), counts per topic
(single/matching/open) and any place where the book contradicts common knowledge or you were unsure.

## Books and topics
### u10: "O'zbekiston tarixi", 10-sinf (S. Tilabayev, D. Kenjayev; Respublika ta'lim markazi; yangi nashr 2022; 192 pages)
Reader page: https://oliygoh.uz/darsliklar/oqish/10/ozbekiston-tarixi-10-sinf-uz
(PDF has a text layer; about 280000 characters, so offsets 0, 100000, 200000.)
Topics: u10-01 (arafadagi xonliklar, Rossiya yurishi, vassallik: mavzular 1-3), u10-02 (boshqaruv tizimi va milliy-ozodlik
harakatlari: 4-5), u10-03 (Birinchi jahon urushi va 1916-yil: 6-7), u10-04 (Buxoro, Xiva, qoraqalpoqlar madaniyati: 8-10),
u10-05 (jadidchilik, ilm-fan va madaniyat: 11-13), u10-06 (1917-yil, Yosh buxoroliklar, Xivaning tugatilishi, Turkiston
muxtoriyati: 14-17), u10-07 (sovet hokimiyatining o'rnatilishi, qurolli harakatlar, chegaralanish, O'zbekiston SSR: 18-21),
u10-08 (sovet islohotlari, industrlashtirish, madaniy siyosat, qatag'on: 22-25), u10-09 (O'zbekiston Ikkinchi jahon urushi
yillarida: 26-29), u10-10 (urushdan keyingi yillar, 1980-1990-yillar, Sh. Rashidov, mustaqillik sari: 30-33).
(Numbers = position of the item in the book's contents after "Kirish"; period: u10-01..05 modern, the rest newest.)

### u11: "O'zbekiston tarixi", 11-sinf (22 mavzu, 9 bob; period newest for all)
Reader page: https://oliygoh.uz/darsliklar/oqish/11/ozbekiston-tarixi-11-sinf-uz
Topics = one per bob: u11-01 (I bob, 1-2-mavzu: mustaqillik, milliy davlatchilik), u11-02 (II bob, 3-4: fuqarolik jamiyati),
u11-03 (III bob, 5-7: iqtisodiy islohotlar, ijtimoiy siyosat), u11-04 (IV bob, 8-9: millatlararo va konfessiyalararo
munosabatlar), u11-05 (V bob, 10-11: ta'lim), u11-06 (VI bob, 12-14: ilm-fan, sport, yoshlar siyosati), u11-07 (VII bob,
15-16: ma'naviy va madaniy taraqqiyot), u11-08 (VIII bob, 17-20: tashqi siyosat va ikki tomonlama aloqalar),
u11-09 (IX bob, 21-22: BMT va mintaqaviy tashkilotlar).

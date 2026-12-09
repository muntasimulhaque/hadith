# The content, proved against the source

Every line below is a check, its method, and its result. The source is
Sunnah.com's API, cached under content/raw/sunnah; the built file is
content/hadith.db.

## bukhari

- Books the source lists: 97.
- Narrations the source's book records name: 7277.
- Narrations fetched into the cache: 7277.
- Narrations the database holds: 7277.
- Distinct numbers across the collection: 7277.
- Numbers repeated across books: 0.
- Rows without Arabic: 0.
- Rows without English: 0.
- Numbers the source leaves unused inside a book's range: 305, listed under Notes.
- Narrations whose number lies outside their own book's range: 0.
- Book number ranges that overlap: 0.
- Narrations the source labels by name rather than number: 0.

## muslim

- Books the source lists: 57.
- Narrations the source's book records name: 7459.
- Narrations fetched into the cache: 7459.
- Narrations the database holds: 7459.
- Distinct numbers across the collection: 7459.
- Numbers repeated across books: 0.
- Rows without Arabic: 0.
- Rows without English: 1 (muslim:2525a).
- Numbers the source leaves unused inside a book's range: 16, listed under Notes.
- Narrations whose number lies outside their own book's range: 213 (274l in book 4 (377..519), 274m in book 4 (377..519), 389f in book 5 (520..684), 389g in book 5 (520..684), 389h in book 5 (520..684)).
- Book number ranges that overlap: 0.
- Narrations the source labels by name rather than number: 83 (muslim:Introduction 8, muslim:Introduction 9, muslim:Introduction 10 ...).

## The cache against the built database

- Narrations compared, cache to database: 14736.
- In the cache and not in the database: 0.
- In both, with different words: 0.

## No book was cut short by a page size

- Books whose fetched rows were counted against the source's own count: 154.
- A file shorter than its book's count would appear above; none did.


## Three things that look like faults and are the source's own shape

Each was checked against sunnah.com's own page, not against our cache.

**1. One narration with no English.** `muslim:2525a` carries Arabic and no
English. Sunnah.com's own page for it shows the Arabic, the reference lines,
and no English narration at all; the source has no English for this one, and
the app shows what the source shows. It is a source gap, not a lost line.

**2. Numbers filed under a book whose range does not hold them (213 in Sahih
Muslim).** Example: `muslim:274l`. The source files it in Book 4, whose numbers
run 377..519, because Book 4's order is the source's own and the number is a
late variant of an earlier narration. Sunnah.com's page says "In-book
reference: Book 4, Hadith 114", and the narration is the 114th of that book in
our file, so the filing and the place agree. The app keeps the source's filing
and its order.

**3. Labels instead of numbers (83 in Sahih Muslim's Introduction).** The
source names most of the Introduction "Introduction 8" through "Introduction
92" rather than numbering it. Sunnah.com's page prints the reference as "Sahih
Muslim Introduction 8" and the in-book reference as "Introduction, Narration
7"; our file holds it seventh, and the app shows the source's own label. The
reference in the app is therefore "muslim:Introduction 8", and a reader's
saved place still opens.

**4. Numbers inside a book's range the source does not publish (16 in Sahih
Muslim, 305 in Sahih al-Bukhari).** Example: `muslim:1489`. Sunnah.com's API
answers 404 for it and its page does not resolve; the number is one the source
has not published. The app holds every narration the source publishes and no
narration for a number it does not, and the full list of such numbers is in the
Notes above.

## What these checks cannot prove

- The text's own accuracy against the printed page. The pipeline proves
  that every narration the source publishes is present, unchanged, and
  readable; it cannot prove that the source's page and the printed book
  agree, and it does not edit a word to try.
- The numbers the source does not publish. Where a book's range has
  numbers the source has no narration for, they are listed below as the
  source's own gaps, not as the app's.
- The chapter introductions, which the app does not yet show.

## Notes

- bukhari book 5: the source publishes no narration for 1 number(s) in 248..293: 273
- bukhari book 6: the source publishes no narration for 3 number(s) in 294..333: 300, 301, 330
- bukhari book 8: the source publishes no narration for 6 number(s) in 349..520: 396, 409, 411, 436, 455, 479
- bukhari book 9: the source publishes no narration for 5 number(s) in 521..602: 522, 534, 537, 571, 583
- bukhari book 10: the source publishes no narration for 9 number(s) in 603..875: 623, 653, 654, 656, 721, 819, 833, 840, 850
- bukhari book 11: the source publishes no narration for 1 number(s) in 876..941: 897
- bukhari book 13: the source publishes no narration for 5 number(s) in 948..989: 950, 959, 960, 961, 988
- bukhari book 15: the source publishes no narration for 1 number(s) in 1005..1039: 1009
- bukhari book 16: the source publishes no narration for 2 number(s) in 1040..1065: 1050, 1056
- bukhari book 18: the source publishes no narration for 1 number(s) in 1080..1119: 1092
- bukhari book 19: the source publishes no narration for 6 number(s) in 1120..1187: 1122, 1157, 1158, 1173, 1181, 1186
- bukhari book 20: the source publishes no narration for 1 number(s) in 1188..1197: 1192
- bukhari book 23: the source publishes no narration for 12 number(s) in 1237..1394: 1242, 1250, 1259, 1282, 1287, 1288, 1313, 1324, 1328, 1348, 1355, 1364
- bukhari book 24: the source publishes no narration for 6 number(s) in 1395..1512: 1400, 1408, 1428, 1457, 1475, 1482
- bukhari book 25: the source publishes no narration for 12 number(s) in 1513..1771: 1538, 1544, 1615, 1624, 1631, 1642, 1646, 1670, 1687, 1695, 1759, 1761
- bukhari book 26: the source publishes no narration for 3 number(s) in 1773..1805: 1776, 1792, 1794
- bukhari book 30: the source publishes no narration for 5 number(s) in 1891..2007: 1919, 1926, 1932, 1992, 1998
- bukhari book 33: the source publishes no narration for 1 number(s) in 2025..2046: 2031
- bukhari book 34: the source publishes no narration for 9 number(s) in 2047..2238: 2061, 2124, 2154, 2173, 2179, 2181, 2184, 2202, 2233
- bukhari book 35: the source publishes no narration for 4 number(s) in 2239..2256: 2243, 2248, 2250, 2255
- bukhari book 37: the source publishes no narration for 1 number(s) in 2260..2285: 2266
- bukhari book 40: the source publishes no narration for 3 number(s) in 2299..2319: 2303, 2308, 2315
- bukhari book 41: the source publishes no narration for 3 number(s) in 2320..2350: 2341, 2344, 2347
- bukhari book 42: the source publishes no narration for 2 number(s) in 2351..2383: 2357, 2360
- bukhari book 43: the source publishes no narration for 1 number(s) in 2385..2409: 2406
- bukhari book 44: the source publishes no narration for 1 number(s) in 2410..2425: 2417
- bukhari book 47: the source publishes no narration for 3 number(s) in 2483..2507: 2498, 2502, 2506
- bukhari book 49: the source publishes no narration for 2 number(s) in 2517..2559: 2540, 2556
- bukhari book 51: the source publishes no narration for 3 number(s) in 2566..2636: 2584, 2608, 2616
- bukhari book 52: the source publishes no narration for 3 number(s) in 2637..2689: 2667, 2670, 2677
- bukhari book 53: the source publishes no narration for 1 number(s) in 2690..2710: 2696
- bukhari book 54: the source publishes no narration for 3 number(s) in 2711..2737: 2712, 2725, 2732
- bukhari book 56: the source publishes no narration for 15 number(s) in 2782..3090: 2789, 2800, 2806, 2878, 2895, 2907, 2941, 2957, 2963, 2966, 3025, 3028, ...
- bukhari book 57: the source publishes no narration for 2 number(s) in 3091..3155: 3093, 3132
- bukhari book 58: the source publishes no narration for 4 number(s) in 3156..3189: 3157, 3160, 3165, 3187
- bukhari book 59: the source publishes no narration for 5 number(s) in 3190..3325: 3253, 3273, 3298, 3311, 3313
- bukhari book 60: the source publishes no narration for 9 number(s) in 3326..3488: 3363, 3396, 3415, 3427, 3440, 3451, 3452, 3454, 3487
- bukhari book 61: the source publishes no narration for 11 number(s) in 3489..3648: 3494, 3496, 3530, 3568, 3588, 3589, 3602, 3621, 3624, 3626, 3643
- bukhari book 62: the source publishes no narration for 8 number(s) in 3649..3775: 3668, 3670, 3712, 3716, 3723, 3739, 3741, 3760
- bukhari book 63: the source publishes no narration for 1 number(s) in 3776..3948: 3940
- bukhari book 64: the source publishes no narration for 38 number(s) in 3949..4473: 3979, 3981, 4013, 4017, 4034, 4036, 4044, 4061, 4080, 4158, 4161, 4179, ...
- bukhari book 65: the source publishes no narration for 7 number(s) in 4474..4977: 4514, 4515, 4525, 4527, 4550, 4829, 4880
- bukhari book 66: the source publishes no narration for 1 number(s) in 4978..5062: 4979
- bukhari book 67: the source publishes no narration for 5 number(s) in 5063..5250: 5111, 5118, 5144, 5186, 5209
- bukhari book 68: the source publishes no narration for 5 number(s) in 5251..5350: 5272, 5322, 5324, 5326, 5328
- bukhari book 72: the source publishes no narration for 1 number(s) in 5475..5544: 5526
- bukhari book 75: the source publishes no narration for 1 number(s) in 5640..5677: 5642
- bukhari book 76: the source publishes no narration for 12 number(s) in 5678..5782: 5693, 5699, 5701, 5710, 5711, 5712, 5720, 5721, 5760, 5774, 5775, 5781
- bukhari book 77: the source publishes no narration for 3 number(s) in 5783..5969: 5816, 5909, 5912
- bukhari book 78: the source publishes no narration for 7 number(s) in 5970..6226: 6027, 6074, 6075, 6090, 6143, 6174, 6175
- bukhari book 79: the source publishes no narration for 2 number(s) in 6227..6303: 6283, 6286
- bukhari book 80: the source publishes no narration for 2 number(s) in 6304..6411: 6379, 6381
- bukhari book 81: the source publishes no narration for 1 number(s) in 6412..6593: 6568
- bukhari book 82: the source publishes no narration for 1 number(s) in 6594..6620: 6600
- bukhari book 83: the source publishes no narration for 3 number(s) in 6621..6707: 6634, 6660, 6677
- bukhari book 85: the source publishes no narration for 2 number(s) in 6723..6771: 6726, 6767
- bukhari book 86: the source publishes no narration for 7 number(s) in 6772..6859: 6816, 6826, 6828, 6832, 6836, 6838, 6843
- bukhari book 87: the source publishes no narration for 3 number(s) in 6861..6917: 6866, 6888, 6906
- bukhari book 88: the source publishes no narration for 1 number(s) in 6918..6939: 6925
- bukhari book 90: the source publishes no narration for 1 number(s) in 6953..6981: 6958
- bukhari book 91: the source publishes no narration for 5 number(s) in 6982..7047: 7002, 7016, 7029, 7031, 7037
- bukhari book 92: the source publishes no narration for 6 number(s) in 7048..7136: 7056, 7063, 7103, 7104, 7106, 7107
- bukhari book 93: the source publishes no narration for 5 number(s) in 7137..7225: 7177, 7184, 7194, 7200, 7223
- bukhari book 95: the source publishes no narration for 1 number(s) in 7246..7267: 7259
- bukhari book 96: the source publishes no narration for 6 number(s) in 7268..7370: 7279, 7285, 7318, 7328, 7341, 7351
- bukhari book 97: the source publishes no narration for 5 number(s) in 7371..7563: 7388, 7413, 7428, 7438, 7496
- muslim book 18: the source publishes no narration for 1 number(s) in 1471..1491: 1489
- muslim book 29: the source publishes no narration for 1 number(s) in 1684..1710: 1698
- muslim book 33: the source publishes no narration for 1 number(s) in 1818..1928: 1824
- muslim book 43: the source publishes no narration for 1 number(s) in 2276..2380: 2293
- muslim book 44: the source publishes no narration for 2 number(s) in 2381..2547: 2483, 2503
- muslim book 53: the source publishes no narration for 1 number(s) in 2822..2879: 2828
- muslim book 54: the source publishes no narration for 1 number(s) in 2880..2955: 2931
- muslim book 55: the source publishes no narration for 8 number(s) in 2956..3014: 3007, 3008, 3009, 3010, 3011, 3012, 3013, 3014
- muslim: 213 narration(s) carry a number whose base belongs to another book's range (a lettered variant the source files under this book). The app keeps the source's filing.

## Result

Every check passed.

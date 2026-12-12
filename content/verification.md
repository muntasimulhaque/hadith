# The content, proved against the source

Every line below is a check, its method, and its result. The source is
Sunnah.com's API, cached under content/raw/sunnah; the built file is
content/hadith.db.

## bukhari

- Books the source lists: 97.
- Narrations the source records: 7291.
- Narrations the source makes available: 7277.
- Narrations the source records but does not serve: 14.
- Narrations the source's book records name: 7277.
- Narrations fetched into the cache: 7277.
- Narrations the database holds: 7277.
- Distinct numbers across the collection: 7277.
- Numbers repeated across books: 0.
- Rows without Arabic: 0.
- Rows without English: 0.
- Numbers the source folds into a combined narration: 305, carried in the row's number string.
- Numbers the source neither publishes nor combines: 0, listed under Notes.
- Narrations whose number lies outside their own book's range: 0.
- Book number ranges that overlap: 0.
- Narrations the source labels by name rather than number: 0.

## muslim

- Books the source lists: 57.
- Narrations the source records: 7470.
- Narrations the source makes available: 7459.
- Narrations the source records but does not serve: 11.
- Narrations the source's book records name: 7459.
- Narrations fetched into the cache: 7459.
- Narrations the database holds: 7459.
- Distinct numbers across the collection: 7459.
- Numbers repeated across books: 0.
- Rows without Arabic: 0.
- Rows without English: 1 (muslim:2525a).
- Numbers the source folds into a combined narration: 14, carried in the row's number string.
- Numbers the source neither publishes nor combines: 2, listed under Notes.
- Narrations whose number lies outside their own book's range: 213 (274l in book 4 (377..519), 274m in book 4 (377..519), 389f in book 5 (520..684), 389g in book 5 (520..684), 389h in book 5 (520..684)).
- Book number ranges that overlap: 0.
- Narrations the source labels by name rather than number: 83 (muslim:Introduction 8, muslim:Introduction 9, muslim:Introduction 10 ...).

## The cache against the built database

- Narrations compared, cache to database: 14736.
- In the cache and not in the database: 0.
- In both, with different words: 0.

## The chapter introductions

- Chapter rows in the source's chapter lists: 2700.
- Chapters with an introduction in the source: 572 (531 in the reading, 41 on pages with no narration).
- Chapter rows in the database: 5225.
- Introductions with different words: 0.

## The editor's markup is not the text

- Narrations carrying an editor marker: 0.
- Chapters carrying an editor marker: 0.
- Chapter introductions carrying an editor marker: 0.

## No book was cut short by a page size

- Books whose fetched rows were counted against the source's own count: 154.
- A file shorter than its book's count would appear above; none did.

## A source wrap is not a paragraph

- Texts compared, the source's breaks against the database's: 29471.
- Texts whose break count differs: 0.


## What these checks cannot prove

- The text's own accuracy against the printed page. The pipeline proves
  that every narration the source publishes is present, unchanged, and
  readable; it cannot prove that the source's page and the printed book
  agree, and it does not edit a word to try.
- The numbers the source does not publish. A combined narration
  carries its several numbers in one row, and the reading keeps that
  string. Where a book's range has no narration and no combined number,
  the number is listed below as the source's own gap, not as the app's.
- A number another edition prints is not necessarily this book's
  number: the two Sahihs have several numbering schemes, and a hadith
  numbered 1824 in one edition can be a different book in another.
  The app keeps Sunnah.com's numbering and does not borrow a text for
  a number from a different scheme.
- The chapter introductions' English is the source's own translation.
  The app does not add a translation of its own.

## Notes

- muslim book 33: the source publishes no narration for 1 number(s) in 1818..1928: 1824
- muslim book 44: the source publishes no narration for 1 number(s) in 2381..2547: 2483
- muslim: 1 narration(s) have no English text in the source; the reading names the gap on the page instead of drawing an empty block.
- muslim: 213 narration(s) carry a number whose base belongs to another book's range (a lettered variant the source files under this book). The app keeps the source's filing.

## Result

Every check passed.

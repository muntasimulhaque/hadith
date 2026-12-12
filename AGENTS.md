# Hadith: working rules

**The first task of every session, before reading this file: `git fetch`, then
`git pull origin main`.** The owner works from more than one machine, and a
session that has not pulled has not started.

A free, offline hadith reader for Android, in English, carrying
Sahih al-Bukhari and Sahih Muslim, in Arabic and English, and nothing else
stands between the reader and the text.

Store title: `Hadith: The Prophet's Guidance`. App title and launcher name:
`Hadith`. Package: `io.github.muntasimulhaque.hadith`, permanent.

## Why this file is short

The code is the source of truth. Every settled decision lives in the KDoc
beside the thing it decided, tagged `owner decision`, so
`git grep "owner decision"` is the record of why the app is the way it is:
the teal that carries the chapters and the state of a control, the five text
sizes, the running head's one citation, and the bar that never covers the
text. The code that draws a decision and the test that measures it
keep it honest, and a decision that moves is edited where it lives.

Prose that restates the code is a second story that drifts. Once it
disagrees with the code, an agent has two answers and no way to pick. So this
file holds only what no file of code can say: the boundaries the owner keeps,
the vocabulary, the traps the tests taught us, the procedure of a release,
and a map thin enough to make navigation faster. It is not the final word. If
a change you believe in contradicts a rule, do not drop it silently and do not
build against the rule either: name the conflict, make the case, and let the
owner decide. An overridden rule is edited here in the same change, never left
as a dead letter.

## Every session

1. Pull first, as above. Never in the same block as a read of this file, which
   races the copy you are about to update.
2. Do the work, then ask one question: anything else? The build waits for the
   owner's word, and no `versionCode` moves until the session is done.
3. Session end: write down what the next session needs, in the place that
   keeps it. A design decision goes in the KDoc beside the code, tagged
   `owner decision, <version>`; a trap goes under Traps below; a change to the
   release procedure goes under Release; the release notes stay current in
   `RELEASES.md`; the map below is checked against `settings.gradle.kts`; and
   the tree is clean. The README is not a diary: it carries no status section
   and no version history. It carries the current release's hand-off record,
   replaced at the next release; `RELEASES.md` keeps the history (owner
   decision, 1.4).

## The law

1. **Offline, period.** The app never opens a network connection: the manifest
   declares no `INTERNET` permission, there is no network code, and there is
   no WebView. The content arrives by build and by update, never by download.
   A reader's first tap lands on the text.
2. **Permissions: exactly `POST_NOTIFICATIONS` and `RECEIVE_BOOT_COMPLETED`,
   and never `USE_EXACT_ALARM` or `SCHEDULE_EXACT_ALARM`.** Play accepts an
   exact alarm for an alarm clock or a calendar only, and it rejected the
   Quran app over `USE_EXACT_ALARM`. The daily hadith is an inexact nudge at
   an hour the reader chooses, never an appointment: WorkManager holds it as
   one periodic piece of work, re-anchored to the next chosen hour at every
   start, after a boot, after an update, and when the clock or the zone
   changes (owner decision, 0.1). The notification permission is asked at
   the moment the reader turns the daily hadith on, and nowhere else; where
   the app asks is decided beside the code that asks, tagged
   `owner decision`. Library-merged permissions are documented, not fought.
   A new permission needs the owner's sign-off written here first.
3. **No ads, trackers, analytics, or accounts.** AndroidX (WorkManager among
   it, for the daily hadith), Kotlin, Compose, Material 3, and DataStore
   only, with kotlinx.serialization in `tools/` alone. The reader's saved
   hadith, last read places, reading position, and settings never leave the
   device: there is no backup and no import. The one thing that leaves is a
   hadith the reader chooses to share, as a picture or as text this app makes
   and hands to the app the reader picks; the picture is written to the cache,
   the text is passed as text, nothing is uploaded, and the app keeps no record
   of it (owner decision, 0.7; 0.6; 0.1 forbade an export, and a share is not
   one: the reader is the one who sends it). A new dependency is proposed here
   first. Dependabot opens a monthly proposal for every outdated dependency and
   action; a proposal is merged by hand after the gates (owner decision, 0.3).
4. **The text is untouchable.** Not one byte of hadith text, chapter title,
   chapter introduction, or translation is edited by hand or by code in the
   app. The reading's text changes only through `tools/`, from Sunnah.com's
   own API for the Arabic and the English. An optional explanation may come
   from HadeethEnc.com's versioned workbook; it is stored in its own table,
   shown unchanged in its own sheet with credit, and never enters the
   reading's Arabic, English, chapter title, introduction, or numbering.
   Every build records its sources, the dates they were read, the counts they
   reported, and the database's checksum in `content/manifest.json`. The
   numbering is Sunnah.com's, verbatim, suffixes included.
5. **The app must not crash.** No `!!`, no unchecked casts, no swallowed
   exceptions. State survives rotation, backgrounding, and process death. A
   crash is a stop-the-line event.
6. **Nothing may feel like AI slop.** No placeholder copy, dead buttons, lorem
   text, stock iconography, or generic Material defaults. Every string is a
   real sentence, every color is chosen, every icon is drawn for this app.
7. **Accessibility is a rule, not a feature.** TalkBack works end to end, the
   reading honors the system font scale at its own five steps, and contrast
   targets live in the theme and are measured by a test.
8. **One interface language: English.** The app speaks English and only
   English. There is no language row, no language preference, no per-screen
   override, no deep link that changes language, and no `values-bn`: a second
   language is not switched off, it is absent, and `EnglishOnlyTest` fails the
   build over a `values-` folder, a Bengali letter in a string, or a language
   selector's remains (owner decision, 0.1). The content is Arabic with the
   English translation, one translation at a time, and the reader may hide it
   in Settings. Arabic is data, not a locale, so the Arabic stays right to
   left. A second interface language needs a real translation pass, its own
   `values-xx` folder, and the owner's word first; the frozen names
   (`app_name`, `first_paint_title`, `first_paint_subtitle`, the store title)
   are never translated.
9. **Reader first.** The app opens on the hadith the reader left, one hadith
   to a page. There is no home screen, no dashboard, and no permanent tab
   bar; Contents, Search, and Settings are sheets, and the page's bar is at the
   foot, so a sheet rises from where the reader's thumb already is. Last Read
   and Saved live inside Contents (owner decision, 0.9; 0.7).
10. **Simple to the bone, fast to the point of invisible, quiet.** No wizard,
    no dialog before the text, no feature that asks a choice before the
    reading. Search answers as the reader types. Nothing blocks the main
    thread. No streaks, badges, social, or guilt. The speed is measured, not
    promised: cold start under one second, a fling with 95 percent of its
    frames inside 16.7 ms, a search answered within 100 ms of the last
    keystroke, the first run prepared within five seconds, all on the owner's
    emulator, and the numbers written into the release notes (owner
    decision, 0.1).
11. **No AI attribution anywhere.** No `Co-Authored-By` trailers, no "generated
    with" footers, no name in contributors, commits, or code.
12. **The owner's law.** The build waits for the owner's word, and one build
    carries the whole session. `versionCode` by 1; `versionName` up one tenth
    within the major line, 0.9 then 1.0 (never 0.10, never two digits).
13. **No workflow may gate on a hosted emulator.** A hosted emulator is a
    signal, never a stop: the release gates run on the JVM, and the store
    capture runs on the owner's own emulator.
14. **The owner is the only reader.** There is one install of this app, and it
    is the owner's. A database recopied on first run after an update, a
    database republished because its read date moved: each is the owner's own
    cost and the owner's own call, and "this would affect the user" is not an
    argument in this repository. An agent that believes a change is right
    makes it and says why it is right; the build still waits for the owner's
    word (law 12) (owner decision, 0.5).

## Style

- **No em dashes**, anywhere. `NoEmDashTest` scans the repo and fails the
  build.
- **US English**, everywhere: color, gray, center, license, behavior.
- **User-facing strings** live in the `strings.xml` of the module that draws
  them, nowhere in Kotlin. **Colors** live in the theme, nowhere else. A
  sentence two modules need is written in each of them, and `CopyParityTest`
  holds every string to the one language it is written in.
- **Small pieces, plain names.** Split early, and a name that says the idea
  beats a name that says the screen.
- **A test's name is a sentence.** In a JVM suite it is a backticked sentence
  or a camelCase identifier that reads as one, one form per file, and a
  backticked name where the sentence needs a comma or a possessive. A device
  test's name is always an identifier, because the Android runtime cannot
  hold a space in a method name.
- **A settled decision is dated by its version**, not by the session that
  made it: `owner decision, 0.1` is a thing a later reader can find in
  `git log`, and "this session" names nothing once the session has ended.
  `DecisionTagTest` fails the build over a tag that names no version.
- **Small edits** are `node -e` replacements, and a CRLF file needs `\r?\n`
  in the pattern or the replace silently no-ops. Grep afterwards to confirm.
- **Verify by exit code**, never by grepping piped output.

## Map

| Path | What is there |
| --- | --- |
| `core/` | pure JVM Kotlin, no `android.*`: the reference, the collections, the search normalization, the search query, the match finder, the title match, the read models |
| `data/` | read-only access to the content database (copied from the assets on first run, its search index built by `tools` and shipped inside the file), the saved list, the last read history, the reading position, the preferences |
| `ui/` | the theme (paper, night, and the verdigris), the type, the hand-drawn glyphs, the shared shapes (the sheet, the text button and its chosen tab, the icon button, the choice row, the switch row) |
| `feature-reading/` | the page, its one bar (the turn's arrows and the five acts), the running head, the chapter head, the first paint, the share card and its preview, the explanation sheet |
| `feature-search/` | the search sheet, its field, its filter, and its result rows |
| `feature-browse/` | Contents (the four doors, the two books' books, a book's chapters, Last Read, and Saved, one level at a time) |
| `feature-settings/` | the reading controls over a live preview, the daily hadith, Settings, About, and Privacy |
| `app/` | the shell: the activity, the view model that holds the one state, the last read history, and the open sheet, the screen that composes the features and hosts the sheets, the share choice, the daily hadith's scheduler, worker, receiver, and notification, the frozen names |
| `benchmark/` | the macrobenchmark module and the baseline profile generator, run on the owner's emulator |
| `tools/` | the offline pipeline (`--args="help"` lists it): `fetch` reads Sunnah.com's API and `fetch --dev` the two public sets for the development database, `explanations` reads HadeethEnc's workbook and cards, `build` writes the database and the manifest, `checkdb` and `search` are the content gates, `icon` draws the mark, `graphic` draws the store's feature graphic, `cards` composes the store cards from the captured frames |
| `play-store/aab/` | the one bundle staged for the store, named for its version, with its `.sha256`; gitignored |
| `content/` | the built `hadith.db` and its `manifest.json` and `audit-report.md` (all build outputs, gitignored); `verification.md`, the proof of the fetched content; `raw/` is local and gitignored and holds every API response the database was built from, and `raw/hadeethenc/` the explanation workbook and cards |
| `licenses/` | the SIL Open Font License 1.1 the font families ship under, and `content/permissions/` with every publisher's written permission and its request |
| `play-store/` | the listing, the icon, the feature graphic, the frames, and the store cards, eight per form factor: phone, 7 inch, and 10 inch |
| `docs/` | the Pages site and the privacy policy Play links to; Pages serves `main` at `/docs`, at https://muntasimulhaque.github.io/hadith/privacy.html, and that page must answer 200 before a store submission |
| `.github/workflows/` | `build.yml` (gates, then the signed bundle); the store capture is local and has no workflow |

## Where the rest lives

| Thing | Home |
| --- | --- |
| Every release's notes, the current one first | `RELEASES.md` |
| Store copy and the version line | `play-store/listing.md` |
| The content's source, read date, reported counts, and checksum | `content/manifest.json` |
| Every settled design decision and the road not taken | the KDoc tagged `owner decision` |
| A decision since overridden, and the reasoning that led here | `git log` |

## Glossary

- **the reading**: the hadith by hadith reader, one book at a time, in the
  book's own order. There is one reading and it has no mode name.
- **the reference**: `bukhari:1`, `muslim:8a`: the collection, a colon, and the
  hadith's number with its suffix. It is the app's only way to name a hadith,
  and it is what a saved entry and the reading position store.
- **the book**: one of the two collections, Sahih al-Bukhari or Sahih Muslim.
  A book's inner divisions are **chapters**, the author's own headings (the
  bāb), shown inline where they fall in the reading. Sunnah.com numbers the
  books (Bukhari 1 to 97, Muslim 1 to 56 after its unnumbered introduction)
  and the chapters inside each book; a chapter's first narration is its own
  hadith number, so "Begins at hadith 1" is the chapter's first narration, not
  the chapter's number (owner decision, 0.9).
- **the teal**: the one color besides ink, the verdigris the illuminators
  used. It carries structure (a chapter's Arabic title, the book or chapter
  the reader stands in) and the text a search found, and it carries the state
  of a control: the chosen word in Contents and Search, the chosen hour, the
  size segment, the theme's ring, the switch that is on, the bookmark that is
  saved, the snackbar, and the one solid field in the app, the share sheet's
  image act. The ink is type, and no surface is filled with it, because two
  accents are one too many and a block of near black is loud on a page of
  paper. A translation of a heading is muted ink (owner decision, 1.0; 0.9;
  0.6; 0.1 used a red rubric, and the Quran app owns the lapis).
- **the grade**: a hadith's authenticity as Sunnah.com records it. Every
  narration of the two Sahihs is graded Sahih, so the collection's name is the
  grade: neither the page nor the share card prints a separate grade. The
  explanation sheet prints HadeethEnc's grade, its own source's, and About says
  it once (owner decision, 1.4; 1.0; 0.6; 0.3; 0.1 printed it on every row).
- **the explanation**: HadeethEnc's optional note on one hadith, with its
  benefits, grade, references, and version, shown in its own sheet and never
  in the reading's text. The page offers it only when the source covers that
  narration (owner decision, 1.3).
- **the deck**: the daily hadith's deck. Every hadith of the two books short
  enough to fit a notification, shuffled by a fixed seed and dealt by the day
  number, reshuffled every pass, so nothing about it is stored and every
  reader reads the same hadith on the same day.
- **the offer**: the one sheet that offers the daily hadith, after the
  reader has passed the 50th hadith of a book, once per install.
- **a translation**: one language's text under the Arabic. English ships
  from Sunnah.com, and it is English: the app carries one translation, and a
  reader may hide it. The setting says the translation, not English, so a
  second language can arrive without renaming the control (owner decision,
  1.2).
- **the page**: one hadith, with its running head and its chapter's head when
  the chapter opens, and a vertical scroll when the narration outruns the
  screen. The chapter's head is its title and, when the author wrote one, the
  chapter's introduction, shown inline on the chapter's first page and one
  step under the reading (owner decision, 1.2; 0.7; 0.6). The page is the
  unit; the viewport is not.
- **the bar**: the page's one bar at the foot: the previous page at the left,
  Contents, Search, the hadith's Save and Share, and Settings in the middle,
  and the next page at the right. It holds no title; the page's running head
  says where the reader is. The reader's drag spends it, forward or back: a
  forward drag shrinks the row before the page moves, and a backward drag
  brings it back before the page moves. A page turn is an arrival and stands
  it, and a tap on the page, or the page's "Show the bar" action, brings it
  back. The page ends at the bar's top, so nothing floats over the text
  (owner decision, 1.1; 1.0; 0.9; 0.8; 0.7 had a toolbar and a foot turn).
- **the turn**: the previous and next arrows at the ends of the page's one bar.
  The swipe is the reading's frequent move; the arrows are the single-pointer
  alternative, and the page's custom actions are the accessibility alternative
  (owner decision, 0.8; 0.7 put the turn at the foot).
- **the running head**: the page's quiet first line, the collection and the
  hadith's number as one centered citation, then the book, then the book's own
  number in parentheses, all in muted ink, inside the text and scrolling with
  it. The line wraps when a long book or the locator needs it; nothing is
  ellipsized, the citation never splits, and the locator stays whole. It is the
  page's own number, not a folio at the foot (owner decision, 1.4; 1.1; 0.9;
  0.8; 0.7 put the number on a second line).
- **the share card**: the hadith as one picture, 1080 wide, the Arabic then the
  English, and at its head one centered rubric read at the card's scale: the
  collection and the number, the book, and the book's own number in
  parentheses, separated by the app's middot, with the reading's no-break
  spaces, wrapping when a long book name or the locator needs it and never
  cut. The collection's name is the grade, so the rubric carries no separate
  grade. One image whose height grows with the hadith and
  never cuts the text, and nothing at its foot. The card is drawn in bands when
  it is long, so the app never holds the whole page; the sheet's preview is the
  whole card, scaled to fit the glass and never scrolled, and it wears the
  card's corner on the glass, not in the file. The text share carries the same
  hadith, rubric first (owner decision, 1.4; 1.2; 1.1; 1.0; 0.7; 0.6 made a set).
- **Contents**: the sheet that holds the four doors (the two collections, Last
  Read, and Saved), then a book's chapters, one level at a time. It opens on
  the reader's own collection, with the four doors as the first thing; the four
  doors wear the collections' full names and wrap to a second line when a
  phone cannot hold them, and a tablet centers them. No door hides behind a
  sideways scroll. It has no visible title and no search glyph; a book's
  chapters keep the book's name as a small level label, and the current book
  and chapter are marked (owner decision, 1.2; 1.1; 0.9; 0.8; 0.7).
- **Last Read**: the reader's last 20 places, newest first, kept on the phone
  as references. A row names the collection and the number as one citation,
  then the book, on one line, then previews the first lines; the current place
  is marked. Tapping the current row leaves the page where it is; the others
  open at their first line (owner decision, 0.8; 0.7).
- **Saved**: the hadith the reader kept, newest first, inside Contents. A row
  is the same place row as Last Read's and carries no bookmark: the way to
  unsave is on the hadith's own page, and Undo follows (owner decision, 0.8;
  0.7).
- **the text button**: `ui`'s one shape for a word that acts. A heading, a
  name, or a label is bare type; a word that answers a touch is a 40 dp pill
  inside a 48 dp target, a chosen tab among words wears the accent's wash and
  its words, and the share sheet's image act is the app's one solid field, in
  the accent; a row that answers a touch carries a chevron (owner decision,
  1.1; 1.0; 0.9; 0.8; 0.7; 0.1).
- **the first paint**: the paper page the reader sees while the database is
  copied, once per install and once per content update.
- **the fixture**: the small database `tools` builds from the JSON under
  `tools/src/test/resources` so the app can be built and tested before the
  full content is fetched. The **development database** is its large sibling,
  built by `tools build --dev` from the two public JSON sets for the owner's
  machine. Neither is ever shipped: `checkdb` fails a release build over
  either (owner decision, 0.1).

## Traps

- **A chapter's introduction is in the chapters endpoint, not on the hadith.**
  A hadith row carries its chapter's title but not the chapter's opening, so a
  pipeline that reads only the hadith files has every chapter and not one
  introduction. `tools` reads `chapters-<collection>-<book>.json` by chapter
  id, keeps the paragraphs, and the reading draws them inline on the chapter's
  first page, one step under the reading. A collapse would be a second state
  over an absolute saved offset, and the reader's place would move when it
  closed (owner decision, 1.2).
- **A periodic request's first run is not its initial delay.** WorkManager runs
  the first period at `initialDelay + interval - flex`, so a day-long request
  with a fifteen minute flex arms its first morning 23 hours 45 minutes after
  the hour asked for, and a launch that replaces the work restarts that clock:
  a reader who opens the app once a day never receives one. The daily hadith
  carries no flex for this reason, and its launch re-anchor stands back from a
  run that is owed or running, because REPLACE cancels what it replaces (owner
  decision, 1.0; 0.9 asked for the flex, and the notification never came).
- **A launcher draws the inner 72 of an adaptive layer's 108 units.** A
  foreground drawn on the store icon's own grid arrives at 1.5 times the
  store's proportion, its shoulders against the mask. The foreground is drawn
  at 72/108 about the canvas center, from the same arch and the same stadium
  the store icon draws, and `LauncherIconTest` reads the generated vector and
  measures it. The 1.1 arch is 44 by 58.3 of the store's 108 units, a tenth
  larger than 1.0 and still inside the 66 unit safe circle (owner decision,
  1.1; 1.0).
- **A notification mark is a silhouette, not a line drawing.** The 1.0 small
  icon was an outline of the arch with the chapter's rule across its middle;
  at 24 dp the outline's two legs and the bar read as the letter A, and the
  art filled only 37 percent of the box. The mark is one solid arch, no bar,
  20 by 21.5 of its 24 units, on its own 24 unit grid, and `LauncherIconTest`
  holds it (owner decision, 1.1).
- **A bar's own height is its row, never the padded box minus a raw inset.**
  The navigation inset can be consumed before the bar (the reading's status
  padding, a sheet, a dialog), so `navigationBarsPadding()` measures zero
  while `WindowInsets.navigationBars` still has the raw height. The 1.0 bar
  subtracted that raw inset from the padded box; with 3-button navigation the
  row measured 126 px and the inset 126 px, `ownHeightPx` became 0, and no
  backward drag could reveal the bar. Measure the row, and keep the nav band
  as the bar's second child (owner decision, 1.1).
- **A ripple is clipped by the clip before it, never by the shape painted after
  it.** `.clickable().clip(shape)` is a rectangle flash on a rounded row, so
  `.clip(shape)` belongs before `background` and the interaction; and a 48 dp
  target under a 32 dp chip paints a 48 dp ripple. The settings scale segments
  and theme swatches put the selection on the 40 dp shape, not the 48 dp row,
  the sheet's handle target is its 48 dp mark, and the search filter is the
  text button rather than a shape of its own (owner decision, 0.8; 1.1; 1.0).
- **Material's sheet owns the bottom inset, and a body must not scroll under
  it.** Material3 1.5 pads a modal sheet's content by
  `BottomSheetDefaults.modalWindowInsets` and consumes it, so an app
  `navigationBarsPadding()` inside a sheet measures zero; applied inside a
  `verticalScroll` it is worse than useless, because the scroll's viewport then
  runs to the glass's edge and the last line passes under the gesture bar. The
  inset belongs to the sheet's edge, before the scroll, and the prose sheets
  open expanded. A partially expanded sheet does not clear the bar: the hour
  picker at 1.0 opened half expanded and its last row sat under the gesture
  bar even at the end of a scroll, so a sheet that owns a control opens
  expanded and a scrollable body keeps its own raw navigation clearance
  (owner decision, 1.1; 1.0).
- **A list's air is one number.** A place, a result, a book, and a chapter are
  rows of one list: `Space.listGap` is the air between two of them, and each
  row carries one padding, so no list invents its own rhythm. A list of rows
  with only their own 6 dp between them reads as one wall of text, which is
  what Last Read and Saved were (owner decision, 1.0).
- **Sunnah.com's numbering has suffixes, and they are the number.** Sahih
  Muslim runs from 1 to 3033 with a, b, c, and more on a number that carries
  several narrations; Sahih al-Bukhari has a few (`402b`, `690b`). The number
  is stored and shown as a string, verbatim, and ordered by its position in
  the book, never by the digits alone.
- **An in-book number is a book's own count, and the introduction has no book
  number.** Sunnah.com's in-book reference counts within the book; it is not
  the collection's number, and it is not the old USC-MSA number. The Muslim
  introduction is `Introduction, Narration n`, and its book number is 0, so a
  format that prints `Book 0` is wrong. The app's `in_book_number` is the row's
  position in its book, dense 1..N, and `checkdb` holds it (owner decision, 1.4).
- **The public hadith datasets are not the text.** `fawazahmed0/hadith-api`
  renumbers Sahih Muslim from 1 to 7563 and leaves 203 of its English
  narrations empty; the Hugging Face set tagged MIT lacks 311 numbers of
  Sahih al-Bukhari. Neither is shipped, and neither is a source for the
  reading: the reading's text is built from Sunnah.com's API, and the optional
  explanations are a separate table from HadeethEnc (owner decision, 1.3; 0.1).
- **A book's page size is what the gateway takes.** Book 16 of Bukhari answers
  504 at 25 and 100 rows and 200 at 10; a page that fails abandons that attempt
  and the book starts again one size down.
- **Sunnah.com's plan is part of the pipeline, not a promise.** The plan allows
  five requests a second and five thousand a day. `tools fetch` paces itself
  at one request every 500 milliseconds and keeps its day's count in
  `content/raw/sunnah/usage.json`, refusing the day's work at 4500 rather than
  earning a 429. The key lives in `SUNNAH_API_KEY`, never in a file, and the
  cache is refreshed at least monthly, as Sunnah.com asks (owner decision, 0.1).
- **The gateway times out on big pages.** A book is fetched at the largest page
  size it takes whole (25, then 10, 5, 1); a page that fails abandons that
  attempt and the book starts again one size down. This is why the fetcher is
  not a single loop.
- **A chapter's structure comes from the hadiths, not from the chapters
  endpoint.** Sunnah.com's chapter list does not hold every chapter its
  hadiths name (2,577 of them at 0.1), so `tools` builds the chapters from the
  `chapterNumber` and `chapterTitle` each hadith carries. A chapter whose page
  is only an introduction has no narration and is not in the reading.
- **A chapter may have no title.** Sunnah.com's Revelation 2 to 6 carry an
  empty English title and the Arabic "باب", in the chapters endpoint and in
  the hadiths alike. The row shows the chapter's number and its first
  narration, never a title borrowed from another dataset (owner decision,
  0.8).
- **A combined number is one narration, not a gap.** Sunnah.com writes
  "299, 300, 301" as one `hadithNumber`; the pipeline keeps that whole string
  in `hadith.number`, and `hadith_alias` maps each name to it. The 305 Bukhari
  and 16 Muslim numbers the old verification called unused were aliases: 305
  Bukhari and 14 Muslim fold into another row, and 0 and 2 are true gaps. A
  reader who types the second number must land on the row that carries it, or
  the reference system has lost a name the source published (owner decision,
  1.3).
- **A number another edition prints is not this book's number.** The two
  Sahihs have several numbering schemes: a hadith numbered 1824 in one
  edition can be a different book in another. The app keeps Sunnah.com's
  numbering and never borrows a text for a number from a different scheme
  (owner decision, 1.3).
- **A placeholder title is not a title.** The source leaves some chapter
  titles empty; the pipeline used to fill them with "Book N". The database
  now keeps the empty title, and the reading draws the app's own "Chapter N"
  or "Introduction". `checkdb` fails a release build over `title_en = 'Book '
  || book_number` (owner decision, 1.3).
- **HadeethEnc's workbook has no reference; its card does.** The versioned
  English workbook carries the explanation and benefits but no Bukhari or
  Muslim number. `tools explanations` reads each row's own card for its
  `reference` lines, then `build` maps those numbers to `hadith.sort`. The
  explanation is a separate table and sheet, never a change to the reading.
  The English workbook is 1.25.0: 2,328 rows, 1,692 matched (owner decision,
  1.3).
- **Kitab's Semibold cut is a subset.** It lacks the Prophet glyph and some
  Latin marks that the Regular and Bold cuts carry. The chapter head uses the
  Bold cut; a future face change must be proved against every chapter title
  before it ships (owner decision, 0.8).
- **A chapter id is unique only inside its book.** Every book of Bukhari has a
  chapter `1.00`; a map keyed by the id alone silently loses chapters.
- **The app replaces its database when the content's version changes,** not
  only when the app's version code does: `content/manifest.json` travels in
  the assets and the copy compares its `contentVersion`.
- **The read date is the cache's, not the build's.** `content/raw/sunnah/read-at.txt`
  is written when a fetch ends; `Build` records it as the manifest's `readAt`,
  and the database's `built_at` stays the build time. A rebuild from the cache
  must not claim a newer reading than the one that happened (owner decision,
  0.8).
- **The API's body is HTML, and so is a title.** Every `body` arrives in
  `<p>` elements, some chapter titles wrap a Quran verse in an anchor, and
  three Sahih Muslim book names arrive with italics (`The Book of <i>Zuhd</i>
  ...`): the pipeline turns each element into a paragraph, strips the tags
  from a chapter or book title with the same extraction, and keeps the text,
  the ﷺ glyph included, exactly as it came. A title that reaches the database
  with its markup prints "a >" and a URL, or a literal `<i>`, in the reading,
  in search, and on the share card. `checkdb` fails a book or chapter title
  that still carries markup. The chapter titles were rebuilt on 10 December
  2026 (`content-228e5114132b`); the book names on 11 December 2026, at no
  request to Sunnah.com, and republished as `content-ea9e524fed1d` (owner
  decision, 0.9; 0.6).
- **The API's Quran editor marker is not the text.** The Arabic body carries
  square-bracket markers such as
  `[quran sura="96" aya_start="1" aya_end="3"]`; the pipeline removes the
  marker and keeps the verse and its quotation marks. `ParagraphsTest` pins
  the removal, and `checkdb` and `verify` fail if one reaches the database.
  The removal is narrow, because the English's `[the Prophet]` is the
  translation's own text (owner decision, 0.8).
- **The search index is built by `tools`, in the app's own normalizer.**
  The normalizer lives in `core`, and `tools` and the app both call the same
  code; a second copy would drift and the index would stop matching.
- **A page is a sort, not a row.** The pager's index is
  `sort - firstOf(collection).sort`, because a collection's sorts are
  contiguous and `hadithAt(sort)` is a primary key lookup. A page that is
  still being read is drawn as paper, never as a spinner, and the reader's
  place is the settled page, not the first pixel of a window (owner decision,
  0.6; 0.4 read the place from a window that no longer exists).
- **A collection's count is its books' sum, not a scan.** Counting
  hadiths by reading the text table measured 2.4 seconds on the first frame;
  `count` now sums `book.hadith_count`, and `firstSort` is the books'
  minimum `first_sort`. The content gate keeps the book counts and the rows
  in step (owner decision, 0.6).
- **A sheet's Back is the library's, and a level inside the sheet is the
  app's.** M3 1.5's `BottomSheet` registers its own predictive back and hides
  the sheet; an app `BackHandler` in the sheet content, enabled only while a
  nested level is open, takes Back first and returns to the level below. The
  0.6 failure came from `shouldDismissOnBackPress = false`, which takes the
  library's handler out and leaves Back with nowhere to go: keep it true. The
  Quran app on the same material3 and Compose versions proves the pattern
  (owner decision, 0.9; 0.6).
- **`open()` clears the sheet stack, so Back needs a return target.** A
  hadith opened from Contents or Search closes the sheet and sets
  `Sheet.None`; without `returnSheet`, the phone's Back finishes the Activity.
  The target is one shot, and Search returns without taking the keyboard
  (owner decision, 0.8).
- **A shaped background does not clip the ripple.** `Modifier.background(shape)`
  paints the shape, but the clickable's indication is the layout's rectangle
  unless the node is clipped first. `.clip(shape)` belongs before `background`
  and `clickable`; the text button and every rounded row depend on it (owner
  decision, 0.8).
- **A span's background is a rectangle.** `SpanStyle(background = ...)` paints
  a box per line with square corners; a rounded wash has to be measured from
  the laid out text and drawn behind it. `Snippet` draws one rounded box per
  line from `TextLayoutResult`, and the found word keeps its Medium weight
  (owner decision, 0.9).
- **The share card's leading is not a multiplier.** `StaticLayout`'s
  `setLineSpacing` adds to the face's own line box, and Kitab's is tall: a
  1.75 multiplier opened the card into a field of gaps the reading never
  showed. The extra is measured against the paint's font metrics (owner
  decision, 0.6).
- **A single image is not a single bitmap.** The longest narration is 31,889
  characters; at the card's default 64 over 40 it would be a 1080 by roughly
  58,000 bitmap, about 250MB, and an out-of-memory error. `ShareCard` measures
  the page down to a 28 over 18 floor and writes the PNG in 512-row bands, so
  the app holds one tile and the file is still one image. The card is tall;
  a feed app may downscale it, which is why Share as text exists. Never split
  it back into a set to make a feed happy (owner decision, 0.7).
- **The last read list is a history, not a position.** `FastStore.setLastRead`
  writes the page's offset for the page the reader is on and the last 20
  distinct references for Last Read; the list is newest first, deduped, and
  capped. The current row must return to the offset, and every other row must
  open at its first line. `historyAfter` is the pure list rule and has its own
  JVM test (owner decision, 0.7).
- **A source wrap is not a paragraph.** Sunnah.com's HTML wraps its lines
  inside a p, and a br is a real break. The pipeline collapses whitespace
  inside a p, turns a br into a single newline, and joins paragraphs with a
  blank line; the app splits on the blank line alone. Before 0.5 the database
  kept every wrap as a newline, and the reading drew 16,900 visual paragraph
  gaps that were not paragraphs. `tools verify` counts the source's breaks
  against the database's, and `ParagraphsTest` pins the reading (owner
  decision, 0.5).
- **A decision tag broken across two lines fails the gate.** `DecisionTagTest`
  reads `owner decision, <version>` as one string, so a wrapped comment that
  leaves the version on the next line is a red build. Keep the version on the
  same line as the words (owner decision, 0.5).
- **The source writes numbers a parser must not reject.** 381 numbers hold a
  comma, a slash, or a hyphen (`1008, 1009`, `1697/1698a`, `5709-5712`);
  `Reference.parse` accepts any printable text after the colon, and `data`'s
  test round-trips every row (owner decision, 0.3).
- **The gates replace the pinned database with the fixture.** The first step
  of `build.yml` is `build --fixture`, and it writes `content/hadith.db` and
  `content/manifest.json`, so a run that mirrors the gates locally leaves
  `pin --check` failing until `bash scripts/content.sh` puts the proved
  database back. `checkdb --release` refuses the fixture either way (0.5).
- **A green baseline-profile task is not a profile.** `:app:generateBaselineProfile`
  installs a non-minified release build signed with the upload key. A
  debug-signed install on the emulator is refused with a signature mismatch,
  the collector runs no test, and the plugin removes the source profile while
  Gradle still reports success. Read the task's output for "No baseline profile
  rules were generated", and check
  `app/src/release/generated/baselineProfiles/baseline-prof.txt` in `git diff`
  before the tag. Reinstall the upload-key build first (uninstalling the debug
  app, and with it the reader's saved data, which is the owner's call), and cut
  the profile before the bundle (owner decision, 0.9).

## The content a release carries, and the budget it costs

Sunnah.com's API is a library with a daily allowance, not a build resource.
Its plan allows five requests a second and five thousand a day; the last full
fetch spent **3,405** requests on 9 December 2026, recorded in
`content/raw/sunnah/usage.json`, so budget about 3,400 and leave about 1,600.
The 1,733 once written here was the ideal page count, not the spend. The
allowance is shared by every machine that carries the key, so it is gone the
moment one of them spends it, and a fetch that starts without it dies halfway
with 429s.

**The rules, in the order they bind.**

1. **The day's budget is a hard constraint.** It is not an inconvenience to
   work around. Before any fetch, read `content/raw/sunnah/usage.json` for what
   this machine has spent today, and say plainly what the fetch will cost and
   what will be left. If the budget is short, stop and say so; never start a
   fetch that will die halfway.
2. **A release never fetches.** The signed-bundle job downloads the database
   the project published, checks its hash against the pin, and stops if they
   differ. There is no fallback to the API, no retry that becomes a fetch, and
   no "just this once".
3. **A fetch is a refresh, done on its own.** It is the `refresh` job, run by
   hand, at the plan's pace (`tools fetch` paces itself and stops at 4,500
   requests a day rather than earn a 429). It proves the pages, prints the pin
   the new content would carry, and publishes nothing. A release is built from
   what the refresh proved, never during it.
4. **The pin is the contract.** `content/pin.json` names the content release's
   tag, the database's SHA-256, and its size. `scripts/content.sh` downloads
   the asset and verifies both; `tools pin` prints a pin from the built
   content; `tools pin --check` compares the file on disk with the pin. A
   release with a different hash is a red build, not a warning.

**Where the content lives.** The database is a release asset under a tag named
by its own hash (`content-<first 12 of the hash>`), with its `manifest.json`
and its `.sha256`. It is not committed: a fifty megabyte binary in the tree
would be paid for on every clone forever. `content/raw/` is local and
gitignored; it is the provenance of a build, never an input to another one.

### The monthly refresh: full, budgeted, and a task

Sunnah.com asks for the data to be refreshed at least monthly. The refresh is a
**full** one, every month, of the whole corpus. A corrected typo changes no
count, so a check of totals or per-book numbers cannot see it, and one wrong
word in a hadith is not worth saving half of a day's allowance for. The
whole corpus cost **3,405 requests** when it was last measured, on
9 December 2026, against a plan of **5,000 a day**, so the full refresh is
affordable once a month and is the routine; there is no counts-only probe, no
"nothing changed" early exit, and no partial refresh.

**How it is forced.** `tools fetch` never re-asks a file it already has, which
is what makes an interrupted fetch resumable. The full refresh is therefore
`tools fetch --full`: one named flag that asks again for every collection,
every book's chapters, and every book's hadiths. The cache is never moved
aside by hand.

**The budget is checked before the first request.** Read
`content/raw/sunnah/usage.json` for the day's spend and say what the refresh
will cost (about 3,400) and what will be left (about 1,600 of the 5,000 plan;
the tool stops itself at 4,500). If the day cannot cover it, stop and say so;
never start a refresh that will die halfway. The allowance resets at the start
of each calendar day, by the local date, and an interrupted refresh resumes the
next day with the same command.

**When it is due.** `content/pin.json` carries the content's version, and
`tools pin` prints its age and the date the next refresh falls due (thirty
days after the version's own date); a version older than a month is due. This
is a task someone runs, not a background hope: a session that finds it due says
so before doing anything else.

**Where it runs.** On the owner's machine, because publishing the new database
means writing a release asset, and the build workflow holds read permission
only. The workflow's `refresh` job is a rehearsal: it fetches, builds, proves,
and gates, and it publishes nothing. Widening the workflow's permission to let
CI publish was considered and refused; the narrow path is the owner's own
machine, where the pin is updated too.

**What a refresh cannot yet do cheaply.** The API sends no validator. A 200
for `collections/bukhari` and a 200 for a book's first hadiths page, read on
10 December 2026, carried no `ETag`, no `Last-Modified`, and no
`Cache-Control`, and `If-Modified-Since` was ignored with the full body coming
back as a 200. A conditional refresh is impossible until Sunnah.com offers a
validator, so every refresh reads every page (owner decision, 0.5).

**A session that means to build a release** checks `tools pin --check` first.
If it says ok, the content on disk is the content the release carries, and the
build can go straight to the bundle; if the tree has no database, run
`bash scripts/content.sh` and it will be there, verified, without a single
request to Sunnah.com.

## Verify

```bash
./gradlew :core:test :tools:test :data:testDebugUnitTest :ui:testDebugUnitTest :feature-reading:testDebugUnitTest :feature-search:testDebugUnitTest :feature-browse:testDebugUnitTest :feature-settings:testDebugUnitTest :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
./gradlew :tools:run --args="checkdb"        # the content gate build.yml runs
./gradlew :tools:run --args="search"         # the searches build.yml runs
./gradlew :tools:run --args="help"           # the content pipeline, every step
./gradlew :tools:run --args="cards --check"  # the store cards, after the frames are captured
./gradlew :app:connectedDebugAndroidTest   # the owner's emulator, never a gate
./gradlew :app:generateBaselineProfile     # the owner's emulator, on the upload-key install, before the bundle
```

The speed gates are measured on the owner's emulator against the development
database with `adb shell am start -W` and `adb shell dumpsys gfxinfo
io.github.muntasimulhaque.hadith framestats`, and the numbers go into the
release notes of the version that first meets them.

## Release

A release is three steps and no more.

1. **Gates.** The `gates` job of `build.yml` is the release gate: the whole
   JVM suite, `checkdb`, `search`, lint, and `assembleDebug`, run locally with
   the commands in Verify. Nothing else gates a release.
2. **Version and record.** `versionCode` by 1, `versionName` up one tenth
   within the major line. Write the release notes in `RELEASES.md`, newest
   first; the hand-off record follows the run, in the same section.
3. **Tag and hand over.** Push to `main` runs the gates. A tag `v<version>`
   (or a manual dispatch) runs the bundle, and it never calls Sunnah.com: it
   downloads the database the project published as a release asset named by its
   own hash, checks that hash against `content/pin.json`, and stops with both
   numbers in the message when they differ. The signing, `jarsigner`'s own
   verdict, and the bundle's SHA-256 follow. The live fetch lives in the
   `refresh` job alone, run by hand, because a release that re-downloads the
   corpus spends the API's day and cannot be repeated (owner decision, 0.1). From the newest green run on `main`, download
   `hadith-signed-aab` into `play-store/aab/` with its `.sha256`, and give the
   store note in the hand-over message itself, every time a bundle is
   delivered, as bare paragraphs under 500 characters: no quotation marks, no
   markdown, no bullets, no code fence, and no label characters around it,
   because the store's field renders none of them and a pasted pair of quotes
   is a defect in the listing (owner decision, 0.1). Signing is proved by
   `jarsigner`'s words and its certificate SHA-256, never by exit code alone.
   After the owner says the bundle is submitted for Play review, delete the
   staged `.aab` and its `.sha256` from `play-store/aab/`; the record in
   `RELEASES.md` keeps the run and the hash, and the same bytes remain
   downloadable from that run by their hash (owner decision, 0.7). This path
   holds while every database the app carries is public, which it is.

When a visible surface changed, capture the eight frames on the three
form factors by hand, compose the cards, and commit both sets:

1. Phone: `quran_phone`, 1080 by 2280.
2. 7 inch: `quran_tablet7` with `adb shell wm size 1200x1920` and
   `adb shell wm density 320`, the same 600 dp page.
3. 10 inch: `quran_tablet10` stood up in portrait with
   `adb shell settings put system accelerometer_rotation 0` then
   `adb shell settings put system user_rotation 1`, 1800 by 2560. Set the
   rotation after the first unlock and check the capture is 1800 by 2560: the
   AVD can return to auto-rotate as it settles, and a 2560 by 1800 frame is the
   landscape one.

On the 10 inch, disable the Google app for the capture
(`adb shell pm disable-user --user 0 com.google.android.googlequicksearchbox`);
its Assistant panel is not the app and never reaches a card. The cards drop
each form's system bar: the phone's 3-button bar is 126 px and the tablets'
gesture bar 48 px.

Each frame is `adb exec-out screencap -p > play-store/frames/<form>/<name>.png`.
The eight are `01-reading`, `02-search`, `03-contents`, `04-chapters`,
`05-saved`, `06-daily`, `07-night`, and `08-share`, and the listing carries
their words. Then `./gradlew :tools:run --args="cards"` writes
`play-store/screenshots/<form>/`, and
`./gradlew :tools:run --args="cards --check"` proves the committed set. Read
the cards, and commit the frames and the cards. When no visible surface
changed, the committed sets stand.

The baseline profile is cut before the bundle, from an install signed with the
upload key, and the task's output and the profile file's diff are read. Every
release cuts it, starting with 1.1: the rules are method names and they rot
exactly where the code moves (the profile cut at 0.5 lost 1,490 rules and
missed 1,554 across 0.6 to 1.0, 6.4 and 6.7 percent of it), and a cut that
finds nothing prints zero in its own comparison block, which is evidence
rather than a guess. A release's notes record the rule count and that
comparison. A debug-signed install is refused; the task can finish green with
no rules and remove the source profile (see the trap below).

## This machine

- Every Gradle call begins with
  `export JAVA_HOME="/c/Program Files/Android/Android Studio/jbr"`. It is the
  only JDK here. `local.properties` holds `sdk.dir` and is gitignored.
- `gh` is authenticated. The upload keystore lives in the owner's vault
  outside the repository, and `app/build.gradle.kts` probes for it; CI signs
  from the repository's four secrets and never from the vault. The probe finds
  it on this machine, so the release build is signed here and a baseline
  profile can be cut here: `./gradlew :app:signingReport` prints the release
  store's path, and no session may report either as impossible without running
  it.
- Close every emulator when the work on it is done: `adb emu kill`, and
  `adb devices` must be empty at session end. An AVD left running is a machine
  the next session did not choose to start.

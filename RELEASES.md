# Release notes

Every release of Hadith: The Prophet's Guidance, newest first, the current
release included. The reason a decision was made lives in the KDoc beside the
code it decided, tagged `owner decision`, and in `git log`.

## 1.4

**1.4 names a hadith the way it is cited, and the collection's name is the grade.**

**The citation comes first.** The page's head, the share card, and the text
share now read `Sahih al-Bukhari 8 · Belief (Book 2, Hadith 1)`. The
collection-wide number is attached to the collection; the book's own number is
in parentheses after the book's name. The old head put the collection-wide
number after the book with the word `Hadith`, which read as a book-local
number: on Bukhari 8 the book's own number is 1, not 8.

**The grade is the collection's name.** Both books are Sahih throughout, as
Sunnah.com records them, so the share card no longer ends with a separate
`Sahih` and the reading still prints no grade. About says it, and the
explanation sheet keeps HadeethEnc's own grade.

**The in-book number is held.** Every book's in-book numbers are 1 to N, and
`checkdb` refuses a release database where they are not. The Muslim
introduction is `Introduction, Narration n`, never `Book 0`.

**The content.** `2026.12.12.4`, the same database and the same pin
(`content-4ff65d55b0db`); no fetch.

**The store set.** The eight frames and eight cards were captured at 1.4 on the
three AVDs, phone, 7 inch, and 10 inch, after a clean install of the
non-minified release. The 06 frame on each form shows the hour picker at 7 AM.
The set is committed with the cards, and `tools cards --check` passes.

**The hand-off.** Run 48983801752, tag `v1.4` at dbed2d1.
`play-store/aab/hadith-1.4.aab`, **19,623,705 bytes**, SHA-256
`0fcabe1863d4b4d018384f56b9f8a7469a4c9b753d5c27c0c91d1b0dfc2ba223`, and
`jarsigner` says `jar verified.`; the signer's certificate SHA-256 is
`53:7D:09:D2:03:00:12:9E:97:3B:79:45:31:6B:FE:24:CF:AD:CF:BC:77:EE:C5:22:9C:BF:30:17:0D:9D:E5:21`,
the same upload key as 1.3. The bundle's gate ran against the pinned content
downloaded by hash (`4ff65d55b0db`), 54,734,848 bytes, never the API.

**The store note.**

The page and the share card now name a hadith the way it is cited: Sahih al-Bukhari 8, with the book and its own number in parentheses. The grade is the collection's name, so the card no longer repeats Sahih, and the Muslim introduction reads Narration 1, not Book 0.

## 1.3

**1.3 folds the combined numbers, names every chapter, and offers HadeethEnc's
explanation.**

**A combined number is one narration.** Sunnah.com writes one narration under
several numbers, as `299, 300, 301`; the reading already kept the whole string,
but a reader who typed the second number could not land on it, and the
verification called the aliases unused. The database now has a `hadith_alias`
table, the reader's reference resolves any name in the string, and
`content/verification.md` separates the numbers the source folds into a combined
narration, 305 in Bukhari and 14 in Muslim, from the numbers it neither
publishes nor combines, 0 in Bukhari and 2 in Muslim. The 305 Bukhari numbers
were not lost hadiths. The two Muslim numbers, 1824 and 2483, are the source's
own numbering gaps; another edition's 1824 is a different book, and the app does
not borrow a text across numbering schemes.

**A placeholder title is not a title.** The source leaves 67 chapter titles
empty; the pipeline had filled them with `Book 65`. The database now keeps the
empty title, and the reading draws the app's own `Chapter N` or `Introduction`
on the chapter's first page. `checkdb` refuses a release database whose chapter
title is the placeholder.

**The one untranslated narration says so.** Muslim 2525a has Arabic and no
English in the source. The reading now prints `The English translation of this
narration is not in the source.` instead of an empty block. `checkdb` allows
that one known gap and refuses any other.

**HadeethEnc's explanation is in.** The English workbook, version 1.25.0, has
2,328 selected hadiths with an explanation, benefits, grade, and takhrij.
`tools explanations` reads each row's own card for its Bukhari and Muslim
references; `build` maps 1,692 of them to the app's narrations. A page with an
explanation carries one quiet `Explanation` button at its foot; the sheet shows
HadeethEnc's words unchanged, its benefits, grade, references, and version. The
explanation is a separate table and sheet, never part of the reading's Arabic,
English, chapter title, introduction, or numbering. About credits
HadeethEnc.com. The workbook has no Bangla layer in this release.

**The content.** `2026.12.12.4`, read on 9 December 2026 and rebuilt from the
cache on 12 December, so no request was made to Sunnah.com. It is
`content-4ff65d55b0db`, **54,734,848 bytes**, SHA-256
`4ff65d55b0db4aa333e2b855611e4557634772b924c96dd62fbdec35636eba8f`. The database
grew 3,723,264 bytes, 7.3 percent, almost all of it the explanation table. The
source reports 7,291 Bukhari records and 7,470 Muslim records; it makes 7,277
and 7,459 available, so 14 and 11 are not served. The verification records both.

**The baseline profile is cut at 1.3.** The cut on the owner's emulator wrote
21,791 rules: 125 added and 294 removed against the 1.2 profile's 21,960 (0.57
and 1.33 percent), 21,666 unmodified (98.10 percent). The task printed its
startup-only warning, which is not the no-rules trap, and the profile file
carries the rules.

**The store set is recaptured on the three AVDs.** The eight states are the
same. The 10-inch reading and night cards show the new `Explanation` button,
because that form's whole page fits the glass; the Last Read cards show the
three places the capture visited. The set is the eight frames and eight cards
for each form.

**The hand-off.** Run 48956743968, tag `v1.3` at b81ff1c.
`play-store/aab/hadith-1.3.aab`, **19,623,131 bytes**, SHA-256
`04ca4ba7fc617afddb76f4436f233ade745c34ad6dddf5bdcad3f831c0ac193a`, and
`jarsigner` says `jar verified.`; the signer's certificate SHA-256 is
`53:7D:09:D2:03:00:12:9E:97:3B:79:45:31:6B:FE:24:CF:AD:CF:BC:77:EE:C5:22:9C:BF:30:17:0D:9D:E5:21`,
the same upload key as 0.1 to 1.2. The bundle's gate ran against the pinned
content downloaded by hash (`4ff65d55b0db`), 54,734,848 bytes, never the API.
The bundle carries the 21,791 rule profile cut before it. The store set was
captured at 1.3 on the three AVDs, eight frames and eight cards each, and is
committed.

**The speed gates.** The captures ran on the software GPU, and the first-run
and cold-start numbers from that emulator are not a hardware-accelerated
measure; no speed claim is made for 1.3 here. The phone's first run after the
clean install measured 3.97 seconds, the 7-inch 4.61 seconds, and the 10-inch
8.19 seconds; the 10-inch AVD is the outlier. The owner's device measure
remains the gate. The Bangla layer is not in this release.

**Submitted.** 1.3 went to Google Play for review on 12 December 2026. The
staged `.aab` and its `.sha256` have been removed; the record above stands, and
the same bytes remain downloadable from run 48956743968 by their hash.

## 1.2

**1.2 gives the card its corner, the doors their second line, and the page its
chapter introductions.**

**The share card's head is centered.** The card's rubric, `Sahih al-Bukhari ·
Belief · Hadith 8 · Sahih`, was aligned to the left; it is the reading's own
head read at the card's scale, and the reading's head is centered. The card's
layout now uses the reading's no-break middots and keeps `Hadith 8` whole, so
a long book wraps on centered lines and no line opens with a separator. The
text share keeps plain spaces, where a message bubble needs its own wraps.

**The preview wears the card's corner.** The 16 dp corner was on the
letterbox around the card, so the card itself stayed a square-cornered
rectangle. The corner is now on the box that has the card's aspect ratio, and
the 16 dp is a glass measure, not a card measure: the shared PNG stays square,
because a page does not carry a transparent corner into another app.

**The four doors never hide.** Contents' doors were a sideways scroll that
left the last door off the glass with no sign that it was there; on the 1.1
phone, Saved read `Sav`. They are now a wrapping row: all four are always
composed, the phone folds to a second line and a tablet keeps one, and the
chosen door no longer needs a bring-into-view call.

**The translation switch says the translation.** The row no longer names
English; it says `Show the translation`, with `The translation appears under
the Arabic.` The language belongs to the content, and a second one can arrive
without renaming the control.

**The chapter introductions are in.** The API carries the author's own
opening for a chapter in the chapter endpoint, not on the hadith; the
pipeline had been reading the titles and dropping the introductions. It now
reads `chapters-<collection>-<book>.json` by chapter id and keeps the
paragraphs, 531 introductions in the reading, 530 in Bukhari and one in
Muslim. The reading shows them on the chapter's first page, under the title,
one step under the reading, after a quiet label, in Arabic and the English
translation the reader's switch already governs; the page is still one
hadith, and the share card, the daily deck, and the search index carry the
hadith and not the introduction. The source has 41 more introductions on
chapters whose page has no narration; those chapters are not in the reading,
and `content/verification.md` says so. The introduction is always inline, not
a reveal: the saved offset is absolute, and a block that opened and closed
would move the reader's place under the text. The first page of each chapter
with an introduction is longer, and the saved places on those pages shift
once when the database is replaced.

**The content.** `2026.12.12.1`, read on 9 December 2026 and rebuilt from the
cache on 12 December, so no request was made to Sunnah.com for this release.
It is `content-58eb38d913c8`, **51,011,584 bytes**, SHA-256
`58eb38d913c8bff367a6b2b329ff51a2a6f428112190f53eb63eaa07827eafc5`. The
database grew 434,176 bytes, 0.86 percent. The manifest and audit count the
introductions, and `checkdb` refuses a release database with none, a title or
an introduction that still carries markup, or an editor marker in one.

**The baseline profile is cut at 1.2.** The cut on the owner's emulator wrote
21,960 rules: 77 added and 82 removed against the 1.1 profile's 21,965 (0.35
and 0.37 percent), 21,883 unmodified (99.28 percent). The task printed its
startup-only warning, which is not the no-rules trap, and
`app/src/release/generated/baselineProfiles/baseline-prof.txt` carries the
rules.

**The store set is recaptured on the three AVDs.** The eight states are the
same; Contents shows the wrapped doors, the share sheet shows the centered
rubric and the rounded preview, and the reading shows a chapter's
introduction. The 01 card's alt text says the chapter's opening, and the 06
card's says the hour picker it draws.

**The hand-off.** Run 48935368800, tag `v1.2` at 4940ad7.
`play-store/aab/hadith-1.2.aab`, **19,065,931 bytes**, SHA-256
`6a90c7c96bbbcfa9b80278c84e097a07a688ac29b4205d179e631df224adb359`, and
`jarsigner` says `jar verified.`; the signer's certificate SHA-256 is
`53:7D:09:D2:03:00:12:9E:97:3B:79:45:31:6B:FE:24:CF:AD:CF:BC:77:EE:C5:22:9C:BF:30:17:0D:9D:E5:21`,
the same upload key as 0.1 to 1.1. The bundle's gate ran against the pinned
content downloaded by hash (`58eb38d913c8`), 51,011,584 bytes, never the API.
The bundle carries the 21,960 rule profile cut before it. The store set was
captured at 1.2 on the three AVDs, eight frames and eight cards each, and is
committed.

**Submitted.** 1.2 went to Google Play for review on 12 December 2026. The
staged `.aab` and its `.sha256` have been removed; the record above stands, and
the same bytes remain downloadable from run 48935368800 by their hash.

## 1.1

**1.1 gives the page back to the reader: the bar follows the scroll, the head
wraps, and the store carries three forms.**

**The bar follows the reader's hand.** The reader's drag spends the bar in
both directions: a forward drag shrinks the row before the page moves, and a
backward drag brings it back before the text moves; a page turn is an arrival
and stands the bar, and a tap on the page, or the page's "Show the bar"
action, brings it back. A bar whose row was measured from a padded box minus
the navigation inset had no travel at all on a 3-button phone; the row is
measured as itself now, and the navigation band is the bar's own child. This
is the Quran app's bar rule, at the foot.

**The running head is one centered line that wraps.** A long book no longer
ellipsizes its title and pins the number at the far right: the whole head is
one centered string, the spaces around its middots are no-break, and the
number is never split. `Sahih al-Bukhari · Military Expeditions led by the
Prophet (pbuh) (Al-Maghaazi) · Hadith 3951` takes the lines it needs.

**Contents wears the full names and scrolls when it must.** The two
collections are `Sahih al-Bukhari` and `Sahih Muslim`; the four doors stand in
a row that scrolls on a phone and centers on a tablet, and the chosen door is
brought into view. The chosen pill no longer wears a ring: the accent's wash
and its words carry the choice.

**Search says less and shows more.** The field says "Search the hadith", so
it never grows to a second line. An excerpt that starts in the middle of a
hadith opens with an ellipsis, and the result rows span the glass as
rectangles, with their text on the sheet's own gutter, so no excerpt is cut by
a corner.

**The share preview is the whole card.** The sheet draws the entire card,
scaled to the glass, instead of its head; a long hadith becomes a thumbnail
and nothing is cut. The text share and the image share still carry the same
hadith.

**The settings controls keep their feedback.** The five size segments and the
three theme swatches answer the touch with their own 40 dp shape, not the
48 dp air around them; the sheet's handle is a 48 dp target around its mark.

**The hour picker opens expanded.** The daily hadith's time picker was a half
sheet and its last row sat under the navigation bar; it opens full, like the
prose sheets, and the daily offer follows.

**The mark is a tenth larger and the notification is a silhouette.** The arch
is 44 by 58.3 of the store's 108 units, still inside the 66 unit safe circle,
and the store icon, the launcher's layers, the splash, and the five legacy
tiles are one drawing. The notification's mark is one solid arch with no rule,
20 by 21.5 of its 24 units, because the 1.0 outline plus the rule read as the
letter A at the status bar's size. The arch is the bāb, the gate a manuscript
opens a chapter with; the rule inside it is the chapter's rule.

**The store set is three forms and eight cards each.** The phone, the 7 inch
tablet, and the 10 inch tablet each carry the same eight states; the raw frames
and the composed cards are committed apart, and `tools cards --check` holds
them. The cards drop each form's system bar and keep the app's own bar at the
foot. The store copy and the cards' own words are the same table in
`play-store/listing.md`.

**The baseline profile is cut at 1.1.** The cut on the owner's emulator wrote
21,965 rules: 303 added and 165 removed against the 1.0 profile's 21,827 (1.37
and 0.75 percent), 21,662 unmodified. The task printed its startup-only
warning, which is not the no-rules trap, and `baseline-prof.txt` carries the
rules.

**The content.** The pinned 1.0 database, unchanged: `2026.12.11.1`, read on 9
December 2026, `content-ea9e524fed1d`, 50,577,408 bytes. The release never
fetches it.

**The hand-off.** Run 48859230037, tag `v1.1` at 53349a5.
`play-store/aab/hadith-1.1.aab`, **18,950,206 bytes**, SHA-256
`1814ff864265e41175096a658fe5544d7d1b6f93a2c1053f7a80f790cf982c14`, and
`jarsigner` says `jar verified.`; the signer's certificate SHA-256 is
`53:7D:09:D2:03:00:12:9E:97:3B:79:45:31:6B:FE:24:CF:AD:CF:BC:77:EE:C5:22:9C:BF:30:17:0D:9D:E5:21`,
the same upload key as 0.1 to 1.0. The bundle's gate ran against the pinned
content downloaded by hash (`ea9e524fed1d`), 50,577,408 bytes, never the API.
The bundle carries the 21,965 rule profile cut before it. The store set was
captured at 1.1 on the three AVDs, eight frames and eight cards each, and is
committed.

**Submitted.** 1.1 went to Google Play for review on 12 December 2026. The
staged `.aab` and its `.sha256` have been removed; the record above stands, and
the same bytes remain downloadable from run 48859230037 by their hash.

## 1.0

**1.0 makes the app one color and one rhythm, and puts the daily hadith back on its hour.**

**One accent.** The teal was the second color and the near black was doing the accent's work: `primary` was mapped to the ink, so every chosen state wore a black field. Primary is the accent now and the ink is type only. The chosen door in Contents and the chosen filter in Search wear the accent's wash, its ring, and its words; the size segment, the hour, the theme's ring, the switch, and the saved bookmark wear it too; the snackbar and the share sheet's image act are its two solid fields. No surface in the app is filled with the ink, `NoInkFillTest` fails the build over one, and `ContrastTest` measures the new fills: paper on verdigris 7.02 to 1, the night's ground on the night's teal 9.41 to 1.

**The bar follows the turn.** A forward turn puts the foot bar away, a backward turn and every arrival bring it back, and a backward drag brings it back by hand. A forward drag is the page's own now: the bar no longer spends the first 48 dp of every scroll on a movement the eye could not see. A turn the bar's own arrows make keeps it standing, because they are the single-pointer reader's road forward.

**The launcher's mark is the store's mark.** The arch was drawn on the adaptive layer's 108 unit grid, and a launcher shows only the inner 72, so the mark arrived at 1.5 times the store's proportion with its shoulders against the mask. It is drawn at 72/108 about the canvas center now, from the same arch and the same rounded rule the store icon draws, and `LauncherIconTest` measures the generated vector and the safe circle.

**The lists breathe.** Last Read, Saved, Contents, and Search share one gap, `Space.listGap`; a place previews two lines of Arabic and one of English; a section head keeps 20 over and 6 under. The search sheet's filter is the same text button as Contents' doors, so its feedback is the pill and not the 48 dp box under it, and the rectangle ripple is gone from every row, the sheet's handle included.

**Search says less.** The three example buttons are gone. The empty state's own sentence already gives an example, and a row of pills under it was clutter.

**The share card is one rubric.** Its head reads `Sahih al-Bukhari · Revelation · Hadith 1 · Sahih`, in the page's own order, wrapping when a long book name needs it and never cut; the card carries nothing at its foot. The sheet's preview is that head, fitted to the glass, and it no longer scrolls; the text share reads the same rubric.

**The sheets end where the phone does.** About and Privacy open expanded, and the bottom inset belongs to the sheet's edge rather than to its scroll. The daily hadith is a door in Settings with its own page behind it: the switch, the hour, and the one dependency outside the app that can stop it.

**The daily hadith arrives.** A periodic request's first run is `initialDelay + interval - flex`, so a fifteen minute flex armed the first morning 23 hours 45 minutes after the hour chosen, and the launch re-anchor restarted that clock at every open: a reader who opened the app once a day never received one. The work carries no flex now, the re-anchor stands back from a run that is owed or running, and the nudge posts under one id.

**The hand-off.** Run 48777338213, tag `v1.0` at 467db66.
`play-store/aab/hadith-1.0.aab`, **18,946,512 bytes**, SHA-256
`98d78e9362fa678f2c08a2c652733b44d3d89931b5eaa92b1e99cb7b58a0c944`, and
`jarsigner` says `jar verified`; the signer's certificate SHA-256 is
`53:7D:09:D2:03:00:12:9E:97:3B:79:45:31:6B:FE:24:CF:AD:CF:BC:77:EE:C5:22:9C:BF:30:17:0D:9D:E5:21`,
the same upload key as 0.1 to 0.9. The bundle's gate ran against the pinned
content downloaded by hash (`ea9e524fed1d`), 50,577,408 bytes, never the API.

The baseline profile in this bundle is the one cut at 0.5, 21,762 rules. The
cut was not made before this tag because the session took it as blocked by the
debug-signed app on the emulator; it was not blocked. The upload key is on this
machine, `./gradlew :app:signingReport` prints the release store's path, and the
debug app only needed uninstalling. The cut was made after the tag, from the
non-minified release signed with that key: 21,827 rules, 1,554 added and 1,490
removed against the old one (6.7 and 6.4 percent), and the app's own rules grew
from 1,017 to 1,105. It is committed for 1.1. **These bytes do not carry it.**

The store set was recaptured on the owner's emulator at 1.0: the reading, the
four doors, a book's chapters, a search answered as the reader types, and
Settings, all at 1080 by 2280.

**Submitted.** 1.0 went to Google Play for review on 11 December 2026. The
staged `.aab` and its `.sha256` have been removed; the record above stands, and
the same bytes remain downloadable from run 48777338213 by their hash.

## 0.9

**0.9 puts the page's bar at the foot, quiets the page's head, and makes Contents a numbered list.**

**The bar is at the foot.** Previous and Next sit at the ends of the bottom bar, with Contents, Search, Save, Share, and Settings between them. The bar is still a band, not a glass: a forward drag spends it first, a backward drag brings it back, and the page ends at its top. The status band stays at the head; the navigation band is the bar's own. The seven controls are in the thumb's reach, and the page's first line is the running head.

**The page's head is one gray line.** The running head's number is muted, like the collection and the book; the same rule governs Last Read, Saved, and the search result references. The chapter's Arabic title is set at the body's own size in Kitab's Bold cut, so the Arabic and English headings are the body's pair; the weight, the teal, the centering, and the air carry the heading. The reading's sides are 20 dp, the sheet's gutter 16, the sheet's vertical air is cut back, and the UI's base size is 14 with the list Arabic at 19. The 34 em cap is gone; the page and the sheet share one 640 dp column.

**Contents is four doors on one line.** Bukhari, Muslim, Last Read, and Saved stand side by side; the books wear Sunnah.com's numbers in a muted gutter, 1 to 97 and 1 to 56 with the introduction unnumbered. A book's chapters keep the book's name as a small level label, and Back goes up to the doors before the sheet closes. A chapter row still says "Begins at hadith N": the row is a chapter, and the number is its first narration.

**The found word and the preview are rounded.** The search wash is drawn behind the letters as one rounded box per line, from the laid out text; the share preview is clipped to the card's corner. The corner scale is 12 for a small control, 16 for a card, 20 for a row, 28 for a sheet.

**The sheets are quieter.** Search, Share, Settings, About, Privacy, the time picker, and the daily offer draw no visible sheet title; their content begins under the handle. The share sheet is the card, then Share text and Share image, the image filled in ink; no dimensions, no "preparing" copy, and the image intent carries no caption. The card itself still prints its reference and grade.

**The content is clean.** Three Sahih Muslim book names arrived from Sunnah.com with italics around a word, so the reading, Contents, and the share card printed `<i>Zuhd</i>`. The pipeline now strips markup from a book name with the same extraction a chapter title gets, and `checkdb` refuses a book or chapter title that still carries markup. The content is `2026.12.11.1`, read on 9 December 2026 and rebuilt from the cache on 11 December, published as `content-ea9e524fed1d`, 50,577,408 bytes. Counts are unchanged.

**The hand-off.** Run 48759694065, tag `v0.9` at addeb81.
`play-store/aab/hadith-0.9.aab`, **18,934,164 bytes**, SHA-256
`acadf2e65153800f2fc816c6e03a4d66263bd815c76511463f9f72ce83979a98`, and
`jarsigner` says `jar verified`; the signer's certificate SHA-256 is
`53:7D:09:D2:03:00:12:9E:97:3B:79:45:31:6B:FE:24:CF:AD:CF:BC:77:EE:C5:22:9C:BF:30:17:0D:9D:E5:21`,
the same upload key as 0.1 to 0.8. The bundle's gate ran against the pinned
content downloaded by hash (`ea9e524fed1d`), 50,577,408 bytes, never the API.
The store set was recaptured on the owner's emulator at 0.9.

The baseline profile was not regenerated: the emulator holds the debug-signed
app and the profile target is signed with the upload key, so the collector
could not install it. The 0.8 profile stands.

**Submitted.** 0.9 went to Google Play for review on 11 December 2026. The
staged `.aab` and its `.sha256` have been removed; the record above stands, and
the same bytes remain downloadable from run 48759694065 by their hash.

## 0.8

**0.8 makes the page one page: one bar above it, the running head on one line, and a chapter head that carries its own weight.**

**The content is cleaner.** Sunnah.com's Arabic body carries its own editor marker around a Quran verse, `[quran sura="96" aya_start="1" aya_end="3"]`, and the pipeline had been reading it as text. It is removed now, in `tools`, from 1,358 places in 957 narrations; the verse and the source's curly quotation marks stay. Search, the share card, and the daily hadith all carry the clean text. The content is `2026.12.10.4`, published as `content-fff65f8e21ec`, 50,577,408 bytes. The manifest's read date is the cache's own (9 December 2026), not the rebuild's, and `checkdb` and `verify` now fail if an editor marker ever reaches the database.

**One bar.** The foot turn is gone. Previous and Next sit at the ends of the top bar, with Contents, Search, Save, Share, and Settings between them. The bar is a band above the page, not a glass over it: a forward drag spends the bar first, a backward drag brings it back, and the bar finishes the nearer end when the finger lifts, the browser's own rule. The status band stays; the page never runs under it. The page turn's frequent move is the swipe; the arrows are the single-pointer alternative, and the page's custom actions are the accessibility one. The bar stands on arrival, on a page turn, on a jump, and when the app returns. Motion that the system has reduced is not animated.

**The running head is one line.** `Sahih al-Bukhari · Revelation · Hadith 3`, with the number a fixed end of the line: the title ellipsizes first, the number never. The chapter head is set in Kitab's Bold cut at 1.12 of the body with tighter leading, the English title the body's size in SemiBold, and more air below the pair than above it. The weight, the size, the color, and the air separate the heading from the narration without a rule or a card.

**Contents is the four doors, and nothing over them.** The visible Contents title and the search glyph are gone; the sheet opens on Sahih al-Bukhari, Sahih Muslim, Last Read, and Saved, and keeps an accessible name for TalkBack. The doors are 40 dp pills inside 48 dp targets, and the touch feedback is clipped to the pill. The sheet's gutter is 16 dp; its content shares the reading's measure on a wide window. The book numbers are gone from the book list, the chapter rows always carry their chapter number, and the English list title is 15 dp with Arabic at 17 dp, so more of a long title fits.

**Last Read and Saved.** A Last Read row is now one line, `Sahih al-Bukhari · Revelation · Hadith 1`, then the Arabic and English previews; the current place keeps its teal edge and tint. Saved rows are the same place row and no longer carry a bookmark. The list is already the saved list; the bookmark was a state symbol doing a Remove button's job. Unsave on the hadith's own page, where Undo follows.

**Back is a history again.** A hadith opened from Contents, Search, or Last Read remembers the sheet it came from. Back returns there at the same level before it closes the app; Search returns to its results without taking the keyboard.

**The hand-off.** Run 48732859731, tag `v0.8` at 9aab307.
`play-store/aab/hadith-0.8.aab`, **18,931,456 bytes**, SHA-256
`3bed95fa17cedaf35568f8f139f9a756d3ccf1a5c2a45aa0dca20273efb3e87a`, and
`jarsigner` says `jar verified`; the signer's certificate SHA-256 is
`53:7D:09:D2:03:00:12:9E:97:3B:79:45:31:6B:FE:24:CF:AD:CF:BC:77:EE:C5:22:9C:BF:30:17:0D:9D:E5:21`,
the same upload key as 0.1 to 0.7. The bundle's gate ran against the pinned
content downloaded by hash (`fff65f8e21ec`), 50,577,408 bytes, never the API.
The store set was recaptured on the owner's emulator and committed.

**Submitted.** 0.8 went to Google Play for review on 11 December 2026. The
staged `.aab` and its `.sha256` have been removed; the record above stands, and
the same bytes remain downloadable from run 48732859731 by their hash.

## 0.7

**0.7 makes the page a page: the acts at the top, the turn at the foot, the
running head in the text, and four doors into Contents.**

**The page's voice.** The chapter head is a heading now, not another
paragraph: its Arabic is a heading cut above the body, centred and tighter,
and its English is the body's size in SemiBold and muted. The hadith's Arabic
is still the page's largest text; the English is still a translation at 0.62
of it. The vertical rhythm has four measures, not one: the line inside a
paragraph, the paragraph, the section a chapter head opens, and the language
switch from the Arabic to the English. The paragraph gap is larger than a
line's own lead, the section gap is larger than a paragraph, and the language
switch is the largest. A chapter's Arabic and English titles sit close
together; the air is around the pair, before the first narration. The gaps
are measured in em, so they grow with the reader's five steps. The English
narrator's line stays italic.

**The running head replaced the title bar and the folio.** The page's first
block is now the collection and the book on one centered line, and the
hadith's number on the next, in the teal. It scrolls with the text and its
number is never ellipsized. The top bar is the toolbar: Contents, Search,
Save, Share, and Settings, with no title. The bottom bar is the turn: the
previous page at the left corner and the next at the right, with nothing
between them. The page turn is the reading's frequent move, so it sits where
the thumb is; the acts are occasional, so they sit at the top. The arrows are
56dp targets with 28dp glyphs.

**Contents is four doors, then the list.** Sahih al-Bukhari, Sahih Muslim,
Last Read, and Saved sit side by side as text-only buttons. No counts, no
Arabic names, no glyphs. The labels wrap in a FlowRow rather than shrinking:
the two collections on the first row, Last Read and Saved on the next on a
phone, all four in one row on a tablet. The chosen door wears solid ink and
paper text. A collection opens its books, with the current book and chapter
marked and in view; a book opens its chapters, and the four doors step aside
for the book's title and a back chevron. Last Read opens the last 20 distinct
places, newest first, with the current place marked; Saved opens what the
reader kept, with the bookmark remove and the undo. The "Continue reading"
row is gone, because Last Read and the marked chapter already hold the
reader's place.

**Share is a preview and two choices.** Tapping Share now opens the card
itself: the real page at half scale, the real dimensions, and two equal
buttons side by side, Share as image and Share as text. The image is one file,
not a set. The card is 1080 wide and its height grows with the hadith, from a
4:5 minimum to a measured maximum; the text is never cut. The longest
narration in the corpus is 31,889 characters; at the card's default type it
would be a 1080 by roughly 58,000 bitmap, about 250MB, so the PNG is drawn in
512-row bands and written row by row: the app holds one tile and the file is
still one image. The body type is measured down to a 28 over 18 floor, never
cut. The image share sends the picture with a short reference caption; the
text share sends the whole hadith as text. The card prints the grade; the
reading still does not.

**Settings is one page, and the reading controls come first.** The Aa is now
the Settings glyph. The gear opens one sheet: the reading controls over a live
preview of the reader's own current hadith, then the daily hadith, then About.
The five text sizes, the three themes, the translation switch, and the new
Keep the screen on switch are inline; About, Privacy, the hour picker, the
system notification settings, and Send feedback keep their chevrons. There is
no Reading row and no More settings. The reader looking for the daily hadith
no longer has to know it lives behind the text size.

**The screen stays on while the reading is on the glass.** The Compose
`keepScreenOn` modifier is applied to the reading surface, released when the
app leaves the foreground, and controlled by the new switch, which is on by
default. No wake lock, no alarm permission, no battery cost in the background.

**The last 20 places are kept on the phone.** The last read store now writes
the current page's offset and a bounded list of the last 20 distinct
references, newest first. The list dedupes a re-read, caps at 20, and opens
the current row where the reader left it; every other row opens at its first
line. The privacy page names the new list, and the About page keeps its
sources.

**The gates.** The JVM suite covers the new type scale and its four gaps, the
history list, the copy parity, the decision tags, and the English-only rule.
The device accessibility test now finds the Settings glyph and the 56dp turn.
The content database, the tools, and the offline rule are untouched.

**The hand-off.** Run 48630011537, tag `v0.7` at b7603d4.
`play-store/aab/hadith-0.7.aab`, **18,834,198 bytes**, SHA-256
`9a07e2e5aae60301b7512443f9ab3105607a362d0005a5834c9dfc285bd975f1`, and
`jarsigner` says `jar verified`; the signer's certificate SHA-256 is
`53:7D:09:D2:03:00:12:9E:97:3B:79:45:31:6B:FE:24:CF:AD:CF:BC:77:EE:C5:22:9C:BF:30:17:0D:9D:E5:21`,
the same upload key as 0.1 to 0.6. The bundle's gate ran against the pinned
content downloaded by hash (`228e5114132b`), 50,774,016 bytes, never the API.
The store set was recaptured on the owner's emulator and committed.

**Submitted.** 0.7 went to Google Play for review on 11 December 2026. The
staged `.aab` and its `.sha256` have been removed; the record above stands, and
the same bytes remain downloadable from run 48630011537 by their hash.

## 0.6

**0.6 makes the reading a page: one hadith, one screen, the next one a swipe
away. The list, the floating chrome, and the red rubric are gone.**

**One hadith to a page.** The endless list is gone, and with it the window,
the join, and the key that named where a head fell. The pager's page is the
hadith: its index is the sort minus the collection's first sort, and the page
is a primary key lookup, so a turn costs one row and a swipe. A narration
longer than the screen scrolls inside its own page; nothing is cut. The page
is the unit, the viewport is not.

**The page has a head, a folio, and a foot, and nothing floats.** The head is
one centered line, the collection and the book, with the previous page on the
left and the next on the right, disabled at the ends. The chapter opens
inline, at the body's own size, its Arabic in the verdigris and its English in
muted ink, only on the chapter's first page. The hadith's number stands at the
foot in the verdigris, and the foot bar holds Contents, Search, Save, Share,
and the text settings. The progress line, the top fade, the hairline, the
actions strip, and the transparent door over the narration are gone: the
hadith is text again, and TalkBack reads it as text.

**The color is verdigris, not vermilion.** The rubric was the red of the
manuscripts' headings, and on a phone it read as a warning. The one color
beside ink is now the teal the illuminators oxidized copper into, and the
Quran app keeps the lapis. The paper warmed from near white to #F6F1E6, the
sheet is paper rather than a white card, and a search's found word is washed
in the teal and set a little firmer, so the mark is not color alone. Contrast
is measured: reading ink 13.4 to 1 on the paper, the teal 7.0, muted 6.1. The
launcher, the splash, the store icon, and the feature graphic were redrawn
from the new palette.

**The English is smaller than the Arabic, as it should be.** At the default
step the page is 26 Arabic over 16 English, 1.75 and 1.55 leading: the
translation sits under the text, not beside it. Literata's large lowercase
had been outrunning Kitab at 26/18. The five steps now move every line of the
page, the chapter head included, so a heading can never become a caption. The
gaps between paragraphs are measured in em, so they grow with the reader's
step.

**The hadith's acts are in the foot, always.** Save fills the bookmark and
says "Saved" to TalkBack; Share makes the hadith a card. Copy is gone: the
page is not a selection surface, and a share is the way a hadith leaves the
app. The grade is gone from the page too; every narration of the two Sahihs is
Sahih, so the card prints it, for a reader who meets the hadith out of
context, and About says it once.

**The share card is a set of pictures, never a cut.** 1080 by 1350, the
Arabic and then the English, the reference and Sahih at the head, the page
number at the foot, split at a word when the page runs out. The caption
carries the whole hadith as text as well. The card is written to the app's
cache and handed to the app the reader chooses through a FileProvider; no
permission was added and nothing is uploaded. The leading is measured against
Kitab's own line box, because a multiplier opened the card into a field of
gaps the reading never showed.

**Contents is a stack, and search is one door.** Contents opens on its root,
always: Continue reading, the two books with their counts, and Saved. A book
opens its chapters, each naming the hadith it begins at, and the chevron walks
one level up. The radio buttons, the filter field, and "All books" are gone,
and with them the sheet's close cross: the handle, the scrim, and Back are the
ways out, and a nested sheet's Back leaves the sheet rather than doing
nothing, which the dialog would otherwise make it do. Search answers with
Collections, Books, Chapters, and Hadith, four title doors of each kind, one
snippet in the script the reader typed, and three examples instead of a
paragraph.

**The chapter titles were HTML, and are not any more.** Search found it: 870
anchors had reached the database, because Sunnah.com wraps a Quran verse in a
link inside some chapter titles, and the pipeline kept the tags. A title
printed "a >" and a URL. The titles now go through the same extraction as the
body, and the content was rebuilt from the cached responses with no request to
Sunnah.com: version 2026.12.10.3, 50,774,016 bytes, SHA-256
`228e5114132b626dc8135f7cedc7c03357f900aa9d06cf9214929ad666329315`, published
as `content-228e5114132b` and pinned. The counts are the same: 7,277 and
7,459, 97 and 57 books.

**The first frame stopped waiting for things it did not need.** The startup
count now reads the book table's own counts instead of scanning fifty
megabytes of text, the reader's small store is read while the database opens,
and the library and the saved list wait until Contents, Search, or Saved asks
for them. Cold start on the owner's emulator (API 35, release variant,
1,080 by 2,280): median 890 ms over ten runs, range 814 to 1,071 ms. The one
second gate is met for the first time. The page turn's frames do not meet the
16.7 ms target on that emulator: 58 frames over two turns, 17 of them janky,
95th percentile 57 ms, because a turn draws two full screens of vocalized
Arabic in software. The gate stands, and the frame cost of the turn is the
first thing 0.7 measures and fixes.

**The content and the pin moved together.** `content/pin.json` names the new
tag, its hash, and its size; `scripts/content.sh` verifies both; no request
was made to Sunnah.com for this release.

**The hand-off.** Run 48588683748, tag `v0.6` at 860d5a2.
`play-store/aab/hadith-0.6.aab`, **18,817,261 bytes**, SHA-256
`f092cefe0a33793e92cb8b7f2c0d5a534b385a562a18b0f748fae4dce71b6287`, and
`jarsigner` says `jar verified`; the signer's certificate SHA-256 is
`53:7D:09:D2:03:00:12:9E:97:3B:79:45:31:6B:FE:24:CF:AD:CF:BC:77:EE:C5:22:9C:BF:30:17:0D:9D:E5:21`,
the same upload key as 0.1 to 0.5. The bundle's gate ran against the pinned
content downloaded by hash (`228e5114132b`), 50,774,016 bytes, never the API.

**Submitted.** 0.6 went to Google Play for review on 10 December 2026. The
bundle's record above stands as the one that was uploaded; the same bytes
remain downloadable from run 48588683748 by their hash.

**The store note, one bare paragraph to paste.**
One hadith to a page, in the books' order. The next page is a swipe or an arrow; a long narration scrolls inside its page. Save keeps a hadith; Share makes it a card with the Arabic, the English, and its reference. The page's one color is verdigris on warm paper, the chapter opens in it, and the English sits under the Arabic at five text sizes. Contents walks from the two books to their chapters, and one search finds a word, a book, a chapter, or a reference. No ads, no account, no network.

## 0.5

**0.5 makes the reading a page. The defects that made it read like a database
are gone, and the app stops looking like an app.**

**A source wrap is not a paragraph, and the reading no longer prints one.**
The database used to keep every newline in the source HTML, and the reading
drew each one as a paragraph with a 6 dp gap. The English column held 38,929
newlines where the source had 22,029 paragraphs, so 6,578 narrations (45 per
cent) had at least one mid-sentence break: Bukhari 13 printed "his" and
"(Muslim) brother" as two paragraphs. `tools` now reads the HTML as a
structure: a p is a paragraph, a br is a line break, and a source wrap is a
space. Paragraphs are joined by a blank line, and the app splits on that alone.
The content was rebuilt from the cached responses with no request to Sunnah.com,
its version is 2026.12.10.2, and its database (50,823,168 bytes, SHA-256
`98cbf6e03168219b26a0ab96df48a396f48a0548826684ddca38c4384b4e5d3e`) is
published as `content-98cbf6e03168` and pinned. `tools verify` now counts the
source's own breaks against the database's: 29,471 texts compared, none
differs.

**The page scales, the tools do not.** The five steps used to move everything:
at the largest step a search snippet was 23 sp English and 32 sp Arabic, and
the chapter heading (the body minus 4) outgrew the book heading (fixed at 18).
The reading now has its own scale; an editorial heading keeps its size at every
step; search, Saved, and Contents have their own small scale. A test holds a
chapter below its book and a tool below the reading's largest step.

**The chrome is a guest.** The 56 dp bar that repeated the book and the chapter
is gone. A 24 dp running head names the collection and the book while the
chrome shows, a floating paper pill within one hand's reach holds Contents,
Search, and the text settings, and a 2 dp rubric line at the very foot is the
only thing that never leaves. The running head and the pill step aside on a
downward scroll and come back on an upward one; TalkBack keeps both.

**The page is a page.** "Book 1" is gone from the reading and from the hadith's
actions: the Arabic title says kitab, and the reference `Bukhari 1` already
names the hadith. The book's English name is Literata; the chapter's English
title is muted ink rather than a second red line, so a heading is one mark, not
a block of color. Margins are 24 dp, paragraph gaps 10 dp, and the first
narration now begins in the top half of the screen instead of two-thirds down.
Literata's and Inter's optical size axis is set from the text size, so the
letters are drawn for the size they are read at.

**The hadith's actions are a strip, not a sheet.** A tap on a hadith raises a
paper strip at the foot with its reference, its grade, and Copy, Share, and
Save. No scrim, no dimming: the narration stays the page's subject, and Back
puts the strip away. Share text names the reference and no longer prints the
inner book, which the app never says to a reader.

**Contents behaves like a book's contents.** It opens on the book the reader
stands in, with its chapters and the current one marked, and "All books" is one
step back. Changing the collection changes the list, not the reading. A row is
no longer a database dump of 3,873 chapters; the filter applies at the level
the reader is looking at.

**The text settings sit over the page.** Theme (System, Paper, Night), the five
sizes, and the translation live in a half sheet with a light scrim, and the
page behind it changes as the reader chooses. The static preview card is gone.
The daily hadith, About, Privacy, and Feedback moved to Settings, one row
below "Reading".

**The reading opens on the line the reader left**, not at the top of the
hadith: the first item's scroll offset is stored beside its reference and
restored, while a search, a chapter, or a notification still opens at the head
of what it names.

**The content is a new release asset.** No request was made to Sunnah.com for
this release; the rebuild read the cached responses and the pin moved with it.
The store copy now names the daily hadith and the text sizes as they are, and
every store note is bare paragraphs.

The baseline profile is regenerated from the new journey on the owner's
emulator. The release build's own speed numbers, the cold start, the fling,
and the search, were not taken for this release, so 0.4's stand; the next
release measures its own and writes them here.

**The hand-off.** Run 48512337582, tag `v0.5` at d5cddba.
`play-store/aab/hadith-0.5.aab`, **18,831,120 bytes**, SHA-256
`33b1346bfdddd1f0d70f6620be66dfbd4765955602fc32bd455dc7a19bd17422`, and
`jarsigner` says `jar verified`; the signer's certificate SHA-256 is
`53:7D:09:D2:03:00:12:9E:97:3B:79:45:31:6B:FE:24:CF:AD:CF:BC:77:EE:C5:22:9C:BF:30:17:0D:9D:E5:21`,
the same upload key as 0.1 to 0.4. The bundle's gate ran against the pinned
content downloaded by hash (`98cbf6e03168`), never the API.

The tag was moved once, from 95a207b to d5cddba, before anything was
submitted: the first bundle was built before the baseline profile was cut from
the new journey, and a profile for the old doors is not the profile 0.5 ships.
The first run's bytes and hash are in `git log`; they were never uploaded.

**Submitted.** 0.5 went to Google Play for review on 10 December 2026. The
bundle's record above stands as the one that was uploaded; the same bytes
remain downloadable from run 48512337582 by their hash.

**The store note, one bare paragraph to paste.**
The reading is now a page. Paragraphs are whole, so a hadith no longer breaks in the middle of a sentence. The text you read can sit at five sizes while the app's tools keep their own, and the book and chapter stand in the page itself: a small pill at the foot holds Contents, Search, and the text settings within reach, and it steps aside as you read. A tap on a hadith raises Copy, Share, and Save without covering it, Contents opens on the book you are in, and the app opens on the line you left.

## 0.4

**0.4 takes the whole audit list into the code: the stop-the-line defects
first, then the reading, the doors, and the words.**

**Paging can no longer hand the list the same key twice.** The previous and
next loaders are single-flight, and joining a window drops every item whose
key is already present, so two quick scrolls that ask for the same page are
still one list. A test joins the same page twice and holds the keys unique.
Repository and settings failures are caught at the view model's boundary and
shown in the reader's words instead of ending the process; cancellation is
never swallowed.

**Saved is true on a fresh launch.** The saved hadiths load with the first
window and again when Saved opens, so the count in Browse and the list in
Saved agree after the process dies. Removing one leaves an Undo door, on the
snackbar and in the Saved sheet itself.

**The daily hadith asks at every door.** Turning it on in Settings now goes
through the same permission check as the offer: the system prompt at the
moment of enabling, an honest blocked line when the phone will not show the
notification, and a door to the notification settings. The schedule is
re-anchored on every start, on boot, and on a clock or zone change, with a
fifteen-minute flex window, so the nudge lands around the chosen hour
instead of anywhere in the day. New installs get a quiet channel; the
notification is silent and private on the lock screen, with a public version
that says only that a daily hadith is waiting.

**A notification opens its own hadith.** An intent that arrives while the
database is being prepared is held and opened first, and every open carries
a generation under one lock, so a slow load cannot land over a newer one.
Switching collections in Browse reloads that collection's books and
chapters before naming them.

**The bar tells the truth about where the reader stands.** One reader place,
read from the first item the eye can see, now drives the bar's chapter line,
the position cue, Browse's chosen chapter, and the saved position. The cue
is short on the page and spoken in full. While the bar steps aside a thin
rubric progress line stays at the foot; a reader using an accessibility
service keeps the bar. The line measure follows the text size at about 34
em, capped at 640 dp, so the small steps do not run ninety characters on a
tablet.

**The reading survives large text.** Sheets scroll or wrap instead of
clipping, every word that acts has a 48 dp target, both fields carry their
name for TalkBack, the five text sizes speak as a radio group, section
heads are headings, and a narration stays readable text under one labelled
door instead of becoming one enormous button. Arabic in search results and
Saved is right to left and carries its language, as the English carries
English, and the Prophet's mark in an English line is set a little larger
in the Arabic face. Control boundaries clear 3 to 1 on both grounds,
measured alongside the text targets. The system bars follow the in-app
theme, and the night sheet dims with a black scrim instead of whitening the
page.

**Search understands a phrase.** A quoted span is ranked and washed as
groups of words in order, not as a bag of separate words, and the Arabic
article rule no longer applies to English words.

**Startup spends its time on the text.** The splash stays until the first
reading frame, the display choices that shape that frame are mirrored where
the first frame can read them synchronously, the first window loads in one
pass before the reading is ready, and the database is copied again only
when the content version changes, not on every app update. Cold starts of
the release build on the owner's emulator (API 35) measured by `am start`
were about 1.7 seconds; the one-second gate is not met on that emulator and
stands. The store screenshots are recaptured from the shipped interface:
no language row, the book head in the reading, and closable sheets.

**The database and `content/pin.json` are unchanged from 0.3.** No request
was made to Sunnah.com for this release.

The baseline profile is regenerated from the new journey.

**The hand-off.** Run 48456618166, tag `v0.4` at 689128a.
`play-store/aab/hadith-0.4.aab`, **18,874,758 bytes**, SHA-256
`1cba39240e9c369110a448d39a5a9afbb00d7aebd6fcf1e03175780796c34903`, and
`jarsigner` says `jar verified`; the signer's certificate SHA-256 is
`53:7D:09:D2:03:00:12:9E:97:3B:79:45:31:6B:FE:24:CF:AD:CF:BC:77:EE:C5:22:9C:BF:30:17:0D:9D:E5:21`,
the same upload key as 0.1, 0.2 and 0.3. The bundle's own gate ran against the
pinned content downloaded by hash, never the API.

**Submitted.** 0.4 went to Google Play for review on 10 December 2026. The
bundle's record above stands as the one that was uploaded; the same bytes
remain downloadable from run 48456618166 by their hash.

## 0.3

**0.3 is the reading made honest: the defects an audit of the shipped
build found are fixed before anything new is added.**

**The reading could crash on the shipped database, and now cannot.** A
chapter heading was keyed by its chapter id alone, and a chapter id repeats
across books (`2.00` stands in 94 books of Bukhari), so the first window
against the API-built database named 146 headings with 56 keys. Compose
throws on a duplicate key. A head is now keyed by the sort of the hadith it
stands over, because six chapters resume after a neighbor as well. A test
holds every window of both books key-unique, alone and joined.

**381 narrations can be saved and resumed again.** Their numbers carry a
comma, a slash, or a hyphen (`1008, 1009`, `1697/1698a`, `5709-5712`), and
the reference parser rejected those, so a saved mark or a reading position
on one silently vanished. The parser now accepts what the source writes,
and a test round-trips all 14,736 references through their strings.

**Search answers in two passes.** The index counts every hit with
`matchinfo`, in C, over every row it matched; the 300 heaviest rows plus
every narration of a title-matched chapter are then read in one statement
and ordered by the same ranking the search gate runs. Measured on the
desktop JVM against the real database in `data`'s tests: "intentions" 40
ms, "prayer patience" 15 ms, the Arabic word for prayer 178 ms, and the
single commonest English word 361 ms, where the old search re-read and
re-tokenized 4,000 full texts per keystroke. The phone numbers are
measured on the owner's emulator at hand-over and belong here; the gate
stands at 100 ms and is not claimed met for the commonest single word.

**Arabic search finds the word with and without its article.** `salat` and
`as-salat` are one word to a reader and two to an index; both spellings are
now asked for, and its two queries return the same first page. Allah is
never split apart.

**The book stands over its chapters.** The reading now opens each book with
its own head, the major division the page never showed, and a chapter the
source left untitled (90 in Arabic, 67 in English) draws no bare `bab` and
no `Book N` line. Paragraphs are paragraphs again, the narrator's opening
line is set in the italic face, and no line of the reading runs wider than
a page on a tablet. Every narration of the two books is graded Sahih, so
the page no longer prints the grade on every row; the card still does.

**The smaller honesties.** Settings' Time row opens the hour sheet again
(it opened nothing). The one state of the app is changed through atomic
updates, so a preference arriving from disk can no longer overwrite a page
that just loaded. The database copy is verified before it is trusted, and
a copy that will not open is replaced once before the reader is told.
Browse's current chapter is one row again, not 94. The splash wears the
paper, predictive back is on, the snackbar speaks to TalkBack, and About
names the three faces that actually ship.

**The gates the law promised now exist.** `DecisionTagTest`,
`CopyParityTest`, and a contrast test over the palette fail the build over
an untagged decision, a word written in Kotlin, and a color that stops
clearing its target. `data` has a suite against the real database, lint
fails on warnings, and an instrumented accessibility test (48 dp targets,
headings, the spoken "Copied") passes on the owner's emulator; it never
gates. The baseline profile is generated (19,533 rules) and ships from
`app/src/release/generated/baselineProfiles/`. Cold start on that emulator
(API 35, release variant with the profile): median 1,655 ms to initial
display over ten cold starts, minimum 1,554 ms. The one second gate is
not met on an emulator and the gate stands; the number is an emulator
number and real devices will differ. The device also caught three things
the JVM could not: verifying a fresh copy must use a writable handle
because Android's FTS check writes, the position cue was squeezed out of
the bar by the chapter line, and the snackbar's live region carried no
words until its semantics merged. All three are fixed.

**The database and `content/pin.json` are unchanged from 0.2.** No request
was made to Sunnah.com for this release.

**The hand-off.** Run 48357273011, tag `v0.3` at b2c0b75.
`play-store/aab/hadith-0.3.aab`, **18,820,188 bytes**, SHA-256
`38e31ba9960d912b12ab61f1030359e127f3447ba3eda68cbdaf508098ae9e4d`, and
`jarsigner` says `jar verified`; the signer's certificate SHA-256 is
`53:7D:09:D2:03:00:12:9E:97:3B:79:45:31:6B:FE:24:CF:AD:CF:BC:77:EE:C5:22:9C:BF:30:17:0D:9D:E5:21`,
the same upload key as 0.1 and 0.2. The bundle's own gate ran against the
pinned content downloaded by hash, never the API.

**Submitted.** 0.3 went to Google Play for review on 9 December 2026. The
bundle's record above stands as the one that was uploaded; the same bytes
remain downloadable from run 48357273011 by their hash.

## 0.2

**0.2 is 0.1 with its icon.** The manifest never named a launcher icon, so the
release build's resource shrinking removed the mipmaps and 0.1's bundle would
have installed with Android's default mark. Two attributes,
`android:icon="@mipmap/ic_launcher"` and
`android:roundIcon="@mipmap/ic_launcher_round"`, put the Arch back; the
version steps to 2 / 0.2 because a new bundle was signed.

**The hand-off.** Run 48262839645, tag `v0.2` at d8be083.
`play-store/aab/hadith-0.2.aab`, **18,779,256 bytes**, SHA-256
`079e3ca4eb808425c6c3858ea4d688654629bbad294c31693ca19478b500eabc`, and
`jarsigner` says `jar verified`; the signer's certificate SHA-256 is
`53:7D:09:D2:03:00:12:9E:97:3B:79:45:31:6B:FE:24:CF:AD:CF:BC:77:EE:C5:22:9C:BF:30:17:0D:9D:E5:21`.

**The icon, proved from the artifact rather than the build.** The bundle's own
manifest, read with `bundletool`, carries `android:icon="@mipmap/ic_launcher"`
and `android:roundIcon="@mipmap/ic_launcher_round"`; its resource table holds
both at densities 160, 240, 320, 480, and 640, and the adaptive icon at
`anydpi` for API 26 and up; and every PNG inside is pixel-for-pixel the tree's
Arch, round variant included, at 48, 72, 96, 144, and 192.

**Submitted.** 0.2 went to Google Play for review on 9 December 2026. The
bundle's record above stands as the one that was uploaded; the hand-off copy in
`play-store/aab/` is deleted now that Play has it, and the same bytes remain
downloadable from run 48262839645 by their hash.

When it is approved, three things are checked on a real phone rather than
assumed: that the launcher shows the Arch at the launcher's own size, that the
reading opens on the hadith the reader left, and that the store's screenshots
are the app that shipped. Two of the four frames in `play-store/screenshots/`
were taken before the interface lost its language row and before the content
became Sunnah.com's, so the Settings frame shows a row that no longer exists;
they are replaced after approval, on the shipped build.

**The store note (under 500 characters).**
First release. Sahih al-Bukhari and Sahih Muslim, in Arabic with the English
translations of Muhsin Khan and Abdul Hamid Siddiqui. The reading opens where
you left it, chapter by chapter, with the authors' chapter titles in place.
Search any word in Arabic or English, or jump by a reference such as Bukhari 1.
Five text sizes, a paper page and a night one, and one short hadith a day if
you ask for it. Free, offline, no ads, no account.

## 0.1

**0.1 is the first build: the reading, the search, Browse, Saved, Settings,
and the daily hadith.**

The app opens on the hadith the reader left, as the Quran app opens on the
last read ayah. The bar carries the book and the chapter and three doors, and
it steps aside as the reader reads down the page. A chapter's head is the
author's own Arabic title over its English one, in the rubric; a hadith's grade
and number stand at its foot, the number in the rubric. Tapping a hadith
raises its card: its reference, its grade, and Copy, Share, and Save, every one
of them in ink.

The search answers as the reader types: words in Arabic or English,
diacritics optional, the last word a prefix, a quoted span a phrase, and a
bare number or `bukhari 1` a jump. A
found word is washed in the rubric. Browse lists the two books, their chapters,
and the reader's saved hadith; Settings holds the language, the theme, the five
text sizes, the translations, the daily hadith, and the record of where the
text came from.

The content is built by `tools` from Sunnah.com's API: Sahih al-Bukhari and
Sahih Muslim, Arabic and English, with Sunnah.com's numbering, its lettered
narrations, and its chapter titles. The search index is built on the desktop
and ships inside the database, so the phone's first run copies a file and
indexes nothing.

**Measured on the owner's emulator (debug build, no baseline profile).** Cold
start, `adb shell am start -W`: about 4.0 seconds, of which about 1.9 seconds
is the system verifying the 60 MB APK before the app's code runs, and the rest
is Compose's first composition without a release build's optimizations. This
does not meet the plan's one second gate, and the gate stands. The next step,
before the first public release, is to measure a release build and add a
baseline profile if it is still over; the plan's section 8.12 records the
other gates and the module for it.

**The content is Sunnah.com's.** The key arrived on 9 December 2026
(github.com/sunnah-com/api/issues/4664, answered the same day), and the
database is now built from the API: Sahih al-Bukhari 7,277 narrations and Sahih
Muslim 7,459, which are exactly the numbers the API reports as published
(Sunnah.com leaves 314 Bukhari numbers unused and 23 Muslim ones). The Arabic
and English chapter titles and the Arabic book titles come from the same
response, the numbering and its letters are Sunnah.com's verbatim, and the
database is 50.8 MB with its index inside it. The audit's spot checks read
Bukhari 1, Bukhari 7563, and Muslim 8a from the file.

The build taught four things that are now in `AGENTS.md`: the chapter list
does not hold every chapter the hadiths name, so the chapters come from the
hadiths; a chapter id is unique only inside its book; the gateway times out on
big pages, so a book is fetched at the largest page size it takes whole; and
the app must replace its database when the content's version changes, not only
when the app's does.

**The plan's budget is in the pipeline.** `tools fetch` paces itself at two
requests a second (under the five a second the plan allows), keeps its day's
count beside the cache, and stops at 4,500 rather than earn a 429. The whole
content was 3,455 requests, and the key lives only in the CI secret and the
build environment.

**The build's two legs.** `build.yml`'s `gates` job runs the fixture, the whole
JVM suite, `checkdb`, `search`, lint, and the debug APK, on every push. Its
`signed-bundle` job runs for a tag `v<version>` or a manual dispatch, because a
bundle costs about seven hundred requests against the API's plan: it fetches
the content, builds it, gates it, signs it, and prints `jarsigner`'s own
verdict.

**The mark is the Arch.** The owner chose the pointed arch with one line of
the rubric over the chain of links on 9 December 2026; the chain and the
comparison sheet are gone from the tree, and `tools icon` draws the Arch at
every size the launcher, the notification, and the store need.

**A release downloads its content.** The database is published once as a
release asset named by its hash, `content/pin.json` names that hash, and the
bundle job downloads and verifies it instead of calling Sunnah.com. The live
fetch moved to a refresh job a human runs, because the API's daily allowance
was spent before the first release run and the run died on 429s; that run cost
the day, not the project.

**The hand-off.** The bundle staged for Play came from run 48250470556, whose
head is the commit the tag `v0.1` now names, 5f466a6. It is 18,768,722 bytes,
SHA-256 `827e42ebe05367b5e86bf31dd9dbdcb351be258fea1224d6bb7e066ceec8c803`,
and `jarsigner` says `jar verified` for it; the signer's certificate SHA-256 is
`53:7D:09:D2:03:00:12:9E:97:3B:79:45:31:6B:FE:24:CF:AD:CF:BC:77:EE:C5:22:9C:BF:30:17:0D:9D:E5:21`.
It sat at `play-store/aab/hadith-0.1.aab` (history: that file was deleted and
never uploaded; 0.2 replaced it).

**What this bundle does not contain, and one defect that stops the upload.**
The commits after 5f466a6 are not in it: 786593a records the Arch as the mark
and removes the chain tooling, and 0dfeee2 writes the allowance rules into
AGENTS.md. Those are repository text and tooling, and neither changes the app.
But the artifact also carries **no launcher icon**: the manifest never named
one, so `android:icon` is absent and the release build's resource shrinking
removed the mipmap files it could not see used. The app in this bundle installs
with Android's default icon. The fix is two attributes,
`android:icon="@mipmap/ic_launcher"` and
`android:roundIcon="@mipmap/ic_launcher_round"`; the bundle that carries the
Arch is a new build from a later commit and a new tag, and this one is not
uploaded.

**The store note (under 500 characters).**
First release. Sahih al-Bukhari and Sahih Muslim, in Arabic with the English translations of Muhsin Khan and Abdul Hamid Siddiqui. The reading opens where you left it, chapter by chapter, with the authors' chapter titles in place. Search any word in Arabic or English, or jump by a reference such as Bukhari 1. Five text sizes, a paper page and a night one, and one short hadith a day if you ask for it. Free, offline, no ads, no account.

**One language.** The interface is English and only English: there is no
language row, no language preference, and no second set of strings, and a test
fails the build if one appears. The content is the Arabic text with the English
translation. A second language would need its own translation pass and the
owner's word first. No widget.

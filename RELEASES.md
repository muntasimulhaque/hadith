# Release notes

Every release of Hadith: The Prophet's Guidance, newest first, the current
release included. The reason a decision was made lives in the KDoc beside the
code it decided, tagged `owner decision`, and in `git log`.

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

The search answers as the reader types: words in Arabic or English (or Bangla,
when a licensed translation is aboard), diacritics optional, the last word a
prefix, a quoted span a phrase, and a bare number or `bukhari 1` a jump. A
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

**The content is a development build.** Until Sunnah.com's API key arrives
(the request is github.com/sunnah-com/api/issues/4664), the database is built
from the two public JSON sets and stamped `dev`; `checkdb --release` refuses
it, and `build.yml`'s bundle job refuses to run without the key. A fixture or
a development database never ships.

**The build's two legs.** `build.yml`'s `gates` job runs the fixture, the whole
JVM suite, `checkdb`, `search`, lint, and the debug APK, and it is green on
`main`. Its `signed-bundle` job refuses to run without `SUNNAH_API_KEY`, and
says so in one sentence: a fixture or a development database never ships.

**Not in 0.1.** No Bangla translation is aboard: the Bangla interface reads the
English translation under the Arabic, and a licensed Bangla translation of both
books (Tawhid Publication and Hadith Academy were asked) joins in the version
that receives its written permission. No widget.

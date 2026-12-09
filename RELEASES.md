# Release notes

Every release of Hadith: The Prophet's Guidance, newest first, the current
release included. The reason a decision was made lives in the KDoc beside the
code it decided, tagged `owner decision`, and in `git log`.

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

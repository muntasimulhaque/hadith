<p align="center">
  <img src="play-store/icon-512.png" width="128" alt="The app icon: a paper arch with one line of verdigris across it, on a dark green ground">
</p>
<h1 align="center">Hadith: The Prophet's Guidance</h1>
<p align="center">A free, offline hadith reader for Android, built to be read.<br>Arabic with the English translation.</p>

<p align="center">
  <a href="https://github.com/muntasimulhaque/hadith/actions/workflows/build.yml"><img src="https://github.com/muntasimulhaque/hadith/actions/workflows/build.yml/badge.svg" alt="Build status"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/code-MIT-1F5A56" alt="Code license: MIT"></a>
  <a href="content/README.md"><img src="https://img.shields.io/badge/content-each%20dataset%20its%20own%20license-1F5A56" alt="Content: each dataset keeps its own license"></a>
</p>

The app opens on the hadith you left, at the line you left. There is one
reading and no home screen: one hadith to a page, the book, the chapter, and
the hadith's number in the page's quiet head, and a bar at the foot that holds
Contents, Search, Save, Share, and the text settings. The two Sahihs are
on the phone from the first tap, with no account and no network. No ads, no
trackers, and nothing collected.

- **Platform:** Android 7.0 and newer (API 24), phone and tablet, either
  orientation
- **Package:** `io.github.muntasimulhaque.hadith`, app name `Hadith`
- **Price:** free, no ads, no purchases, no account, no donations
- **Code:** MIT; the content keeps its own terms, recorded in
  [`content/README.md`](content/README.md)

## What ships

Sahih al-Bukhari and Sahih Muslim, in Arabic with the English translations of
Muhsin Khan and Abdul Hamid Siddiqui, and the authors' chapter titles, built
from Sunnah.com's API with its numbering. An optional explanation from
HadeethEnc.com is offered on the narrations it covers, in its own sheet and
with its own credit. The interface speaks English, and only English: one
language, no language setting (owner decision, 0.1).

## The reading

One hadith to a page, chapter by chapter, in the book's own order: the
chapter's Arabic title over its English one where a chapter opens, the
narration in the Arabic face at its own leading, the translation under it, and
the number in the page's head. A page turns with a swipe or an arrow;
Save keeps the hadith, and Share makes it a card to send. Five text sizes for
the whole page, a warm paper page and a night one, and the app opens on the
page you stopped at.

## The search

Any word in Arabic or English, with or without the vowel marks, answered as you
type. The last word is a prefix, a quoted span is a phrase, and a reference
such as `Bukhari 1` or `Muslim 8` goes straight to the hadith. The index is
built by `tools` and ships inside the database, so the phone's first run
indexes nothing.

## Private by construction

No network permission, no analytics, no account. Your saved hadith, your
reading position, and your settings stay on the phone. The one notification is
the daily hadith, off until you turn it on.

## Build it

**From a release.** The bundle Play ships is built by the project's own
workflow from the pinned content, not from a live fetch, and is signed with the
project's upload key. `RELEASES.md` records each bundle and its proof. A bundle
is never published here.

```bash
export JAVA_HOME="/c/Program Files/Android/Android Studio/jbr"
./gradlew :tools:run --args="build --fixture"     # a small database, for the gates
./gradlew :core:test :tools:test :app:testDebugUnitTest
./gradlew :tools:run --args="checkdb"
./gradlew :tools:run --args="search"
./gradlew :app:assembleDebug
```

The full content needs Sunnah.com's key in `SUNNAH_API_KEY`:
`./gradlew :tools:run --args="fetch"` then `build`, and `checkdb --release`
must pass before a bundle is made. `local.properties` holds `sdk.dir` and is
gitignored.

## How the code is laid out

| Path | What is there |
| --- | --- |
| `core/` | pure JVM Kotlin: the reference, the normalizer, the query, the ranking, the deck |
| `data/` | the database on the phone, its repositories, the reader's settings and lists |
| `ui/` | the theme (paper, night, and the verdigris), the three families, the glyphs, the shared shapes |
| `feature-reading/` | the page, its head and foot, the chapter head, the share card |
| `feature-search/` | the search sheet |
| `feature-browse/` | Contents (the two books, a book's chapters) and Saved |
| `feature-settings/` | the reading settings, Settings, About, Privacy |
| `app/` | the shell, the daily hadith |
| `tools/` | the content pipeline, the icon, the feature graphic |

## License

The code is MIT, in [`LICENSE`](LICENSE). The content keeps its own terms, in
[`content/README.md`](content/README.md), and the faces ship under the SIL Open
Font License 1.1, in `licenses/`.

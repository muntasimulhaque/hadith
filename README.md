<p align="center">
  <img src="play-store/icon-512.png" width="128" alt="The app icon: a pointed arch with one red line of the rubric across it, on a leather ground">
</p>
<h1 align="center">Hadith: The Prophet's Guidance</h1>
<p align="center">A free, offline hadith reader for Android, built to be read.<br>Arabic with the English translation.</p>

<p align="center">
  <a href="https://github.com/muntasimulhaque/hadith/actions/workflows/build.yml"><img src="https://github.com/muntasimulhaque/hadith/actions/workflows/build.yml/badge.svg" alt="Build status"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/code-MIT-A63A22" alt="Code license: MIT"></a>
  <a href="content/README.md"><img src="https://img.shields.io/badge/content-each%20dataset%20its%20own%20license-A63A22" alt="Content: each dataset keeps its own license"></a>
</p>

The app opens on the hadith you left. There is one reading and no home screen:
the book and the chapter stand at the head of the bar, the bar steps aside as
you read, and Browse, Search, and Settings are sheets raised from it. The two
Sahihs are on the phone from the first tap, with no account and no network. No
ads, no trackers, and nothing collected.

- **Platform:** Android 7.0 and newer (API 24), phone and tablet, either
  orientation
- **Package:** `io.github.muntasimulhaque.hadith`, app name `Hadith`
- **Price:** free, no ads, no purchases, no account, no donations
- **Code:** MIT; the content keeps its own terms, recorded in
  [`content/README.md`](content/README.md)

## What ships

Sahih al-Bukhari and Sahih Muslim, in Arabic with the English translations of
Muhsin Khan and Abdul Hamid Siddiqui, and the authors' chapter titles, built
from Sunnah.com's API with its numbering. The interface speaks English, and
only English: one language, no language setting (owner decision, 0.1).

## The reading

The hadith by hadith, chapter by chapter, in the book's own order: the
chapter's Arabic title over its English one, the narration in the Arabic face,
the translation under it, and the grade and the number at the foot. A tap
raises the card with Copy, Share, and Save. Five text sizes, a warm paper page
and a night one, and the app opens where you stopped.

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
project's upload key. The one staged for the store is `0.2`: 18,779,256 bytes,
SHA-256 `079e3ca4eb808425c6c3858ea4d688654629bbad294c31693ca19478b500eabc`,
run 48262839645, tag `v0.2`; it carries the Arch at every launcher density.
`RELEASES.md` records each bundle and its proof. A bundle is never published
here.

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
| `ui/` | the theme, the five faces, the glyphs, the shared shapes |
| `feature-reading/` | the reading, its bar, the chapter heads and rows, the card |
| `feature-search/` | the search sheet |
| `feature-browse/` | Browse and Saved |
| `feature-settings/` | Settings, About, Privacy |
| `app/` | the shell, the daily hadith |
| `tools/` | the content pipeline, the icon, the feature graphic |

## License

The code is MIT, in [`LICENSE`](LICENSE). The content keeps its own terms, in
[`content/README.md`](content/README.md), and the faces ship under the SIL Open
Font License 1.1, in `licenses/`.

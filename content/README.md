# The content

The database the app carries is built by `tools`, never edited by hand.

**Where the text comes from.** Sunnah.com's API (`https://api.sunnah.com/v1`),
which is the reference the other sites and apps copy: the Arabic of Sahih
al-Bukhari and Sahih Muslim, the English of Muhsin Khan and Abdul Hamid
Siddiqui, the authors' chapter titles in both languages, and Sunnah.com's own
numbering, the lettered narrations included. Access was requested at
<https://github.com/sunnah-com/api/issues/4664>; the key lives in
`SUNNAH_API_KEY` and never in a file.

**What is built.** `tools fetch` caches every response under `content/raw/`
(gitignored), `tools build` writes `content/hadith.db` with its search index
already inside it, `checkdb` refuses a fixture or a development database for a
release, and `search` runs the queries the plan names against the file.

**A development database.** While the key is awaited, `tools fetch --dev` and
`tools build --dev` build a full database from `fawazahmed0/hadith-api`
(Unlicense, Sahih al-Bukhari) and `meeAtif/hadith_datasets` (MIT, sourced from
Sunnah.com, Sahih Muslim and the chapter titles). It is stamped `dev`, it is
never committed, and `checkdb --release` refuses it.

**The explanation layer.** HadeethEnc.com's versioned English workbook is
optional enrichment, not a second narration. `tools explanations` reads the
workbook and each row's own card for its Bukhari and Muslim references;
`tools build` writes a separate `explanation` table keyed by the narration's
sort. The reading's Arabic, English, chapter titles, introductions, and
numbering stay Sunnah.com's, and the app shows the explanation unchanged in
its own sheet with HadeethEnc.com's version and credit.

**One translation.** The app carries the English translation and no other.
A second translation is not switched off; it is absent, and the app has no
setting that would choose it.

**The manifest and the audit** (`manifest.json`, `audit-report.md`) are written
by every build and describe that build: its source, its read time, its counts,
and the database's SHA-256. They are build outputs, not repository files.

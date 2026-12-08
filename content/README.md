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

**The Bangla translation.** A licensed publisher translation arrives as
`content/bangla-<id>.db`, aligned to Sunnah.com's numbering by the Arabic the
publisher prints above each entry, audited entry by entry, and used by the
publisher's written permission, which is committed verbatim under
`licenses/content/permissions/`. It is never a copy whose rights are unknown.

**The manifest and the audit** (`manifest.json`, `audit-report.md`) are written
by every build and describe that build: its source, its read time, its counts,
and the database's SHA-256. They are build outputs, not repository files.

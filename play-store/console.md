# The Play Console, answered

Everything the console asks for, ready to paste. The app is English-only in its
interface, and carries the Arabic hadith with the English translation.

## The listing

**App name (30 characters, the limit):**
Hadith: The Prophet's Guidance

**Short description (80 characters or fewer):**
Sahih al-Bukhari and Sahih Muslim, offline, in Arabic and English.

**Full description:**

Two books, and nothing else between you and them: Sahih al-Bukhari and Sahih
Muslim, the two most authentic collections after the Quran, in Arabic with the
English translations of Muhsin Khan and Abdul Hamid Siddiqui.

It is free. It has no ads, no account, and no tracking, and it never opens a
network connection: the whole text is on your phone from the first tap.

The reading opens on the hadith you left, at the line you left, one hadith to
a page, in the books' own order, with the authors' chapter titles in their
place. A page turns with a swipe or an arrow, and the book and the hadith's
number stand at the head of the page. Save keeps a hadith for later, and Share
makes it a picture or a text you can send, with the Arabic, the English, and
its reference on it.

Search any word in Arabic or English, with or without the vowel marks, and a
reference such as Bukhari 1 or Muslim 8 goes straight to that hadith. A quoted
span finds the words together.

Read it on a warm paper page or a night one, at five text sizes, and the
contents walk from the two books to their chapters to the page. One short
hadith a day can arrive as a notification, around an hour you choose; it is
off until you turn it on.

The numbering is Sunnah.com's, the lettered narrations included, and its
chapter titles are kept as published. The Arabic text and the English
translations are the works of their authors; the app credits them on its
About page and here.

No permission to reach the network. Nothing collected. Corrections and
questions: muntasim.haque@gmail.com.

**App icon:** play-store/icon-512.png (the Arch).
**Feature graphic:** play-store/feature-graphic-1024x500.png.
**Screenshots:** play-store/screenshots/phone/ (1080 by 2280),
`.../tablet7/` (1200 by 1920), and `.../tablet10/` (1800 by 2560), eight cards
each. The frames they are composed from are in `play-store/frames/`.

## Data safety

- Does your app collect or share any of the required user data types? **No.**
- Is all of the user data encrypted in transit? **Not applicable: the app makes
  no network request.**
- Does your app provide a way for users to request that their data be deleted?
  **Not applicable: nothing leaves the device.** The reader's saved hadith,
  reading position, and settings are removed with the app.
- Is your app's data collection independently validated? **No collection.**
- Privacy policy URL:
  **https://muntasimulhaque.github.io/hadith/privacy.html**

## Ads

- Does your app contain ads? **No.**
- Does your app use an ad library? **No.**

## Content rating questionnaire

- Category: **Reference, news, or education.**
- Violence, blood, sexuality, nudity, profanity, alcohol, tobacco, drugs,
  gambling, horror, or crime: **none.**
- User-generated content or social features: **none.**
- Location sharing, purchases, or personal information requests: **none.**
- The result expected: **Everyone / 3+.**

## Target audience

- Age groups: **13 and older** (the app is a reference work, and its content is
  classical narration).
- Is the app designed for children? **No.**
- The app has no advertising and collects no data, so the Families policy's
  extra requirements do not apply.

## App access

- All functionality is available without a login. **No credentials needed.**

## Permissions declared

- `POST_NOTIFICATIONS`: the daily hadith, asked at the moment the reader turns
  it on, and nowhere else.
- `RECEIVE_BOOT_COMPLETED`: puts that daily schedule back after a restart.
- No network permission, no foreground service, no exact alarm.

## Other declarations

- Government app: **No.**
- News app: **No.**
- COVID-19 contact tracing: **No.**
- Financial features: **None.**
- Health: **None.**
- Foreground service declaration: **Not applicable: there is no foreground
  service.**

## The bundle

The newest signed bundle is recorded in `RELEASES.md` with its bytes, its
SHA-256, and `jarsigner`'s verdict. Download it from the green run on `main`
into `play-store/aab/`, named for its version, with its `.sha256` beside it.

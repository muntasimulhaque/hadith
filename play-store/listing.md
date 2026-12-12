# The store listing

**Title (30 characters, the limit):** Hadith: The Prophet's Guidance

**Short description (80 characters or fewer):**
Sahih al-Bukhari and Sahih Muslim, offline, in Arabic and English.

**Full description**

Two books, and nothing else between you and them: Sahih al-Bukhari and Sahih
Muslim, the two most authentic collections after the Quran, in Arabic with the
English translations of Muhsin Khan and Abdul Hamid Siddiqui.

It is free. It has no ads, no account, and no tracking, and it never opens a
network connection: the whole text is on your phone from the first tap.

The reading opens on the hadith you left, at the line you left, one hadith to
a page, in the books' own order, with the authors' chapter titles and their
introductions in their place. A page turns with a swipe or an arrow; the
collection's number, the book, and the book's own number stand at the head of
the page. Save keeps a hadith for later, and Share makes
it a picture or a text you can send, with the Arabic, the English, and its
reference on it.

Search any word in Arabic or English, with or without the vowel marks, and a
reference such as Bukhari 1 or Muslim 8 goes straight to that hadith. A quoted
span finds the words together.

An explanation from HadeethEnc.com is a tap away on the narrations it covers,
in its own sheet, with its references and grade. It is an optional layer; the
reading's text stays Sunnah.com's.

Read it on a warm paper page or a night one, at five text sizes, in the
app's single language, English, and Contents has the two books, Last Read,
and Saved at the top, with a book opening its chapters.
One short hadith a day can arrive as a notification, around an hour you
choose; it is off until you turn it on.

The numbering is Sunnah.com's, the lettered narrations included, and its
chapter titles and introductions are kept as published. The Arabic text and the English
translations are the works of their authors; the app credits them on its
About page and here.

No permission to reach the network. Nothing collected. Corrections and
questions: muntasim.haque@gmail.com.

**The listing is English only**, as the Quran app's is: no localized title and
no localized description (owner decision, 0.1).

## Graphics

The icon is drawn by `./gradlew :tools:run --args="icon"`; the feature graphic
by `./gradlew :tools:run --args="graphic"`, and the store cards are composed
from real captures by `./gradlew :tools:run --args="cards"`, one folder per
form factor Play asks for. A card is the form's whole frame with the phone's
own bar at its foot, the top system bar cropped, and one line of the app's own
type above it. Nothing inside the screen is retouched.

- App icon: `play-store/icon-512.png`
- Feature graphic: `play-store/feature-graphic-1024x500.png`
- Phone cards: `play-store/screenshots/phone/`, 1080 by 2280, eight of them
- 7 inch tablet cards: `play-store/screenshots/tablet7/`, 1200 by 1920, eight
- 10 inch tablet cards: `play-store/screenshots/tablet10/`, 1800 by 2560, eight
- The frames they are composed from: `play-store/frames/phone/` (1080 by
  2280), `frames/tablet7/` (1200 by 1920), and `frames/tablet10/` (1800 by
  2560), the same eight each

The eight are a reader's path through the app: the reading, the word that
finds it, the two books, a book's chapters, what the reader kept, the daily
hadith, the night page, and the card the app hands out. Settings has no card:
its About row prints the version, and a store frame that dates itself is wrong
the day the next release ships.

| Card | Headline | Alt text |
| --- | --- | --- |
| 01-reading | Open where you left off. | A chapter's opening and its introduction, then the hadith in Arabic, with the running head, the bar at the foot, and the explanation where the source covers it. |
| 02-search | A word finds the hadith. | Search results for mercy with the found word washed in the translation. |
| 03-contents | Two books, one reading. | Contents with Sahih al-Bukhari, Sahih Muslim, Last Read, and Saved above the books. |
| 04-chapters | The author's own chapters. | A book's chapters with the Arabic title and the hadith each begins at. |
| 05-saved | Keep what you read. | Saved hadith and Last Read, newest first. |
| 06-daily | One hadith a day. | The daily hadith's hour picker, 7 AM chosen, over the reading. |
| 07-night | A page for the night. | The same reading on the night page, with the explanation where the source covers it. |
| 08-share | A hadith to send. | The share sheet with the hadith's card preview and its two actions. |

The first card also carries the sub-line "Offline. No ads. No account."

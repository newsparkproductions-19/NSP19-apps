# KATHOLIKI

A small, private Catholic faith companion for Android 5.0 and newer. Free, open source and **public domain** (The Unlicense), with no ads, no tracking and no account. It goes online only when you tap Download for a Bible.

## Features

- **Daily readings**: the Mass readings of any day (USCCB calendar) shown in your chosen Bible, and the daily Gospel reflection from catholic-daily-reflections.com.
- **Books**: *The Imitation of Christ*, *The Spiritual Exercises* and the *Catechism of St Pius X* built in, a portion for each day, *The Way* as a free download, 19 public-domain classics from Project Gutenberg, and your own books.
- **Help built in**: a short welcome animation, a first-run tour, a tip at the top of each page and a Tutorials guide; each can be turned off.
- **Today**: verse of the day, today's reading-plan portion, the day's Rosary mysteries, fast days and a Biblical menu.
- **Bible**: King James Version with the Apocrypha (80 books, including the deuterocanonical books) the Berean Standard Bible and the JPS Tanakh 1917 with the Weymouth New Testament built in; red letters, book/chapter/verse navigation, search, and two public-domain Catholic commentaries: Haydock (1859) and the Catena Aurea of St Thomas Aquinas.
- **Book outlines** (Berean Standard Bible, public domain) as the common framework for every Bible: section headings in the text and a tappable outline of each book.
- **Downloads on request**: every Bible on eBible.org (about 1,300, filtered by region, language, content and licence) and CrossWire's SWORD library (Bibles, commentaries, dictionaries, daily devotionals and classic books), read by KATHOLIKI's own SWORD reader.
- **Meditations**: the works of St Josemaría Escrivá in 30 languages through the official escriva.org API, a meditation for each day, and your own meditation books.
- **12 languages to download** from eBible.org: Swahili, Yoruba, Arabic, French, Italian, Latin, Norwegian (NT), Spanish, Portuguese, Hawaiian, Chinese and Hindi, plus the full list of about 1,300 translations.
- **Reading plans**: any length from a week to ten years, any start date, rest days, catch-up (keep the end date or keep the daily amount), and side-by-side tracks: split your reading into 2–10 parallel tracks, or use the 4- and 5-track presets. Plans can include the Bible, a Psalm or Proverb a day, the Catechism paragraph numbers, or any book in your library.
- **Digital Rosary** with a tappable bead ring, Scripture for each mystery, optional Fatima prayer and Litany of Loreto, vibration and keep-screen-on.
- **Prayers**: about 30 traditional prayers and 4 litanies, plus your own.
- **Fasting timetables**: Lent and Good Friday, Friday abstinence, Wednesday and Friday fasts, Ember Days, Advent Fridays, the Daniel fast (21 days), Esther (3 days), Nineveh (1 day), a 40-day fast and your own. Safety guidance is shown first.
- **Biblical diet planner**: Biblical, Seven Species, Daniel and Levitical styles, menus that respect fast days and meatless Fridays, and a shopping list.
- **Your own books**: add EPUB, PDF, DOCX, ODT, MOBI (without DRM), TXT and HTML files, and Bibles in USFM, OSIS or Zefania XML. Read them in the app and use them in plans.
- **Reminders** for the verse of the day, plans, Rosary, Angelus (morning, noon, evening), night prayer, fast days and the day's menu.
- **Calendar export**: .ics files for plans, fast days and reminders.
- **Disguise**: the app can appear as a working calculator or notepad, and opens only after your passcode. Screenshots are blocked and notifications use neutral words.
- **Layout**: tab bar at the bottom, top, or either side; reorder or hide tabs (hold any tab); choose and order the Today cards; collapsible sections with a "Go to section" menu on long pages.
- **Colours**: colour wheel for the accent and background, gradients with presets, corner style.
- **Reading**: font, size, bold, letter, line and paragraph spacing, margins, alignment, full screen, auto-scroll, volume-key paging; eye comfort with warm light, extra dimming, in-app brightness and automatic night mode.
- **Appearance**: light, sepia, dark, black and grey (e-ink) themes, six accent colours including the liturgical season, four fonts, text size and line spacing.
- **Support**: write to nsp2019@protonmail.com from inside the app.

## Download

- **GitHub:** the APK is attached to each KATHOLIKI release on the [Releases page](https://github.com/newsparkproductions-19/NSP19-apps/releases?q=KATHOLIKI). Latest: [KATHOLIKI 0.1.0](https://github.com/newsparkproductions-19/NSP19-apps/releases/tag/katholiki-v0.1.0).

### Get updates automatically with Obtainium

[Obtainium](https://github.com/ImranR98/Obtainium) is a free, open-source app installer that installs apps straight from their GitHub releases and tells you when a new version is out. This repository holds more than one app, so add two filters:

1. Install Obtainium from its [releases page](https://github.com/ImranR98/Obtainium/releases) (or from F-Droid or IzzyOnDroid).
2. In Obtainium tap **Add App** and paste: `https://github.com/newsparkproductions-19/NSP19-apps`
3. Under **Filter release titles by regular expression** enter: `^KATHOLIKI`
4. Under **Filter APKs by regular expression** enter: `KATHOLIKI.*\.apk`
5. Tap **Add**, then **Install**. Future versions of KATHOLIKI will show up in Obtainium as updates.

The app is signed with the same release key every time, so updates install over the old version and keep your data.

## Build

Requirements: JDK 17 and the Android SDK (platform 35). From this folder:

```powershell
.\gradlew.bat assembleRelease
```

The APK is in `app\build\outputs\apk\release\`. Without `keystore.properties` it is unsigned (as F-Droid expects). See `keystore.properties.example` for signing your own builds.

Unit tests: `.\gradlew.bat testReleaseUnitTest`.

## How it is built

Plain Kotlin on the Android framework, with no AndroidX or other libraries, so the app stays small (under 10 MB, most of it Bible and commentary text) and runs on Android 5.0 (API 21) and newer. Screens are built in code. The pure logic (dates and the Church calendar, plans, fasting, diet, calendar files, importers, calculator, passcode) is in `core/` and covered by unit tests.

Bundled texts are in `content/` and are packed into `app/src/main/assets/packs/` by `python3 tools/pack_texts.py`; they are made by the scripts in `tools/` from the sources listed in [CONTENT_SOURCES.md](CONTENT_SOURCES.md). The only library is the public-domain XZ decoder (org.tukaani:xz).

## Licence

KATHOLIKI is released into the **public domain** ([The Unlicense](LICENSE)): anyone may use, copy, change and share it. Bundled texts are public-domain works; texts downloaded inside the app keep their own licences — see [CONTENT_SOURCES.md](CONTENT_SOURCES.md).

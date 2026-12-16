# Content sources

Only public-domain texts are bundled in KATHOLIKI. Copyrighted books can be added by each user from their own copies (Library), and stay on their phone.

| Text | Source | Status | Built by |
|---|---|---|---|
| King James Version with Apocrypha (1769 text, 80 books) | eBible.org `eng-kjv_usfm.zip` | Public domain. In the United Kingdom the KJV is under Crown letters patent. | `tools/bible_usfm.py` |
| Haydock Catholic Bible Commentary, Rev. George Leo Haydock (1859 edition) | Scanned public-domain edition (PDF text) | Public domain | `tools/haydock.py` |
| Catena Aurea, St Thomas Aquinas, translated under J. H. Newman (1841–45) | CrossWire SWORD module `Catena` (module by Tom Lemmens) | Public domain | `tools/catena.py` |
| JPS Tanakh 1917 (OT) and Weymouth New Testament (1903) | Verse-per-line text supplied by the developer | Public domain | `tools/bible_vpl.py` |
| Berean Standard Bible (BSB) | Verse-per-line text from BereanBible.com, supplied by the developer | Dedicated to the public domain (30 April 2023) | `tools/bible_vpl.py` |
| The Imitation of Christ, tr. William Benham (1886) | Project Gutenberg #1653 | Public domain | `tools/books.py` |
| The Spiritual Exercises of St Ignatius, tr. Elder Mullan SJ (1914) | Christian Classics Ethereal Library (exercises.txt) | Public domain (translator died 1925) | `tools/books.py` |
| Catechism of St Pius X, tr. Msgr John Hagan (1910–11) | Internet Archive `catechism-of-pope-saint-pius-x` | Public domain (translator died 1930); later editors' bracketed notes removed | `tools/books.py` |
| Book outlines | Berean Standard Bible book outlines (PDF) | Public domain (BSB dedicated to the public domain on 30 April 2023) | `tools/outlines_bsb.py` |
| Prayers and litanies | Traditional English wording in use before 1929 | Public domain | written in `data/Prayers.kt` |
| Daily verse list, fasting rules, diet dishes | Written for this app | Public domain (The Unlicense) | `data/Verses.kt`, `core/Fasting.kt`, `core/Diet.kt` |

## Not bundled (copyrighted)

These were considered and left out; users may import their own copies:

- Catechism of the Catholic Church (Libreria Editrice Vaticana; USCCB English translation). Plans list paragraph numbers only.
- New American Bible Revised Edition and its study notes.
- KingComments ("free non-commercial distribution", no reproduction without permission).
- Bridgeway Bible Commentary and Dictionary (all rights reserved).
- CTS prayer books (© Catholic Truth Society / ICEL).

## How the texts are packed

The texts above live as plain files in `content/` and are packed into `app/src/main/assets/packs/*.xz` by `tools/pack_texts.py` (xz is about 28% smaller than the APK's own compression). The app unpacks each pack into its private storage the first time it is needed. Run the script again after changing anything in `content/`.

## Downloaded on request (not in the APK)

The Bibles and languages screen downloads USFM files from eBible.org only when the reader taps Download. Each keeps its own licence (public domain or Creative Commons), shown before downloading. The 12 featured translations: swhulb, yor, arb-vd, francl, itafb, latVUC, noblb, spabll, porbrbsl, haw1868, cmn-cu89s, hin2017.

### CrossWire SWORD library

The CrossWire screen downloads CrossWire's module list and, on request, single modules from crosswire.org. Each module's licence (from its .conf file) is shown before download. Modules are converted on the phone for reading; nothing from CrossWire is in the APK.

### escriva.org (Meditations)

Works of St Josemaría Escrivá are fetched from the official escriva.org API on request, under its End User Licence Agreement (personal, educational and non-commercial use; texts shown as delivered, with attribution and a link to escriva.org). They are kept only on the reader's phone and never bundled or redistributed.

### Daily readings (USCCB) and reflections

The Readings screen downloads the day's page from bible.usccb.org only to read the **names and citations** of the readings (facts, not text); the passages are shown from the reader's own Bible, with a link to the official text on the USCCB site. The daily Gospel reflection comes from the public RSS feed of catholic-daily-reflections.com (© My Catholic Life! Inc., personal non-commercial use), shown as published with attribution and a link.

### Project Gutenberg

The Books tab offers a list of public-domain classics downloaded as EPUB from gutenberg.org on request.

## Considered and not bundled

- *The Way* and other works of St Josemaría Escrivá: copyright of his heirs; the escriva.org API licence forbids redistribution, so they are downloaded by the reader for personal use.
- Prayers from catholic-daily-reflections.com and texts from saintsbooks.com: all rights reserved; the app links to these sites instead.

- "Outlines of Every Book of the Bible" (truthsaves.org): no licence statement found, so it is not redistributed. Users can add their own copy in My library, or the author's permission can be requested.

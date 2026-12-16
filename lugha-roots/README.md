# Lugha Roots

*Lugha* means "language" in Kiswahili. This app was called Lingua Roots up to version 0.0.1.

**Learn African languages offline.** A free, open-source Android app with short lessons in 59 African languages, built from openly available language-course material.

- 59 languages from all five regions of Africa, about 31,800 words and phrases in 2,426 lessons.
- Every course starts with **letters and sounds**, then short themed lessons: swipe through the cards, then practise.
- Practice games: choose the meaning, match pairs and build the sentence.
- Works fully offline. **No account, no ads, no tracking, no permissions.**
- App interface in English, Kiswahili, Français, Español, Português, العربية, 中文, Dansk, Svenska and Norsk.
- Android 10 (API 29) and newer.

> **All content is a draft.** Every word shows the book and page it came from and is marked *Draft — not verified* until a fluent speaker has reviewed it. Corrections are very welcome (see [Contributing](#contributing)).

## Languages

| Region | Languages |
|---|---|
| East | Acholi, Amharic, Gĩkũyũ, Kikamba, Kiswahili, Luganda, Dholuo, Maa, Malagasy, Afaan Oromoo, Shinzwani (Comorian), and the Luhya dialects Bukusu, Maragoli, Samia, Tsotso-Kisa-Nyore and Wanga |
| West | Akan (Twi), Anufo, Bambara, Cape Verdean Kriolu, Ewe, Fon, Fulfulde/Pulaar, Guinea-Bissau Kriol, Hassaniya Arabic, Hausa, Ifè, Ikposso, Jahanka, Jola-Fonyi, Kabiye, Konkomba, Lama, Malinké, Mandinka, Mende, Moba, Mooré, Ntcham, Soninke, Susu, Tem, Temne, Wolof, Zarma |
| Central | Chadian Arabic |
| South | Bemba, Chichewa/Nyanja, Khoekhoegowab, Oshikwanyama, Oshindonga, Rukwangali, Sesotho, Setswana, Siswati, isiZulu |
| North | Central Atlas Tamazight, Moroccan Arabic (Darija), Tashelhit |

Where the source is in French (Fon), the English is our translation and each word says so.

## Download

- **F-Droid:** coming soon.
- **GitHub:** see [Releases](https://github.com/newsparkproductions-19/NSP19-apps/releases). Lugha Roots releases are named `Lugha Roots x.y.z`.

### Get updates automatically with Obtainium

[Obtainium](https://github.com/ImranR98/Obtainium) is a free, open-source app installer that installs apps straight from their GitHub releases and tells you when a new version is out. This repository holds more than one app, so add two filters:

1. Install Obtainium from its [releases page](https://github.com/ImranR98/Obtainium/releases) (or from F-Droid or IzzyOnDroid).
2. In Obtainium tap **Add App** and paste: `https://github.com/newsparkproductions-19/NSP19-apps`
3. Under **Filter release titles by regular expression** enter: `^Lugha Roots`
4. Under **Filter APKs by regular expression** enter: `LughaRoots.*\.apk`
5. Tap **Add**, then **Install**. Future versions of Lugha Roots will show up in Obtainium as updates.

The app is signed with the same release key every time, so updates install over the old version and keep your data.

## Build from source

You need JDK 17 and the Android SDK (API 35). On Windows:

```powershell
.\gradlew.bat test assembleDebug      # debug build + tests
.\gradlew.bat assembleRelease         # optimised release build
```

On Linux or macOS use `./gradlew` instead. The release APK is in `app/build/outputs/apk/release/`. It is unsigned unless you add a `keystore.properties` file (see [PUBLISHING.md](PUBLISHING.md)).

## How the app stays light

- The content is split into one small file per language. The app loads only the language you are learning (and the ones you browse), and frees them again when Android needs memory.
- Release builds are shrunk with R8, and there are no third-party libraries beyond AndroidX and kotlinx.serialization.
- No network access, no background work, no analytics.

## Project layout

| What | Where |
|---|---|
| App code (Kotlin, Jetpack Compose) | `app/src/main/java/com/nsp/lugharoots/` |
| Language index | `app/src/main/assets/content/content_pack.json` |
| One course file per language | `app/src/main/assets/content/courses/<code>.json` |
| Settings, themes, regions, article links | `app/src/main/assets/config/app_config.json` |
| Where every source came from, with rights notes | `content-sources/sources.json`, [CONTENT_SOURCES.md](CONTENT_SOURCES.md) |
| Interface translations | `app/src/main/res/values*/strings.xml` |
| More configuration notes | [CONFIGURATION.md](CONFIGURATION.md) |

## Contributing

- **Speakers:** report a wrong word or spelling with the app's feedback form, or open an issue naming the language, the word and the correct form.
- **Rights holders:** if you wrote one of the sources and want it credited differently or removed, please open an issue.
- **Developers:** pull requests are welcome. Run `gradlew test` before sending one.

## Licence

The code is licensed under the **GNU General Public License v3.0**; see [LICENSE](../LICENSE).

The learning content comes from the sources listed in [CONTENT_SOURCES.md](CONTENT_SOURCES.md). Most are U.S. Peace Corps materials believed to be in the public domain. A few sources have unconfirmed rights and are flagged there. Parts of the Afaan Oromoo course come from Wikipedia under CC BY-SA.

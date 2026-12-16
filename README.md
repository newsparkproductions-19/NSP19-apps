# NSP19 apps

Free and open-source apps by **New Spark Productions** (NSP19). Each app lives in its own folder, with its own build, changelog and release notes.

| App | What it does | Folder | Latest release |
|---|---|---|---|
| **Lugha Roots** | Learn African languages offline: 59 languages, short lessons, no tracking. Android 10+. | [`lugha-roots`](lugha-roots) | [Releases](https://github.com/newsparkproductions-19/NSP19-apps/releases?q=Lugha+Roots) |
| **KATHOLIKI** | Private Catholic companion: Bible with Catholic commentaries, reading plans, Digital Rosary, prayers, fasting and diet planners, calculator/notepad disguise. Android 5.0+. | [`katholiki`](katholiki) | [Releases](https://github.com/newsparkproductions-19/NSP19-apps/releases?q=KATHOLIKI) |

More apps will be added here.

## Downloads

Every app's APK is attached to its release on the [Releases page](https://github.com/newsparkproductions-19/NSP19-apps/releases). Releases are named after the app (for example "Lugha Roots 0.0.2") and tagged with the folder name (for example `lugha-roots-v0.0.2`).

To get updates automatically with [Obtainium](https://github.com/ImranR98/Obtainium), add this repository's address, then set two filters for the app you want:

| App | Filter release titles | Filter APKs |
|---|---|---|
| KATHOLIKI | `^KATHOLIKI` | `KATHOLIKI.*\.apk` |
| Lugha Roots | `^Lugha Roots` | `LughaRoots.*\.apk` |

Step-by-step instructions are in each app's README.

## Repository layout

```
NSP19-apps/
├── LICENSE          GPL-3.0, for every app unless its folder says otherwise (KATHOLIKI is public domain)
├── README.md        this page
├── katholiki/       KATHOLIKI (Android, plain Kotlin)
└── lugha-roots/     Lugha Roots (Android, Kotlin + Jetpack Compose)
```

Each app folder is a complete project: open or build it from inside that folder. See each app's README for build steps.

## Contact and contributions

Questions, bug reports and corrections are welcome in [Issues](https://github.com/newsparkproductions-19/NSP19-apps/issues). Start the title with the app's name, for example "Lugha Roots: wrong meaning for …".

## Licence

[GPL-3.0](LICENSE), except KATHOLIKI, which is public domain ([The Unlicense](katholiki/LICENSE)). Each app's content sources and their licences are listed in that app's folder.

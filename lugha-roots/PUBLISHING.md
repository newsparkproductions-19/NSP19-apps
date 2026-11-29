# Publishing Lugha Roots

How to release a version on GitHub and F-Droid. Lugha Roots lives in the `lugha-roots` folder of the [NSP19-apps](https://github.com/newsparkproductions-19/NSP19-apps) repository. Commands are for Windows PowerShell, run from `C:\dev\android\NSP19-apps\lugha-roots` unless a step says otherwise.

## 1. One-time setup

Install Git and the GitHub command-line tool, then sign in:

```powershell
winget install --id Git.Git -e
winget install --id GitHub.cli -e
# Close and reopen PowerShell, then:
gh auth login
```

Choose **GitHub.com → HTTPS → Login with a web browser**, and sign in as `newsparkproductions-19`.

## 2. The release signing key (keep it forever)

Android only installs an update if it is signed with the **same key** as the version already installed. If you lose this key, you can never update the GitHub version of the app again.

The key is `C:\dev\android\keys\linguaroots-release.jks`, with the alias `linguaroots`. It was made for this app before it was renamed, and it keeps its old file name and alias; only the app name changed.

To make a new key on another computer:

```powershell
mkdir C:\dev\android\keys
keytool -genkeypair -v -keystore C:\dev\android\keys\linguaroots-release.jks -alias linguaroots -keyalg RSA -keysize 4096 -validity 10000
```

Copy `keystore.properties.example` to `keystore.properties` and put in the passwords. Git ignores this file, so it is never uploaded. Back up the `.jks` file and the passwords somewhere safe.

## 3. Build the release

```powershell
.\gradlew.bat clean test assembleRelease
```

The signed APK is `app\build\outputs\apk\release\app-release.apk`. Install it on a phone and check it before publishing.

## 4. Commit, tag and publish a GitHub release

Several apps share this repository, so tags and releases start with the app's folder name.

```powershell
git add -A
git commit -m "Lugha Roots 0.0.2"
git push
git tag -a lugha-roots-v0.0.2 -m "Lugha Roots 0.0.2"
git push origin lugha-roots-v0.0.2
copy app\build\outputs\apk\release\app-release.apk LughaRoots-0.0.2.apk
gh release create lugha-roots-v0.0.2 LughaRoots-0.0.2.apk --title "Lugha Roots 0.0.2" --notes-file fastlane\metadata\android\en-US\changelogs\2.txt
```

Before committing, check that `git status` does **not** list `keystore.properties`, any `.jks` file or `local.properties`.

To follow updates with **Obtainium**, add `https://github.com/newsparkproductions-19/NSP19-apps` and set the release title filter to `^Lugha Roots`, so it ignores releases of other apps in the repository.

## 5. Submit to F-Droid

F-Droid only accepts apps that have been maintained for more than three months. The first request (!59439, for 0.0.1) was closed for that reason; resubmit from **March 2027**.

F-Droid builds the app itself from the source code and signs it with its own key, so the F-Droid version and the GitHub version can't update each other. That's normal.

1. In your GitLab fork of https://gitlab.com/fdroid/fdroiddata (gitlab.com/newsparkproduction/fdroiddata), update the `master` branch from F-Droid's.
2. Add the file `metadata/com.nsp.lugharoots.yml` with the contents of `fdroid/com.nsp.lugharoots.yml`. Put the full commit ID of the latest tag in `commit:`; get it with `git rev-parse "lugha-roots-v0.0.2^{commit}"`.
3. Open a merge request titled "New app: Lugha Roots" and mention the earlier request !59439.

The store text, icon and screenshots come from `fastlane/metadata/android/en-US/` in this folder. F-Droid reads them automatically.

## Releasing an update later

1. In `app/build.gradle.kts`, raise `versionCode` by 1 and set the new `versionName`.
2. Add `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt` and a section in `CHANGELOG.md`.
3. Follow step 4 with the new version number. Once the app is on F-Droid, it picks up new `lugha-roots-v…` tags automatically.

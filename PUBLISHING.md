# Publishing Lingua Roots

Steps to release a version on GitHub and F-Droid. Commands are for Windows PowerShell, run from `C:\dev\android\LinguaRoots`.

## 1. One-time setup

Install Git and the GitHub command-line tool, then sign in:

```powershell
winget install --id Git.Git -e
winget install --id GitHub.cli -e
# Close and reopen PowerShell, then:
gh auth login
```

Choose **GitHub.com → HTTPS → Login with a web browser**, and sign in as `newsparkproductions-19`.

## 2. Create your release signing key (once, keep it forever)

Android only installs an update if it is signed with the **same key** as the version already installed. If you lose this key, you can never update the GitHub version of the app again.

```powershell
mkdir C:\dev\android\keys
keytool -genkeypair -v -keystore C:\dev\android\keys\linguaroots-release.jks -alias linguaroots -keyalg RSA -keysize 4096 -validity 10000
```

If `keytool` is not found, use Android Studio's copy:
`& "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" -genkeypair ...` (same options).

Then copy `keystore.properties.example` to `keystore.properties` and put in the passwords you chose. Git ignores this file, so it is never uploaded. Back up the `.jks` file and the passwords somewhere safe, such as a password manager or a USB stick.

## 3. Build the release

```powershell
.\gradlew.bat clean test assembleRelease
```

The signed APK is `app\build\outputs\apk\release\app-release.apk`. Install it on a phone and check it before publishing.

## 4. Upload the code to GitHub

The empty repository already exists at https://github.com/newsparkproductions-19/lingua-roots.

```powershell
git init -b main
git add .
git commit -m "Lingua Roots 0.0.1"
git remote add origin https://github.com/newsparkproductions-19/lingua-roots.git
git push -u origin main
```

Before committing, check that `git status` does **not** list `keystore.properties`, any `.jks` file, or `local.properties`.

## 5. Tag the version and publish a GitHub release

```powershell
git tag -a v0.0.1 -m "Lingua Roots 0.0.1"
git push origin v0.0.1
copy app\build\outputs\apk\release\app-release.apk LinguaRoots-0.0.1.apk
gh release create v0.0.1 LinguaRoots-0.0.1.apk --title "Lingua Roots 0.0.1" --notes-file fastlane\metadata\android\en-US\changelogs\1.txt
```

## 6. Submit to F-Droid

F-Droid builds the app itself from your source code and signs it with its own key, so the F-Droid version and the GitHub version can't update each other. That's normal.

1. Create an account on https://gitlab.com.
2. Fork https://gitlab.com/fdroid/fdroiddata.
3. In your fork, add the file `metadata/com.nsp.linguaroots.yml` with the contents of `fdroid/com.nsp.linguaroots.yml` from this repository.
4. Open a merge request titled "New app: Lingua Roots". F-Droid's reviewers check the build and may ask questions in the merge request.

Easier option: open a "Request for Packaging" issue at https://gitlab.com/fdroid/rfp/-/issues with the repository link, and a volunteer will do steps 2–4.

The store text and icon come from `fastlane/metadata/android/en-US/` in this repository. F-Droid reads them automatically.

## Releasing an update later

1. In `app/build.gradle.kts`, raise `versionCode` by 1 and set the new `versionName` (for example 2 and "0.0.2").
2. Add `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt` and a section in `CHANGELOG.md`.
3. Commit, then tag `v<versionName>` and push the tag. F-Droid picks up new tags automatically.

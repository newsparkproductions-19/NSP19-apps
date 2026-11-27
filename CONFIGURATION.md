# Configuration

Most changes need **no code edits**. A missing or wrong value never crashes the app: it falls back to a default.

## Build-time: `branding.properties`

| Key | Default | Notes |
| --- | --- | --- |
| `appName` | Lingua Roots | Name under the launcher icon |
| `applicationId` | com.nsp.linguaroots | Changing it installs as a separate app |

Launcher icon: replace `res/drawable/ic_launcher_foreground.xml` (keep the artwork inside the central 66×66 of the 108×108 canvas) and the colour in `res/values/ic_launcher_background.xml`.

## Runtime: `assets/config/app_config.json`

Texts are objects keyed by interface language: `{ "en": "...", "sw": "..." }`. If a language is missing, English is used.

| Field | Type | Default / rule |
| --- | --- | --- |
| `displayName` | text | "Lingua Roots"; blank → default |
| `shortDescription` | localised text | shown on the welcome screen |
| `theme.light`, `theme.dark` | colours `#RRGGBB` | invalid colour → default colour |
| `theme.fontFamily` | `default`, `sans`, `serif` | must support your diacritics |
| `levels` | list of localised text | empty → 3 defaults |
| `learningGoals` | list of localised text | empty → 4 defaults |
| `dailyGoalOptions` | list of numbers 1–20 | invalid → `[1,2,3]` |
| `feedbackCategories` | `id`, `label`, `help`, `allowsRating` | empty → 5 defaults |
| `texts.about / privacy / attribution / guidelines` | localised text | empty → section hidden |
| `features.*` | true/false | `profile`, `flashOnCorrect`, `emailFeedback`, `userColours`, `notes` (on); `audio`, `notifications`, `accounts`, `communityPosts`, `contributorUploads`, `secondReview` (off in Stage 1) |
| `contactEmail` | email address | Used for "Email the team" and "Send by email". Invalid or empty → email options hidden |
| `theme.light.success`, `theme.dark.success` | colour | Colour of the flash on a correct answer |
| `avatarEmojis` | list of emoji (max 24) | Choices for the profile picture |
| `accentPresets` | list of `{name, light, dark}` (max 12) | Colour choices in Profile → Appearance; learners can also pick a custom colour. Turn off with `features.userColours` |
| `avatarColors` | list of `#RRGGBB` (max 12) | Background colours for initials/emoji avatars; invalid entries dropped |

## Content: `assets/content/content_pack.json` and `assets/content/courses/`

Since 0.0.1 the content is split so the app stays light:

- `content_pack.json` is a small **index**: pack id, version and the `languages` list (no courses).
- `courses/<code>.json` holds one language's courses as a JSON list, e.g. `courses/swh.json` for Kiswahili. The file name must be the language `code`, and every unit, lesson and entry id must start with `<code>-`, because the app finds an id's language from that prefix.
- The app loads a course file only when that language is opened, and drops it again when Android needs memory.

The format of a course, unit, lesson and entry is unchanged:

```
ContentPack { packId, version, isSample,
  languages: [ { code, englishName, nativeName, direction: "ltr"|"rtl", enabled, group, varieties: [ { id, name, note } ] } ],
  courses:   [ { id, languageCode, title, description, status,
                 units: [ { id, title, lessons: [ { id, title, objective, estimatedMinutes, status, sources,
                   entries: [ { id, varietyId, term, transliteration, meanings[], partOfSpeech,
                                example, exampleTranslation, usageNote, variants[], uncertaintyNote,
                                status, lastReviewed, sources: [ { title, locator } ] } ] } ] } ] } ] }
```

`status` is one of `reviewed`, `in_review`, `draft`, `variation_noted`. Unknown values become `draft`.
Content is shown as verified **only** when `isSample` is `false` **and** the status is `reviewed` or `variation_noted`.
Empty fields are hidden on screen, never shown as blank labels.

`group` (optional) joins languages under one name. For example, the five Luhya dialects all have `"group": "Luhya"`: learners pick "Luhya" and then the dialect from a dropdown.

## Sounds, alphabet and sentence lessons

Each language in `content_pack.json` can carry:

- `sounds`: a list of `{ "letters": "ng'", "hint": "ng as in “singer”" }`. Letters starting with `(` (for example `(stress)`) are general notes shown once per lesson. These drive the "Say it first" step and the alphabet lesson.
- `script`: `"latin"` (default) or `"ethiopic"`. Ethiopic words with no `transliteration` get an automatic romanisation that follows the Peace Corps Ethiopia guide.
- `openSyllables`: `true` for languages whose syllables end in a vowel (most Bantu languages); `penultStress`: `true` to show stress on the second-last syllable (Kiswahili).

Each lesson can carry `kind` (`"words"`, `"alphabet"` or `"sentences"`) and, for sentence lessons, a `grammarNote`. Each entry can carry `pronunciation` (as printed in the source, for example the tone-marked Bukusu forms).

Feature flags: `pronunciationGuide` turns the "Say it first" step on or off; `sentenceBuilder` turns the "Build the sentence" practice on or off.

## Articles

Article and media links live in `app_config.json` under `articles` (`id`, `title`, `url` http/https only, `kind`, `languageCode`, `summary`, `source`; at most 500). Each new language gets its Wikipedia article. The feature flag `articles` shows or hides the Explore tab. (The Admin section was removed; edit these files and rebuild.)

## Regions

`regions` — list of `{id, label}`; Explore and the language list show them in this order
(default: East Africa, West Africa, Central Africa, South Africa, North Africa). Each language has a `region` id in the
content file. A region with no languages shows "No languages here yet".

## Learning paths (from the learning-module brief)

The Learn screen follows: **learning path → grade or adult goal → unit → theme → lesson → practice**.

| Field | Meaning |
| --- | --- |
| `learningPaths.school` | `enabled`, `label`, `educationSystem`, `curriculumName`, `curriculumVerified` (keep `false` until a real curriculum is supplied and reviewed), `grades` (default 1–12), `gradeLabel` (`"Grade %d"`), `bands` (grade groups with an editable design note), `unverifiedNotice` |
| `learningPaths.adult` | `enabled`, `label`, `goals`: `{id, label, themes[]}`; a goal's themes decide which lessons are recommended |
| `learningPaths.explore` | `enabled`, `label` |
| `themes` | `{id, label}`; lessons list theme ids in `themes` |
| `weeklyGoalOptions` | choices when the learner picks a weekly goal (daily choices: `dailyGoalOptions`) |

Lessons may also carry `gradeBands` (e.g. `["g1-3"]`) and `teacherNotes`. No lesson is assigned to a grade yet, so the
school path shows all lessons with the "not curriculum verified" notice.

## Learner colours

Profile → Colours lets each learner set the app background, the header and the buttons, as one colour or a gradient
(not for buttons), using a colour square, a hue bar or a hex code. Text colours are recalculated so they stay readable.
`features.userColours` turns this off; `features.headerLogo` shows or hides the logo in the header.
The header logo is `res/drawable/ic_launcher_foreground.xml`.

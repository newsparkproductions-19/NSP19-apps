# Testing — Stage 1

Compatibility is claimed only for configurations actually tested. Fill in the table as you test.

## Configurations

| Configuration | Device / emulator | Result | Date |
| --- | --- | --- | --- |
| Android 10 (API 29) | | | |
| Newest Android (API 35+) | | | |
| Low memory (1–2 GB RAM) | | | |
| Small screen (~5", 720p) | | | |
| Large screen / tablet | | | |
| Largest font + display size | | | |
| Dark mode | | | |
| TalkBack screen reader | | | |

## Core flows (check on each)

- [ ] Install and first launch
- [ ] Onboarding: complete it; also try Skip
- [ ] Learn tab shows language, daily goal, continue button
- [ ] Explore: switch active language
- [ ] Open a lesson; save a word (heart); unsave it
- [ ] Practice: Choose the meaning (get one wrong, retry) and Match pairs
- [ ] Mark lesson complete; daily goal updates
- [ ] Saved tab: review saved words
- [ ] Community: submit each feedback type; empty message shows an error; double-tap Submit sends once
- [ ] Rotate the screen while writing feedback: the text stays
- [ ] Profile: change daily goal, theme, show intro again
- [ ] Airplane mode: everything still works (Stage 1 needs no internet)
- [ ] Install a newer build over the old one: progress and saved words remain

## Automated

`.\gradlew.bat test` checks config defaults and validation, unknown statuses, and that sample content is never shown as verified.

# Store metadata

Descriptions, changelogs and images used by F-Droid and IzzyOnDroid (the standard
[Fastlane supply layout](https://f-droid.org/docs/All_About_Descriptions_Graphics_and_Screenshots/)).

- `metadata/android/en-US/title.txt`, `short_description.txt` (max 80 chars), `full_description.txt` (max 4000, basic HTML).
- `metadata/android/en-US/changelogs/<versionCode>.txt`: one file per release, named by `versionCode`
  (`major*10000 + minor*100 + patch`, so 0.15.1 is `1501`), max 500 bytes. Add one when you bump the version.
- `metadata/android/en-US/images/icon.png` (512x512) and `phoneScreenshots/1.png`, `2.png`, ...:
  **not added yet**. Use screenshots with made-up medicines only (no real health data).

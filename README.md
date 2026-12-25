# Moonrise Chest Analyzer

Android app for manually recording Myths of Moonrise chest rewards and comparing observed frequencies with configured drop rates.

## Build APK
Open this folder in Android Studio and sync Gradle, then run `gradle assembleDebug`.
GitHub Actions builds a debug APK on each push to `main` and uploads it as the `Moonrise-Chest-Analyzer-APK` workflow artifact.

## Important
This app does not interact with or modify Myths of Moonrise. It cannot predict or force a server-side random reward. It records the outcomes the player enters manually.

The initial rates 3%, 9%, 11%, 33% total 56%; the remaining 44% is assigned to Other / unlisted so the default table totals 100%. Edit this to match the actual chest.

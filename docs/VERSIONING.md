# Versioning Convention

Sonnet uses a three-digit version format: **`MAJOR.MINOR.PATCH`** (for example, `1.0.1`).

## Digit Definitions

| Position | Name | When to Increment | Example |
| :--- | :--- | :--- | :--- |
| **1st digit** | `MAJOR` | Major overhauls, breaking architecture changes, or full redesigns. Resets `MINOR` and `PATCH` to `0`. | `1.2.4` → `2.0.0` |
| **2nd digit** | `MINOR` | New user-facing features or notable capability additions that remain compatible with existing data. Resets `PATCH` to `0`. | `1.0.1` → `1.1.0` |
| **3rd digit** | `PATCH` | Bug fixes, regression patches, and small stability or visual refinements. | `1.0.0` → `1.0.1` |

## Android `versionCode`

- `versionCode` in `app/build.gradle.kts` is a strictly increasing integer (`1`, `2`, `3`, ...).
- Increment `versionCode` by `1` on every release, regardless of whether `versionName` bumps `MAJOR`, `MINOR`, or `PATCH`.

## Release Checklist

1. Update `versionCode` and `versionName` in `app/build.gradle.kts`.
2. Add the new entry at the top of `docs/CHANGELOG.md`.
3. Add the matching `ReleaseNote` at the top of `ReleaseNotesCatalog` (setting `isCurrent = true` on the newest release only).
4. Run `./gradlew :app:testDebugUnitTest` and verify the app compiles cleanly.

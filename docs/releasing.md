# Releasing Dotline

Internal notes on signing, versioning and publishing. Every command below runs from the repository root.

## Commands at a glance

| Command | What it does |
|---|---|
| `make ci` | Lint and tests, the same checks the Tests pipeline runs |
| `make apk` | Signed release APK at `apk/dotline.apk` |
| `make aab` | Signed release App Bundle at `apk/dotline.aab` (Google Play format) |
| `make install` | Builds the signed release and installs it on a connected phone (`make install ADB="adb -P 5039"` for a non-default adb port) |
| `make publish` | Builds the signed APK and creates the GitHub release `v<versionName>` |

`make apk`, `make aab`, `make install` and `make publish` need the release key described below. Release builds never fall back to the debug key.

## 1. Release key (once)

Updates install over an existing app only if they are signed with the same key. Create the key once, keep it outside the repository and back it up. If it is lost, phones cannot update the app any more and users would have to uninstall it first.

```sh
mkdir -p ~/keys
keytool -genkeypair \
  -keystore ~/keys/dotline-release.jks \
  -alias dotline \
  -keyalg RSA -keysize 4096 \
  -validity 10000
```

`keytool` asks for a password and a name, which can be anything. It ships with any JDK; on this machine it is `~/tools/jdk-21*/bin/keytool`.

Back up `~/keys/dotline-release.jks` and its password, for example in a password manager. Never commit the key: `*.jks` and `*.keystore` are git-ignored.

## 2. `.env`

The release build reads the key from `.env` in the repository root. Git ignores `.env`; `.env.example` lists the variables.

```sh
cp .env.example .env   # only if .env does not exist yet
```

```sh
DOTLINE_KEYSTORE=/home/simon/keys/dotline-release.jks
DOTLINE_KEYSTORE_PASSWORD='your keystore password'
DOTLINE_KEY_ALIAS=dotline
DOTLINE_KEY_PASSWORD='your key password'
```

- Use the absolute path to the keystore.
- Put passwords in single quotes, so characters like `$`, `!` or spaces are kept as typed.
- `keytool` does not ask for a separate key password (its default keystore format uses one password), so both password variables get the same value.

Check it with `make apk`. If something is missing, the build stops with a message saying which setting to fix.

## 3. Versioning

The version lives in `app/build.gradle.kts`:

```kotlin
versionCode = 1
versionName = "1.0"
```

- **`versionCode`**: a whole number that must go up by at least 1 with every published build. Android refuses to install an update with the same or a lower `versionCode`, and stores reject it.
- **`versionName`**: what people see, and the GitHub release tag (`v1.0`). Use `major.minor.patch`:
  - patch (`1.0.1`): bug fixes only
  - minor (`1.1.0`): new features, nothing removed
  - major (`2.0.0`): big changes, or anything that breaks saved data such as History

Bump both in one commit, for example "Release 1.1.0", before building the release.

## 4. Releasing

1. Merge the changes into `main`. The Tests pipeline on the pull request must be green.
2. On an up-to-date `main`, bump `versionCode` and `versionName`, then commit and push.
3. Run `make ci` locally as a last check.
4. Run `make publish`.

`make publish` builds the signed APK, tags the current commit as `v<versionName>` and creates a GitHub release with the APK attached and release notes generated from the commits. It releases the current commit, so commit and push first. It fails if that version tag already exists, which usually means the version was not bumped.

To test the release on a phone first, run `make install`.

## 5. Distribution

### GitHub Releases

Created by `make publish`. People install by downloading `dotline.apk` from the Releases page; Android asks once to allow installs from the browser. For automatic updates, they can add the repository URL to the free [Obtainium](https://obtainium.imranr.dev/) app.

### itch.io

1. Create a project with kind *Downloadable* and platform *Android*.
2. Upload `apk/dotline.apk` from `make apk`, or the APK from the GitHub release.
3. For each new version, upload the new APK and remove or hide the old one.

Free, no review. itch.io can also take uploads from its `butler` command-line tool if manual uploads get tedious.

### Google Play (not used)

Requires a one-time US$25 developer account, an App Bundle (`make aab`), and a 14-day closed test with at least 12 testers for new personal accounts. The app ID `com.simonzanta.dotline` is already Play-compatible.

## 6. Tests pipeline

`.github/workflows/tests.yml` runs `make lint` and `make test` on every pull request and every push to `main`. It does not build or publish releases.

- The **Test results** check on the pull request shows the counts and any failing test with its error. The run's Summary page has a table of every test.
- Lint fails the run on errors. Warnings only appear in the downloadable `reports` artifact.
- If a run fails in setup before any test runs (for example "could not resolve plugin artifact"), it is usually a temporary download problem on GitHub's side. Use *Re-run failed jobs*.

## Troubleshooting

| Problem | Cause and fix |
|---|---|
| `Missing .env` or `DOTLINE_KEYSTORE ... must point to your release keystore file` | `.env` is missing, or the keystore path is empty or wrong. See step 2. |
| `Keystore was tampered with, or password was incorrect` | Wrong `DOTLINE_KEYSTORE_PASSWORD`. |
| `Cannot recover key` | Wrong `DOTLINE_KEY_PASSWORD` or `DOTLINE_KEY_ALIAS`. |
| Phone says the app is not installed / update conflicts | The installed app is signed with a different key (debug or another release key). Uninstall it first; its History is lost. |
| `make publish` says the release already exists | The version was not bumped. See step 3. |

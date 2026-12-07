# Releasing

Pushing a tag `vMAJOR.MINOR.PATCH` runs [.github/workflows/release.yml](.github/workflows/release.yml), which:

1. **build:** builds and tests an unsigned, R8-minified APK and AAB (`versionName` = tag,
   `versionCode` = `MAJOR*10000 + MINOR*100 + PATCH`). This job has no secrets, and starts without Gradle caches.
2. **sign:** signs them with the release key. This job runs in the `release` environment, so it **waits for your
   approval**: open the workflow run (GitHub also e-mails you), click *Review deployments*, tick `release` and
   approve. It runs no Gradle build and only GitHub's own actions, and deletes the key file when it's done.
3. **github:** checks that both files are signed with the release certificate, attests their provenance (see
   [SECURITY.md](SECURITY.md#verifying-a-download)) and publishes a GitHub release with the APK, its SHA-256, the
   certificate's SHA-256 and generated release notes. `0.x` versions are marked as pre-releases.
4. **play:** uploads the AAB to Google Play (only once Play credentials are configured, see below).

```sh
git tag v0.1.0
git push origin v0.1.0
```

Release tags and published releases are immutable: they can't be moved, deleted or changed. If a release fails after
its tag was pushed, fix the problem and release the next patch version.

## One-time setup

### 1. Release key

Every release is signed with the **release key**. Android only installs an update over an app signed with the same
key, so it must never change: if it is lost, everyone who installed from GitHub has to uninstall (losing their
alarms) to get the next version. Keep the key file and its password **outside** the repository, backed up in a
password manager.

It was generated once with (PKCS12, so the key password is the store password):

```sh
keytool -genkeypair -keystore pathwake-release.jks -storetype PKCS12 -alias pathwake -keyalg RSA -keysize 4096 \
  -validity 10000 -dname "CN=Pathwake"
```

### 2. GitHub secrets

The signing secrets belong to the `release` environment (Settings > Environments), which only `v*` tags can use
and which requires your approval. Don't add them as repository secrets: every workflow run could read those.

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("pathwake-release.jks")) | gh secret set RELEASE_KEYSTORE_BASE64 --env release
gh secret set RELEASE_KEYSTORE_PASSWORD --env release
gh secret set RELEASE_KEY_ALIAS --env release        # pathwake
gh secret set RELEASE_KEY_PASSWORD --env release     # same as the store password
```

The workflow rejects files signed with any other certificate than the one in its `CERTIFICATE_SHA256`.

To build a signed release locally, add the same values to `~/.gradle/gradle.properties`
(`RELEASE_KEYSTORE_FILE=<absolute path to pathwake-release.jks>`, `RELEASE_KEYSTORE_PASSWORD=...`,
`RELEASE_KEY_ALIAS=...`, `RELEASE_KEY_PASSWORD=...`).

## Google Play (not set up yet)

### 3. Play Console

1. Create a [Play Console developer account](https://play.google.com/console/signup) (one-time fee, identity verification).
   New personal accounts must run a **closed test with at least 12 testers for 14 days** before production access is granted.
2. Create the app. The package name is `io.github.emilmelgaard.pathwake` and can never be changed.
3. Play App Signing: choose to **use your own app signing key** and upload the release key (Play Console explains
   how to encrypt it with its PEPK tool). Then Play and GitHub builds have the same signature and can update each
   other. The release key can also be registered as the upload key, which is what the workflow signs the AAB with.
   (If Google generates the app signing key instead, Play and GitHub installs can't update each other.)
4. Push a tag, download the AAB from the workflow run's `signed` artifact, and upload it **manually** to the internal
   testing track (the Play API can only publish to apps that already have an upload).
5. Complete the store listing, content rating, target audience and Data safety form, and add a privacy policy URL.
6. Under Policy > App content, declare the alarm permissions (all are core alarm-clock functionality):
   - **Exact alarms** (`USE_EXACT_ALARM`): the app is an alarm clock; alarms must ring at the time the user set.
   - **Full-screen intent** (`USE_FULL_SCREEN_INTENT`): a ringing alarm shows its puzzles over the lock screen.
   - **Foreground service** (`systemExempted`): the alarm rings (sound, vibration) until its puzzles are solved or
     it times out. If Play Console asks for a video, record an alarm ringing on a locked device.

### 4. Automated Play uploads

1. In Google Cloud, create a project, enable the **Google Play Android Developer API**, create a service account and
   download a JSON key.
2. In Play Console > Users and permissions, invite the service-account e-mail and grant release permissions for this app.
3. Store the key in the `play` environment (only `v*` tags can use it), then delete the local JSON file:
   `Get-Content -Raw service-account.json | gh secret set PLAY_SERVICE_ACCOUNT_JSON --env play`. Grant the
   service account only the release permissions it needs.

Optional repository variables (`gh variable set NAME --body VALUE`):

| Variable              | Default    | Notes                                                       |
|-----------------------|------------|-------------------------------------------------------------|
| `PLAY_TRACK`          | `internal` | `internal`, `alpha` (closed), `beta` (open), `production`   |
| `PLAY_RELEASE_STATUS` | `draft`    | Set to `completed` once the app has been published once     |

## Repository security

- **Actions** are pinned to commits in [.github/workflows/actions.lock](.github/workflows/actions.lock). After
  adding or changing a `uses:` line, run `gh actions-lock` (`gh extension install github/gh-actions-lock`) and
  commit the lockfile; CI fails if they disagree. Dependabot updates both. The repository requires actions to be
  pinned to a commit.
- **Rulesets:** `main` only changes through pull requests whose `build` check passed, and can't be force-pushed or
  deleted. `v*` tags can't be moved or deleted, and only admins can create them.
- **Releases are immutable**: once published, their files and tag can't be changed.
- CodeQL code scanning, secret scanning with push protection, Dependabot alerts and security updates, and private
  vulnerability reporting ([SECURITY.md](SECURITY.md)) are on.
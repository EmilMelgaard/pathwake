# Releasing

Pushing a tag `vMAJOR.MINOR.PATCH` runs [.github/workflows/release.yml](.github/workflows/release.yml), which:

1. **build:** checks the [release notes](#release-notes), then builds and tests an unsigned, R8-minified APK and AAB
   (`versionName` = tag, `versionCode` = `MAJOR*10000 + MINOR*100 + PATCH`). This job has no secrets, and starts
   without Gradle caches.
2. **sign:** signs them with the release key. This job runs in the `release` environment, so it **waits for your
   approval**: open the workflow run (GitHub also e-mails you), click *Review deployments*, tick `release` and
   approve. It runs no Gradle build and only GitHub's own actions, and deletes the key file when it's done.
3. **github:** checks that both files are signed with the release certificate, attests their provenance (see
   [SECURITY.md](SECURITY.md#verifying-a-download)) and publishes a GitHub release with the APK, its SHA-256, the
   certificate's SHA-256, the release notes and a generated list of changes. `0.x` versions are marked as
   pre-releases.
4. **play:** uploads the AAB with the release notes to Google Play once `github` has checked it. This job runs in the
   `play` environment, so it also **waits for your approval**; approve it to release to the Play testers, or reject
   it to keep the release on GitHub only. See [Automated Play uploads](#4-automated-play-uploads).

```sh
git tag v0.1.0
git push origin v0.1.0
```

Release tags and published releases are immutable: they can't be moved, deleted or changed. If a release fails after
its tag was pushed, fix the problem and release the next patch version.

### Release notes

Before tagging, merge the release notes into `main`: `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt`,
e.g. `10203.txt` for 1.2.3. Google Play shows them as "What's new" and allows at most 500 characters; the GitHub
release starts with them, and F-Droid reads the same folder. Write a few `• ` lines for users: what changed for them,
not how. The release fails without them.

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

## Google Play

The store listing (texts, icon, feature graphic and screenshots) is in
[fastlane/metadata/android/en-US](fastlane/metadata/android/en-US), in the layout that fastlane and F-Droid use. The
privacy policy is [PRIVACY.md](PRIVACY.md). Play wants it linked both in the listing and in the app, which links to it
under *Settings* > *About*.

### 3. Play Console

New personal developer accounts must run a **closed test with at least 12 testers for 14 days** before they can apply
for production access, so start it early. Play Console's menus move around; search for the page names below.

1. **Create the app:** name `Pathwake: Puzzle Alarm Clock`, default language English (United States), app, free.
   The package name `io.github.emilmelgaard.pathwake` comes with the first upload and can never be changed.
2. **App signing, before the first release is rolled out:** new apps get Google-generated app signing keys by
   default. Then Play and GitHub installs couldn't update each other, so on the *Play app signing* page choose
   *Change key*, then provide a copy of your own key (*Export and upload a key from Java keystore*), and follow the
   steps with Google's PEPK tool and the release key (alias `pathwake`). Don't register a separate upload key: the
   release key is then also the upload key, which is what the workflow signs the AAB with. A separate upload key
   would add little here, because the release key is used by the workflow anyway. Afterwards, the page must show
   the release key's certificate as the app signing key (SHA-256 `A0:52:35:F0:...:3B:55`, see
   [SECURITY.md](SECURITY.md#verifying-a-download)). Play also offers quantum-ready signing with Google-generated
   keys for Android 17 and newer; if it still lists such keys, check on an Android 17 device that the GitHub APK
   installs over the Play version before releasing to production.
3. **App content:** fill in the forms with the answers below. Closed testing needs the whole app setup done first.
4. **Store settings:** category *Tools*, your contact e-mail (shown publicly), website
   `https://github.com/EmilMelgaard/pathwake`.
5. **Main store listing:** copy the texts and upload the graphics from the fastlane folder (`phoneScreenshots`,
   `sevenInchScreenshots`, `tenInchScreenshots`, `featureGraphic.png`, `icon.png`). When saving, label the icon and
   feature graphic as made with AI; the screenshots are real.
6. **Closed testing**, which is what production access requires (*Test and release* > *Testing* > *Closed testing*,
   track *Alpha*):
   1. Countries: all. Testers: an e-mail list, or a Google Group that testers join themselves, and a feedback
      e-mail or URL, e.g. `https://github.com/EmilMelgaard/pathwake/issues`.
   2. *Create new release* and upload `pathwake-X.Y.Z.aab` from the `signed` artifact of the tag's Release run
      (Actions > Release > the run > Artifacts). The Play API can only upload to apps that already have a release, so
      this first one is manual; the `play` job uploads later ones.
   3. Send the changes for review (*Publishing overview*). Closed tests are reviewed; that can take a few days.
   4. Once approved, share the opt-in link, `https://play.google.com/apps/testing/io.github.emilmelgaard.pathwake`
      (Play doesn't e-mail testers). Testers accept it with the Google account they use on their device and install
      Pathwake from Play. They must **stay opted in for 14 days in a row**, so ask them to keep it installed and set
      an alarm or two, and recruit a few more than 12. Testers can be added to the list at any time, without a review.
   5. Collect their feedback (GitHub issues, e-mail, or *Ratings and reviews* > *Testing feedback*): the production
      application asks for a summary.
7. **Internal testing** (optional): a release there reaches up to 100 testers within minutes, without review. Handy
   for trying a build on your own devices.
8. **Production:** after 14 days with at least 12 testers opted in, *Dashboard* > *Apply for production*, and answer
   the questions about the test, the app and its readiness.
#### App content answers

| Form | Answer |
|---|---|
| Privacy policy | `https://github.com/EmilMelgaard/pathwake/blob/main/PRIVACY.md` |
| App access | All functionality is available without special access |
| Ads | No ads |
| Content rating | A utility app. No to every question: no violence, sexual content, bad language, drugs, gambling, user-to-user interaction, location sharing or purchases. Expected rating: Everyone / PEGI 3 |
| Target audience | 13 and older; the app isn't designed for children, so it isn't in the Families program |
| Data safety | No data collected and no data shared: everything stays on the device. Android's own backup is made by Android, under the user's Google account, and the app never sees it |
| Advertising ID | Not used |
| Government, financial, health and news apps | None of these |
| Exact alarms (`USE_EXACT_ALARM`) | Core functionality: alarm clock |
| Full-screen intent (`USE_FULL_SCREEN_INTENT`) | Alarm clock: a ringing alarm shows its puzzles over the lock screen |
| Foreground service (`systemExempted`) | See below |

Foreground service declaration, for the alarm-ringing service (type `systemExempted`, which is allowed for apps with
exact alarms; enter the use case manually):

- **Feature:** when an alarm goes off, Pathwake plays its sound and vibrates until the user has solved its puzzles
  or the alarm stops by itself after the time the user chose.
- **If the task is deferred:** the alarm rings late, so the user may oversleep.
- **If the task is interrupted:** the alarm stops ringing before the user is awake (Pathwake restarts it after a
  reboot, but other interruptions silence it).
- **Video:** a screen recording that sets an alarm, locks the device, shows the alarm ringing over the lock screen,
  and solves the puzzle. Upload it to YouTube as unlisted and paste the link. Pathwake's is
  `https://youtu.be/0aN8-IL9SzQ`. Play didn't ask for this declaration for the closed test.
### 4. Automated Play uploads

The `play` job signs in to Google Play without a stored key, with
[workload identity federation](https://github.com/google-github-actions/auth): GitHub gives the job a short-lived
token that says which repository, workflow, tag and environment it runs in, and Google Cloud only exchanges it for
the upload service account's credentials if they match. Approving the job sends the release to Google's review; the
track's testers get it once it's approved. Nothing reaches Play testers without your approval.

What was set up (Google Cloud project `pathwake-play`, number 698218797664):

1. The **Google Play Android Developer**, IAM, IAM Service Account Credentials and Security Token Service APIs are
   enabled.
2. Service account `play-upload@pathwake-play.iam.gserviceaccount.com`, without roles or keys. Never create a key
   for it.
3. Workload identity pool `github` with OIDC provider `pathwake-release` (issuer
   `https://token.actions.githubusercontent.com`). Its attribute condition only accepts this repository
   (`repository_id` 1469937172, owner 18086104), `release.yml` on a `v*` tag, in the `play` environment. Creating
   pools needs the *Workload Identity Pool Admin* role, which project owners don't have; grant it to yourself while
   changing them.
4. The pool's identities with `attribute.repository_id/1469937172` may impersonate the service account (*Workload
   Identity User*).
5. In Play Console > Users and permissions, the service account has *Release apps to testing tracks* for Pathwake
   (plus the read-only defaults). To release to production through it, it also needs *Release to production*.
6. The `play` environment only allows `v*` tags and requires your approval.

Repository variables (`gh variable set NAME --body VALUE`); the `play` job is skipped while `PLAY_SERVICE_ACCOUNT`
is empty:

| Variable                          | Value                                                                    |
|-----------------------------------|--------------------------------------------------------------------------|
| `PLAY_SERVICE_ACCOUNT`            | `play-upload@pathwake-play.iam.gserviceaccount.com`                      |
| `PLAY_WORKLOAD_IDENTITY_PROVIDER` | `projects/698218797664/locations/global/workloadIdentityPools/github/providers/pathwake-release` |
| `PLAY_TRACK`                      | `alpha` (the closed test). Default `internal`; also `beta` (open), `production` |
| `PLAY_RELEASE_STATUS`             | `completed`: sent to review, then rolled out. Default `draft`: roll it out in Play Console |

## Repository security

- **Actions** are pinned to commits in [.github/workflows/actions.lock](.github/workflows/actions.lock). After
  adding or changing a `uses:` line, run `gh actions-lock` (`gh extension install github/gh-actions-lock`) and
  commit the lockfile; CI fails if they disagree. Dependabot updates both. The repository requires actions to be
  pinned to a commit.
- **Rulesets:** `main` only changes through pull requests whose `build` check passed, and can't be force-pushed or
  deleted. `v*` tags can't be moved or deleted, and only admins can create them.
- **Releases are immutable**: once published, their files and tag can't be changed.
- **Environments:** `release` (the signing secrets) and `play` (Google Play access) only run for `v*` tags, after
  your approval. Google Play access needs no stored key.
- CodeQL code scanning, secret scanning with push protection, Dependabot alerts and security updates, and private
  vulnerability reporting ([SECURITY.md](SECURITY.md)) are on.
# Releasing Arcessa

How stable releases and betas are cut, numbered and distributed. Releases are built and published only
with the maintainer's `release.sh` (it lives outside the repo, next to the signing keys), never by hand
and never from CI.

## The version scheme

Two numbers identify a build:

- **versionName** is what people read: `1.3.2` for a stable release, `1.3.3-beta.1` for a beta.
- **versionCode** is what Android, Google Play and F-Droid compare. It is a plain counter in
  `app/build.gradle.kts`, and **every release, beta or stable, takes the next number**. Nothing derives it
  from the versionName.

One counter is shared by GitHub, Google Play and F-Droid, so a build from any store is simply "newer" or
"older" than a build from any other store, and an install updates normally no matter where it came from.

| versionName | versionCode | Kind |
|---|---|---|
| 1.3.2 | 39 | stable |
| 1.4.0-beta.1 | 40 | beta |
| 1.4.0-beta.2 | 41 | beta |
| 1.4.0 | 42 | stable (higher than every beta before it) |
| 1.4.1-beta.1 | 43 | beta |

Rules:

1. Bump versionCode by at least 1 for every release. Never reuse or lower a number (Play rejects it, and
   Android will not install a lower code over a higher one).
2. A beta is named `X.Y.Z-beta.N` (N starts at 1) and belongs to the stable version it leads up to.
3. The stable release that follows takes the next number after the last beta, not the number of its
   first beta. `release.sh` refuses any release whose versionCode is not higher than every existing `v*` tag.
4. While a beta line is open, ship hotfixes on that same line (for example `1.4.0-beta.3`) instead of
   releasing an older stable such as `1.3.3`. A hotfix cut later gets a higher versionCode than the beta,
   so beta testers on Play would be offered the older line as an "update".
5. Gaps are fine. Only the order matters.

## Tags, assets and GitHub

| | Stable | Beta |
|---|---|---|
| Tag | `v1.4.0` | `v1.4.0-beta.2` |
| GitHub release | normal, marked **Latest** | **pre-release**, never Latest |
| Assets | `arcessa-1.4.0.apk`, `arcessa-1.4.0-fdroid.apk` | `arcessa-1.4.0-beta.2.apk`, `arcessa-1.4.0-beta.2-fdroid.apk` |

`releases/latest` on GitHub never returns a pre-release, so anything that asks for "the latest release"
(the in-app updater, the F-Droid Binaries URL) keeps getting stable. An updater that wants betas has to
list `/releases` and look at the `prerelease` flag. Its version parser must accept `-beta.N`, order
`1.4.0-beta.1` < `1.4.0-beta.2` < `1.4.0`, and look for an asset named exactly after the tag
(`arcessa-1.4.0-beta.2.apk`).

## Cutting a beta

1. `git pull --rebase` on `main`.
2. In `app/build.gradle.kts` set `versionName = "X.Y.Z-beta.N"` and `versionCode` to the next number.
3. Add a `## X.Y.Z-beta.N` section at the top of `CHANGELOG.md` (these are the release notes; keep it short).
   No fastlane changelog file is needed for a beta, because F-Droid never lists betas.
4. Commit and push (through a PR if the change is not trivial).
5. Rehearse: `/workspace/indexium/release.sh --dry-run`. It runs every check and both builds and prints what
   it would publish, but pushes, tags and publishes nothing.
6. Publish: `/workspace/indexium/release.sh` (add `--beta` if you want it to insist that the version is a beta).
   It checks the release certificate, builds and verifies both APKs, tags, and creates the GitHub
   pre-release with `--prerelease --latest=false`, then confirms that `releases/latest` is still the stable one.
7. Optional, for Play beta testers: build the bundle with `play/build-aab.sh` and upload it to the open
   testing track (below).

Do **not** update the F-Droid recipe for a beta.

## Cutting a stable release

Same as above, with these differences:

- `versionName = "X.Y.Z"` and the next versionCode (higher than the last beta).
- The CHANGELOG section is `## X.Y.Z` and lists everything since the previous stable. Fold the beta
  sections of this version into it and delete them.
- Add `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt` (F-Droid and Play show it).
- After the release: build the Play bundle, update the F-Droid recipe (new build entry, CurrentVersion,
  CurrentVersionCode) and promote or upload to Play production.

## Google Play: open testing track

Open testing is Play's public beta: anyone can join from the store listing, and joined users get the
open-test build instead of the production one.

Requirements and behaviour:

- Open testing is available only after you have **production access**. For personal developer accounts
  created after 13 November 2023 that means a closed test with at least 12 testers opted in continuously
  for 14 days first. Older accounts and organization accounts are not gated this way. (Play Console
  Help, "Testing requirements for new personal developer accounts".) Until then use a closed test track
  for betas (invite by email or Google group).
- Open-test releases are reviewed by Google, like production, and the app needs a complete store
  listing, Data safety form and content rating, because the test is visible on Google Play. Plan for
  review time before testers see a build.
- Play App Signing is used for every track. Open testing does not change the app signing key. The
  key is decided when the very first bundle is uploaded to any track (the release key exported with
  `play/export-signing-key.sh`), so that choice is already behind us once anything has been uploaded.
- The versionCode must be unique and higher than anything uploaded to **any** track. That is what the
  shared counter guarantees.
- A user gets the highest versionCode available to the tracks they are enrolled in. A beta tester
  therefore receives each beta, and then the next stable once it is on production (its code is higher).
  A tester who leaves the program stays on the beta until a higher production build appears; Android does
  not downgrade.
- Internal testers cannot also receive open or closed tests (opt out of internal first).

Steps:

1. Build the bundle: `play/build-aab.sh` (signed with the upload key) gives `arcessa-X.Y.Z-beta.N-play.aab`.
2. Play Console, Arcessa, **Test and release > Testing > Open testing**.
3. **Testers** tab: choose Unlimited (or a limit of at least 1,000), set a feedback email or URL, and
   choose countries.
4. **Create new release** (or **Releases** tab > **Create new release**), upload the `.aab`, set a release
   name (the versionName) and short release notes, then **Next** and **Save**.
5. Review the release for errors or warnings, then **Start rollout to Open testing**. Wait for Google's review.
6. Share the opt-in link from the Testers tab. Opted-in users also see "Join beta" on the store listing
   once the app has a production version.
7. For stable: upload (or promote) the stable bundle to production. Beta testers get it automatically
   because its versionCode is higher. Keep the open track on the latest stable afterwards so a stale beta
   is not offered to new joiners.

## Google Play, GitHub and F-Droid together

Because the versionCode counter is shared and every store signs with the same release key (Play re-signs
with the same key; GitHub and F-Droid APKs carry it directly), installs move between sources without
reinstalling:

- A beta from GitHub or Play updates to the next beta or stable from any source, as long as the
  versionCode is higher.
- Android does not allow a downgrade, so to go from a beta back to stable you wait for the next stable
  (or uninstall, which clears the app data).
- Play updates an app installed from elsewhere only when the signature matches. Android 14 and newer
  also have "update ownership": an installer that owns an app's updates is asked first. If an update
  from another store is declined or flagged, the installed copy's source is the cause.
- Play shows betas to opted-in users only. GitHub betas are for people who choose to download the
  pre-release APK (or turn on "Beta updates" in the GitHub build of the app, once that toggle ships).

## F-Droid

F-Droid only ever publishes stable. The recipe (`com.psyberition.arcessa.yml`, kept in the fdroiddata
repo) keeps betas out in two ways, per the
[Build Metadata Reference](https://f-droid.org/docs/Build_Metadata_Reference/):

- `UpdateCheckMode: Tags ^v[0-9]+\.[0-9]+\.[0-9]+$` only considers tags that match the pattern, so
  `v1.4.0-beta.2` is never looked at. This pattern is what protects the recipe: `Tags` mode picks the
  tag with the highest versionCode, and without the pattern a beta would win. Never loosen it.
- `CurrentVersion` and `CurrentVersionCode` (the recommended version, updated by the auto-update check)
  therefore always point at a stable release, and the F-Droid client recommends only that. `AutoUpdateMode: Version`
  just uses the matching tag directly.

(`UpdateCheckIgnore` is not an option: it applies only to `UpdateCheckMode: HTTP`.)

Because versionCodes are shared, a stable release simply skips the numbers used by betas on F-Droid
(for example 39, then 42). That is fine; F-Droid only needs them to increase.

## Checks before any release

- `./gradlew testGithubDebugUnitTest` and lint are green (CI runs all three flavors).
- Working tree is clean and `main` is pushed.
- versionCode is higher than every earlier release (the script checks this).
- The release certificate SHA-256 is `909962252bd04456a540fec91a48778e7a02c2941fcad272b4af12995440dba7`.
  `release.sh` stops if either APK carries another one.

# Release setup

One-time setup for releasing Sonet. Once it's done, each release is a few steps: see
[RELEASING.md](RELEASING.md).

| What                      | Where                                                               |
|---------------------------|---------------------------------------------------------------------|
| Mark a release            | `scripts/release.sh X.Y.Z`                                          |
| Build, sign and publish   | `.github/workflows/release.yml` (runs on `vX.Y.Z` tags)             |
| Pull request checks       | `.github/workflows/checks.yml`, `codeql.yml`, `security-review.yml` |
| Dependency updates        | `.github/dependabot.yml`                                            |
| Reporting vulnerabilities | `SECURITY.md`                                                       |

## Signing key

Releases are signed with a private key, which has to be created once, kept out of the
repository, and backed up: every update must be signed with the same key. The release workflow
reads it from the repository's secrets.

## Google Play

Optional, and can be done any time later: until then, releases are on GitHub only. Releases made
before then keep working: their version codes are lower, so later releases still count as updates.

### 1. Create the app, with your release key

1. In the [Play Console](https://play.google.com/console), create the app.
2. Under **Test and release → App integrity**, choose to use your own key, and upload the
   release signing key as the **app signing key**. Google Play then
   signs installs with the same key as the GitHub APKs, so people can switch between the two
   without uninstalling. (If Google generates a key instead, installs from GitHub and from
   Google Play can't update each other.)

### 2. Upload the first bundle by hand

Google Play's API can't upload an app's very first bundle, so this one goes in by hand:

1. Open the **Release** run of your latest release under the repository's **Actions** tab, and
   download its `release` artifact. It holds `sonet-launcher-X.Y.Z.aab`. (Artifacts are kept for 90
   days; if it's gone, make a new patch release first.)
2. In the Play Console, create a release on the **Internal testing** track and upload the
   `.aab` file.

### 3. Create a service account for uploads

Follow Google's guide, [Getting started with the Google Play Developer
API](https://developers.google.com/android-publisher/getting_started):

- create a service account in Google Cloud, with the Google Play Android Developer API
  enabled, and download its JSON key;
- in the Play Console under **Users and permissions**, invite the service account's email,
  with permission to release to testing tracks (and to production, if you want releases to
  go there).

### 4. Turn on uploads from GitHub

1. Add the JSON key's contents as the `release` **environment secret**
   `PLAY_SERVICE_ACCOUNT_JSON`, then delete the downloaded file.
2. Add these **repository variables** (**Settings → Secrets and variables → Actions →
   Variables**):

   | Variable              | Value                | Meaning                                                                                           |
   |-----------------------|----------------------|---------------------------------------------------------------------------------------------------|
   | `PLAY_UPLOAD`         | `true`               | Turns on the upload. Remove it (or set anything else) to go back to GitHub-only releases.         |
   | `PLAY_TRACK`          | `internal` (default) | `internal`, `alpha` (closed testing), `beta` (open testing) or `production`                       |
   | `PLAY_RELEASE_STATUS` | `draft` (default)    | `draft` until the app has been published once on Play; then `completed` to roll out straight away |

From the next release on, the bundle is also uploaded to Google Play, on the track you chose.

## What checks every pull request

| Check                               | What it does                                                                                                                                                                                                                                                          |
|-------------------------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| **Build, test and lint**            | Checks the Gradle wrapper hasn't been tampered with, builds the debug and (unsigned) release app, and runs the unit tests and lint. Lint errors fail the check.                                                                                                       |
| **Flag security-sensitive changes** | Adds warnings, and a list in the job summary, for changes to permissions, exported components, dependencies, the build, CI, and new code that uses the network, reflection, logging and the like. It never fails the check, and reads its rules from the base branch. |
| **CodeQL**                          | GitHub's static analysis of the Kotlin code and of the workflows, with the extended security queries. Also runs weekly on `main`.                                                                                                                                     |
| **Security review**                 | Claude's review (optional: skipped without an `ANTHROPIC_API_KEY` repository secret).                                                                                                                                                                                 |

Dependabot opens weekly pull requests for new versions of dependencies and actions. Actions are
pinned to exact commits, so a changed tag can't change what runs; Dependabot keeps the pins up
to date.

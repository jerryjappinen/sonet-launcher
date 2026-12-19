# Releasing Sonet

How to make a release, once the one-time setup in [RELEASE_SETUP.md](RELEASE_SETUP.md) is done.

A release is a version tag on `main`. Pushing the tag builds a signed APK and publishes it on
this repository's Releases page. Once [Google Play is set
up](RELEASE_SETUP.md#google-play), the app bundle is also uploaded there. Steps
marked **Google Play** only apply from then on.

## 1. Get `main` ready

- Merge everything that should ship into `main` through pull requests, with all checks
  passing. Look at any security findings on those pull requests (CodeQL, the sensitive-change
  warnings, the Claude review) before merging.
- Review the translations: see [Before a release](TRANSLATING.md#b-before-a-release).
- Update your local `main`:

  ```bash
  git switch main
  git pull
  ```
- Test it thoroughly, since changes only get a quick check while they're made. This runs the release tests
  on the emulator, in about twelve minutes:

  ```bash
  scripts/release_tests.py
  ```

  [Before a release](../CLAUDE.md#before-a-release) lists what else to check by hand.

## 2. Pick the version number

Versions are `MAJOR.MINOR.PATCH`, and each must be higher than the last:

- **Patch** (`1.0.0` → `1.0.1`): fixes only.
- **Minor** (`1.0.1` → `1.1.0`): new features.
- **Major** (`1.1.0` → `2.0.0`): big changes, such as something users need to redo.

Never reuse a version, even if its release failed. Minor and patch numbers must stay below
1000, since they make up the version code (`1.2.3` becomes `1002003`), which Android uses to
tell which release is newer.

**Google Play:** if this release should go to a different track than the last one (for
example from internal testing to production), change the `PLAY_TRACK` and
`PLAY_RELEASE_STATUS` repository variables first; see [Turn on uploads
from GitHub](RELEASE_SETUP.md#4-turn-on-uploads-from-github).

## 3. Write the release notes

Describe what's new for the people using Sonet, in Markdown, in `release-notes.md` at the top of
the repository (Git ignores that file). `git log --no-merges v1.1.0..main` lists what changed
since the last release, here 1.1.0.

This is optional: without notes, the release only lists its pull requests.

## 4. Tag the release

```bash
scripts/release.sh 1.2.0 release-notes.md
```

The script checks that you're on `main`, with nothing uncommitted and in sync with GitHub, and
that the version is newer than the last one. It shows the commit it will tag and the notes, and
asks before tagging `v1.2.0` and pushing the tag. The notes are saved in the tag's message.
Pushing the tag starts the **Release** workflow.

## 5. Approve and follow the build

Open the repository's **Actions** tab and the **Release** run for the tag.

- If the `release` environment has required reviewers, the run waits for you: click **Review
  deployments**, tick `release` and **Approve and deploy**. **Google Play:** it asks once more
  for the upload.
- The run then:
  1. checks that the tag is on `main` and works out the version code;
  2. runs the unit tests and builds the APK and app bundle, signed with the release key;
  3. publishes a GitHub release named "Sonet Launcher 1.2.0", with the APK, its SHA-256 checksum and
     your release notes, followed by a list of the pull requests merged since the last release;
  4. **Google Play:** uploads the bundle and its R8 mapping file. Until then, the
     *Upload to Google Play* job shows as skipped.

The APK, bundle and mapping file are also kept as the run's `release` artifact for 90 days.

## 6. Check the results

- **GitHub:** open the release under **Releases**. You can still edit the notes
  there. Optionally install the APK on a phone to check it.
- **Google Play:** in the Play Console, open the track you released to.
  - With `PLAY_RELEASE_STATUS` set to `draft`, the release is waiting there: check it, add
    release notes, and click **Review release → Start rollout**.
  - With `completed`, it's already rolling out after Google's review.
  - To go from testing to production, either promote the release in the Play Console, or
    change `PLAY_TRACK` before the next release.

## If something goes wrong

- **The release failed before publishing:** fix the problem on `main` with a pull request,
  then release the next patch version.
- **The run says a secret isn't set:** see [RELEASE_SETUP.md](RELEASE_SETUP.md).
- **A bad release reached users:** release a fixed patch version. On GitHub, you can also
  delete the release (the tag stays, so the version isn't reused).
- **Google Play:** if the GitHub release worked but the upload failed, re-run the failed job
  from the workflow run; it uses the bundle that was already built. To stop a bad release,
  halt its rollout in the Play Console.

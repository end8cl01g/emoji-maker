# Release guide

The public release is a signed APK attached to a GitHub release. The signing key
stays on the maintainer's machine (decision 2026-12-07); CI only builds and
verifies.

## One-time setup

1. Create the release keystore (already done for this workspace):

   ```bash
   keytool -genkeypair -v -keystore release.keystore -alias emojimaker \
     -keyalg RSA -keysize 2048 -validity 10000
   ```

2. `keystore.properties` in the repo root (gitignored):

   ```properties
   storeFile=release.keystore
   storePassword=…
   keyAlias=emojimaker
   keyPassword=…
   ```

3. Back up `release.keystore` + `keystore.properties` somewhere safe. Lose the
   key → users can never update the app with the same identity.

Certificate fingerprint (SHA-256) of the current key:

```
3D:30:79:03:10:63:A4:45:61:EF:FF:D1:32:26:02:18:71:D7:99:7C:EE:06:AC:FD:74:85:7C:EF:1F:1B:65:E1
```

## Build and publish

```bash
./scripts/release.sh 0.1.0
```

The script runs the golden verification, builds the signed release APK, verifies
the signature, writes `dist/app-release.apk` + `dist/sha256.txt`, commits the
version bump, tags `v0.1.0`, pushes, and creates the GitHub release with
`gh release create` (notes from `CHANGELOG.md`).

Manual equivalent:

```bash
./gradlew :app:verifyRoborazziDebug :app:assembleRelease
$ANDROID_HOME/build-tools/35.0.0/apksigner verify --print-certs \
  app/build/outputs/apk/release/app-release.apk
sha256sum app/build/outputs/apk/release/app-release.apk > dist/sha256.txt
git tag -a v0.1.0 -m "EmojiMaker 0.1.0"
git push origin main --tags
gh release create v0.1.0 dist/app-release.apk dist/sha256.txt \
  --title "EmojiMaker 0.1.0 (UI prototype)" \
  --notes-file docs/release-notes-0.1.0.md
```

## CI

- `.github/workflows/ci.yml` — build + `verifyRoborazziDebug` on every push/PR,
  uploads the Roborazzi report.
- `.github/workflows/release.yml` — on `v*` tags: verify the goldens, build the
  release variant (unsigned, because the keystore never leaves the maintainer's
  machine) and upload it plus a SHA-256 file as a workflow artifact. It does not
  publish a release; `scripts/release.sh --publish` does that with the signed APK.
- Third-party actions should be pinned to commit SHAs before the first public
  release (see AGENTS.md).

## Checklist

- [ ] `verifyRoborazziDebug` green and `compare_goldens.py` SSIM 1.0
- [ ] APK signed with `release.keystore` (`apksigner verify` shows the fingerprint)
- [ ] `dist/sha256.txt` generated
- [ ] `CHANGELOG.md` and versionCode/versionName bumped
- [ ] release notes contain the disclaimer (prototype, not affiliated with Discord)
- [ ] `docs/mockups/` originals are still out of `res/`

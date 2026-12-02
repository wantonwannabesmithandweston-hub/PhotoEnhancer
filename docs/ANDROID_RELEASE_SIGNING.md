# Stable Android APK signing

This project keeps its keystore and passwords out of Git. Debug APKs are for CI checks only; do not use them as long-term update packages because hosted CI runners can generate different debug certificates.

## Important: existing installations

Android accepts an in-place app update only when the new APK is signed with the app's existing signing key (or a valid signing-key rotation lineage). A newly created key cannot reproduce an older private key.

The previous CI artifacts for versions 1.10, 1.11, and 1.12 were signed with different debug certificates. Therefore, this setup makes future release builds stable, but it does **not** make a new release key compatible with an already-installed copy signed by one of those temporary CI keys.

If you still have the original keystore used to sign the exact app currently installed on your phone, use that keystore here instead of generating a new one. If that private key is unavailable, do not uninstall the installed app until you have decided how to back up anything stored only in its private app data. A separate application ID is another way to install a new signed copy side-by-side, but it is a separate app with separate data.

## Create a permanent release keystore

Run this on your own computer, not in the public repository:

```bash
keytool -genkeypair -v -storetype JKS \
  -keystore private-photo-enhancer-release.jks \
  -alias private-photo-enhancer \
  -keyalg RSA -keysize 2048 -validity 10000
```

Choose strong passwords and keep an encrypted backup of the `.jks` file and both passwords somewhere separate from GitHub. Losing this key means future APKs cannot update installations signed with it.

## Add GitHub Actions secrets

Open the repository's **Settings → Secrets and variables → Actions → New repository secret** and add these four repository secrets:

| Secret name | Value |
|---|---|
| `ANDROID_KEYSTORE_BASE64` | Base64 text of the complete `.jks` file |
| `ANDROID_KEYSTORE_PASSWORD` | Keystore password |
| `ANDROID_KEY_ALIAS` | `private-photo-enhancer` (or the alias you chose) |
| `ANDROID_KEY_PASSWORD` | Private-key password |

Create the Base64 value locally:

- macOS/Linux: `base64 < private-photo-enhancer-release.jks | tr -d '\n'`
- Windows PowerShell: `[Convert]::ToBase64String([IO.File]::ReadAllBytes(".\private-photo-enhancer-release.jks"))`

Paste the resulting Base64 text into the secret value field. Never commit the keystore, Base64 text, or passwords.

## Build behavior

- Pull requests run unit tests and create a CI debug APK. They do not receive signing secrets.
- Pushes to `main` and manual workflow runs use the stable release key when all four secrets are present.
- If signing secrets are absent, the workflow still runs tests and builds the CI debug APK, but skips the signed release.
- When configured, the workflow verifies the release APK signature and uploads a separate `PrivatePhotoEnhancer-stable-signed-release` artifact.

The Gradle release signing configuration reads only environment variables. No credentials are stored in source files, and no paid service or hosting resource is required.

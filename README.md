# TACHI — 728 Team

Source module for the Russian manga source 728 Team (https://ab.728.team).

## Source

- Module: src/ru/team728
- Class: eu.kanade.tachiyomi.extension.ru.team728.Team728
- Language: ru

## Publish

The GitHub Actions workflow builds a signed release APK and publishes a Tachimanga repository to the gh-pages branch. Tachimanga's current repository guide uses index.min.json and APK files.

Before the first build, create a signing keystore and add these repository Actions secrets:

- SIGNING_KEY: base64-encoded contents of signingkey.jks
- KEY_STORE_PASSWORD: keystore password
- ALIAS: key alias
- KEY_PASSWORD: key password

Example to create the key locally:

```bash
keytool -genkeypair -v -keystore signingkey.jks -alias tachi -keyalg RSA -keysize 2048 -validity 10000
base64 -w 0 signingkey.jks
```

Paste the base64 output into the SIGNING_KEY secret. Do not commit the keystore or share it publicly. Keep the same keystore for every future release, otherwise existing installations may not accept updates.

Also set repository Settings → Actions → General → Workflow permissions to Read and write permissions.

After a successful workflow run, enable GitHub Pages from the gh-pages branch and add this repository URL in Tachimanga:

https://justmindless.github.io/TACHI/index.min.json

The selectors in Team728.kt are provisional and still need to be tested against the live site's HTML before treating the extension as a working release.
# Building a signed Android App Bundle for Google Play

Signing keys and passwords must never be committed. `.gitignore` already
excludes `keystore.properties`, `*.jks` and `*.keystore`.

## 1. Create an upload key (once)

```
keytool -genkeypair -v -keystore ~/keys/lexivandra-upload.jks \
  -alias lexivandra-upload -keyalg RSA -keysize 2048 -validity 10000
```

Keep this file and its passwords somewhere safe and backed up. With Play App
Signing (the default for new apps), Google holds the app signing key and this
is only your *upload* key, which can be reset through Play Console if lost.

## 2. Point the build at the key

Either create `keystore.properties` in the project root (git-ignored):

```
storeFile=/home/you/keys/lexivandra-upload.jks
storePassword=••••••••
keyAlias=lexivandra-upload
keyPassword=••••••••
```

or set environment variables (useful in CI with encrypted secrets):

```
export LEXIVANDRA_STORE_FILE=/path/to/lexivandra-upload.jks
export LEXIVANDRA_STORE_PASSWORD=...
export LEXIVANDRA_KEY_ALIAS=lexivandra-upload
export LEXIVANDRA_KEY_PASSWORD=...
```

`storeFile` may be absolute or relative to the project root.

## 3. Bump the version

In `app/build.gradle.kts`, increase `versionCode` (must go up for every Play
upload) and update `versionName`.

## 4a. Or let GitHub build it

Add the four values as repository secrets (**Settings → Secrets and variables
→ Actions → New repository secret**):

| Secret | Value |
| --- | --- |
| `LEXIVANDRA_KEYSTORE_BASE64` | output of `base64 -w0 lexivandra-upload.jks` (macOS: `base64 -i lexivandra-upload.jks`) |
| `LEXIVANDRA_STORE_PASSWORD` | keystore password |
| `LEXIVANDRA_KEY_ALIAS` | `lexivandra-upload` |
| `LEXIVANDRA_KEY_PASSWORD` | key password |

Then run **Actions → Release bundle → Run workflow**. It runs the tests,
builds and verifies the signed bundle, and attaches `lexivandra-<version>.aab`
to a GitHub release named `v<version>` (plus the R8 `mapping.txt` as a
workflow artifact; upload it in Play Console under the release's App bundle
explorer → Downloads → ReTrace mapping file for readable crash reports).

## 4. Build and verify locally

```
./gradlew :core:test bundleRelease
```

The bundle is written to `app/build/outputs/bundle/release/app-release.aab`.
Check it is signed with your key:

```
jarsigner -verify -verbose -certs app/build/outputs/bundle/release/app-release.aab
```

If no signing values are provided, `bundleRelease` still builds but produces
an unsigned bundle, which Play Console will reject.

## 5. Upload

Create the app in Play Console with package name
`com.mobitech.lexivandrawordcrossword`, enrol in Play App Signing, and upload
the `.aab` to an internal testing track first.

## Play Console checklist for an ad-supported app

* **App content → Ads:** answer *Yes, my app contains ads*.
* **App content → Privacy policy:** use
  `https://github.com/robertlangat/LexivandraWordCrossword/blob/main/PRIVACY_POLICY.md`
  (or host the same text on your own site).
* **App content → Advertising ID:** declare that the app uses it, for
  *Advertising or marketing* (the AdMob SDK adds the `AD_ID` permission).
* **Data safety:** declare collection of *Device or other IDs* (advertising ID),
  *Approximate location*, *App interactions* and *Crash logs / Diagnostics*,
  shared with Google for advertising and analytics, encrypted in transit, no
  account deletion needed (no accounts). Game progress stays on the device.
* **Target audience:** choose 13+ (or 18+). Choosing under-13 ages would put the
  app in the Families program and require child-directed ad settings.
* **Content rating:** complete the questionnaire (no violence; ads present).
* **AdMob:** in AdMob, link the app to its Play Store listing once published,
  add an `app-ads.txt` file to the developer website listed on Play with the
  line from AdMob → Apps → app-ads.txt, and set up a GDPR / US-states
  privacy message in AdMob → Privacy & messaging so the consent form can show.
* **Testing:** before the listing is live, AdMob may serve few or no live ads.
  Test with the debug build (Google test ads) or register your phone as a test
  device in AdMob; never tap live ads on your own device.

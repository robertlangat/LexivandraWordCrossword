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

## 4. Build and verify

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

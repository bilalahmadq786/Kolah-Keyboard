# Making a release

## The key

Android accepts an update only when it is signed with the same key as the app that is installed. The key
of this app therefore has to be kept for as long as the app lives:

- Its owner keeps the file `kolah-release.p12` and its password. If they are lost, nobody can publish an
  update any more: people would have to remove the app and install another one.
- It never stands in this repository, in an issue or in a log. `.gitignore` refuses such files.

SHA-256 of its certificate, which is no secret and which Google asks for when an app is registered:

```
BF:8F:69:1B:14:08:6D:63:3F:05:60:C8:75:1F:32:09:76:9A:E5:FC:98:FB:3F:94:9D:5B:57:D9:09:62:E7:21
```

## Letting GitHub build and sign

Do this once, on github.com under Settings, Secrets and variables, Actions, "New repository secret":

| Name | Value |
| --- | --- |
| `KOLAH_KEYSTORE_BASE64` | the key file as text: `base64 -w0 kolah-release.p12` |
| `KOLAH_KEYSTORE_PASSWORD` | its password |

After that, raise `versionCode` and `versionName` in `app/build.gradle.kts` and push a tag such as `v1.1`.
The workflow [`release.yml`](../.github/workflows/release.yml) tests, builds and signs the app and puts it
on the page Releases, together with the fonts.

The guides link to the file in [`download/`](../download). Put the new version there too, and change its name
in the guides and its SHA-256 in `download/README.md`.

## On your own computer

```bash
export KOLAH_KEYSTORE=/path/to/kolah-release.p12 KOLAH_KEYSTORE_PASSWORD=…
./gradlew assembleRelease      # app/build/outputs/apk/release/app-release.apk
```

Without a key Gradle makes `app-release-unsigned.apk`. For trying things out, `./gradlew assembleDebug`
makes an app that can be installed at once.

## Google and apps from outside the Play Store

From January 2027 Google extends its [registration of developers](https://developer.android.com/developer-verification)
to all countries, over several months. On phones with Google's services, an app whose developer is not
registered can then be installed only through an "advanced" way that has to be set up once.

There are three ways to avoid that, and all are up to the owner: registering with Google, publishing in the
Play Store, or, for up to 20 devices, Google's account for students and hobbyists, which needs neither an
identity document nor a fee. None of them is needed to use the app today.

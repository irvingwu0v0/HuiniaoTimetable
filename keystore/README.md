# Release signing key

`huiniao-release.jks` is the permanent release signing key for Huiniao Timetable.
Both local builds and GitHub Actions use it, so every published APK keeps the same
signature and can update in place.

- Store password: `android`
- Key alias: `androiddebugkey`
- Key password: `android`

This key is committed on purpose for reproducible open-source builds. Do not replace
or delete it, otherwise existing installations cannot be updated without uninstalling.
CI can override the values with `HUINIAO_RELEASE_STORE_PASSWORD`,
`HUINIAO_RELEASE_KEY_ALIAS` and `HUINIAO_RELEASE_KEY_PASSWORD` environment variables.

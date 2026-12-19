# Dixlen for Android

Native Android client for [Dixlen](https://mrtinmlr.github.io/Dixlen/), written in
Kotlin with Jetpack Compose. Separate repository, the same way Telegram ships
Telegram-Android next to its other clients.

**Version 1.0.0** (versionCode 1). No update channel is published yet; releases
will be announced here when the first public build ships.

## What works

- Login, registration (13+), two-factor (TOTP), guest entry, recovery code
- Home feed (For you / Following) with story tray, likes, comments, save, share
- Reels with Media3/ExoPlayer, vertical pager, like rail, view counting
- Explore grid and people search
- Messages: conversations, folders, and DM end-to-end encryption that is
  wire-compatible with the web client (ECDH P-256, HKDF-SHA256, AES-GCM-256)
- Telegram-style attachment sheet with real Android permissions:
  Gallery (full photo/video library), File, Location, Contact (phone book),
  Music (audio library), camera capture
- Profile with cover, stats, tabs; edit profile with square-cropped avatar,
  pronouns, bio and links
- Create post / reel / story from the real gallery
- Local notifications for unread activity

## Security

Patterns follow the Telegram-Android approach: secrets never touch disk in
plaintext. Session tokens and the E2E private key are wrapped by a
hardware-backed AES-256 key in the Android Keystore. Backups are disabled,
cleartext traffic is off, and the app talks only to the Dixlen API over HTTPS.

Honest limits, same as web: DM text is end-to-end encrypted; media, groups
and channels are not. Push notifications currently poll locally; FCM comes
with the first public release.

## Shared design system

Web and Android read the same design tokens. The source of truth is
`design/tokens.json` in the Dixlen web repository; this repository vendors an
identical snapshot in `design/`. Regenerate Compose tokens with
`node design/generate.mjs --target=android` and verify with `--check`.
See `design/README.md` and `design/parity-checklist.md`. Do not edit
`DesignTokens.kt` by hand.

## Build

Requirements: JDK 17, Android SDK 35.

```sh
./gradlew assembleRelease
```

The API base URL is `https://dixlen-api.dixlen.workers.dev` (see `Api.kt`).

## License

AGPLv3, same as Dixlen. No proprietary assets or keys are included.

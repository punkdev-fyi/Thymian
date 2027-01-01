# Security

The threat model, the accepted risks, and the limits stated plainly.

## Reporting a vulnerability

Report it privately at
<https://github.com/punkdev-fyi/Thymian/security/advisories/new>, or with
"Report a vulnerability" on the repository's Security tab. Please do not open a
public issue for it.

Only the [latest release](https://github.com/punkdev-fyi/Thymian/releases/latest)
gets fixes.

## Trust boundaries

1. **Network responses** from Open-Meteo (forecast and geocoding) are
   untrusted input. From CWE5 they are size bounded (64 KiB, refused rather
   than truncated), parsed by a parser that cannot read past its buffer, with
   used fields required and range checked (datum 0.10, CWD19).
2. **The platform Geocoder** returns data from a system service; its results
   are treated as untrusted text and only displayed.
3. **Release signing material** stays outside the repository: the keystore at
   `~/Keystores/thymian-release.jks` and its passwords in the environment of the
   one release command. `.gitignore` refuses `*.jks` and `*.keystore` files.
4. **Continuous integration** has read only repository access and no secrets,
   and cannot build or sign a release. Every action is pinned to a commit hash
   and the Gradle wrapper is validated.

## What Thymian exposes

- Two exported activities, which any app can open:
  - the home screen icon's (`FrontDoorActivity`), which reads nothing from the
    intent that opened it. It opens a placed widget's settings, or explains how
    to add a widget.
  - the widget settings screen (`WidgetSettingsActivity`), exported because the
    launcher opens it. It reads only a widget number, and closes without one.
    Nothing is saved until Save is tapped, and the app that opened it gets back
    only that number.
- The widget provider is exported because the launcher must reach it. Its intent
  filter lists the widget update and locale change actions. Any app could still
  send it an explicit broadcast, which it handles only for those and the other
  widget actions `AppWidgetProvider` knows.
- The activity behind the widget's taps and the receiver that restarts the
  refresh schedule are not exported.
- No network listener, no content provider, no shared files.
- Pending intents for the tap targets (CWE6) are immutable with explicit
  targets, as Android 14 requires.

## Accepted risks

None has been accepted yet. Accepted risks are written here in the owner's own
words when one is decided.

## Limits

- Sideloaded builds rely on the user installing only builds signed with the
  release key; Android refuses an update signed with a different key.
- A compromised Mac could read the keystore and capture the passwords while a
  release is built; that is outside what this repository can defend.

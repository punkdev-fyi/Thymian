![Thymian: The see-through clock and weather widget an update took away](docs/banner.svg)

# Thymian

A transparent clock and weather home screen widget for Android, styled after
the HyperOS Weather and Clock widget before a system update took its
transparency away. Customisable, with weather from Open-Meteo.

<p align="center">
<img src="docs/images/widget.png" alt="The widget on a phone's home screen: the date and a large 10:24 on the left, Thymeford with a sun and 21 degrees on the right, and the wallpaper's sun and mountains showing straight through behind them">
</p>

<p align="center"><em>The widget is Thymian's own, with its default look. The phone and its home screen
are drawn, and the time, place and weather are invented.</em></p>

## Install

Thymian needs Android 14 or later. It is not on the Play Store: you download the
APK from GitHub and open it on the phone, which Android calls sideloading.

### Download and install

1. On the phone, open
   [the latest release](https://github.com/punkdev-fyi/Thymian/releases/latest)
   and download the file named `thymian-` followed by the version and `.apk`.
2. Open the downloaded file, from the notification or the Downloads app.
3. Android asks whether to allow installing apps from that browser or file
   app. Allow it for that app only, then go back and open the file again.
4. Tap Install. Google Play Protect may warn that the app is unknown; choose
   to install anyway. This is expected for any app that is not from the Play
   Store.

### Add the widget

1. Long press an empty part of the home screen and choose Widgets.
2. Find Thymian and drag it onto the home screen. Its settings open.
3. Under Location, either leave Follow the phone selected and tap Continue to
   allow location, choosing Allow all the time on the second screen, or choose
   Fixed place and search for a town.
4. Change the look if you like, then tap Save. The weather appears within a
   minute.

Tap the time for your alarms, and the weather to refresh it. In the widget's
settings, each side can open an app you choose. To get back to the settings, tap
the Thymian icon in the app list. If you see Allow background data there, tap it,
or the weather only updates on Wi-Fi.

### On a Xiaomi, Redmi or POCO phone

If Thymian is missing from the widget list, open the Thymian icon in the app
list once, then look again; HyperOS hides widgets from apps that have never
been opened. The icon can also add the widget for you.

HyperOS can also stop apps running in the background, which stops the weather
refreshing. Open the widget's settings and tap Keep the weather refreshing on
Xiaomi for what to change.

### Updating

Download and open the newer APK the same way; it installs over the old one
and keeps every widget's settings. Updates only install over a build from the
same releases page: a build from anywhere else is signed differently, and
Android would refuse it unless the app were removed first, losing the settings.

### If something looks wrong

Open the widget's settings, tap Show diagnostics, then Copy diagnostics, and
paste the text into a message. It says what the app tried and what failed, and
contains no location or weather details.

## Working on it

This runs every check and builds the debug app:

```bash
./build.sh
```

Turn the git hooks on once per clone, to run it before each commit and push:

```bash
git config core.hooksPath .githooks
```

With [mise](https://mise.jdx.dev), which is optional, `mise run check` and
`mise run hooks` do the same, and `mise run release:build` makes a signed app.
[Building](docs/BUILDING.md) has the rest.

## More

- [What has changed](CHANGELOG.md)
- [Privacy](PRIVACY.md): what is sent, and to whom
- [Security](SECURITY.md)
- [Specification](docs/SPECIFICATION.md): exactly what Thymian does
- [Building, testing and releasing](docs/BUILDING.md)

## Licence

MIT, see [LICENSE](LICENSE). Third party material is credited in
[NOTICE](NOTICE).

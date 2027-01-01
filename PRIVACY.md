# Privacy

Thymian handles one piece of personal data: where the phone is. This states
what is collected, where it goes, how long it stays and what Thymian does not
protect against.

## What is collected

- **Approximate location** (Android's coarse location, about a 3 square
  kilometre area). Precise location is never requested.
- **A fixed place** chosen by searching a place name, if the user picks one.
- **Widget settings** per widget: colours, opacity, corner radius, which
  elements show, clock mode, temperature unit, and the apps chosen to open when
  the time or the weather is touched.
- **The list of installed apps** that have a home screen icon, read only while
  the app choice is open. Only the chosen app is kept.

Nothing else: no account, no identifiers, no contacts, no usage data.

## Where it goes

- **Open-Meteo** (api.open-meteo.com) receives the latitude and longitude of
  the automatic or fixed location, rounded to about a kilometre, with each
  weather refresh: every 30 minutes, once more 10 minutes after one of those
  fails, when the weather is tapped, when settings are saved, after a reboot and
  after an app update. Open-Meteo's own terms govern what it keeps.
- **Open-Meteo geocoding** (geocoding-api.open-meteo.com) receives the text
  typed into the place search, and the phone's language, so that place names come
  back in it.
- **The platform Geocoder** turns coordinates into a place name. On Android it
  is supplied by the phone's system services, typically Google's on a phone
  with Google services; Thymian does not choose or control that backend.

Weather refreshes happen only while a Thymian widget is placed. Removing the
last one stops the refresh, and with it any use of the location.

Location is sent nowhere else (specification 1.3). There are no analytics,
tracking or advertising (specification 1.4).

## How long it stays

- The last location the phone gave, rounded to about a kilometre, and the last
  weather with its place name stay in app storage on the phone, so the widget
  can refresh when the phone gives no location and show something when a
  refresh fails. Each new one replaces the last. The location is also deleted at
  the next refresh that finds location permission refused.
- The last place name found for the phone stays with its rounded location, so
  the name can still be shown when looking it up fails. Each new one replaces the
  last, and both are deleted together with the last location.
- A fixed place stays, with its name and coordinates, until another is chosen.
- The newest 60 diagnostics events stay, and older ones are dropped.
- All of it is deleted when the app is uninstalled. Removing the last widget
  deletes that widget's settings but keeps the rest.
- Widget settings are deleted when their widget is removed.
- Nothing is backed up to the cloud or copied in a device transfer
  (`app/src/main/res/xml/data_extraction_rules.xml`).

## Logs and diagnostics

Logs and the diagnostics history record which location source was used and
why a refresh failed, never coordinates or place names (datum 0.15). They also
record touches on the widget, and when and why the phone held the app back in
the background. An app chosen in settings is never named. The Copy
diagnostics button (CWD31) copies that history as text for the user to send if
they choose; it contains no location.

## What Thymian does not protect against

- Open-Meteo, the platform Geocoder backend and the network path to them see
  the location as described above, over HTTPS.
- Anyone with the unlocked phone can open the settings screen and see the
  place name and fixed location.
- Android, the launcher and other apps with location permission are outside
  Thymian's control.

# Thymian: Transparent Clock and Weather Widget for Android

A specification for handoff to a coding agent.

| | |
|---|---|
| Project name | Thymian |
| App display name | Thymian |
| Application ID | fyi.punkdev.thymian |
| Repository | https://github.com/punkdev-fyi/Thymian |
| Licence | MIT |

Revision of 22 November 2026, applying the Plan stage decisions CWD3, CWD14,
CWD15, CWD16 and CWD33 recorded in
`docs/evaluation/ACTUAL_CONTRACT_EVALUATION.md` section 10.0: the datum version
and modules are named, Part 0 refers to the datum instead of restating it, the
Plan record path and licence file name follow the datum, the font requirement
follows CWD3, and the decision record is completed.

Revision of 1 January 2027, adding Part 7: the behaviour, screens, limits and
rules settled or changed from 22 November 2026 up to release 1.0.4. Each line
that Part 7 replaces carries a dated note where it stands. Part 8, of the same
date, holds the changes made after release 1.0.4, and the move to datum version
3.1 (8.17).

## Governing standard

This specification applies ENGINEERING_DATUM.md **version 3.1, dated 1 January
2027**, at /Users/wash/Documents/Repo/ENGINEERING_DATUM.md, as its governing
engineering standard. (Until 1 January 2027 it applied version 2, dated 20
September 2026; see 8.17.)

It applies **no Part 4 modules**: Kotlin is memory safe, so module A does not
apply, and the repository holds one product, so module B does not apply.

Beyond the datum, its subject requires what Parts 0 to 8 below state.

**MUST** read ENGINEERING_DATUM.md in full before reading the rest of this document.

**MUST** treat ENGINEERING_DATUM.md as authoritative wherever it and this document disagree.

**MUST** list every disagreement between this document and ENGINEERING_DATUM.md in the Plan record, `docs/evaluation/ACTUAL_CONTRACT_EVALUATION.md`, and raise each one as a question to the author. This document was written without the datum file open, so mismatches are expected and are not to be resolved by guessing.

## How to read this document

Read it top to bottom once, then work the stages in order: Plan, Execute, Verify.

(The datum defines these tags, 8.17.)

| Tag | Meaning |
|---|---|
| **MUST** | Mandatory. Failing it fails the phase. |
| **MUST NOT** | Prohibited. |
| **DECIDE** | A blocking decision belonging to the author. Stop and ask. Never guess. |
| **GUIDANCE** | A recommendation with reasoning. You may depart from it; say so and say why. |
| **MAY** | Permitted, not required. |

Untagged text is context. It explains why a rule exists; it is not itself a rule.

Identifier prefixes: CWP for Plan work, CWE for Execute phases, CWV for Verify, CWD for decisions. Part 6 records each decision and where it is applied.

### What this document is not

No source code of Android, the HyperOS or Pixel launchers, AndroidX, or any Open-Meteo client was read while writing this. Every claim about platform or launcher behaviour is a question for the Plan stage. All such claims are listed in Appendix A and none of them is a contract.

# Part 0: Absolute rules

Every rule in ENGINEERING_DATUM.md Part 0 applies, including its consolidated list in 0.17. They are not restated here. This project adds:

**MUST** keep code DRY and SOLID to a high bar. Duplicated layouts, near-identical classes, or copy-pasted rendering paths fail review regardless of whether they work.

**MUST** record every third-party dependency, font and icon set in DEPENDENCIES.md with its licence and the reason it is needed.

**MUST** log every refresh, failure and fallback with enough context to diagnose it from logcat alone, within the datum's ban on logging personal data.

**MUST NOT** place a signing keystore, keystore password or key password anywhere inside the repository (CWD8).

# Part 1: Product

## 1.1 Problem

A Xiaomi system update removed transparency from the stock HyperOS clock and weather widget. Thymian replaces it with a widget that looks like the old one, is fully transparent by default, and can be customised.

There is one user, the author's partner. The app is sideloaded, never published, and used non-commercially. (Replaced on 22 November 2026 by 7.12: it is published as GitHub releases, and not in any app store.)

## 1.2 Reference design

The reference is the stock Xiaomi Weather and Clock widget at 5 by 1 cells, as it looked before the update:

- Left side: a small date line on top, with a large time below it and a small am or pm suffix after the digits.
- Right side: a small place name on top, right-aligned, with a weather icon and a large temperature below it.
- Background fully transparent; white text.

Appendix B describes the reference in more detail.

## 1.3 Functional requirements

### Clock and date

**MUST** show the current time, updating every minute with no visible lag after the minute changes.

**MUST** show the date directly above the time, matching the reference layout.

**MUST** support three clock modes: 12 hour, 24 hour, and follow device setting. The default is follow device setting.

**MUST** show the am or pm suffix at a smaller size than the digits in 12 hour mode, and hide it in 24 hour mode.

**MUST** format the date from the device locale, using the locale's best pattern for abbreviated weekday, day and month, so a UK device shows a form like Tue 11 July (CWD13).

**MUST** update the date at midnight and when the device time zone or locale changes.

**MUST NOT** run a background service, alarm or wake lock to keep the clock ticking. The clock relies on the platform's self-updating clock view (see CWP2).

### Weather

**MUST** show the current temperature, a condition icon with distinct day and night variants from the Meteocons set (CWD4), and the place name.

**MUST** support Celsius and Fahrenheit. The default is Celsius.

**MUST** refresh the weather every 30 minutes in the background (CWD7).

**MUST** show a subtle stale indicator when the last successful refresh is older than twice the refresh interval, and keep showing the last good data rather than blanking.

**MUST** show the data attribution required by the provider's licence on the settings screen (see 1.4).

### Location

**MUST** use the device location automatically by default.

**MUST** request background location access, the Allow all the time option, so automatic location stays current during unattended refreshes (CWD5). **MUST** explain why before the system prompt appears.

**MUST** allow a fixed location chosen by place-name search, which overrides automatic location until switched back.

(Order of sources made exact by 7.8.) **MUST** fall back to the last known location, then to the fixed location if one is set, when the current location cannot be obtained, including when background access is refused. **MUST** record which source was used.

**MUST** request the coarsest location accuracy that gives a correct place name and forecast. Coarse location is expected to be enough.

**MUST** resolve place names from coordinates with the platform Geocoder (CWD6). If CWP5 shows the Geocoder is unavailable or unreliable on either target device, **MUST** stop and ask rather than adding another service.

**MUST NOT** send the location anywhere except Open-Meteo and the platform Geocoder.

### Appearance and customisation

**MUST** default to a fully transparent background: zero opacity.

**MUST** let the user set background colour, background opacity from 0 to 100 percent, corner radius, and text colour.

**MUST** render all widget text in the system `sans-serif-light` family, set once in the shared text style (CWD3). A bundled font does not reach the launcher on the stock launchers tested; JetBrains Mono remains a later field experiment through that one style.

**MUST** let the user show or hide each optional element independently: date, place name, condition icon, temperature.

**MUST** keep settings per widget instance, so two widgets on the home screen can look different.

**MUST** show a live preview of the widget on the settings screen while settings are changed.

**MUST** apply one fixed soft text shadow to all widget text through a single shared text style, to keep text legible on transparent backgrounds (CWD9). **MUST NOT** expose the shadow as a setting.

### Placement and size

**MUST** appear in the system widget picker as a normal Android app widget.

**MUST** be resizable horizontally and vertically on the home screen.

**MUST** rearrange its content to suit its size (see 2.4). A size that cannot fit an element hides that element rather than clipping or overlapping it.

**MUST** scale text with widget size.

### Configuration and interaction

**MUST** open the settings screen when the widget is first added.

**MUST** let the user reopen settings for an existing widget without removing it.

**MUST** open the system alarm screen when the clock area is tapped (CWD12). (Extended on 22 November 2026 by 7.3.)

**MUST** trigger an immediate weather refresh when the weather area is tapped (CWD12). (Extended on 22 November 2026 by 7.4.)

**MUST** show a guidance screen for the HyperOS Autostart and battery settings identified in CWP7, on Xiaomi devices only. (Replaced on 22 November 2026 by 7.7: a closed section of the settings screen.)

**MUST** show a diagnostics section on the settings screen: last refresh time, last error, location source used, and next scheduled refresh. (Extended by 7.6.)

### App icon

**MUST** use the Thyme app icon (https://github.com/punkdev-fyi/Thyme) as the app and widget icon (CWD33). (Where its colours come from: 8.19.)

## 1.4 Non-functional requirements

**MUST** keep battery use negligible: the only periodic work is the weather refresh.

**MUST** keep working after a reboot, an app update, and a launcher restart with no user action.

**MUST** handle no network, location denied, location off and provider errors without crashing, logging each case and keeping the last good data on screen.

**MUST** give every view a content description, so TalkBack reads the time, date, temperature, condition and place.

**MUST NOT** include analytics, tracking, advertising, or any network call not named in this document.

**MUST** comply with the Open-Meteo free tier terms: non-commercial use with CC BY 4.0 attribution.

## 1.5 Target devices

| Role | Device | OS |
|---|---|---|
| Primary (the user) | Xiaomi 11T Pro | HyperOS 1.0.27.0.UKDEUXM, Android 14 (API 34) |
| Development and testing | Google Pixel 10 Pro | Stock Android, version confirmed during CWP1 |

**MUST** set minSdk to 34 (CWD2). (Why it is named here: 8.18.)

**MUST** set targetSdk to the newest stable API level supported by the current stable Android Gradle Plugin, confirmed in CWP1. (Withdrawn on 1 January 2027 by 8.18.)

**MUST** work correctly on both devices. (How this is shown on the Xiaomi: 8.16.)

**MUST** treat the Xiaomi as the acceptance device. A behaviour that passes on the Pixel and fails on the Xiaomi is a failure. (Since 22 November 2026 its evidence is real use, 8.16.)

**GUIDANCE:** do day-to-day development on the Pixel. Launcher behaviour, transparency, fonts in widgets and background work all differ between the two, so a Pixel pass is evidence, never proof.

# Part 2: Architecture

## 2.1 Shape

Four layers, with dependencies pointing inwards only:

1. **Domain.** Pure Kotlin with no Android imports. Holds the value types (appearance settings, weather snapshot, weather condition, location, size bucket) and the pure logic: mapping weather codes to conditions, choosing a size bucket, scaling text, formatting temperatures, deciding staleness.
2. **Ports.** Interfaces the domain and presentation depend on: WeatherSource, LocationSource, PlaceNameSource, WidgetSettingsStore, TimeSource.
3. **Adapters.** Implementations of the ports: Open-Meteo weather, device location, fixed location, platform Geocoder place names, settings persistence.
4. **Presentation.** The widget provider, one renderer, the settings screen, and the refresh scheduler.

**GUIDANCE:** put the domain in its own pure Kotlin JVM Gradle module, so its tests run on the JVM in seconds without an emulator or Robolectric. (Withdrawn on 1 January 2027 by 8.18.)

## 2.2 DRY and SOLID rules

These are the rules this project will be reviewed against hardest.

**MUST** have exactly one renderer that turns one widget state into one RemoteViews tree. Every size, every setting and every entry point (first add, resize, refresh, reconfigure, boot) goes through it.

**MUST** declare each setting exactly once: key, type, default, bounds, and display label. Persistence, defaults, validation and the settings screen controls are all derived from that single declaration. Adding a setting means adding one declaration plus any rendering it needs, and nothing else.

**MUST** compose size layouts from shared fragments: one clock block and one weather block, included where needed. Size layouts only arrange the blocks. **MUST NOT** duplicate the views inside a block across layout files.

**MUST** define the text shadow and font once in a shared text style used by every widget text view.

**MUST** apply background colour, opacity and corner radius through one function used by both the widget and the settings preview.

**MUST** keep the widget provider thin: it receives system callbacks and delegates. It contains no rendering, networking or settings logic.

**MUST** depend on ports, not adapters, everywhere outside the composition root. Swapping the weather provider means writing one new adapter.

**MUST NOT** create parallel class hierarchies or near-identical classes per size, per setting, or per location source.

## 2.3 Technology

**MUST** use Kotlin. (Withdrawn on 1 January 2027 by 8.18.)

**MUST** build the widget with RemoteViews and XML layouts. (Why they are named here: 8.18.)

**GUIDANCE:** do not use Jetpack Glance. The clock relies on the platform's self-updating TextClock view, which RemoteViews supports directly. Confirm during Plan whether Glance has an equivalent before ruling it out finally. (Withdrawn on 1 January 2027 by 8.18.)

**GUIDANCE:** use WorkManager for the periodic weather refresh. (Withdrawn on 1 January 2027 by 8.18.)

**GUIDANCE:** keep dependencies minimal. Every dependency needs an entry in DEPENDENCIES.md justifying why the platform alone is not enough.

## 2.4 Size behaviour

Three size buckets, with thresholds settled in CWP4 and stated in 7.9:

- **Small:** clock and date only.
- **Wide:** the reference layout, with the clock block on the left and the weather block on the right.
- **Tall:** clock and date stacked above the weather.

**MUST** choose the bucket in the domain layer from the reported widget dimensions, and unit test the choice.

**MUST** use the platform's responsive widget layouts. minSdk 34 makes them available on every supported device, so no fallback path is built.

## 2.5 Weather provider

Open-Meteo forecast API for current conditions, plus the Open-Meteo geocoding API for fixed-location search. The platform Geocoder handles coordinates to place name.

**MUST** read the Open-Meteo documentation during Plan and record the exact request parameters and response fields used.

**MUST** map the provider's weather codes to a closed set of domain conditions in one table, covered by tests for every code the provider documents. **MUST** map each condition to its Meteocons day and night icons in that same table.

## 2.6 Build, signing and CI

**MUST** sign release builds with a single release keystore stored outside the repository (CWD8). **MUST** ask the author for the keystore path before creating or referencing it.

**MUST** read keystore and key passwords from outside the repository, for example environment variables or the user-level Gradle properties file, and **MUST** fail the release build with a clear message when they are missing.

**MUST** provide a GitHub Actions workflow in the repository that, on every push and pull request, runs the unit tests, lint and the em dash check, and builds a debug APK uploaded as a workflow artefact (CWD10). (Extended by 7.13.)

**MUST NOT** give the workflow access to the release keystore. Release builds happen on the author's Mac only.

# Part 3: Plan stage

Plan produces evidence and decisions. No production code is written in Plan; throwaway spikes are allowed and are deleted or clearly fenced off afterwards.

**CWP1. Datum reconciliation and device facts.** Read ENGINEERING_DATUM.md and compare it with this document. Record every mismatch in the Plan record and ask the author about each one. Record the Pixel 10 Pro's exact Android version and API level, and the targetSdk chosen under 1.5.

**CWP2. Font and clock spike (highest risk, do first).** RemoteViews cannot set a typeface from code. Build a minimal widget and install it on both devices to establish:
- whether a TextView and a TextClock in a widget layout render JetBrains Mono when the font is set in the layout XML from a bundled font resource;
- whether the answer differs between the Pixel launcher and the HyperOS launcher;
- whether a text shadow defined in a shared style renders in the widget on both devices.

Record screenshots from both devices. The outcome feeds CWD3. If the XML font fails on either device, **MUST** stop and present the options with their costs.

**CWP3. Transparency spike.** Confirm on both devices that a widget with a transparent background renders fully transparent, with no backdrop, blur or forced corner clipping added by the launcher. Record screenshots over a light and a dark wallpaper on each.

**CWP4. RemoteViews capability check.** For each customisation in 1.3, confirm which remotable method or layout technique delivers it on API 34 and later: background colour and alpha, corner radius, text colour, text size, TextClock formats, view visibility. Record the method for each. Flag any that need a layout variant, because a variant per setting would break 2.2. Settle the size bucket thresholds.

**CWP5. Location, permissions and place names.** Establish the foreground then background location permission flow on both devices. Establish whether the platform Geocoder is present and returns correct place names on both devices, using its asynchronous API. Record the results.

**CWP6. Provider check.** Read the Open-Meteo forecast and geocoding documentation and terms. Record the endpoints, parameters, fields, rate limits and attribution wording. Confirm the Meteocons licence, its day and night coverage for every domain condition, and which style is used.

**CWP7. Background behaviour per device.** On the Xiaomi, establish whether a 30 minute periodic WorkManager job survives with default settings, and what changes with Autostart enabled and battery set to No restrictions. On the Pixel, establish behaviour under default battery settings and Adaptive Battery. Record which settings the HyperOS guidance screen must cover.

**CWP8. Remaining decision.** Get an answer to CWD3 once CWP2 has reported.

**Plan is done when:** the Plan record exists with evidence for CWP1 to CWP7, every Appendix A row is marked confirmed, refuted, or replaced, and CWD3 is answered.

# Part 4: Execute stage

Each phase lists Work, Excluded, Assumptions to verify, Tests first, and Done when. A phase is not started until the previous one is done.

**MUST** run every phase's Done-when check on both target devices and record the result for each. A phase is done only when both pass. (Replaced for the Xiaomi by 8.16.)

## CWE1. Project skeleton, build and CI

**Work:** Gradle project with a version catalogue, application ID fyi.punkdev.thymian; domain module and app module per 2.1; minSdk 34 and targetSdk per 1.5; warnings as errors; lint configured; release signing per 2.6; the GitHub Actions workflow per 2.6; README; LICENSE (MIT); NOTICE crediting JetBrains Mono (SIL Open Font Licence 1.1) if bundled, Meteocons (MIT), Open-Meteo data (CC BY 4.0) and the Thyme icon (MIT); DEPENDENCIES.md; an empty widget registered in the manifest.

**Excluded:** any real rendering, settings or networking.

**Assumptions to verify:** the chosen targetSdk builds cleanly with the current stable Android Gradle Plugin.

**Tests first:** a domain module test that runs and passes; a check that fails the build if any source, resource or document contains an em dash.

**Done when:** the Gradle build passes from a clean checkout locally and in the workflow, a release build installs over a previous release build without losing data, and the empty widget appears in the picker on both phones and can be placed.

## CWE2. Clock and date block

**Work:** the clock block fragment: date line above the time, time with a separate smaller am or pm suffix; clock mode handling for 12 hour, 24 hour and follow device; locale-derived date pattern; font per CWD3; the shared text style with the fixed shadow; transparent background.

**Excluded:** weather, settings screen, resizing.

**Assumptions to verify:** the date view updates itself at midnight with no app code running.

**Tests first:** domain tests for choosing time and date patterns per clock mode and locale, including en-GB and en-US.

**Done when:** on both phones, the clock matches the reference layout, ticks across a minute boundary, survives a time zone change, and switches correctly between 12 and 24 hour.

## CWE3. Settings model and settings screen

**Work:** the single setting declaration set (2.2); the settings store keyed by widget instance; the settings screen generated from the declarations, with a live preview using the shared appearance function; first-add configuration and reconfiguration of an existing widget; the appearance settings from 1.3; edge-to-edge handling of system bar insets.

**Excluded:** weather settings beyond unit selection; location settings until CWE5; diagnostics until CWE6.

**Assumptions to verify:** reconfiguring an existing widget is reachable from both launchers.

**Tests first:** declaration defaults and bounds; round-trip persistence per widget instance; clamping of out-of-range values; deleting a widget removes its settings.

**Done when:** two widgets on each phone hold different appearances, and changing one does not affect the other.

## CWE4. Responsive sizing

**Work:** the three size buckets from 2.4, composed from the shared blocks using responsive layouts; text scaling from widget dimensions; element hiding when space runs out.

**Excluded:** new elements.

**Tests first:** bucket selection and text scale calculation across a table of dimensions, including boundary values.

**Done when:** dragging the widget through every size on both phones never clips, overlaps or leaves text unreadably small.

## CWE5. Weather and location

**Work:** WeatherSource, LocationSource and PlaceNameSource ports with their adapters; the weather code to condition and icon table with Meteocons day and night icons; temperature units; automatic location with the foreground then background permission flow and an explanation before each prompt; the fixed location override with place-name search; the fallback chain from 1.3; platform Geocoder place names.

**Excluded:** periodic scheduling (CWE6).

**Tests first:** weather code mapping for every documented code, including the icon for day and night; response parsing from recorded fixtures, including error and partial responses; the location fallback chain with fake sources, including background access refused; temperature formatting and rounding.

**Done when:** a manual refresh on both phones shows correct weather and place name for automatic location, and for a fixed location in another city.

## CWE6. Refresh, resilience and diagnostics

**Work:** 30 minute periodic refresh with a network constraint and backoff (the network constraint was removed on 22 November 2026, see 7.5; the backoff is made exact by 8.3); tap-to-refresh on the weather area; alarm screen on the clock area; refresh after boot and after app update; the stale indicator; the HyperOS guidance screen, shown on Xiaomi devices only; the diagnostics section; structured logging for every refresh outcome.

**Excluded:** new visual features.

**Tests first:** the staleness rule; the decision to keep last good data on each failure type; scheduling policy with a fake time source; manufacturer detection for the guidance screen.

**Done when:** the widget refreshes unattended for 24 hours on the Xiaomi, recovers after airplane mode is turned off, and the diagnostics section explains every failure it hit.

## CWE7. Accessibility, attribution and finish

**Work:** content descriptions for every element; provider attribution on the settings screen; app icon; README sections covering how to build, sign and install over USB, and how to get the debug APK from the workflow (moved on 22 November 2026 to `docs/BUILDING.md`, deviation D9).

**Tests first:** a test that every view in every widget layout has a content description or is marked as decorative.

**Done when:** TalkBack reads the widget correctly on both phones, and the README steps work from a clean checkout.

# Part 5: Verify stage

## CWV1. Automated

**MUST** pass locally and in the GitHub Actions workflow: all unit tests, lint with zero warnings, the em dash check, and a clean build.

## CWV2. Device gates

Run the full checklist on the Xiaomi 11T Pro. (Replaced by 8.16: run it on the emulator with API 34, and take the Xiaomi from real use.) Run items 1 to 6, 9, 10 and 11 on the Pixel 10 Pro. Items 7, 8 and 12 are about background survival, which only counts on the Xiaomi; record Pixel results too as a comparison.

1. Widget added from the picker, settings screen opens, defaults are fully transparent.
2. Transparency correct over a light, a dark and a busy wallpaper; text legible on all three with the fixed shadow.
3. Resized through every bucket with no clipping.
4. Clock correct across a minute boundary, across midnight, and after a time zone change; date in UK order on a UK locale.
5. 12 hour, 24 hour and follow device modes all correct.
6. Weather correct for automatic location, then a fixed location, then back to automatic; clock tap opens alarms; weather tap refreshes.
7. Airplane mode: last good data stays, stale indicator appears after the threshold, recovers when the network returns.
8. Reboot: the widget comes back with its settings and resumes refreshing.
9. Two instances with different settings stay independent.
10. Reconfigure an existing widget without removing it.
11. TalkBack reads time, date, temperature, condition and place.
12. 24 hours of unattended refreshes visible in diagnostics.

# Part 6: Decision record

| ID | Decision | Answer | Applied in |
|---|---|---|---|
| CWD1 | Name, application ID, repository | Thymian; fyi.punkdev.thymian; https://github.com/TheScottBot/Thymian (now https://github.com/punkdev-fyi/Thymian, 1 January 2027) | Header, CWE1 |
| CWD2 | minSdk and targetSdk | minSdk 34; targetSdk newest stable supported by current AGP (the targetSdk half withdrawn by 8.18) | 1.5, 2.4, CWE1 |
| CWD3 | Font rendering approach | System `sans-serif-light` in the shared style; JetBrains Mono a later field experiment | 1.3, CWE2 |
| CWD4 | Weather icon set | Meteocons (MIT) | 1.3, 2.5, CWE5 |
| CWD5 | Background location | Request Allow all the time, with the fallback chain if refused | 1.3, CWE5 |
| CWD6 | Place-name source | Platform Geocoder; stop and ask if it fails on either device | 1.3, CWP5 |
| CWD7 | Refresh interval | 30 minutes | 1.3, CWE6 |
| CWD8 | Signing | Release keystore outside the repository; path supplied by the author | 2.6, CWE1 |
| CWD9 | Legibility | Fixed soft shadow in a shared style; not a setting | 1.3, 2.2, CWE2 |
| CWD10 | Build and distribution | Local builds plus a GitHub Actions workflow producing a debug APK | 2.6, CWE1 |
| CWD11 | Project licence | MIT | Header, CWE1 |
| CWD12 | Tap targets | Clock opens alarms; weather refreshes. Extended by 7.3 and 7.4 | 1.3, 7.2 to 7.4, CWE6 |
| CWD13 | Date format | Follow device locale | 1.3, CWE2 |
| CWD14 to CWD32 | Plan stage decisions | Recorded with their reasoning in `docs/evaluation/ACTUAL_CONTRACT_EVALUATION.md` section 10 | Throughout |
| CWD33 | App and widget icon | The Thyme app icon, redrawn as an Android vector drawable | 1.3, CWE7 |
| CWD34 to CWD40 | Decisions made while building | Recorded with their reasoning in `docs/evaluation/ACTUAL_CONTRACT_EVALUATION.md` sections 13 to 19 | 7.5, 7.8, 7.9, 7.12 |
| CWD41 to CWD43 | Decisions made moving to datum version 3.1 | Recorded with their reasoning in `docs/evaluation/ACTUAL_CONTRACT_EVALUATION.md` section 23 | 8.17, 8.18 |

### Additions confirmed by the author

These came from the spec writer and the author has approved them: the stale indicator, the diagnostics section, the HyperOS guidance screen, and per-widget settings. The em dash build check and the separate domain module also originate with the spec writer; the first enforces an author rule, the second remains GUIDANCE. (The separate module was withdrawn on 1 January 2027 by 8.18.)

# Part 7: Additions and changes up to release 1.0.4

Written on 1 January 2027 from what release 1.0.4 does, for changes made from
22 November 2026 onwards that the parts above did not yet hold. Where this part
and an earlier one disagree, this part is the contract, and the line it
replaces says so. Places where the software does not meet this document are
bugs: they are recorded as findings in
`docs/evaluation/ACTUAL_CONTRACT_EVALUATION.md` section 20, not written in here
as intended.

## 7.1 Home screen icon

Added in 1.0.1. HyperOS hides the widgets of an app that has never been opened,
and Thymian had no icon to open it with, so on the Xiaomi the widget never
appeared in the widget list.

**MUST** have a home screen icon.

**MUST**, with at least one widget placed, open the settings of the most recently placed widget.

**MUST**, with no widget placed, show a screen that explains how to add the widget by hand.

**MUST** offer a button on that screen that adds the widget directly, and **MUST** leave the button out where the home screen app does not support it.

**MUST** open the new widget's settings once a widget has been added from that button.

## 7.2 Touches on the widget

Changed in 1.0.2. HyperOS can drop a background message to an app that is not
running, and a touch that did nothing left no trace.

**MUST** act on a touch on either side without depending on the app already running, and without showing any screen of Thymian's own.

**MUST** record every touch in diagnostics before acting on it, and every failure to open something, with its reason (7.6, made exact by 8.15).

**MUST NOT** let another app trigger these touch actions.

## 7.3 Touching the time

Extends 1.3 and CWD12. Changed in 1.0.2 and 1.0.3: the Xiaomi says it can show
the alarm list, then refuses to open it.

**MUST** try these in order, moving to the next whenever one is missing or refuses, and stop at the first that opens:

1. the app chosen in settings, when that option is on and an app is chosen
2. the phone's alarm list
3. each installed clock app that Thymian knows, in this order: the standard Android clock, which Xiaomi phones use, then those of Google, Samsung, OnePlus and Oppo

**MUST** decide which of the phone's own targets are available at the moment of the touch.

**MUST** provide a per widget option, off by default, labelled Touching the time opens an app of your choice, with a choice of app.

## 7.4 Touching the weather

Extends 1.3 and CWD12. Added in 1.0.2.

**MUST** refresh the weather on every touch, whatever else the touch does.

**MUST** provide a per widget option, off by default, labelled Touching the weather also opens an app, with a choice of app. With it on and an app chosen, the touch also opens that app.

**MUST**, for both app choices, offer every installed app that has a home screen icon except Thymian, by name, in alphabetical order, and say when a chosen app is no longer installed.

## 7.5 Weather refresh

Replaces the network constraint in CWE6 (CWD39, deviation D11). Work that waits
for a network does not run at all while offline, so the stale indicator never
appeared and no failure was recorded.

**MUST** attempt the 30 minute refresh whether or not a network is available. An attempt with no network fails, is recorded, and redraws the widget.

**MUST** start the schedule when settings are saved, and restore it after a reboot and after an app update. (Only while a widget is placed, 8.4.)

**MUST** bring a schedule stored by an older version into line with the current rules, without shifting its timing. Added in 1.0.4: a phone kept a network requirement from an earlier build, and so never refreshed on mobile data.

**MUST** refresh once when settings are saved, after a reboot and after an app update. (After a reboot or an app update, only when the last attempt was 10 or more minutes ago, as the next rule says.)

**MUST** refuse an automatic refresh within 10 minutes of the last attempt, successful or not, and record the refusal. Automatic means from the schedule, a reboot or an update. A refresh from saving settings or from a touch is never refused (8.5). This protects the weather provider from a refresh loop, which happened on 22 November 2026.

**MUST NOT** start a refresh because the system asked the widget to redraw.

**MUST** show the stale indicator as a small clock symbol before the temperature, in the text colour, from the first redraw after the weather is more than 60 minutes old.

## 7.6 Diagnostics

Extends the diagnostics section in 1.3 (CWD31). The Xiaomi cannot be tested, so
a report copied from the phone is the only evidence of what happened on it.

**MUST** show the section closed by default behind its heading. Opened, it shows the last refresh, location source, last error, next refresh, and the 10 newest events.

**MUST** offer a Copy diagnostics button that puts a plain text report on the clipboard, and **MUST NOT** send the report anywhere.

**MUST** start the report with the app version, then what the phone offers for the clock touch, then the current background state, then the recorded events.

**MUST** keep the newest 60 events and drop older ones.

**MUST** use category words only. **MUST NOT** record coordinates, place names, weather values or the name of an app chosen in settings. A known clock app from 7.3 may be named.

The event names are part of this contract, because reports from different
versions are compared:

| Event | Recorded when | Says |
|---|---|---|
| `refreshed` | the weather was updated | location source, and whether the place was named |
| `location_unavailable` | no location could be used | the reason |
| `weather_unavailable` | the weather could not be fetched or used | the kind of failure, and the location source |
| `throttled` | an automatic refresh was refused (7.5) | what asked for it (8.15) |
| `tapped` | either side was touched | the side, and the target or action |
| `tap_failed` | something did not open | the side and the reason |
| `tap_fallback` | the clock touch moved on to its next target | the new target |
| `refresh_gap` | automatic runs were more than 90 minutes apart | the minutes, and the standby levels the phone moved the app through |
| `process_exit` | the phone stopped the app since the previous automatic run | the phone's reason, at the time it happened |
| `background_state` | the state differs from the last one recorded | standby level, battery saver, device idle, background restriction, battery optimisation, and whether the network is blocked in the background |

The last three were added in 1.0.4, after the Pixel went about 20 hours without
a refresh and nothing recorded why.

**MUST** check for those three at every automatic run, including one that is then refused as too soon.

**MUST** record the network as unknown, not as allowed, for a reading taken while the app is on screen, because the background limit does not apply then. (8.14 adds offline and Wi-Fi.)

## 7.7 Settings screen

**MUST** show, from top to bottom: the live preview, the data credit, the background data notice when it applies, location, the widget's own settings, the Xiaomi battery guidance when it applies, diagnostics, and Save.

**MUST** change nothing on the widget or in the stored location until Save is touched. Leaving the screen without saving while adding a widget leaves no widget behind. (Replaced on 1 January 2027 by 8.8: true when adding from the widget list, not from the button in 7.1.)

**MUST** show the background data notice when the last automatic run that could tell found the network blocked in the background (made exact by 8.14). Added in 1.0.4. It says that the weather stops updating away from Wi-Fi, in plain sight and not in a closed section, because documents go unread.

**MUST** give that notice a button, Allow background data, that opens the phone's page for that setting, or the app's own page in the system settings where the phone has none.

**MUST** show the battery guidance (D12) on Xiaomi, Redmi and POCO phones only, as a section closed by default. It names Autostart and No restrictions, says the names can differ, and opens the app's own page in the system settings. **MUST NOT** state exact HyperOS menu paths while none has been checked.

**MUST** offer each colour as named swatches and as six hex digits, and ignore a typed colour until it is complete. (The Thyme pink swatch: 8.19.)

**MUST** note under the corner radius that the home screen may round corners further (CWD35).

## 7.8 Location

Makes the fallback in 1.3 exact (CWD25, CWD36, CWD37).

**MUST** keep one location choice for all widgets. The temperature unit stays per widget.

**MUST** use the first of these that is available (8.2 adds one between the fourth and the fifth):

1. the fixed place, when Fixed place is selected and a place is chosen
2. the phone's last known location, when it is no more than 60 minutes old
3. a fresh location, waiting about 30 seconds at most
4. the phone's last known location, however old
5. the fixed place, when one is chosen, even though Follow the phone is selected

**MUST** go straight to the fixed place, when one is chosen, if location permission is refused.

**MUST** ask for approximate location only, never precise.

**MUST** round coordinates to two decimal places, about a kilometre, before sending them to Open-Meteo.

**MUST** show a fixed place under the name it was chosen by. For the phone's location, **MUST** use the locality, then the sub administrative area, then the administrative area, whichever is named first.

## 7.9 Widget look and size limits

| Limit | Value |
|---|---|
| Tall | at least 150 dp high and under 300 dp wide |
| Wide | otherwise, at least 240 dp wide |
| Small | anything else |
| Smallest size | 130 by 40 dp |
| Size when first placed | 4 by 1 cells |
| Time and temperature text | 24 to 72 dp |
| Date, place name and am or pm text | at least 11 dp |
| Corner radius | 0 to 32 dp, 16 by default |
| Background | black at 0 percent opacity by default |
| Text colour | white by default |

**MUST** hide the date when it would leave less than the smallest time text.

**MUST** keep the punctuation the phone's locale gives the date, such as a comma after the weekday (CWD34).

**MUST** hide the weather side until there is weather to show, and when its place name, icon and temperature are all switched off.

**MUST** draw the weather icon in the text colour (CWD23).

**MUST** show temperatures as whole degrees with a degree sign and no unit letter, and speak them with the unit.

**MUST** show an unknown weather icon for a weather code the provider does not document, never a guess.

## 7.10 Limits on what comes in

| Input | Limit |
|---|---|
| A reply from Open-Meteo | 64 KiB, refused beyond that |
| Waiting for Open-Meteo | 15 seconds to connect, 15 seconds to read |
| Place search text | 2 to 80 characters |
| Place search results | 10 |
| Place name | 40 characters |

**MUST** require and range check every field used from a reply, and treat a reply that fails as a failed refresh that keeps the last good weather. Unknown fields are tolerated and counted (CWD19, deviation D2).

**MUST** read stored settings defensively: a number out of bounds is brought inside them, and anything unreadable becomes the default.

## 7.11 What stays on the phone

**MUST NOT** back up any app storage to the cloud or copy it in a device transfer.

**MUST** delete a widget's settings when the widget is removed.

**MUST** let other apps reach only the home screen icon's screen, the settings screen and the widget itself, because the home screen app needs them.

## 7.12 Releases

Replaces never published in 1.1. The signing rules in 2.6 stand.

**MUST** publish each release on GitHub with its APK attached, named `thymian-` followed by the version and `.apk`, and its changelog section as the release notes.

**MUST NOT** publish to an app store.

**MUST** sign every release with the same certificate, so that a newer release installs over an older one and keeps every widget's settings. (Checked before publishing, 8.20.)

**MUST** build a release only from `main` exactly as pushed, with every check passing.

**MUST** keep the steps for installing on a phone in the README.

## 7.13 Checks

Extends 2.6. (Since 1 January 2027 the datum holds these rules, 8.17.)

**MUST** run the same checks, from the same script, before a commit, before a push and in the workflow.

**MUST** check every tracked text file for em dashes, en dashes and hyphen runs (CWD17), not em dashes alone.

**MUST** check the form of commit messages before a commit, before a push and in the workflow.

## 7.14 Known limits

These are accepted, and are not bugs:

- After the phone force stops the app, the widget shows its first layout, with no weather and no touch actions, until the app next runs.
- The home screen app may round the widget's corners more than the setting asks for.
- Location is approximate, so the place name can be a neighbouring area.

# Part 8: Changes after release 1.0.4

## 8.1 Weather read aloud without the temperature

Extends 1.4. 1 January 2027. The condition was spoken only as part of the
temperature, so hiding the temperature silenced it.

**MUST**, with the temperature hidden, have TalkBack read the place name and the condition, each when it is shown, and that the weather is out of date when it is.

## 8.2 Remembered location

Extends 7.8. 1 January 2027. In the background, without Allow all the time, the
phone gives no location at all, so the last known location that 1.3 asks for
was never available there.

**MUST** keep the last location the phone gave, rounded as in 7.8, replacing it each time.

**MUST** use it when the phone gives no location, before falling back to the fixed place.

**MUST** forget it when location permission is found refused altogether.

**MUST** show it in diagnostics as its own source, and never the location itself.

## 8.3 Retry after a failed refresh

Makes the backoff in CWE6 exact, and extends 7.5. 1 January 2027. A failed
refresh waited for the next scheduled one, 30 minutes later.

**MUST** try a failed scheduled refresh once more, 10 minutes after it failed, then return to the 30 minute schedule whether or not the retry worked.

**MUST NOT** retry when location permission is refused, because trying again cannot change that.

**MUST NOT** retry any other refresh, such as one from a touch. A retry waiting its turn would hold back the next touch.

## 8.4 No widget, no refresh

Extends 7.5. 1 January 2027. Nothing stopped the schedule when the last widget
was removed, so the app went on finding the location and sending it to
Open-Meteo until it was uninstalled.

**MUST** stop the schedule, and any refresh waiting to run, when the last widget is removed. Removing one of several changes nothing.

**MUST NOT** start a refresh while no widget is placed: no location is found and nothing is sent.

**MUST**, after a reboot or an app update with no widget placed, stop any schedule left behind rather than restore it.

## 8.5 Refreshes that are asked for

Makes 7.4 and 7.5 exact. 1 January 2027. A refresh from a save or a touch was
dropped when another was queued or running, so a newly saved place could show
the old place's weather until the next scheduled refresh.

**MUST** follow every save and every touch with a refresh that started after it. One refresh may answer several.

**MUST** run one refresh at a time, so that an older one cannot put its weather over a newer one's.

## 8.6 Returning to the home screen icon's screen

Extends 7.1. 1 January 2027. The screen chose what to show only when first
opened, so after adding a widget by hand, tapping the icon again could still
offer to add one.

**MUST** look again each time the screen comes back into view, and open the new widget's settings when one has been added since, by hand or from the button.

## 8.7 Chosen apps with long names

Extends 7.4 and 7.10. 1 January 2027. A chosen app whose package name was longer
than 64 characters was forgotten when its settings were next read.

**MUST** keep a chosen app whose package name is up to 255 characters, and treat a longer one as no app chosen.

## 8.8 Leaving settings without saving

Replaces the last sentence of that rule in 7.7, which contradicted 7.1. The
button in 7.1 has the home screen place the widget first, and its settings open
only afterwards. An app cannot remove a widget from the home screen.

**MUST**, when a widget is added from the home screen's widget list and its settings are left without saving, leave no widget behind.

**MUST**, when a widget is added from the button in 7.1 and its settings are left without saving, leave the widget in place with the default settings. It is removed like any other widget. Until its settings are saved it starts no weather schedule of its own.

## 8.9 Nothing overlaps in the wide layout

Makes the rule in 1.3 exact for the Wide size (2.4, 7.9). 1 January 2027. A long
place name could be drawn over the time.

**MUST** give the time and date the width they need, and the weather only what is left.

**MUST** show the place name on one line, cut short with an ellipsis when it does not fit. TalkBack still reads all of it.

**MUST** shrink the weather icon and temperature together, to no less than 24 dp, when the temperature, icon and stale indicator do not fit beside the time at their usual size.

## 8.10 The preview is a picture

Extends 7.7. 1 January 2027. A touch on the preview opened the clock app or
refreshed the weather, as on the widget itself.

**MUST NOT** act on a touch on the preview.

## 8.11 Unsaved choices

Extends 7.7. 1 January 2027. Turning the phone rebuilt the settings screen from
what was stored, and lost every change not yet saved.

**MUST** keep unsaved choices, the widget's settings and the location alike, when the phone is turned or the system rebuilds the screen. They are still stored only when Save is touched.

## 8.12 Adding a widget where there is no button

Extends 7.1. 1 January 2027. The explanation said to tap a button that was left
out.

**MUST** mention the button in the explanation only where the button is shown.

## 8.13 Place name when it cannot be found

Extends 7.8. 1 January 2027. A failed lookup removed the place name from the
widget, even where the phone had not moved.

**MUST** keep showing the last name found when a lookup finds none and the phone is still in the same place: its rounded latitude and longitude (7.8) are each within 0.01 of a degree of those the name was found for.

**MUST NOT** show that name anywhere else. The widget then shows no place name.

**MUST** forget the name and its rounded location when the remembered location is forgotten (8.2).

## 8.14 Telling whether background data is off

Replaces when the notice shows in 7.7, and extends 7.6. 1 January 2027. A
reading taken offline or on Wi-Fi was recorded as allowed, so the notice went
away while mobile data was still blocked.

**MUST** record the network as unknown, as well as while the app is on screen, when the phone is offline or on a network that is not metered, such as most Wi-Fi.

**MUST** add `data_restricted=true` to `background_state` when the phone's own setting stops the app using mobile data in the background. That can be read on any network.

**MUST** show the background data notice when the latest reading says so, or when the last reading that could tell found the network blocked for a reason that setting does not explain.

**MUST** remove the notice at the next reading after the setting is lifted. A block the setting did not explain stands until a reading on mobile data finds the network allowed.

## 8.15 Diagnostics that were missing

Makes 7.2, 7.6 and 7.10 exact. 1 January 2027.

**MUST** try a chosen app that is no longer installed when its side is touched, and record the failure. The clock side then moves on as in 7.3, and the weather side still refreshes.

**MUST** say what asked for a refused refresh in `throttled`: `SCHEDULE`, `REBOOT` or `APP_UPDATE`. `AUTOMATIC` means a request made by an older version.

**MUST** write a log line when the phone refuses a location request, and when finding a place name takes longer than 10 seconds.

**MUST** count unknown fields in place search replies in the log, as for the forecast.

## 8.16 Accepting a change for the Xiaomi

Replaces the Xiaomi half of the checks in 1.5, Part 4 and Part 5, and agrees with 7.6.
1 January 2027, recording what has held since 22 November 2026 (CWD30): the
Xiaomi cannot be tested before a release.

**MUST** run the on device checks on the Pixel and on an emulator with the Xiaomi's Android version, API 34, before a release.

**MUST** treat the Xiaomi as the phone Thymian is for. A fault reported from it is a fault in Thymian, whatever the other devices show.

**MUST** record what real use on it shows in `docs/FIELD_NOTES.md`, and **MUST NOT** state that something works on it without a report from it.

## 8.17 Datum version 3.1

Replaces the datum version named in the governing standard section. 1 January
2027 (CWD41 to CWD43). Work finished before then was done under version 2, and
its records stay as they are.

**MUST** apply datum version 3.1 to all work from 1 January 2027.

**MUST** take these from the datum, not from this document, which repeats them:
the meaning of the tags in How to read this document, and in 7.13 the running of
the same checks everywhere, the typography scan and the form of commit messages.

The on device tests do not run on every push, as the datum asks of the full test
suite (deviation D13). 8.16 says when they run. The git hooks are turned on by
the tracked folder rather than by an installer (deviation D14).

## 8.18 Implementation details

Extends 1.5, 2.1, 2.3 and 2.4. 1 January 2027 (CWD41). Datum version 3.1 allows
an implementation detail here only with the reason it must be included.

These stay, for these reasons:

- **Android 14 (API 34) as the minimum** (1.5). It decides which phones can
  install Thymian, and it is the Android version of the phone Thymian is for.
- **The Android widget system**: RemoteViews and its layouts (2.2, 2.3), the
  self updating clock view (1.3) and responsive layouts (2.4). The home screen
  accepts a widget in no other form, and the clock must keep time while no code
  of Thymian's is running.

These are withdrawn as requirements and guidance. The build files,
`docs/DEPENDENCIES.md` and the Plan record hold them now, and changing one needs
no entry here:

- the target API level and its tie to the Android Gradle Plugin (1.5)
- Kotlin as the language (2.3)
- the advice against Jetpack Glance (2.3)
- WorkManager for the weather refresh (2.3)
- a separate Gradle module for the domain (2.1)

The domain layer stays free of Android (2.1), however it is built. Parts 3 and 4,
the decision record and Appendix A name these details as the record of how
Thymian was planned and built, not as requirements.

## 8.19 Thyme theme colours

Extends 1.3 and 7.7. 1 January 2027. The theme's colours were copied by hand from
Thyme's source. They are now published on their own, for every tool that uses
them, at https://github.com/punkdev-fyi/thyme-theme. Nothing on screen changed.

Thymian uses **version 1.1.0**. That theme's specification requires a tool to
name its version, so it is named here. Two of its colours are used:

| Theme colour | Value | Where |
|---|---|---|
| `thyme_panel_fill` | `#12131c` | Behind the app and widget icon |
| `thyme_primary_text` | `#f894f8` | The clock face on that icon, and the Thyme pink swatch |

**MUST** keep the theme's published file whole and unchanged, and have a check on every push hold it to the digest of its release. A new version replaces the file, the digest and the version named here together.

**MUST** have a check hold the Thyme pink swatch to `thyme_primary_text`.

**MUST NOT** fetch the theme while the app runs.

The rest of the theme is not applied. The widget's default look stays as in 1.3
and 7.9, and its settings screen follows the phone.

## 8.20 A signed build without a release

Extends 7.12. 1 January 2027. The only way to make a signed app also published
it, so a signed build could not be tried first.

**MUST** be able to build and check the signed app without publishing anything or creating a tag. It is built from a commit, which need not be pushed. It is not a release, and **MUST NOT** be given out as one.

**MUST** publish only when asked for exactly that. An option that is not known stops before anything is built.

**MUST** refuse an app whose certificate is not the one every release carries, whether or not it is to be published.

# Appendix A: Unverified values and claims

| Claim | Settled by |
|---|---|
| RemoteViews has no runtime typeface setter; a font set in the layout XML may or may not render in a widget | CWP2 |
| A text shadow defined in a layout style renders in a widget on both launchers | CWP2 |
| The HyperOS launcher renders a transparent widget background without adding a backdrop | CWP3 |
| The Pixel launcher clips widget corners to a system radius, which may fight the corner radius setting | CWP3 |
| Text shadow cannot be changed at runtime through RemoteViews | CWP4 |
| TextClock updates itself every minute and its date at midnight inside a widget, with no app process running | CWP2, CWE2 |
| Responsive widget layouts and widget reconfiguration are available on API 34 and later | CWP4 |
| Background location from WorkManager needs the background location permission, requested separately after foreground location | CWP5 |
| The platform Geocoder is present and returns correct place names on both devices | CWP5 |
| WorkManager periodic work has a 15 minute minimum interval | CWP7 |
| HyperOS needs Autostart and No restrictions battery mode for reliable periodic work | CWP7 |
| Open-Meteo free tier: no key, non-commercial, about 10,000 calls a day, CC BY 4.0 attribution | CWP6 |
| Meteocons is MIT licensed and has day and night variants for every condition needed | CWP6 |
| JetBrains Mono is licensed under the SIL Open Font Licence 1.1 and may be bundled | CWE1 |
| The HyperOS home screen grid is 4 or 5 columns, so the reference widget is 4 by 1 or 5 by 1 | CWP4 |
| A targetSdk of 35 or later forces edge-to-edge layout on the settings screen | CWE3 |
| The Pixel 10 Pro runs Android 16 or later | CWP1 |
| AlarmClock show alarms opens an alarm screen on both devices | CWE6 |

# Appendix B: Reference design notes

Taken from a screenshot of the stock widget in the HyperOS widget picker, where it is listed as Weather and Clock, 5 by 1. The picker preview shows a grey rounded background; on the home screen the original was fully transparent.

- Date line: small, top left.
- Time: large, light weight, left aligned under the date, with a small pm suffix baseline-aligned after the digits.
- Place name: small, top right, right aligned.
- Weather: a condition icon, here partly cloudy, followed by a large temperature with a degree sign and no unit letter, right aligned under the place name.
- All text and icons white.
- Generous horizontal padding; the two halves sit at opposite ends of the strip.

Proportions and exact sizes are not specified, because they cannot be measured reliably from the screenshot. Match them by eye on the device during CWE2 and CWE4.

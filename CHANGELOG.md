# Changelog

All notable changes to this project. This project adheres to [semantic-ish versioning](https://semver.org/); dates are release dates.

## [Unreleased]

### Added
- **Other navigation apps can receive alerts, if you allow them.** Until now every answer went only to Highway Radar, so no other app could use the plugin. Another SABRE host can now name itself in its requests (an optional `host_package` field that Highway Radar does not send and does not need). The first time it asks, the plugin answers nothing and asks you instead, with a notification and in a new **Other apps** section of the main screen: **Allow** or **Don't allow**. Once allowed, its answers are sent to that app alone, the same way answers to Highway Radar are sent to Highway Radar alone. **Remove** takes the permission back, and an app you did not allow stays listed with **Allow**, so a mistaken tap can be undone. Highway Radar works exactly as before.
- **Vela Maps is answered without asking, when it is the real Vela.** The plugin knows Vela Maps (`app.vela`) by the certificate its developer signs every release with, the fingerprint Vela publishes in its README. While the installed `app.vela` carries that certificate, it receives alerts the way Highway Radar does, with no prompt. An app that only takes the name is asked about like any other. **Turn off** under **Other apps** stops it, and **Allow** brings it back.

### Fixed
- At most 5 apps can wait for an answer under **Other apps** at once, so an app cannot fill the list and the notification shade with made-up names.
- **A test report no longer reaches Waze.** A host can mark a report with `"test": true` while it checks its own report path. Confirm and discard already skipped Waze for those, but a report was still sent. Now a test report only draws its pin on the map. Thanks to [HEARTU2](https://github.com/HEARTU2) for finding it.

## [1.11.1] - 2026-10-23

### Fixed
- **Waze alerts right around you no longer go missing after a weak signal.** When the plugin starts a new Waze session, Waze's first answer covers the area around you, and Waze sends each alert only once per session. If the next request failed, for example in a dead zone, the plugin threw that first answer away, so the closest alerts could stay hidden until the session ended. The plugin now keeps that answer as soon as it arrives.
- **No more stale Waze alerts after a reconnect.** If the connection dropped right after the plugin logged back in to Waze, alerts from the old session could stay on the map after they had cleared. The plugin now tracks which session each alert came from and drops the old ones on the first answer from the new session.
- **Requests that arrive just as the plugin stops now get an answer.** The plugin stops itself a few minutes after Highway Radar goes quiet, or shortly after Highway Radar closes. If a new request arrived at that moment, it could go unanswered and Highway Radar showed nothing until the next one. The plugin now stays running when a request is on the way. If Android restarts the plugin in the background and will not let it run, it now stops quietly instead of crashing.

### Changed
- The README explains what to do when a Samsung phone blocks the install (Auto Blocker).
- New tests check that every kind of Waze police and speed camera alert reaches Highway Radar as a police alert. Thanks to [WaltRutherford](https://github.com/WaltRutherford), whose fork tracked down how the Waze handshake could swallow nearby police alerts and added tests along these lines.

## [1.11.0] - 2026-09-16

### Fixed
- **Lane closures, chain controls, wildfires, CHP debris and congestion, and Waze weather alerts show on the map again.** The current Highway Radar (3.2, update 7) draws a plugin hazard only when its type is one of six names it knows, such as "object on road" or "vehicle stopped on road", and silently drops every other hazard type. The plugin was sending its own names for those alerts, so on this Highway Radar version they never appeared, while police and accident alerts were unaffected. The plugin now translates each hazard to the closest name Highway Radar draws: debris becomes "object on road", closures and traffic jams become "vehicle stopped on road", and every other hazard (chain controls, wildfires, weather, ice, construction) becomes the generic "object on road" pin. The alert text still describes what it really is. Verified on the live app with a side by side injection of every type.
- **Waze alerts closest to you are no longer lost.** The plugin ran the Waze session handshake, which includes a small map query around you, before every fetch and threw its answer away. Waze sends each alert once per session, so an alert that arrived in that discarded answer could stay invisible until the session expired. The handshake now runs once per login, as the Waze app does, and its answer is merged into the alert cache.

### Changed
- The CI workflow can be started by hand from the Actions tab.

## [1.10.1] - 2026-08-12

### Changed
- **Clearer, more consistent wording in the app.** Section headers and option labels now use sentence case ("CHP alert categories" rather than "CHP ALERT CATEGORIES", "Keep default" rather than "Keep Default"), visible labels spell out "and" instead of using an ampersand, the shared diagnostics report spells out "Highway Radar" instead of "HR", and the incident age setting no longer shows an internal field name. The README, this changelog, the privacy policy and the website were revised the same way. Nothing changed in how the plugin works, what it fetches, or what it sends to Highway Radar.

## [1.10.0] - 2026-08-12

### Added
- **Reports you make in Highway Radar now show on the map, and are sent to Waze.** Before this, when you reported something in Highway Radar the plugin quietly ignored it: the report never appeared on your map and never reached Waze, unlike the original wzsabre. Now the plugin keeps your own report and includes it in every update to Highway Radar for about 30 minutes, so it shows on your map right away regardless of anything else. It also submits the report to Waze the way the Waze app does: it snaps the report to the nearest road in your direction of travel and sends it over an anonymous session. A report reaches Waze when your travel direction lines up with a road, which is the normal case when you are driving; if the direction is unknown the map pin still shows.
- **Confirming an alert and marking one "not there" now reach Waze.** Tapping the thumbs-up on an alert, or reporting that it is not there, now forwards that to Waze instead of doing nothing.

## [1.9.6] - 2026-08-04

### Added
- **Better help when Highway Radar keeps using the old plugin.** Highway Radar caches the plugin it first discovered, so after switching from wzsabre it can keep using the cached registration: it shows the old "WzSabre" name, and in some cases no alerts arrive at all. Restarting Highway Radar usually fixes it. When it does not, clearing Highway Radar's cache does. The Share diagnostics report, the README and the website now spell out both steps, in order, and warn to use "Clear cache" and not "Clear storage", which would erase your Highway Radar settings.
- **The privacy policy now has its own web page**, at https://nicglazkov.github.io/highway-radar-sabre-plus/privacy.html. The Privacy button in the app opens that instead of a Markdown file on GitHub, so it is readable on a phone.

### Changed
- Alert text and status lines now separate their parts with commas instead of a middle dot, so a wildfire reads "Wildfire: PARK FIRE, 1,200 ac, 40% contained".

## [1.9.5] - 2026-08-04

### Fixed
- **Uses far less mobile data.** The Caltrans lane-closure feeds are the largest thing the plugin downloads (the Los Angeles district feed alone is about 15 MB, and Caltrans does not compress it), and the plugin was re-downloading every district near you every 5 minutes while you drove, even when nothing had changed. A driver in Los Angeles could use roughly 280 MB per hour. It now refreshes closures every 15 minutes instead of every 5, which cuts that by about two thirds. Established closures last hours, so nothing useful is lost. The plugin also asks Caltrans "has this changed since last time?" before downloading, so an unchanged feed costs nothing. In practice Caltrans rewrites these files on a timer, so that check pays off less often than it could, but it never costs anything and it will help whenever a feed goes quiet. Chain controls ask the same question.
- **Contained and stale wildfires no longer show as live hazards.** The national wildfire feed keeps flagging incidents as active long after they are out, so the map could show fires that were already fully contained, plus leftovers like a training exercise from eight months earlier and records marked "false alarm". On the live feed the day this was fixed, 9 of 91 "active" California records were this kind of noise, including a 69,352 acre fire that had been 100% contained for over two weeks. Fires that are still burning are never hidden, including large ones that burn for months.

## [1.9.4] - 2026-07-12

### Added
- A **Privacy** button in the settings screen. It shows a plain-language summary of what the app does and does not do with data (no servers, no accounts, no analytics, everything on-device; only the Waze feature sends your approximate location, over an anonymous session, to fetch nearby alerts) and links to the full privacy policy. A new PRIVACY.md documents the same in detail.

## [1.9.3] - 2026-07-10

### Changed
- If Highway Radar still shows the old "WzSabre" name after you switch to SABRE Plus, fully closing and reopening Highway Radar now makes it re-detect the plugin and show "SABRE Plus" instead. The Share diagnostics report also explains this: it reports whether Highway Radar has re-detected SABRE Plus, or is still running off the older cached setup (in which case alerts still flow, and a full restart of Highway Radar refreshes the name).

## [1.9.2] - 2026-07-10

### Fixed
- **Fixes "plugin installed but no alerts" for anyone who used the original wzsabre first.** Highway Radar caches a plugin by its ID and keeps the original wzsabre's cached setup even after you switch to SABRE Plus, so it kept asking for data using wzsabre's request name, which SABRE Plus did not answer (Highway Radar showed "Crowd-sourced alerts problems" and never sent a request). SABRE Plus now also answers the original wzsabre's request names, so Highway Radar starts receiving alerts immediately, with no need to re-detect the plugin.

## [1.9.1] - 2026-07-10

### Changed
- The Share diagnostics report is now much more detailed. It adds device ABIs, all of your settings and category toggles, the Highway Radar version and how often it is requesting data, the exact alert types being sent (category names only), per-source health, and a longer activity timeline including source refreshes, Waze session events, and service lifecycle. It still contains no location, street names, alert details, or personal data.

## [1.9] - 2026-07-10

### Added
- **Share diagnostics** button in the settings screen. If something is not working, tap it to send a plain-text troubleshooting report (app and Highway Radar versions, alert counts and category names, recent plugin activity) without a computer or ADB. A popup lets you choose which of four categories to include, and the report never contains your location, street names, alert details, or any personal data.

## [1.8.5] - 2026-07-10

### Fixed
- **More alerts now show up on the Highway Radar map.** Highway Radar 3.2 only draws crowd alerts categorized as police, hazard, or accident and silently drops the rest, so common Waze traffic jams and road closures were never appearing. They now show as congestion hazards instead of being dropped. (CHP, Caltrans, wildfire, and chain alerts already used categories HR draws.)

## [1.8.4] - 2026-07-09

### Fixed
- **Highway Radar receives alert data again on the latest HR.** Highway Radar 3.2 tightened its plugin data format and removed two fields the plugin's alerts still sent (`user_id` and `confirm_count`). HR reads plugin responses strictly, so those extra fields made it silently reject every response: the plugin looked connected but no alerts appeared. The plugin's alert and discovery payloads now match HR 3.2's format exactly.

## [1.8.3] - 2026-07-06

### Fixed
- Chain controls no longer show a false error in regions with no chain-control program (such as the Bay Area). Caltrans changed the "no feed here" response for those districts from 404 to 500; the plugin now treats any non-200 as "no chain controls here" (shown as 0) instead of an error.

## [1.8.2] - 2026-07-06

### Changed
- The published APK download is now named `SABRE-Plus-vX.apk` to match the app name.

## [1.8.1] - 2026-07-06

### Changed
- Renamed the app to **SABRE Plus** (shown on the launcher, in the settings screen, in notifications, and in Highway Radar's plugin list, where it appears as "SABRE Plus (CHP, Waze, Caltrans)"). No functional change; the package ID is unchanged, so an existing Highway Radar selection keeps working.

## [1.8] - 2026-07-06

### Changed
- Renamed the project to **highway-radar-sabre-plus**. The app, package ID, and settings are unchanged; the in-app update check and "report a bug" links now point at the new repository.

## [1.7.3] - 2026-07-06

### Changed
- Tidied wording across the app, README, and release notes.

## [1.7.2] - 2026-07-02

### Added
- **"Report a bug / send feedback" button** in the settings screen, opens the GitHub issue form in your browser, pre-filled with your plugin and Android version. (No new permissions.)

## [1.7.1] - 2026-07-02

Fix found from a real test drive.

### Fixed
- **Chain controls stop hammering feeds that don't exist.** In regions with no mountain routes (for example, the Bay Area), Caltrans returns "not found" for the chain-control feed. The plugin was re-requesting those every few seconds all drive and showing a false error in Diagnostics; it now treats "not found" as "no chain controls here" and caches it like any other result.

## [1.7] - 2026-07-02

New source and quality-of-life controls.

### Added
- **Chain controls**: Caltrans winter chain requirements (R-1/R-2/R-3) on mountain routes, shown as slippery-road hazards. Settings toggle (on by default); off-season it shows nothing.
- **Waze filters**: coarse per-category toggles (police & cameras / accidents / hazards / traffic jams / road closures) to cut noise.
- **Wildfire size threshold**: optionally hide small fires (All / 10+ / 100+ / 1000+ acres).
- **Update-notification toggle**: silence the update notification while keeping the in-app banner.
- **Diagnostics: Refresh button + last-crash line**: poke a refresh and see the most recent crash (on-device only), which makes bug reports far more useful.

## [1.6.1] - 2026-07-02

Hardening from a post-release review of v1.6.

### Fixed
- Wildfire outages no longer look like "no active fires", a broken feed now surfaces as an error in diagnostics, and prescribed burns can't slip in as wildfires.
- Duplicate-pin merging now only collapses pins from *different* sources, so two genuinely separate incidents at the same spot are never dropped (also restores the debug "one of each type" harness).
- The update check no longer leaks the settings screen on rotation and no longer calls GitHub on every open.
- Automated release is now re-runnable, requires all signing secrets before it attempts to sign, and skips cleanly otherwise.
- Minor: diagnostics status is now a consistent snapshot; the wildfire source isn't fetched when disabled.

## [1.6] - 2026-07-02

New data source, in-app updates, and quality-of-life.

### Added
- **Wildfires**: active California wildfires (name, size, containment) from the interagency WFIGS feed, shown as road hazards near the fire. New settings toggle (on by default).
- **Update checking**: the settings screen shows an "update available" banner, and you get a single notification per new version (no spam). README documents an Obtainium option for hands-off auto-update.
- **Diagnostics panel**: the settings screen shows each source's last update time, item count, and last error.
- **Automated releases**: pushing a version tag builds a signed APK and publishes the GitHub release via CI.

### Changed
- Duplicate pins reported by more than one source (for example, a CHP and a Waze accident at the same spot) are now merged into one.
- CI actions updated; the debug/release build is unchanged.

## [1.5.1] - 2026-07-01

Follow-up hardening from an independent post-release review of 1.5, plus repo hygiene.

### Fixed
- **Waze in-band errors**: a benign informational error attached to a normal response no longer fails every refresh; only real server errors (HTTP 500-class) or session/credential errors trigger recovery.
- **Waze rejection backoff**: the backoff timer is now visible across threads (it wasn't, so the throttle could be skipped); non-rejection failures back off briefly instead of retrying at poll cadence; a bad account recovers after the 24-hour registration window rolls over.
- **Waze ghost prevention**: the cache is only reset once a new session's first query succeeds, so a re-login followed by a dropped query no longer blanks Waze.
- **CHP conditional fetch**: cache validators are committed only after a successful download+parse, so a mid-download failure can't leave the cache empty.
- **Service lifecycle**: a stopping service can't be resurrected by a late shutdown; the full alert payload is no longer logged in release builds; the exported startup activity only accepts callbacks to Highway Radar; two rapid requests can't clobber each other's start alarm.

### Added
- GitHub Actions CI (unit tests + lint + debug APK on every push/PR).
- App icon (road + radar beacon).

### Changed
- Pinned the Gradle wrapper distribution checksum; `assembleRelease` without a keystore now produces an unsigned APK with a clear warning instead of a cryptic failure.

## [1.5] - 2026-07-01

Data-reliability release: keeps Waze and CHP alerts accurate and always flowing.

### Fixed
- **Waze can no longer lock itself out**: a run of connection rejections used to mint a new anonymous account every couple of seconds; now bounded by exponential backoff and a per-day cap.
- **Waze recovers instead of going silent** when the server invalidates a session mid-drive (in-band error detection).
- **No more stale "ghost" alerts** lingering after they clear (cache cleared on session change).
- **CHP alerts stop flapping**: served from a background last-good cache with conditional GETs; a slow CHP feed can no longer delay Waze/closure alerts.
- A bad heading can't blank a whole update; correct behavior on non-English device locales; Caltrans auxiliary-lane closures are now shown; LCS closures never emit a 1970 timestamp.

## [1.4] - 2026-07-01

Lifecycle, crashes, and privacy.

### Fixed
- **No more daily crash on Android 15/16**: the background service ran into Android 15's ~6-hour data-sync limit; it now runs as a `specialUse` service with no such cap.
- **Fixed a crash on Android 10 and 11** that stopped the plugin from working at all on those versions.
- **Closed a privacy leak**: alert replies are delivered only to Highway Radar (previously any app on the device could listen in).
- Waze credentials are no longer included in device backups.

### Added
- **Stops when Highway Radar closes**: the plugin now runs only while Highway Radar is open and shuts down cleanly afterward.

### Changed
- Minimum Android version is now 7.0.

## [1.3] - 2026-06-10

Waze RT faithful-port: delta-merge cache, shrinking-box queries, session pre-warm, `-720` directionless heading, raw subtype passthrough, crowd-confirmation fields, and 200-alert response batching.

## [1.2] - 2026-06-09

Added Caltrans lane/road closures (LCS) as a data source, plus reliability fixes.

## [1.1] - 2026-06-09

Restored the plugin on Android 15/16 (foreground-service start fixes) and rewrote the Waze integration onto the mobile RT protocol after the georss API was blocked.

## [1.0] - 2026-03-26

Initial release: CHP live incidents + Waze crowdsourced alerts for Highway Radar.

[1.9.2]: https://github.com/nicglazkov/highway-radar-sabre-plus/releases/tag/v1.9.2
[1.9.1]: https://github.com/nicglazkov/highway-radar-sabre-plus/releases/tag/v1.9.1
[1.9]: https://github.com/nicglazkov/highway-radar-sabre-plus/releases/tag/v1.9
[1.8.5]: https://github.com/nicglazkov/highway-radar-sabre-plus/releases/tag/v1.8.5
[1.8.4]: https://github.com/nicglazkov/highway-radar-sabre-plus/releases/tag/v1.8.4
[1.8.3]: https://github.com/nicglazkov/highway-radar-sabre-plus/releases/tag/v1.8.3
[1.8.2]: https://github.com/nicglazkov/highway-radar-sabre-plus/releases/tag/v1.8.2
[1.8.1]: https://github.com/nicglazkov/highway-radar-sabre-plus/releases/tag/v1.8.1
[1.8]: https://github.com/nicglazkov/highway-radar-sabre-plus/releases/tag/v1.8
[1.7.3]: https://github.com/nicglazkov/highway-radar-sabre-plus/releases/tag/v1.7.3
[1.7.2]: https://github.com/nicglazkov/highway-radar-sabre-plus/releases/tag/v1.7.2
[1.7.1]: https://github.com/nicglazkov/highway-radar-sabre-plus/releases/tag/v1.7.1
[1.7]: https://github.com/nicglazkov/highway-radar-sabre-plus/releases/tag/v1.7
[1.6.1]: https://github.com/nicglazkov/highway-radar-sabre-plus/releases/tag/v1.6.1
[1.6]: https://github.com/nicglazkov/highway-radar-sabre-plus/releases/tag/v1.6
[1.5.1]: https://github.com/nicglazkov/highway-radar-sabre-plus/releases/tag/v1.5.1
[1.5]: https://github.com/nicglazkov/highway-radar-sabre-plus/releases/tag/v1.5
[1.4]: https://github.com/nicglazkov/highway-radar-sabre-plus/releases/tag/v1.4
[1.3]: https://github.com/nicglazkov/highway-radar-sabre-plus/releases/tag/v1.3
[1.2]: https://github.com/nicglazkov/highway-radar-sabre-plus/releases/tag/v1.2
[1.1]: https://github.com/nicglazkov/highway-radar-sabre-plus/releases/tag/v1.1
[1.0]: https://github.com/nicglazkov/highway-radar-sabre-plus/releases/tag/v1.0

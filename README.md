# reLauncher

A minimal Android launcher. Your favorite apps sit in one list within thumb reach, and every other app is one swipe away along an alphabet on the edge of the screen.

![reLauncher on four home screens](docs/screenshots/cover.png)

[Download the latest release](https://github.com/prop4n/relauncher/releases/latest) · Android 8.0 or later · GPL-3.0

## Features

**One screen.** There is no app drawer. Slide your thumb along the letters on the right edge and the list switches to the apps under it. Swipe down anywhere to search.

**Quick actions.** Swipe an app to the right to see its shortcuts and its waiting notifications. Long-press it to pin it, open its info or uninstall it.

**Notifications and music.** A quiet line under each app says when it has something new, without showing the message unless you want it to. While music plays, the app's row turns into a player, in one of four styles.

**Widgets.** Add any widget, stack several in one place and swipe between them, and resize them by hand.

**Arrange everything.** Long-press an empty spot to move the clock, widgets and apps freely, or add a space that pushes the rest down to your thumb.

**Clock and glance.** Nine clock faces, set in a row or a column, with the next calendar event and the battery under the date when they matter.

**Your look.** Colors follow the wallpaper or a theme of your choice. Icons come as they are, themed, or as line glyphs, in four shapes, or from any icon pack.

**Updates in the app.** reLauncher checks this page for new releases and offers to install them. You can turn this off.

**English and French.** The app follows the language of your phone, or one you pick for it alone.

| | | |
|:-:|:-:|:-:|
| ![Home screen](docs/screenshots/home.png) | ![Alphabet wave](docs/screenshots/wave.png) | ![Search](docs/screenshots/search.png) |
| Home | Alphabet wave | Search |
| ![Quick actions](docs/screenshots/quick-actions.png) | ![Arranging the home screen](docs/screenshots/arrange.png) | ![Clock settings](docs/screenshots/clock-settings.png) |
| Quick actions | Arranging | Settings with a live preview |

## Install

Download `reLauncher-<version>.apk` from the [releases](https://github.com/prop4n/relauncher/releases), open it and allow the install. When you open reLauncher the first time, it offers to become your home screen; you can switch back to your previous launcher at any time in the system settings.

If the install fails with "App not installed", check for an older copy of reLauncher (also in a Samsung Secure Folder or work profile), and look for an Auto Blocker or Play Protect setting that blocks apps from outside the store.

## Privacy and permissions

reLauncher has no accounts, ads or analytics. The only network request is the update check against this repository's releases, and the download of a release you chose to install.

| Permission | Why |
|---|---|
| See all installed apps | A launcher has to list them. |
| Notification access (optional) | The line under apps and the music player. Granted in the system settings. |
| Calendar (optional) | The next event under the clock, only if you turn it on. |
| Internet, install apps | Checking for and installing updates. |
| Post notifications | Telling you an update is ready. |

## Building

You need JDK 17 and the Android SDK with platform 35.

```sh
./gradlew assembleDebug lintDebug testDebugUnitTest
```

The debug build installs as "reLauncher Dev", next to the released app, so it can be tried without replacing it.

Releases are built by GitHub Actions when a tag such as `v1.2.0` is pushed: the workflow tests, signs and publishes the APK. The signing key lives in the repository secrets.

## Translations

Strings live in `app/src/main/res/values/strings.xml`. To add a language, copy it to `values-<code>/strings.xml`, translate it, and add the code to `Languages.SUPPORTED`. The list of languages offered to the system is generated from these folders.

## Credits

Clock faces use [Unbounded](https://github.com/googlefonts/unbounded), [Fraunces](https://github.com/undercasetype/Fraunces), [Bricolage Grotesque](https://github.com/ateliertriay/bricolage), [Instrument Serif](https://github.com/Instrument/instrument-serif), [Big Shoulders](https://github.com/xotypeco/big_shoulders), [Shrikhand](https://github.com/jonpinhorn/shrikhand) and [Space Grotesk](https://github.com/floriankarsten/space-grotesk); the interface uses [Inter](https://github.com/rsms/inter). All are under the SIL Open Font License, included next to each font in `app/src/main/assets/fonts`. App names and logos drawn as glyphs belong to their owners and are used only to recognize the apps.

## License

reLauncher is free software under the [GNU General Public License v3.0 or later](LICENSE).

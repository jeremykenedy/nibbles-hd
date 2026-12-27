<p align="center">
  <a href="https://github.com/jeremykenedy/nibbles-hd#gh-light-mode-only"><picture><source media="(max-width: 600px) and (prefers-reduced-motion: reduce)" srcset="art/banner-mobile-still-light.c503585ceecd.svg"><source media="(prefers-reduced-motion: reduce)" srcset="art/banner-still-light.79750835c553.svg"><source media="(max-width: 600px)" srcset="art/banner-mobile-light.6db35af9989e.svg"><img src="art/banner-light.b882a3c7e3b3.svg#gh-light-mode-only" alt="Nibbles HD: autonomous snake, offline, no tracking or analytics" width="800"></picture></a>
  <a href="https://github.com/jeremykenedy/nibbles-hd#gh-dark-mode-only"><picture><source media="(max-width: 600px) and (prefers-reduced-motion: reduce)" srcset="art/banner-mobile-still-dark.0892c8d55a67.svg"><source media="(prefers-reduced-motion: reduce)" srcset="art/banner-still-dark.a1bcb59c8043.svg"><source media="(max-width: 600px)" srcset="art/banner-mobile-dark.733ff37692cc.svg"><img src="art/banner-dark.e3a5e7e2b092.svg#gh-dark-mode-only" alt="Nibbles HD: autonomous snake, offline, no tracking or analytics" width="800"></picture></a>
</p>

<p align="center">An original, offline TV screensaver where snakes find food, grow and progress through twelve stages.</p>

<p align="center"><strong><a href="https://github.com/jeremykenedy/fire-tv-toolkit#desktop-app">Install with Fire TV Toolkit</a></strong><br>Download Toolkit for macOS, Windows or Linux, connect your TV and open <a href="https://github.com/jeremykenedy/fire-tv-toolkit/blob/main/docs/DESKTOP.md#install-all-screensavers">Screensavers</a>.</p>

<p align="center">
  <a href="https://github.com/jeremykenedy/nibbles-hd/releases"><img src="https://img.shields.io/github/downloads/jeremykenedy/nibbles-hd/total" alt="Release downloads"></a>
  <a href="https://github.com/jeremykenedy/nibbles-hd/releases/latest"><img src="https://img.shields.io/github/v/release/jeremykenedy/nibbles-hd" alt="Latest release"></a>
  <a href="https://github.com/jeremykenedy/nibbles-hd/actions/workflows/ci.yml"><img src="https://github.com/jeremykenedy/nibbles-hd/actions/workflows/ci.yml/badge.svg" alt="Build and coverage"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-Apache--2.0-blue" alt="Apache-2.0"></a>
</p>
<p align="center">
  <a href="https://github.com/jeremykenedy"><img src="https://img.shields.io/github/followers/jeremykenedy?label=Follow" alt="Follow Jeremy Kenedy"></a>
  <a href="https://github.com/jeremykenedy/nibbles-hd/stargazers"><img src="https://img.shields.io/github/stars/jeremykenedy/nibbles-hd?label=Star" alt="Star Nibbles HD"></a>
  <a href="https://github.com/sponsors/jeremykenedy"><img src="https://img.shields.io/badge/Sponsor-GitHub-pink" alt="Sponsor on GitHub"></a>
</p>

<p align="center"><a href="docs/screenshots.md"><img src="art/screenshots/campaign-advanced-emulator-code4-1080p.png" alt="Nibbles HD 1.1.0 on the native 1080p TV emulator with anchored snake turns and a textured board" width="800"></a></p>

## Contents

- [Features](#features)
- [Requirements](#requirements)
- [Install](#install)
- [Fire TV Toolkit](#fire-tv-toolkit)
- [Device verification](#device-verification)
- [Documentation](#documentation)
- [License](#license)

## Features

| Feature | What you get | Guide |
| --- | --- | --- |
| Autonomous play | Food-seeking routes, real growth, collisions and fresh rounds | [Gameplay](docs/architecture.md) |
| Native motion | Anchored turns, rounded reflective bodies and textured boards with raised frames | [Screenshots](docs/screenshots.md) |
| Sixteen settings | Gameplay, stage progression, food, growth, materials, board surfaces and randomization | [Configuration](docs/configuration.md) |
| Remote controls | D-pad settings, fullscreen preview and offline credits | [Controls](docs/configuration.md#remote-controls) |
| Offline runtime | No ads, analytics, tracking or network access | [Privacy](docs/privacy.md) |

## Requirements

Android 6.0/API 23 or later with DreamService support, a TV remote and permission to install APKs. A computer with Python 3.10+ and Android Platform Tools is needed for the standalone installer. Fire OS activation uses a compatible picker or Toolkit because its stock Settings may hide third-party dreams.

## Install

[Download the signed APK](https://github.com/jeremykenedy/nibbles-hd/releases/latest/download/nibbles-hd.apk), or use the guided installer:

```sh
git clone https://github.com/jeremykenedy/nibbles-hd.git
cd nibbles-hd
python3 install.py --serial YOUR_TV_IP:5555
```

Open **Nibbles HD** from your apps to adjust options and preview. Installation and updates preserve the current screensaver selection and system timers. Select Nibbles HD separately using a supported screensaver picker. See [installation and removal](docs/installation.md).

## Fire TV Toolkit

[Fire TV Toolkit](https://github.com/jeremykenedy/fire-tv-toolkit) 4.6.0 or later includes this saver in its catalog and offers guided installation, launcher choices, screensaver selection, supported timer controls and protection for supported settings. Set it up on your computer first:

```sh
git clone https://github.com/jeremykenedy/fire-tv-toolkit.git
cd fire-tv-toolkit
node setup.js
firetv-screensavers --install=nibbles-hd
screensaver --set=nibbles-hd
```

Run `firetv-screensavers --install=nibbles-hd` again to update. To remove it, select another saver first, then run `firetv-screensavers --uninstall=nibbles-hd --yes --force`. Removal deletes this app's local options. Toolkit and Fire TV UI open the app's native settings; they do not provide a generic editor for the sixteen settings. [Integration details](docs/integrations.md).

## Device verification

| Target | Verified behavior | Limits |
| --- | --- | --- |
| 1.0.0 historical physical Amazon AFTDEC012E, Android 11/API 30, 1920x1080 | Native settings/Preview, moving gameplay, persistence, pause/recreation and ordinary five-minute idle Dream | One model; mixed pacing measurements, no thermal or reboot claim |
| 1.1.0 Google TV emulator, Android 14/API 34, 1920x1080 | Settings, default and Weave motion, expanded schema, saved values restored, timed level progression | Physical performance and normal idle Dream were not measured for this version |
| Other Fire TV, Android TV and Google TV devices | Not tested | Volunteers needed; [report model, OS/API, resolution and results](https://github.com/jeremykenedy/nibbles-hd/issues/new?template=bug.yml) |

The renderer uses the actual native view size. Native 4K, every-device compatibility and universal 60 FPS are unverified. See [the measurements and their limits](docs/verification.md).

## Documentation

Start with the [documentation index](docs/index.md), [configuration](docs/configuration.md), [gallery](docs/screenshots.md) or [troubleshooting](docs/troubleshooting.md). Development and release checks are documented in [building](docs/building.md) and [releasing](docs/releasing.md).

Show some love by [starring this repository on GitHub](https://github.com/jeremykenedy/nibbles-hd).

## License

This project is open-sourced software licensed under the [Apache License 2.0](LICENSE). Required notices are in [NOTICE](NOTICE) and available offline in the app's Credits and licenses screen.

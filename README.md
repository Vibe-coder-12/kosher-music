# Kosher Music

An Android player for Jewish music radio, with a fixed list of live stations. Choose one and it
plays. It plays sound only: there are no pictures, no video, no links and no browser.

## Download

| | App | Download |
|---|---|---|
| <img src="icon.png" width="56" alt="Dark blue icon with a gold border and a white music note"> | **Kosher Music** (Android 7 or newer) | [KosherMusic.apk](https://github.com/Vibe-coder-12/kosher-music/releases/download/apk-latest/KosherMusic.apk) |

To install, open the download link on the phone and open the file. Android may ask to allow
installing from the browser. A newer version installs over the old one.

## Stations

| Group | What is in it |
|---|---|
| Stations | Kol Chai Music 102.5 FM, Nachum Segal Network, Kol Barama Music (Kol Play), Kol Barama 92.1 FM, Kol Chai 93 FM, Chabad.org Jewish Music, Jewish Music Stream, Radio Breslev |
| Kol Chai Music: styles | 26 channels, such as vocal, kumzitz, Yiddish and chazzanus |
| Kol Chai Music: moods and occasions | 19 channels, such as wedding dancing and seudah shlishis |
| Kol Chai Music: singers | 37 channels, most of them for one singer each |

Kol Barama 92.1 and Kol Chai 93 have talk as well as music. The names of most Kol Chai Music
channels are in Hebrew.

## What the app does

- **Keeps playing** with the screen off or while another app is open.
- **Reconnects by itself** when a station drops out.
- **Back and forward 30 seconds, and Live**, on the stations that allow it.
- **Keypad phones:** up/down or 2/8 move, 1/3 change group, OK or 5 plays, 0 pauses, 7/9 go back or
  forward 30 seconds, # returns to live, 4/6 change the volume.

It needs an internet connection, and listening uses mobile data when the phone is not on Wi-Fi.

## What is in this repository

| File or folder | What it is |
|---|---|
| `app/src/main/java/org/koshermusic/` | The app's code (Java) |
| ↳ `Stations.java` | The list of stations |
| ↳ `MusicActivity.java` | The screen and the keypad keys |
| ↳ `MusicService.java` | The player, which keeps going in the background |
| `app/src/main/res/` | The icons and the app's name |
| `icon.png` | The app's icon, for this page |
| `tools/probe_streams.py` | Checks that every station address works |
| `build.gradle`, `settings.gradle`, `gradle.properties`, `app/build.gradle`, `.github/workflows/` | How GitHub builds the APK |
| `CLAUDE.md` | Detailed technical notes for working on the code |
| `LICENSE`, `THIRD-PARTY.md`, `THIRD-PARTY-LICENCES.txt` | The licence, and those of the parts made by others |

For news and talk there is a separate app, [Kosher Radio](https://github.com/Vibe-coder-12/kosher-radio).

## Copyright

Copyright (C) 2026 Vibe-coder-12. All rights reserved. You may download the finished app and run it for personal use. You may not copy,
change, share or sell the code or the app without written permission. The full terms are in
[LICENSE](LICENSE). Libraries and fonts keep their own licences: see [THIRD-PARTY.md](THIRD-PARTY.md).

## Caution

The copyright holder has not had this program legally checked, and does not know whether any
part of it, or the radio streams and music it plays, infringes anyone's copyright or other
rights. No promise is made that it does not. Whoever downloads or uses it does so at their
own risk.

If you believe that something here infringes your rights, please open an issue on this
repository so that it can be looked at and, if needed, removed.

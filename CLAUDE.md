# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

**Kosher Music**: an Android radio player with a fixed, built-in list of Jewish music live streams. It is its own app (package `org.koshermusic`, own key). A simple app: choose a stream and it plays. No pictures, no video, no links, no browsing. Made to work on small keypad phones too (about 320×403 dp).

Native Java with AndroidX Media3 (ExoPlayer + MediaSessionService), copied from Kosher Radio and cut down (no BBC schedule, podcasts or downloads): it keeps playing with the screen off and shows the usual media notification.

## Files (app/src/main/java/org/koshermusic)

- `Stations.java` (no Android): the station list, in groups. "Stations": Kol Chai Music 102.5 FM, Nachum Segal Network (NSN, JM in the AM), Kol Barama Music (Kol Play), Kol Barama 92.1, Kol Chai 93 FM, Chabad.org Jewish Music, Jewish Music Stream, Radio Breslev. Then Kol Chai Music's themed channels (styles, moods and occasions, singers), each `live.kcm.fm/<channel>/hls.m3u8`; the channel list and names come from the JSON on kcm.fm's home page. Each station has one or more addresses, tried in turn.
- `MusicService.java`: the player in the background. A request carries only a station id, and the address is looked up in `Stations`, so nothing outside the list can be played. On an error it tries the next address; after all of them, waits 5 s and tries again, up to 4 rounds. Custom command LIVE (back to live).
- `MusicActivity.java`: the one screen: a player card (station, group, state, round Play/Pause, back/forward 30 s and Live, which work only on streams that keep a window, such as some HLS) and the list with group headings. Keys: up/down or 2/8 move, 1/3 previous/next group, OK/5 plays, 0 pause/play, 7/9 back/forward 30 s, # live, 4/6 volume, Back leaves it playing.

## Checking the stations

`tools/probe_streams.py` tries every address in `Stations.java` (follows HLS playlists to real audio). Each build runs it and attaches `stations-check.txt` to the release.

## Building

Every push (any branch) runs `.github/workflows/build-apk.yml`: station check, then `gradle assembleRelease`. From `main`, the signed APK replaces the `apk-latest` release: https://github.com/Vibe-coder-12/kosher-music/releases/download/apk-latest/KosherMusic.apk. A failed build's log goes to the `build-log` branch. The signing key must never be in git: it is the repository secret `SIGNING_KEY` ("password:base64 of the .jks"), so each APK installs over the last. Without the secret the APK gets a debug key and is not released.

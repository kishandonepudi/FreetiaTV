# Amazon Appstore listing: Freetia TV 1.0.1 (paste-ready)

Copy each block into the Amazon Developer Console field it's named after. The steps and reasons are in `AMAZON_SUBMISSION.md`. Store copy follows BRAND_KIT §8: never name channels, providers or playlist sources.

## Upload

| Item | Value |
|---|---|
| File | `D:\FreetiaTV\app\build\outputs\apk\store\release\app-store-release.apk` |
| Package / version | `com.freetia.tv`, versionCode 2, versionName 1.0.1 (`store` flavor, release-gate passed 3 Dec 2026) |
| Signed with | upload key, cert SHA-256 `AE:38:91:3E:0B:03:CF:90:BE:C3:63:36:FD:7A:37:F8:4F:40:49:74:42:DB:EE:ED:7F:64:F8:B5:3B:62:B2:F8` |
| Uses Amazon DRM | No |
| Export compliance | Yes, compliant (only Android's built-in AES/TLS) |
| Devices | Fire TV, Fire OS 7 and later (Fire TV Stick Lite, Stick 4K / 4K Max, Cube, Fire TV Edition TVs). Fire tablets: optional. Deselect any Vega OS devices. Fire OS 6 is excluded by minSdk 26. |
| Language | English |

## General information

| Field | Value |
|---|---|
| App title | `Freetia TV` |
| App SKU | `freetia-tv-store` |
| Category | Video / Media players (closest offered) |
| Customer support email | `gvlandcompany@gmail.com` |
| Website | `https://kishandonepudi.github.io/FreetiaTV/content-notice.html` |
| Privacy policy URL | `https://kishandonepudi.github.io/FreetiaTV/privacy.html` |

## Availability and pricing

Free. All countries where you can answer legal notices. Release as soon as approved.

## Short description

Fire TV shows the first 200 characters. This text is 186.

```
Freetia TV is a free, ad-free player for the M3U and M3U8 playlists you already have. Add your playlist link and watch with your Fire TV remote. Freetia TV does not include any channels.
```

## Long description

Same as fastlane `full_description.txt` (about 2,500 of 4,000 characters):

```
Freetia TV is a free, ad-free player for M3U and M3U8 playlists that you already have. Add your playlist link and watch with your remote, just like a regular TV. It also works with touch on phones and tablets.

Freetia TV does not include any channels. You add your own playlists.

Your playlists
• Add several playlists, put them in order and choose which one opens first
• Pick what happens at startup, and keep playlists up to date automatically
• Choose your region so the list shows what matters to you
• Favourites, your own groups and recently watched channels
• Search by name, or speak your search with voice search
• A health check marks streams that no longer work

Watching
• Full-screen player: Up/Down changes channel, number keys jump straight to a channel, Back returns
• Picks up where you left off with your last channel
• Choose the audio track and turn captions on, with your own caption style
• See the stream's resolution and get a notice when quality changes
• Buffer presets for slow or fast connections
• Sleep timer
• Keep listening in the background, and picture-in-picture on phones
• HLS, DASH and MPEG-TS streams

Programme guide
• Full guide grid when your playlist or guide link includes programme information
• Search the guide
• Reminders for programmes you choose
• Catch-up for channels that support it

Family controls
• Child Safe Mode, protected by a PIN
• A recovery code and a security question in case you forget the PIN
• Lock single channels or whole categories
• Profiles, including a child profile

Easy with a remote
• Every screen shows which buttons to press
• Start Freetia TV automatically when your TV turns on (optional, off until you turn it on)
• Large text options, a high contrast theme and screen reader support
• Settings for playback, display, startup, sleep, reminders, playlists and cache

Backup and move
• Export your settings and playlists to a file
• Protect the file with a passphrase to include playlist links
• Move to another device with a file, a QR code or a typed code
• Diagnostics screen to share with support when you choose

Private
• No account
• No ads
• No analytics or tracking
• Playlist links stay on your device, are stored encrypted and are never backed up to the cloud

Content notice
Freetia TV is a media player only. It does not provide, host or sell any content. You are responsible for making sure you have the right to watch the content in the playlists you add.
```

## Product feature bullets (5)

```
Plays the M3U and M3U8 playlists you already have. No channels included
Full programme guide with search and reminders
Child Safe Mode with PIN, channel locks and profiles
Made for the Fire TV remote: every screen shows which buttons to press
No account, no ads, no tracking. Playlist links stay encrypted on your device
```

## Keywords

```
m3u, m3u8, iptv player, playlist player, live tv player, hls player, fire tv player, remote control
```

## Images and multimedia

All files are in `store/assets/`, 24-bit RGB with no alpha (checked 3 Dec 2026).

| Field | File |
|---|---|
| Small icon 114×114 | `icon-114.png` |
| Large icon 512×512 | `icon-512.png` |
| Fire TV app icon 1280×720 | `tv-banner-1280x720.png` |
| Fire TV background 1920×1080 | `firetv-background-1920x1080.png` |
| Fire TV screenshots 1920×1080 (upload all 9, in this order) | `screenshots/01-empty-state.png` … `screenshots/09-player-menu.png` |
| Tablet screenshots, if asked | the same 9 files |
| Promotional image 1024×500 (optional) | `feature-graphic-1024x500.png` |

The screenshots show only the made-up "Demo TV" playlist and Creative Commons films (Big Buck Bunny), with no real broadcasters or logos.

## Content rating answers

| Question | Answer |
|---|---|
| Violence, sex, nudity, profanity, drugs, alcohol, tobacco, gambling, mature themes in content the app provides | None. The app bundles no content |
| Access to unrestricted web or user-provided content | **Yes**. Users can play any stream URL they add |
| Collects personal information | No |
| Advertising | No |
| Location-based services | No |
| In-app purchases | No |
| Account creation | No |
| Directed at children under 13 | No |

Free-text note for parental controls, if there is a field:

```
Freetia TV has PIN-protected parental controls: Child Safe Mode hides adult channels, and single channels or whole categories can be locked behind the PIN. A recovery code and a security question let the parent reset a forgotten PIN.
```

## Testing instructions for Amazon reviewers

```
Freetia TV is a player for M3U/M3U8 playlists that the user supplies. It ships with no channels and needs no account or login.

To test:
1. Launch the app and press OK on "Add playlist".
2. Type this public test playlist link with the on-screen keyboard: https://kishandonepudi.github.io/FreetiaTV/test-playlist.m3u
3. Choose "Add", then pick a channel. The test streams are Creative Commons films and an Apple HLS sample.
4. Press OK to play, Up/Down to change channel, Back to return. Everything works with the Fire TV remote alone.

Programme guide: open the TV guide with the yellow colour button. The test playlist has no guide data, so the grid may be empty.
Parental controls: open Settings > Safety > Child Safe Mode and turn it on. The app asks you to set a PIN (4 to 6 digits), then shows a recovery code and a security question. Channel and category locks are on the same page.
Background audio: in Settings > Playlists > (playlist) > Edit settings, turn on "Allow background play". Playing a channel and pressing Home then keeps the sound going with a media notification.
```

## Permissions, if Amazon asks

- Foreground service (media playback): background audio with a notification, only when the user turns on "Allow background play".
- Exact alarm: user-set programme reminders on time (optional; reminders still work without it).
- Full-screen intent: a reminder can wake the screen (optional).
- Notifications: reminders and background play controls.
- Boot completed: optional auto-start on TV, off by default.

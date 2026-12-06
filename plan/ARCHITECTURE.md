# Freetia TV architecture map

Read on demand; CLAUDE.md links here. Source root: `app/src/main/kotlin/com/freetia/tv/`. Layering rules are in `standards/ENGINEERING_STANDARDS.md` §1.

## Layers
| Package | Holds |
|---|---|
| `data/model` | Room entities (`Entities.kt`) |
| `data/database` | `FreetiaDatabase` + DAOs (Flow for UI reads) |
| `data/parser` | Streaming `M3uParser`, StAX `XmltvParser` (hostile input: bounded, S7) |
| `data/sync` | `PlaylistSyncer`: fetch → parse → batched insert (≤ 500 rows) |
| `data/epg` | Guide refresh, reminders scheduling |
| `data/repository` | Data access for UI |
| `data/preferences`, `data/settings` | DataStore keys (`PreferencesKeys.kt`) and settings models |
| `data/secure` | Encrypted storage for playlist URLs and credentials |
| `data/backup` | Export/import, QR/typed-code transfer (`BackupCodec`) |
| `core/security` | `EncryptionManager`: PIN/recovery hashing, URL encryption |
| `core/safety` | Child Safe Mode, channel/category locks, profiles enforcement |
| `core/cache` | `CacheManager`: logo LRU (50 MB), clear-on-exit policy |
| `core/util` | `DeviceDetector` (TV vs phone at runtime), `MemoryGuard` (M1) |
| `core/input` | `RemoteKeyHandler`: D-pad / remote key mapping |
| `core/timer` | `SleepTimerManager` |
| `core/system` | System integration helpers |
| `ui` | `MainActivity`, `BrandSplash`, `ChannelListScreen`, `AddPlaylistScreen` |
| `ui/nav` | Routes and back stack (depth ≤ 2, B6) |
| `ui/player` | `PlayerScreen`, `PlayerControls`, `PlayerMenu`, `PlayerBanner`, `ChannelOverlay` |
| `ui/epg`, `ui/library`, `ui/settings`, `ui/safety`, `ui/diagnostics`, `ui/system`, `ui/components` | Feature screens and shared components |
| `ui/theme` | Brand tokens: `Theme.kt`, `Type.kt` (the only place raw colours/sizes live) |
| `playback` | `PlaybackService` (Media3 MediaSessionService, background audio) |
| `receiver` | `BootReceiver` (opt-in auto-start), `ReminderReceiver` |
| `work` | WorkManager: playlist refresh, EPG, auto-start, reminders |
| `FreetiaApp.kt` | Lazy singletons: database, cache, encryption, scopes |

## Build
- minSdk 26, targetSdk 34, Kotlin + Compose (Material 3 and TV), Media3, Room, Moshi, OkHttp, WorkManager, DataStore, Security Crypto.
- Flavors: `foss` (seeds the default playlist; sideload/GitHub only) and `store` (no playlist; Play/Amazon). One APK per flavor for every device type.
- Local builds: `gradlew.bat` (JDK and SDK installed). Keep the repo at an ASCII-only path.
- CI: `.github/workflows/ci.yml` (gate script, lint, debug APK); `release.yml` on `v*` tags; `pages.yml` publishes `docs/` (privacy policy).

## Performance targets (Fire TV Stick Lite floor)
Cold start < 2 s, channel change < 2 s, 10,000+ channels virtualised, EPG 7 days × 5,000 channels incremental, heap < 120 MB after 30 min. Detail: ENGINEERING_STANDARDS §3–4.

## Where to look first
| Task | Start at |
|---|---|
| A screen's look or focus | its file in `ui/…` + `ui/theme` |
| A remote key does the wrong thing | `core/input/RemoteKeyHandler.kt`, then the screen's `onKeyEvent` |
| Playlist won't load / wrong channels | `data/sync/PlaylistSyncer.kt` → `data/parser/M3uParser.kt` |
| Guide empty or wrong | `data/epg/` → `data/parser/XmltvParser.kt` |
| PIN / lock bypass | `core/safety/`, `core/security/`, `ui/safety/` |
| Memory on low-RAM TVs | `core/util/MemoryGuard.kt`, `ui/player/` |
| Store/release | `RELEASING.md`, `store/PLAY_SUBMISSION.md`, `store/AMAZON_SUBMISSION.md` |

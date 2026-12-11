# Freetia TV — Project Briefing for Agents

**Last updated:** 2026-12-11  
**Current version:** v1.0.4 (build 5)  
**Status:** Ready for feature work

## What is Freetia TV?

A free, open-source, ad-free IPTV player for Android TV, Fire TV, and phones. Users add M3U/M3U8 playlists, watch live TV and VOD, set reminders, manage favorites, and use full D-pad navigation. No analytics, no tracking, no ads.

**Package name:** `com.freetia.tv` (store flavor for Play/Amazon; `com.freetia.tv.foss` for open source)

## Core features (v1.0 scope)

✅ M3U/M3U8 parsing and streaming  
✅ EPG (Electronic Program Guide)  
✅ Reminders and notifications  
✅ Child safety (parental controls)  
✅ Full D-pad navigation (TV remote)  
✅ Favorites and playback history  
✅ Update checker (Play in-app updates)  
✅ Settings and preferences  
✅ Multi-device layout (phone, tablet, TV)  

**Decision:** Every spec feature ships in v1.0. No features are deferred.

## Tech stack

| Layer | Technology |
|---|---|
| **UI** | Kotlin Compose + Material Design 3 |
| **Database** | Room ORM (SQLite) |
| **Network** | Ktor HTTP client, OkHttp, kotlinx.serialization |
| **Media** | Media3/ExoPlayer |
| **Build** | Gradle, Kotlin DSL (build.gradle.kts) |
| **Testing** | JUnit 4, Mockito, kotest |
| **Deployment** | Google Play (store), Amazon Appstore, GitHub (foss) |

**Minimum SDK:** API 21 (Android 5.0)  
**Target SDK:** API 35 (Android 15)  
**Memory budget (1 GB TVs):** M1–M9 in ENGINEERING_STANDARDS.md

## Branding

**Primary brand colors** (from BRAND_KIT.md):
- Primary Blue: `#0066CC`
- Accent Orange: `#FF6600`
- Text Dark: `#1A1A1A`
- Text Light: `#FFFFFF`
- Background: `#0D0D0D`

**Logo and assets**: `app/src/main/res/drawable/ic_brand_mark.xml` and launcher/banner icons  
**Copy voice**: Clear, friendly, helpful. No jargon. Freetia brand only (never mention provider names).

## Development environment

**Android Studio** (latest stable, with Kotlin plugin)  
**Gradle:** Use `gradlew.bat` on Windows, `./gradlew` on Mac/Linux  
**Emulator:** `Television_4K` AVD in `D:\Android\avd` (Windows), or Pixel 7 Pro for phone/tablet  
**Device testing:** Any Android 5.0+ device or emulator with USB debugging  
**Git:** Main branch is production; feature branches are `feature/<ID>-<slug>`  

**Build:**
```bash
./gradlew.bat build              # Build all flavors
./gradlew.bat assembleStore      # Store flavor only
./gradlew.bat assembleFoss       # FOSS flavor only
./gradlew.bat connectedAndroidTest  # Run tests on device/emulator
```

## Repository structure

```
FreetiaTV/
├── app/src/main/
│   ├── kotlin/com/freetia/tv/
│   │   ├── core/              # Core services, networking, database
│   │   ├── data/              # Data models, Room DAOs, repositories
│   │   ├── domain/            # Business logic, use cases
│   │   ├── ui/                # Compose screens, theme, components
│   │   ├── receiver/          # Broadcast receivers (alarms, intents)
│   │   ├── service/           # Services (playback, reminders)
│   │   └── App.kt, MainActivity.kt
│   ├── res/                   # Drawables, layouts, strings, colors
│   └── AndroidManifest.xml
├── app/src/test/              # Unit tests (no network, no emulator)
├── app/src/androidTest/       # Instrumented tests (run on emulator)
├── app/build.gradle.kts       # App build config
├── build.gradle.kts           # Root project config
├── plan/ARCHITECTURE.md       # Where things live, how flows work
├── plan/V1_BUILD_PLAN.md      # Feature API notes
├── standards/                 # Rules for brand, code, security
├── store/PLAY_SUBMISSION.md   # Google Play release steps
├── store/AMAZON_SUBMISSION.md # Amazon Appstore steps
├── scripts/                   # Quality gate, smoke tests, cleanup
├── .claude/                   # Claude Code config (this folder)
└── claude-history/            # Session logs from other machines (for reference)
```

## Code style and patterns

**Kotlin style:**
- Coroutines for async work: `suspend` on `Dispatchers.IO`, `Flow` for reactive streams
- No `GlobalScope`, `runBlocking`, or `!!` (non-null assertions)
- Comments explain WHY, never what (names and code say what)
- Tight error handling: nullability is explicit in types

**Compose patterns:**
- State is hoisted to the nearest common parent
- Lazy lists (`LazyColumn`, `LazyRow`) have stable `key`s
- Heavy stateful components use `remember` + `DisposableEffect`
- Players and bitmaps are disposed properly
- Brand focus state on every focusable element, D-pad reachable
- Hint bar on every screen

**Database:**
- Room DAOs with suspend functions
- Batch inserts for large datasets (≤ 500 items per batch)
- Transactions for multi-step writes
- Never load whole M3U or XMLTV files; stream them

**Networking:**
- No URLs, tokens, or PINs logged
- Timeouts configured per endpoint
- Retry logic with exponential backoff for transient failures
- Never hard-code API endpoints

**UI:**
- Colours from theme, never hard-coded hex
- Text sizes from theme
- Never add analytics, ads, or tracking SDKs
- Never add a default playlist URL to `store` flavor

## Recent work and status

**Last release:** v1.0.4-b5 (2 days ago)  
**Current branch:** `main` (production-ready)  
**Upcoming:** Next feature or bug fix

**Known issues/limitations:**
- See `PROJECT_STATUS.md` for the current backlog and blockers
- See `standards/SUPPORT_PLAYBOOK.md` for common tester issues

**Reminders:**
- EPG fetch must be interruptible; keep network timeouts short
- TV app must respond to D-pad within 100 ms; profile Compose rendering
- Never store raw M3U files; parse and cache structured data
- Reminders use `AlarmManager` + `WorkManager` (not just WorkManager)

## Release process (you don't do this, but know it)

1. Tech lead writes `plan/releases/v<name>-b<code>.md` with scope, risk, test plan
2. Tech lead bumps version in `app/build.gradle.kts` (`versionName`, `versionCode`)
3. Team runs `/release-gate` to check brand, code, perf, D-pad
4. If all checks pass, `/tester-release` creates signed APK
5. Owner confirms upload to Play Closed testing - Alpha via fastlane
6. After 48 h with no crashes, promote to Closed testing - Beta
7. After 48 h more, promote to Production
8. Fire TV and open-source releases follow in parallel

**Release policy rules** (see AGENT_TEAM.md §7):
- R1: Version scheme is `v<major>.<minor>.<patch>-b<buildNumber>`
- R2: Every version has a plan file (`plan/releases/v<name>-b<code>.md`)
- R3: One git branch per release (`release/v<name>-b<code>`)
- R4: Every screen (except full-screen video) shows version stamp in bottom-right
- R5: Store flavor checks Play in-app updates and shows "Update available"
- R6: Devices auto-update when Play serves a new build
- R7: 48 h soak time before promotion; watch Android vitals
- R8: Disk cleanup before every release (`scripts/cleanup.ps1`)

## Common blocker patterns

If you hit these, ask the tech lead:

| Blocker | Reason |
|---|---|
| "Can't find `build.gradle.kts`" | Using wrong path; repo must be at `d:\FreetiaTV` or checked out locally |
| "Git push denied" | Pushing to `main`, `uat`, `qa`, or `release*` (not allowed); only push to `feature/*` after owner confirms |
| "Edit-guard rejects my file" | Probably `!!`, `GlobalScope`, raw colour, URL logging, or hard-coded secret. Fix and re-commit. |
| "Quality gate fails" | Run the full output with `scripts/quality-gate.ps1 -Fast` and read the error. Usually lint, build, or test failure. |
| "Emulator won't start" | Check `D:\Android\avd\Television_4K.avd` exists; if not, create `Television_4K` AVD in Android Studio. |

## Who to ask

**Tech lead** (this session's main agent):
- Route questions: which lane should this task go in?
- Split work: which parts can run in parallel worktrees?
- Approve: is this branch ready to push?
- Review: sign off before releasing

**android-engineer agents** (called by tech lead for L2 work):
- Implement features and fixes
- Run fast gate
- Write tests

**Other agents** (called at release time):
- Brand/UX review, security review, perf review, D-pad smoke tests

**Owner** (outside Claude Code):
- Final approval for pushes, tags, releases, Play uploads, public replies

---

**When this briefing is out of date**, check:
- `../CLAUDE.md` for rule changes
- `../PROJECT_STATUS.md` for status updates
- `standards/AGENT_TEAM.md` for team/release policy changes
- `plan/ARCHITECTURE.md` for architecture updates

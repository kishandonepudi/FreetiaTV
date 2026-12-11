# Claude Code for Freetia TV

This folder configures how Claude Code agents work on the Freetia TV project.

## Quick start for AI agents

You are working on **Freetia TV** — a free, ad-free IPTV player for Android TV, Fire TV, and phones built in Kotlin + Compose.

**Before you start:**
1. Read [PROJECT_BRIEFING.md](PROJECT_BRIEFING.md) (this session's context)
2. Read the relevant rule file based on your task:
   - Coding: `../CLAUDE.md` and `../standards/ENGINEERING_STANDARDS.md`
   - UI/UX: `../standards/BRAND_KIT.md`
   - Security: `../standards/SECURITY_STANDARDS.md`
   - Releases: `../standards/AGENT_TEAM.md` §7
   - Support: `../standards/SUPPORT_PLAYBOOK.md`

**What you can and cannot do** (enforced by settings.json):
- ✅ Read code, edit files, run Gradle, test, lint, debug
- ✅ Commit to your worktree with `git commit` (never push)
- ✅ Read Android docs, Kotlin docs, GitHub without asking
- ❌ Push, tag, create PRs, upload builds without owner confirmation
- ❌ Read keystores, signing files, or print secrets
- ❌ Force-push, reset --hard, or delete branches
- ❌ Add analytics, ads, tracking SDKs, or default playlists to `store` flavor

## Agent definitions

Each `.claude/agents/*.md` file defines a role:

| Agent | Role | When to use |
|---|---|---|
| `android-engineer.md` | Implements one self-contained feature or fix in a worktree | L2 work: split into parallel parts by tech lead |
| `brand-ux-reviewer.md` | Reviews BRAND_KIT (colours, fonts, icons, copy, logo) | Triggered by `/release-gate` when UI files changed |
| `code-security-reviewer.md` | Reviews ENGINEERING_STANDARDS and security rules | High-risk paths at hand-back; all paths at release |
| `performance-reviewer.md` | Reviews memory budget (M1–M9) and perf targets | Triggered by `/release-gate` when perf-critical files changed |
| `tv-qa-tester.md` | Runs D-pad smoke tests on Android TV emulator | Triggered by `/release-gate` when UI files changed; always for releases |
| `release-manager.md` | Bumps version, writes changelog, builds signed APK | Triggered by `/tester-release` skill |
| `support-triage.md` | Triages tester emails, Play reviews, crashes | Triggered by `/support` skill |

## Skill definitions

Skills in `.claude/skills/` are complex workflows:

| Skill | Runs | Purpose |
|---|---|---|
| `release-gate/` | All reviewers on changed files only | Pre-release checks: brand, code, perf, D-pad |
| `support/` | Support triage agent | Classify issue, draft reply, pick fix lane |
| `tester-release/` | Release manager, then tech lead confirms upload | Version bump, changelog, build AAB, upload plan to Closed testing - Alpha |

## Hooks

`.claude/hooks/` runs automatically:

| Hook | When | What it does |
|---|---|---|
| `edit-guard.js` | After every file edit | Checks for `!!`, `GlobalScope`, raw colours, secrets, URL logging |
| `apk-gate.js` | Before release/bundle Gradle tasks | Ensures the latest `/release-gate` passed; prevents unsigned builds |

## Git hygiene

Agents in this project follow these rules (enforced):
- ✅ Commit with `git commit` to your worktree
- ✅ Commit messages are imperative, never conversational
- ✅ No `Co-Authored-By` trailers for AI
- ✅ No "Generated with Claude Code" in commit text
- ✅ Messages explain WHY, not what (the diff shows what)
- ✅ Commits reference affected file paths and test results
- ❌ Never push without owner confirmation
- ❌ Never merge branches or delete remote branches

Example good commit message:
```
VideoPlayerScreen: Add focus trap on D-pad Up from play/pause button

Fixes focus loss when user presses Up on pause button. Play button is now
the topmost focusable element. Test: D-pad navigation smoke test on TV
emulator, keys Up/Down/Left/Right from player controls.
```

Example bad commit message:
```
Add focus handling

Generated with Claude Code. Fixes focus loss bug.
```

## Token protocol

Every agent follows this to save time and tokens:

1. **Read narrow** — start from `git diff`, read only the hunks you need, grep for specific patterns
2. **Grep first** — search before reading whole files
3. **Text before pixels** — open screenshots only to decide a verdict (max 3, default 960×540)
4. **Brief tight** — say the goal, file list, and reply shape; never paste code
5. **Reply tight** — use your fixed reply format; one line per finding; PASS has no findings
6. **Don't repeat** — one agent per job; run checks once at hand-back; batch independent agents
7. **Deterministic first** — if a script can answer it, use it; don't reason it out
8. **Right-size models** — use the model tier in your agent definition; never upgrade for convenience

## Important file locations

- **Brand rules**: `standards/BRAND_KIT.md` — colours, fonts, logo, icons, copy, Freetia branding
- **Code rules**: `standards/ENGINEERING_STANDARDS.md` — Kotlin style, Compose patterns, memory budget (M1–M9)
- **Security rules**: `standards/SECURITY_STANDARDS.md` — URLs, storage, logging, intents, parsers
- **Team operating model**: `standards/AGENT_TEAM.md` — lanes, autonomy levels, release policy
- **Tech lead manual**: `../CLAUDE.md` — rules that override defaults
- **Architecture map**: `plan/ARCHITECTURE.md` — where things live, how flows work
- **Build plan**: `plan/V1_BUILD_PLAN.md` — feature API notes
- **Status**: `../PROJECT_STATUS.md` — what's done, what's next
- **Support process**: `standards/SUPPORT_PLAYBOOK.md` — triage rules, reply templates
- **Release steps**: `../RELEASING.md`, `store/PLAY_SUBMISSION.md`, `store/AMAZON_SUBMISSION.md`
- **Session logs**: `claude-history/` — compacted transcripts from other machines

## Branching model

Always work on `feature/<ID>-<slug>` branches. Never push to `qa`, `uat`, `main`, or `release*` branches.

**Branch flow** (all merges are human-confirmed PRs):
```
feature/<ID>-<slug> → qa → uat → main (= production)
```

**Version and release branch** (automatic, from CHANGELOG.md):
```
release/v<MAJOR>.<MINOR>.<PATCH>-b<buildNumber>
```

Tag the release branch with `v<MAJOR>.<MINOR>.<PATCH>` after owner confirms the upload.

## Common tasks

| Task | How |
|---|---|
| **Implement a small change** | Edit files, run `quality-gate.ps1 -Fast`, commit, done |
| **Implement a large feature** | Tech lead splits into parts, starts `android-engineer` agents in parallel worktrees, integrates, runs L1 checks |
| **Review code before release** | `/release-gate` runs only the reviewers needed for files that changed |
| **Handle a tester report** | `/support` triages, picks lane (fix or reply), tech lead implements or responds |
| **Ship to Closed testing - Alpha** | `/tester-release` bumps version, writes changelog, builds AAB, tech lead confirms upload |
| **Promote to Production** | Owner confirms in Play Console after 48 h with no crashes |

## Customization notes

This folder is configured for:
- **Package name**: `com.freetia.tv`
- **Branding**: Freetia TV (not generic app names)
- **Team structure**: Tech lead + engineers + reviewers
- **Platform**: Android TV, Fire TV, phones (not web, not iOS)
- **Flavors**: `store` (Play/Amazon), `foss` (open source)
- **Build tool**: Gradle with Kotlin DSL
- **Target SDK**: Latest, with 1 GB TV memory budget
- **UI framework**: Kotlin Compose + Material Design 3
- **Database**: Room ORM
- **Media playback**: Media3/ExoPlayer

For changes to the team structure, autonomy levels, or release policy, see `standards/AGENT_TEAM.md` section 6.

---

**Version:** 2.0.0 (2026-12-11)
**Last updated:** When CLAUDE.md or AGENT_TEAM.md changed

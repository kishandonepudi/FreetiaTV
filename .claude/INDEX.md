# .claude/ Folder Index — Freetia TV AI Configuration

**Last updated:** 2026-12-11  
**Purpose:** This folder contains everything AI agents need to work effectively on Freetia TV.

## 📖 Read first (in order)

1. **[README.md](README.md)** ← Start here if you're new
   - What Claude Code is
   - How agent roles work
   - Branching and release model
   - Autonomy levels (what needs owner confirmation)
   - File locations and conventions

2. **[PROJECT_BRIEFING.md](PROJECT_BRIEFING.md)** ← Session context
   - What Freetia TV is and why
   - Tech stack and architecture
   - Current version and status
   - Code style patterns
   - Common blockers

3. **[QUICK_REFERENCE.md](QUICK_REFERENCE.md)** ← Bookmark this
   - 60-second rules (never forget these)
   - Common paths and files
   - Commands you'll use
   - Decision tree (which lane?)
   - Troubleshooting

## 📋 Reference (read when needed)

- **[MEMORY_GUIDE.md](MEMORY_GUIDE.md)** — How to track project state across sessions
- **[BRIEF_TEMPLATE.md](BRIEF_TEMPLATE.md)** — Template for handing off tasks to agents
- **[PROJECT_BRIEFING.md](PROJECT_BRIEFING.md)** — Freetia TV project overview

## ⚙️ Configuration files

**Agents** (`.claude/agents/`):
- `android-engineer.md` — Implements features/fixes in worktrees
- `brand-ux-reviewer.md` — Brand and UI review
- `code-security-reviewer.md` — Security and code quality
- `performance-reviewer.md` — Memory budget and perf targets
- `tv-qa-tester.md` — D-pad smoke testing on Android TV
- `release-manager.md` — Version bumps and signed builds
- `support-triage.md` — Triage user reports

**Skills** (`.claude/skills/`):
- `release-gate/` — Pre-release checks (brand, code, perf, D-pad)
- `support/` — Support triage workflow
- `tester-release/` — Full release workflow (version, build, upload plan)

**Hooks** (`.claude/hooks/`):
- `edit-guard.js` — Checks every edit for brand, security, style violations
- `apk-gate.js` — Prevents unsigned builds without passing release gate

**Settings** (`.claude/settings.json`):
- `permissions` — What agents can and cannot do
- `hooks` — Automated checks (edit-guard, apk-gate)
- Configured for Freetia TV: Kotlin, Gradle, Android, testing

## 🗺️ Beyond this folder

| Folder | Contains | Read when |
|---|---|---|
| `standards/` | Rules for code, brand, security, support | Specific task needs it |
| `plan/` | Architecture map, feature notes, release plans | Understanding how the app works |
| `app/src/` | Kotlin/Compose source code | Implementing features |
| `scripts/` | Quality gate, smoke tests, cleanup scripts | Running automated checks |
| `store/` | Google Play and Amazon submission steps | Preparing a release |

**Start with:** `../CLAUDE.md` (rules), `../standards/AGENT_TEAM.md` (operating model)

## 🎯 Typical agent workflow

1. **Tech lead briefs the agent** (using BRIEF_TEMPLATE.md)
2. **Agent reads:**
   - PROJECT_BRIEFING.md (this session's context)
   - QUICK_REFERENCE.md (the rules)
   - Relevant standard files (ENGINEERING_STANDARDS, BRAND_KIT, SECURITY_STANDARDS)
3. **Agent implements** in a worktree (for L2) or main session (for L1)
4. **Agent runs** `quality-gate.ps1 -Fast` and fixes failures
5. **Agent commits** with an imperative message (never pushes)
6. **Agent replies** with file list, tests, gate result, risks

## 🔐 Security and secret management

**Never:**
- Read or print keystore files (`*.jks`, `*.keystore`, `*.p12`)
- Read `keystore.properties` or `google-services.json`
- Print environment variables or secrets
- Add analytics, ads, or tracking SDKs
- Add a default playlist URL to `store` flavor
- Log URLs, tokens, PINs, or sensitive data

**All enforced by:** `settings.json` `deny` rules and `edit-guard.js` hook.

## 🚀 Quick commands (copy-paste)

```bash
# Run the fast gate (most common)
powershell -ExecutionPolicy Bypass -File scripts/quality-gate.ps1 -Fast

# Run TV smoke tests (after UI changes)
powershell -ExecutionPolicy Bypass -File scripts/tv-smoke.ps1 -Keys "Up Down Left Right"

# See which reviewers your changes need
node scripts/change-scope.js

# Commit your work (never push without asking)
git add <file>
git commit -m "STORY-123: What you changed

Why you changed it. Test results: fast gate PASS, smoke PASS on UI changes.
"

# Check your branch status
git status
git diff HEAD -- <file>
```

## 📊 Agent model tiers

| Tier | Model | Used for |
|---|---|---|
| Tier 1, fast | Haiku 5.5 | Support triage (simple classification) |
| Tier 2, standard | Sonnet 5.5 | Most agent work (features, fixes, reviews) |
| Tier 2+, strong | Opus 5.5 | Security-critical reviews only |

The "tech lead" (main session) uses whatever model is configured for the user.

## 🏗️ Project structure quick view

```
Freetia TV (d:\FreetiaTV)
├── .claude/                     ← You are here
│   ├── README.md                   Start here
│   ├── PROJECT_BRIEFING.md         Session context
│   ├── QUICK_REFERENCE.md          Bookmark this
│   ├── MEMORY_GUIDE.md             Track state across sessions
│   ├── BRIEF_TEMPLATE.md           Hand off tasks to agents
│   ├── INDEX.md                    This file
│   ├── agents/                     Agent role definitions
│   ├── skills/                     Complex workflows
│   ├── hooks/                      Automated checks
│   ├── checkpoints/                Release gate results
│   └── settings.json               Permissions, hooks
├── app/src/main/                ← Source code
│   ├── kotlin/com/freetia/tv/   Kotlin+Compose
│   └── res/                     Drawables, strings, colors
├── standards/                   ← Rules (read by section)
│   ├── BRAND_KIT.md
│   ├── ENGINEERING_STANDARDS.md
│   ├── SECURITY_STANDARDS.md
│   └── SUPPORT_PLAYBOOK.md
├── plan/                        ← Architecture and features
│   ├── ARCHITECTURE.md
│   ├── V1_BUILD_PLAN.md
│   └── releases/
├── scripts/                     ← Automated checks
│   ├── quality-gate.ps1
│   ├── tv-smoke.ps1
│   └── change-scope.js
├── CLAUDE.md                    ← Tech lead manual (read this!)
└── PROJECT_STATUS.md            ← Current status
```

## 📝 Version history

| Version | Date | Changes |
|---|---|---|
| 2.0.0 | 2026-12-11 | Added README, PROJECT_BRIEFING, QUICK_REFERENCE, MEMORY_GUIDE, BRIEF_TEMPLATE, INDEX |
| 1.0.0 | 2026-12-06 | Initial agents, hooks, settings, skills |

## ❓ FAQ

**Q: I'm an AI agent. Where do I start?**  
A: Read PROJECT_BRIEFING.md, then QUICK_REFERENCE.md, then the specific standard your task needs.

**Q: I'm the tech lead. How do I brief an agent?**  
A: Use BRIEF_TEMPLATE.md. Give goal + files + base + reply shape. No pasted code.

**Q: I'm the owner. Can I change the team structure?**  
A: Yes, but update `standards/AGENT_TEAM.md` and bump its version. Changes to autonomy levels need explicit confirmation in the conversation.

**Q: What if an agent breaks something?**  
A: Agents work in worktrees (L2) or local commits (L1). Use `git reset HEAD~1` to undo the commit. Hooks prevent unsigned builds and broken gates.

**Q: How do I add a new standard or rule?**  
A: Add it to the relevant file in `standards/`, bump the version, explain the reason in a commit, and add a note to QUICK_REFERENCE.md if it's something agents need immediately.

**Q: I found a bug pattern that future agents should know. How do I save it?**  
A: Use MEMORY_GUIDE.md. Create a memory file with the pattern, the reason, and when to check for it. Update `../memory/MEMORY.md` index.

## 🔗 External references

- **Android docs:** https://developer.android.com
- **Kotlin docs:** https://kotlinlang.org/docs
- **Jetpack Compose:** https://developer.android.com/jetpack/compose
- **Google Play Console:** https://play.google.com/console
- **Amazon Appstore:** https://developer.amazon.com/apps-and-games

## 📞 Who to ask

| Question | Ask |
|---|---|
| "How do I build Freetia TV?" | README.md § Build section |
| "What's the brand colour?" | QUICK_REFERENCE.md or standards/BRAND_KIT.md |
| "Am I allowed to push this?" | README.md § Git hygiene or settings.json permissions |
| "Should this be a worktree?" | QUICK_REFERENCE.md § Decision tree |
| "How do I test on TV?" | QUICK_REFERENCE.md or scripts/tv-smoke.ps1 help |
| "What does edit-guard reject?" | QUICK_REFERENCE.md § Edit-guard rejects or .claude/hooks/edit-guard.js |
| "Is this a security issue?" | standards/SECURITY_STANDARDS.md |
| "Should we ship this feature?" | standards/AGENT_TEAM.md § Release policy |

---

**Start reading:** [README.md](README.md)  
**Next:** [PROJECT_BRIEFING.md](PROJECT_BRIEFING.md)  
**Keep handy:** [QUICK_REFERENCE.md](QUICK_REFERENCE.md)

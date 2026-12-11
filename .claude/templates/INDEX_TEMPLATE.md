# {{PROJECT_NAME}} — Master Index (.claude Configuration)

**Everything you need to know about this folder and what goes where.**

---

## 📖 Reading Order

**New to {{PROJECT_NAME}}?** Read in this order:

1. **[README_TEMPLATE.md](README_TEMPLATE.md)** — What is Claude Code? How does it work on {{PROJECT_NAME}}?
2. **[PROJECT_BRIEFING_TEMPLATE.md](PROJECT_BRIEFING_TEMPLATE.md)** — What is {{PROJECT_NAME}}? Tech stack, branding, development setup.
3. **[QUICK_REFERENCE_TEMPLATE.md](QUICK_REFERENCE_TEMPLATE.md)** — Bookmark this. 60-second rules, commands, troubleshooting.
4. **[BRIEF_TEMPLATE_TEMPLATE.md](BRIEF_TEMPLATE_TEMPLATE.md)** — How to hand off work to agents (saves time and tokens).
5. **[MEMORY_GUIDE_TEMPLATE.md](MEMORY_GUIDE_TEMPLATE.md)** — How to track state across sessions.

**Tech lead?** Also read:
- `../CLAUDE.md` — Operating manual (you are the tech lead)
- `../standards/AGENT_TEAM.md` — Full org chart and autonomy levels

---

## 📂 This Folder Structure

```
.claude/
├── README.md                     # Agent onboarding (you are reading about it)
├── PROJECT_BRIEFING.md           # Session context (tech stack, branding, status)
├── QUICK_REFERENCE.md            # Cheat sheet (commands, rules, troubleshooting)
├── BRIEF_TEMPLATE.md             # Task template (how to hand off work)
├── MEMORY_GUIDE.md               # Auto-memory guide (track state)
├── INDEX.md                      # Master index (this file)
│
├── agents/                       # Agent role definitions
│   ├── android-engineer.md       # Implements features or fixes
│   ├── brand-ux-reviewer.md      # Reviews UI/brand compliance
│   ├── code-security-reviewer.md # Reviews code quality and security
│   ├── performance-reviewer.md   # Reviews memory and perf
│   ├── tv-qa-tester.md           # Runs TV smoke tests
│   ├── release-manager.md        # Preps releases (version bump, build, sign)
│   └── support-triage.md         # Triages support issues
│
├── skills/                       # Workflows triggered by /slash commands
│   ├── release-gate.md           # Runs all reviewers before release
│   ├── support.md                # Triages support; drafts reply
│   ├── tester-release.md         # Version bump → build → upload plan
│   └── [other custom skills]
│
├── hooks/                        # Validation scripts triggered automatically
│   ├── edit-guard.js             # After every file edit (lint, format check)
│   ├── apk-gate.js               # Before APK/bundle build (pre-release checklist)
│   └── [other custom hooks]
│
├── templates/                    # Generic templates for other projects
│   ├── README_TEMPLATE.md
│   ├── PROJECT_BRIEFING_TEMPLATE.md
│   ├── QUICK_REFERENCE_TEMPLATE.md
│   ├── BRIEF_TEMPLATE_TEMPLATE.md
│   ├── MEMORY_GUIDE_TEMPLATE.md
│   └── INDEX_TEMPLATE.md         # (this file, as a template)
│
└── settings.json                 # Permissions, hooks, tool allow/deny rules
```

---

## ⚙️ Configuration Files (settings.json)

**File:** `.claude/settings.json`

**What it does:**
- Defines agent roles and their allowed tools
- Lists which tools are auto-allowed (no prompt) vs. require approval (ask)
- Registers hooks that run on events (edit, build, etc.)
- Sets enforcement rules (never push without approval, etc.)

**Who edits it:**
- **Tech lead** only (permissions, hooks, enforcement)
- Agents read it; don't modify

**When to update:**
- Adding a new skill or workflow → register it in skills
- Changing approval rules → edit allow/ask/deny sections
- Adding a new validation hook → register it here

---

## 👥 Agent Definitions (agents/*.md)

**What they are:** Each agent is a role with specific tools and responsibilities.

**Standard agents in {{PROJECT_NAME}}:**

| Agent | Purpose | Tools | Triggers |
|-------|---------|-------|----------|
| `android-engineer.md` | Implement features or fixes | Read, Grep, Glob, Bash, Edit, Write | Manual brief; runs in worktree |
| `brand-ux-reviewer.md` | Review UI, brand, copy compliance | Read, Grep, Glob, Bash | `/release-gate` when UI files change |
| `code-security-reviewer.md` | Review code quality and security | Read, Grep, Glob, Bash | Manual or `/release-gate` |
| `performance-reviewer.md` | Review memory and performance | Read, Grep, Glob, Bash | `/release-gate` for perf-critical files |
| `tv-qa-tester.md` | Run D-pad/TV smoke tests | Read, Grep, Glob, Bash (PowerShell for emulator) | Manual or `/release-gate` for UI |
| `release-manager.md` | Version bump, build, sign APK | Read, Grep, Glob, Bash, Edit, Write | `/tester-release` skill |
| `support-triage.md` | Classify issues, draft replies | Read, Grep, Glob, Bash | `/support` skill |

**How to add a custom agent:**
1. Create `agents/my-agent.md`
2. Define role, responsibility, tools, and trigger conditions
3. Register in `settings.json` under the agents section

---

## 🛠️ Skills (skills/*.md)

**What they are:** Skills are workflows that orchestrate multiple agents in sequence or parallel.

**Standard skills in {{PROJECT_NAME}}:**

| Skill | Runs | Purpose |
|-------|------|---------|
| `release-gate/` | All reviewers on changed files | Pre-release checks (brand, code, perf, D-pad) |
| `support/` | Support triage agent | Classify issue, draft reply, pick fix lane |
| `tester-release/` | Release manager, then tech lead approves | Version bump → build → upload plan |

**How to trigger a skill:**
- Type `/release-gate` in chat (runs reviewers on current changes)
- Type `/support [issue details]` (triages and drafts reply)
- Type `/tester-release` (bumps version, builds, prepares upload)

**How to create a custom skill:**
1. Create `skills/my-skill.md`
2. Define what it runs and in what order
3. Register in `settings.json` and in the available skills list

---

## 🔧 Hooks (hooks/*.js)

**What they are:** Hooks are scripts triggered automatically on events.

**Standard hooks in {{PROJECT_NAME}}:**

| Hook | Triggers | Does |
|------|----------|------|
| `edit-guard.js` | After every file edit | Lints, checks formatting, validates syntax |
| `apk-gate.js` | Before `gradlew build` or `bundleRelease` | Checks pre-release checklist |

**Hook output:** Shows immediately after the action.

**If a hook fires:** 
- Read the finding
- Fix the issue
- If you can't fix it, justify in your reply
- **Never** bypass with `--no-verify` (enforced by settings)

**How to add a custom hook:**
1. Create `hooks/my-hook.js`
2. Write JavaScript that reads files and returns findings
3. Register in `settings.json` with trigger condition and file patterns

---

## 🚀 Typical Agent Workflow

**You (tech lead) want to implement a feature:**

1. **Brief** → Write a task brief with goal, files, base, reply shape
2. **Delegate** → Send to `android-engineer` agent (or multiple agents for parallel parts)
3. **Wait** → Agent works in a worktree (isolated, no main branch changes)
4. **Receive** → Agent hands back code, quality-gate output, testing notes
5. **Integrate** → You pull each worktree, merge to main, run full tests
6. **Review** → Run `/release-gate` for pre-release checks
7. **Release** → Run `/tester-release` to bump version and build
8. **Approve** → Owner confirms upload to Play/Amazon/etc.

---

## 🔐 Security and Secret Management

**Rules:**
- ✅ Agents can read code, standards, and public resources
- ✅ Agents can commit locally (never push)
- ✅ Agents can run builds and tests
- ❌ No agent can read keystores, signing files, or print secrets
- ❌ No agent can push, tag, or upload without owner approval
- ❌ `.env`, `credentials.json`, `signing.properties` are never shown

**How it works:**
- `.claude/settings.json` defines deny rules (file paths agents can't read)
- Build system (Gradle) keeps signing configs out of git
- Sensitive files are gitignored and kept locally only

**If an agent needs a secret:**
- Tech lead reads the secret and passes it via brief (never commits it)
- Or, the secret is already in your CI/build system (agent can call it)

---

## ⚡ Quick Commands

**Check what changed (for reviewers):**
```bash
{{CHANGE_SCOPE_COMMAND}}
```

**Run fast gate (after every code change):**
```bash
{{FAST_GATE_COMMAND}}
```

**TV smoke tests:**
```bash
{{SMOKE_TEST_COMMAND}}
```

**Git (never push):**
```bash
git status                  # See your changes
git add <files>
git commit -m "imperative subject

Body: why."
# Never: git push (owner confirms)
```

**Start a release:**
```bash
/release-gate              # Runs all reviewers
# (after passing) →
/tester-release            # Bump version, build, upload plan
```

---

## 🎯 Agent Model Tiers

Different agents have different capabilities and cost (tokens):

| Tier | Models | Use when | Cost |
|------|--------|----------|------|
| **Fast** | Haiku, Opus fast | Simple fixes, one-file changes, linting | Low |
| **Standard** | Opus, Sonnet | Features, refactors, complex logic | Medium |
| **Deep** | Opus max | Architecture review, security audit, multi-file refactor | High |

(See `../CLAUDE.md` for model selection rules.)

---

## 📊 Project Structure (from {{PROJECT_NAME}} root)

```
{{PROJECT_NAME}}/
├── .claude/                     # Claude Code configuration (you are here)
│   ├── agents/
│   ├── skills/
│   ├── hooks/
│   ├── settings.json
│   └── templates/               # Generic templates for other projects
│
├── CLAUDE.md                    # Tech lead manual (read first!)
├── PROJECT_STATUS.md            # Current version, blockers, next steps
│
├── standards/                   # Project rules (read per task type)
│   ├── BRAND_KIT.md            # Colors, fonts, icons, copy, logo
│   ├── ENGINEERING_STANDARDS.md# Code style, patterns, perf targets
│   ├── SECURITY_STANDARDS.md   # Data, network, logging rules
│   ├── AGENT_TEAM.md           # Org chart, autonomy, lanes, release policy
│   └── SUPPORT_PLAYBOOK.md     # Triage templates and rules
│
├── plan/                        # Architecture and release plans
│   ├── ARCHITECTURE.md         # System design, where to look first
│   ├── V1_BUILD_PLAN.md        # Feature API notes
│   ├── releases/               # Version plans (v1.0.0-b1.md, etc.)
│   └── [other planning docs]
│
├── app/src/main/               # Main application code
│   ├── java/{{PACKAGE_PATH}}/  # Kotlin source code
│   ├── res/                    # UI resources
│   └── AndroidManifest.xml
│
├── scripts/                     # Automation and validation
│   ├── quality-gate.ps1        # Fast lint + build check
│   ├── tv-smoke.ps1            # TV emulator smoke tests
│   ├── change-scope.js         # Determine which reviewers to run
│   └── [other scripts]
│
├── build.gradle.kts            # Gradle build file (Kotlin DSL)
├── gradlew.bat                 # Gradle wrapper (use this, not system gradle)
├── README.md                   # Project readme
└── [other files]
```

---

## 📋 Version History

| .claude/ version | Date | Changes |
|------------------|------|---------|
| 1.0 | {{DATE}} | Initial {{PROJECT_NAME}} setup |
| (Add rows as you update the config) | | |

---

## ❓ FAQ

**Q: Can an agent commit to main?**
A: No. Agents work in worktrees (isolated branches). Tech lead integrates locally, then decides what to push.

**Q: What if a hook fails?**
A: Read the finding. Fix it or justify it in your reply. Never bypass with `--no-verify`.

**Q: How do I add a new agent?**
A: Create `agents/my-agent.md`, define role + tools, register in `settings.json`. See existing agents for the format.

**Q: Can I add analytics or tracking to {{PROJECT_NAME}}?**
A: No. It violates project values and Play/Amazon will reject. See `../standards/SECURITY_STANDARDS.md` §2.

**Q: How do I test locally before releasing?**
A: Run `/release-gate` (all reviewers pass), then `{{SMOKE_TEST_COMMAND}}` on the actual device. Only after passing, run `/tester-release`.

**Q: Who approves pushes and uploads?**
A: Tech lead briefs agents (they never push). Tech lead also approves uploads. Owner confirms each upload. See `../standards/AGENT_TEAM.md` §6.

**Q: What if I disagree with a reviewer's finding?**
A: Justify in your reply. Tech lead makes the final call. If it's wrong, update `QUICK_REFERENCE.md` so the next reviewer gets it right.

**Q: How do I remember things across sessions?**
A: Use the auto-memory system (see [MEMORY_GUIDE_TEMPLATE.md](MEMORY_GUIDE_TEMPLATE.md)). Save facts, decisions, gotchas, and references.

---

## 🔗 External References

| Resource | Purpose |
|----------|---------|
| `../CLAUDE.md` | Tech lead manual; operating rules |
| `../standards/` | Brand, engineering, security rules |
| `../plan/ARCHITECTURE.md` | System design and where to look first |
| `../plan/V1_BUILD_PLAN.md` | Feature API notes and design decisions |
| `{{GRADLE_DOCS}}` | Gradle build system (if using Gradle) |
| `{{PLATFORM_DOCS}}` | Platform docs (Android, iOS, web, etc.) |
| `{{GITHUB_REPO}}` | GitHub repository and issues |
| `{{PLAY_CONSOLE}}` | Google Play Console (releases, analytics) |

---

## 👤 Who to Ask

| Question | Person | Channel |
|----------|--------|---------|
| "Should we ship this?" | Tech lead / Owner | Pull request or Slack |
| "How do I build locally?" | See README.md, then ask team | Slack / GitHub Discussions |
| "What's the architecture?" | See plan/ARCHITECTURE.md, then ask tech lead | Slack |
| "Who approved this release?" | See commit log / GitHub release | GitHub |
| "What's the support policy?" | See standards/SUPPORT_PLAYBOOK.md | Slack |
| "Can I add X SDK/library?" | Tech lead (security/perf review first) | Slack |

---

## 🎓 Customization Notes

This INDEX is a **master reference** for `.claude/` configuration. When setting up for your own project:

1. **Replace all `{{PLACEHOLDERS}}`** with your project's actual values
2. **Keep the section structure** (this is what works across projects)
3. **Add project-specific details** (custom agents, skills, hooks, constraints)
4. **Link to your standards docs** (BRAND_KIT, ENGINEERING_STANDARDS, etc.)
5. **Keep the agent workflow** (brief → delegate → integrate → review → release)
6. **Keep security rules** (no secrets in diffs, no bypass flags)

This template is designed to be generic enough for any project (Android, web, backend, iOS) while being specific enough to give agents clear guidance.

---

**You're ready.** Start with [README_TEMPLATE.md](README_TEMPLATE.md) or jump to the task you need to do.

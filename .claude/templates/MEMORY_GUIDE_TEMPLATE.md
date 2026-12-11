# Auto-Memory Guide — Track State Across {{PROJECT_NAME}} Sessions

Claude has a **persistent memory system** that survives across conversation sessions. This guide teaches you how to use it for {{PROJECT_NAME}}.

---

## Why Memory Matters

**Problem:** When a conversation ends, Claude loses context. The next person or agent starts from scratch.

**Solution:** Save key facts, decisions, and learnings to files that persist. The next agent reads them and continues with full context.

**Examples of things worth remembering:**
- Design decisions ("We chose Room ORM over SQLite wrapper for consistency")
- Blockers and workarounds ("D-pad focus requires explicit `focusable=true` modifier or layout fails")
- Release constraints ("v1.0 must ship with feature X; feature Y deferred to v1.1")
- Tool/account status ("Google Play account: gvlandcompany; closed beta group ready")
- Known gotchas ("Gradle build hangs if `~/.gradle/gradle.properties` has stale daemon settings")

---

## How Auto-Memory Works

**Location:** `C:\Users\{{USERNAME}}\.claude\projects\d--{{PROJECT_NAME}}\memory\`

**File format:** Markdown with YAML frontmatter

**Persistence:** Memories survive between conversations (unlike chat history)

**Access:** Loaded automatically at the start of each session

---

## Memory Types (What to Save and When)

### Type 1: User

**When:** You learn about a person's role, preferences, or knowledge.

**Example:**
```markdown
---
name: user_role
description: Tech lead for FreetiaTV; Kotlin expert; 10 years Go background
metadata:
  type: user
---

{{USERNAME}} is the tech lead for {{PROJECT_NAME}}. 
Responsibilities: releases, agent coordination, final approval on outward actions.
Knowledge: Kotlin + Compose (expert); Android TV (learning); Go (10 years).
Preference: Brief summaries over long explanations; use markdown; test before claiming success.
```

### Type 2: Feedback

**When:** You learn what works, what doesn't, or what to repeat.

**Example:**
```markdown
---
name: feedback_no_attribution
description: Never add AI attribution to commits or PRs
metadata:
  type: feedback
---

**Rule:** Never add "Co-Authored-By" or "Generated with Claude" to commits, PRs, tags, release notes.

**Why:** {{PROJECT_NAME}}'s public repo must read like ordinary team development. This is a project-owner decision, not Claude's choice.

**How to apply:** When committing, write imperative messages like developers would. No bot-like language.
```

### Type 3: Project

**When:** You learn about goals, deadlines, blockers, or scope decisions.

**Example:**
```markdown
---
name: project_v1_scope
description: v1.0 ships every spec feature; nothing deferred
metadata:
  type: project
---

**Decision:** Every feature in the v1.0 spec ships in v1.0. No features are deferred to v1.1.

**Why:** Owner wants a complete product launch; risk is managed by feature gates (settings), not deferral.

**How to apply:** When scope questions come up, default is "it ships"; ask owner only if technically impossible or critical bug.
```

### Type 4: Reference

**When:** You learn where to find external information.

**Example:**
```markdown
---
name: ref_play_account
description: Google Play console access and release process
metadata:
  type: reference
---

**Account:** gvlandcompany  
**Closed beta track:** Testers Google Group ({{TESTER_EMAIL_GROUP}})  
**Production status:** Locked until 12 testers + 14 days on closed beta  
**Submitter:** {{OWNER_EMAIL}}

Where to look: `store/PLAY_SUBMISSION.md` for step-by-step release process.
```

---

## Existing Memories for {{PROJECT_NAME}}

(Replace this section with actual memories from your project.)

| Memory | Purpose |
|--------|---------|
| `freetia_project.md` | Branding, flavors (store/foss), toolchain setup |
| `v1_full_scope.md` | v1.0 ships every spec feature; nothing deferred |
| `no_ai_attribution.md` | Commits read like ordinary development; no bot language |
| `play_release_status.md` | Account access, closed beta setup, production lock rules |

---

## How to Update Memory

### Step 1: Write a memory file

Create a markdown file in the memory folder with **YAML frontmatter**:

```markdown
---
name: {{short-kebab-case-slug}}
description: {{one-line summary, so you can find it later}}
metadata:
  type: {{user, feedback, project, or reference}}
---

{{BODY: Use markdown. For feedback/project, structure as: rule/fact, then **Why:** line, then **How to apply:** line}}
```

### Step 2: Link it in MEMORY.md

The index file `MEMORY.md` lists all memories (one line each, ~150 chars):

```markdown
- [Short title](filename.md) — one-line hook
```

**Example:**
```markdown
- [v1.0 full scope](v1_full_scope.md) — owner: every spec feature ships in v1.0, nothing deferred
- [No AI attribution](no_ai_attribution.md) — never add Co-Authored-By/Claude mentions to commits or PRs
```

---

## Good vs. Bad Memory Entries

### ❌ Bad: Too generic
```markdown
---
name: project_work
description: Things we're doing
---
Currently working on features. Version is 1.0.4.
```
**Problem:** Future-you won't know if this is stale. No clarity on what to DO.

---

### ✅ Good: Specific and actionable
```markdown
---
name: project_v1_full_scope
description: v1.0 includes every spec feature; nothing deferred to v1.1
metadata:
  type: project
---

**Decision:** Every feature in the {{PROJECT_NAME}} v1.0 spec ships in this release.

**Why:** Owner wants a complete product launch; deferred work creates update churn and user confusion.

**How to apply:** When a scope question comes up, assume "it ships"; only ask owner if technically impossible or would cause critical bug.
```

---

### ❌ Bad: Duplicated
```markdown
---
name: blocker_1
description: D-pad focus breaks
---
D-pad focus breaks sometimes...

---
name: blocker_2
description: D-pad issue
---
D-pad focus requires focusable=true...
```
**Problem:** Two files, same topic. Next agent reads both and gets confused.

---

### ✅ Good: Single source of truth
```markdown
---
name: gotcha_dpad_focus
description: D-pad focus requires focusable=true on Compose elements or focus is lost
metadata:
  type: feedback
---

**Rule:** Every interactive Compose element on TV must have `focusable = true` or D-pad focus will skip it / get stuck.

**Why:** TV remotes use D-pad (no mouse); Compose doesn't auto-focus non-interactive elements. Explicit `focusable` modifier is required.

**How to apply:** When adding new UI elements, add `Modifier.focusable()` to clickable or input elements. Test on TV emulator before hand-back.
```

---

## What NOT to Save

❌ **Code patterns** — Read the code; don't memorize  
❌ **Git history** — Use `git log --oneline`  
❌ **File paths** — They change; reference them in CLAUDE.md  
❌ **Temporary task state** — This conversation is enough  
❌ **Debugging recipes** — The fix is in the code; commit message explains why  

---

## Keeping Memory Fresh

### Update when rules change
```
Old memory says: "Always use GlobalScope for coroutines"
New memory should say: "Never use GlobalScope; use proper scope (ViewModel, composable)"
→ Update the existing file (don't create a new one)
```

### Delete when blockers are fixed
```
Old memory: "Gradle hangs if daemon cache is corrupted"
Fixed in: v1.0.3 (new Gradle version doesn't have this bug)
→ Delete the memory file (or mark as ARCHIVED)
```

### Archive instead of delete if unsure
```
---
name: blocker_gradle_hang
description: ARCHIVED - fixed in Gradle 8.6+
metadata:
  type: project
---

**Status:** No longer relevant (project updated to Gradle 8.6+).

**Original issue:** Gradle daemon cache would hang...
```

---

## Memory Examples for {{PROJECT_NAME}}

### Example 1: Release constraint
```markdown
---
name: release_play_lock
description: Production locked on Play until 12 testers + 14 days on closed beta
metadata:
  type: project
---

**Constraint:** {{PROJECT_NAME}} production channel is **locked** until:
- At least 12 internal testers on the closed beta track
- At least 14 days of beta usage

**Why:** Early release caused user churn (1 star reviews, uninstalls). Lock ensures stability before public.

**How to apply:** When ready for production, check: 12+ beta testers active + 14+ days since closed beta start. Only then can owner initiate rollout.
```

### Example 2: Feature gate pattern
```markdown
---
name: pattern_feature_gates
description: Use settings to gate features; never defer to v1.1
metadata:
  type: feedback
---

**Rule:** New features ship in v1.0 behind a **settings toggle**, not deferred to v1.1.

**Why:** v1.0 scope is locked (every spec feature ships). Partial features gate behind user settings or admin panel, not version deferral.

**How to apply:** When adding a feature:
1. Add a boolean pref: `settings/advanced/enable_feature_X`
2. Gate the UI/logic with `if (settings.enableFeatureX) { ... }`
3. Default to OFF for beta testing
4. Owner decides when to flip to ON (or leaves OFF for conservative users)
```

### Example 3: Team efficiency gotcha
```markdown
---
name: gotcha_gradle_warm
description: Keep Gradle daemon warm; never clean build unnecessarily
metadata:
  type: feedback
---

**Rule:** Run incremental builds when possible. Only run `gradlew clean` if the build is poisoned.

**Why:** {{PROJECT_NAME}} Gradle config is large (Kotlin DSL + Compose + Room + Media3). Cold start is 60+ seconds; warm incremental is 5–10 seconds.

**How to apply:** 
- Default: `gradlew build` (incremental, fast)
- Only if poisoned (stuck error, inconsistent behavior): `gradlew clean build`
- After clean, re-run your full test suite (clean build may mask real bugs)
```

---

## Customization for Your Project

**When setting up {{PROJECT_NAME}}:**

1. Create the memory folder: `~/.claude/projects/d--{{PROJECT_NAME}}/memory/`
2. Create `MEMORY.md` (the index) with one line per memory
3. Add at least these starter memories:
   - `user_role.md` — Your role, preferences, knowledge
   - `project_scope.md` — What ships, what doesn't, deadline
   - `no_ai_attribution.md` — Your commit/PR hygiene rules
   - `reference_accounts.md` — Where to find external resources (Play account, GitHub org, etc.)
4. As you work, add memories for:
   - Gotchas you discover
   - Decisions you make
   - Blockers and workarounds
   - Lessons learned

---

**Next:** Read [INDEX_TEMPLATE.md](INDEX_TEMPLATE.md) for navigation and configuration overview.

# Memory Guide for Freetia TV

This guide explains how to use Claude's auto-memory system to track Freetia TV's state across sessions. Your memory lives at: `C:\Users\kisha\.claude\projects\d--FreetiaTV\memory\`

## Why memory matters

Memory persists **across conversations**. Use it to:
- Track project state that changes (which features are in which versions, release status, blockers)
- Record team preferences (how the owner likes PRs formatted, what automation is already approved)
- Note patterns that future agents should know (this module tends to have perf issues, this feature is on hold for a reason)
- Store references to external systems (where the roadmap lives, which Google Group handles support)

Memory is **not** for:
- Code patterns or architecture (read it fresh from the codebase)
- Git history or recent changes (`git log` and `git blame` are authoritative)
- Temporary work state (this is tracked in git commits and plans)

## Memory types

### User memory
Who are you, what's your role, what do you care about?

**Examples for Freetia TV:**
- You are the tech lead and project owner
- You prefer weekly releases on Mondays
- You want to avoid force-push on `main` (always explicit confirmation)
- You're piloting AI agents on Android projects

**When to save:** At the start of a new project, or when your role, goals, or preferences change.

### Feedback memory
What worked, what didn't, what should the team keep doing?

**Examples for Freetia TV:**
- Brief agents with file lists, not full code (saves tokens, works better)
- Never commit without `git commit -m` to worktree first (avoid rogue merges)
- Run the fast gate once at hand-back, not after every edit (slower but comprehensive)
- Compress Claude history to 7 days max (keeps the folder lean)

**When to save:** When you correct an agent's approach, or confirm that a non-obvious approach works well.

### Project memory
What's happening in Freetia TV? Deadlines, blockers, decisions, status?

**Examples for Freetia TV:**
- v1.0 full scope is locked: every feature ships, nothing deferred (owner decision from spec)
- Play account: gvlandcompany, closed testing track auto-rolls to production after 48 h + 14 days with ≥12 testers
- Minimum 2 devices for testing before release (phone + TV or tablet + TV)
- Memory budget for 1 GB TVs is strict; profile every new feature
- EPG fetch was timing out on slow networks → need to retry with backoff

**When to save:** When blockers appear, deadlines are set, decisions are made, or status changes materially. Use absolute dates (not "this week").

### Reference memory
Where to find information that lives outside the repo?

**Examples for Freetia TV:**
- Release notes for Play and Amazon (public docs)
- GitHub org, repo, and issue tracker
- Slack channel for support feedback
- Drive folder with marketing assets, screenshots
- Email group for tester recruitment
- Closed testing Google Group for testers

**When to save:** When you learn a new external resource and its purpose.

## Memory files in Freetia TV

Here's what's already tracked (as of 2026-12-11):

| File | Type | Covers |
|---|---|---|
| `MEMORY.md` | Index | Pointers to all memories |
| `freetia_project.md` | Project | Branding, foss vs store flavors, local toolchain, Android TV emulator |
| `claude_history_folder.md` | Reference | Keep session logs in claude-history/ for consistency |
| `v1_full_scope.md` | Project | Owner decision: v1.0 ships every spec feature, nothing deferred |
| `play_release_status.md` | Project | gvlandcompany account, Closed testing - Alpha, closed group, promotion policy |
| `agent_team_efficiency.md` | Feedback | CTO-style team, auto-approve routine work, minimize time/tokens |
| `no_ai_attribution.md` | Feedback | Never add Co-Authored-By or Claude mentions to commits/PRs |

## How to update memory

**To add or change a memory:**

1. Create a file in the memory folder with kebab-case name and `.md` extension, e.g. `memory_folder_tracking.md`

2. Start with frontmatter:
   ```markdown
   ---
   name: memory-folder-tracking
   description: Keep session logs compacted; delete logs older than 7 days
   metadata:
     type: feedback
   ---
   ```

3. Write the memory body:
   - For **feedback**: lead with the rule, then **Why:** (reason) and **How to apply:** (when/where)
   - For **project**: lead with the fact, then **Why:** (motivation) and **How to apply:** (impact)
   - For **reference**: just the pointer and its purpose
   - Link related memories with `[[name-slug]]`

4. Update `MEMORY.md` index (one line per memory, under 150 chars):
   ```markdown
   - [Memory title](filename.md) — one-line hook
   ```

**Example feedback memory:**

```markdown
---
name: agents-read-narrow-not-whole
description: Agents should grep first, read narrow ranges, avoid scanning whole files
metadata:
  type: feedback
---

**Rule:** Agents read targeted diffs or grep hits, then narrow file ranges with offset/limit. Never read whole large files.

**Why:** Large reads blow token budget and distract from the actual task. Grep for 10 matches is cheaper than reading a 500-line file.

**How to apply:** When briefing an agent, give them the base commit + exact file list. When they report they're reading a file, encourage grep first. Update agent definitions to reinforce this.

Related: [[brief-tight-not-long]]
```

**Example project memory:**

```markdown
---
name: freetia-testing-minimum
description: Minimum device coverage before release to testing
metadata:
  type: project
---

**Decision:** Every release needs testing on at least 2 devices before Closed testing - Alpha.

**Minimum pairs:**
- Phone (Pixel 6 or similar) + TV (Television_4K emulator), OR
- Tablet (Pixel Tablet or similar) + TV

**Why:** Freetia supports three form factors (phone, tablet, TV), and D-pad nav only exists on TV. Phone dev can miss focus loss, tablet can miss landscape. [[v1-full-scope]] requires every screen to work.

**How to apply:** At `/tester-release` time, check test results for both device types. Smoke test must pass D-pad, home/back, focus traps, and no crashes.
```

## Good times to remember

- After a release, note what went wrong and what to avoid next time
- When the owner makes a decision (scope, deadline, process change), save it
- When you find a surprising codebase pattern that future agents should know
- When you create a new automation or script, leave a note on what it does and when to use it
- When a tester or user report reveals a new class of bugs (e.g. "EPG fetch hangs on 2G"), save it

## Checking memory before work

Before starting a task:
1. Read MEMORY.md (the index)
2. Open any memories relevant to your task
3. If a memory is out of date, update or delete it
4. If you learn something that should be remembered, save it at the end

## Privacy and cleanup

- **Private data:** Never save email addresses, phone numbers, API keys, signing passwords, or real credentials
- **Rot:** Memories with dates become stale (e.g. "blocking on PR review" is true for a week, then false). Check dates before acting on them. Update or delete if stale.
- **Compression:** Every release, review old session logs in `claude-history/` and delete any older than 7 days
- **Personalization:** Memories about the owner are private (kept in your personal memory, not shared)

---

**Version:** 1.0.0 (2026-12-11)
**When to update:** When memory practices change or new memory files are created

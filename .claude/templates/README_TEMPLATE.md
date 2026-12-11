# Claude Code for {{PROJECT_NAME}}

This folder configures how Claude Code agents work on the {{PROJECT_NAME}} project.

## Quick start for AI agents

You are working on **{{PROJECT_NAME}}** — {{PROJECT_SHORT_DESCRIPTION}}.

**Before you start:**
1. Read [PROJECT_BRIEFING_TEMPLATE.md](PROJECT_BRIEFING_TEMPLATE.md) (this session's context)
2. Read the relevant rule file based on your task:
   - Coding: `../CLAUDE.md` and `../standards/ENGINEERING_STANDARDS.md`
   - UI/UX: `../standards/BRAND_KIT.md` or similar
   - Security: `../standards/SECURITY_STANDARDS.md`
   - Releases: `../standards/AGENT_TEAM.md` or release policy doc
   - Support: `../standards/SUPPORT_PLAYBOOK.md` or similar

**What you can and cannot do** (enforced by settings.json):
- ✅ Read code, edit files, run build commands, test, lint, debug
- ✅ Commit to your worktree with `git commit` (never push without approval)
- ✅ Read documentation and public resources
- ❌ Push, tag, create PRs, upload builds without owner confirmation
- ❌ Read keystores, signing files, or print secrets
- ❌ Force-push, reset --hard, or delete branches
- ❌ Add {{RESTRICTED_SDKS}} (analytics, ads, tracking, etc.) without approval

## Agent definitions

Each `.claude/agents/*.md` file defines a role:

| Agent | Role | When to use |
|---|---|---|
| `{{AGENT_1_NAME}}.md` | {{AGENT_1_DESCRIPTION}} | {{AGENT_1_TRIGGER}} |
| `{{AGENT_2_NAME}}.md` | {{AGENT_2_DESCRIPTION}} | {{AGENT_2_TRIGGER}} |
| `code-security-reviewer.md` | Reviews security and engineering standards | High-risk paths at hand-back; all paths at release |

**Common agents across projects:**
- `code-security-reviewer` — Code quality and security review
- `performance-reviewer` — Performance and resource usage
- Other roles depend on your project type

## Skill definitions

Skills in `.claude/skills/` are complex workflows:

| Skill | Runs | Purpose |
|---|---|---|
| `release-gate/` | All reviewers on changed files | Pre-release checks |
| `support/` | Support triage agent | Classify issue, draft reply, pick lane |
| Other custom skills | Project-specific | Per your release/review workflow |

## Hooks and automation

Hooks in `.claude/settings.json` trigger on:
- **edit-guard** — After every file edit, checks for common mistakes
- **apk-gate** (or similar) — Before release/bundle builds, verifies checklist
- Other custom hooks — Per your CI/review workflow

Each hook result is shown after the action. If a hook fires, fix the finding or justify it in your reply.

## Git hygiene (non-negotiable)

1. **Commit messages:** imperative subject line, then body explaining why
2. **No AI attribution:** Never add `Co-Authored-By` or "Generated with Claude" to commits or PRs
3. **No push without approval:** Commits only; PRs/tags/releases require owner confirmation
4. **Local work first:** Use worktrees for feature branches; integrate locally before pushing

## Token protocol (save time and tokens)

- **Read narrow:** Know what you're looking for before you read
- **Work from text first:** Use file contents, git log, and existing docs before asking for clarification
- **Deterministic over LLM:** Use scripts, checklists, and existing processes instead of reasoning
- **Brief carefully:** Handoff to agents with file list, goal, and expected reply shape; never paste entire files
- **Batch independent work:** When delegating multiple parallel tasks, send them all in one message

## Common tasks

### Add a feature or fix a bug
1. Brief the `android-engineer` agent (or equivalent) with file list and goal
2. Run the fast gate: `powershell -ExecutionPolicy Bypass -File scripts/quality-gate.ps1 -Fast`
3. For UI changes: run smoke tests or use the TV/mobile tester agent
4. Hand back only after all checks pass

### Prepare a release
1. Run `/release-gate` to trigger all relevant reviewers
2. After passing, run `/tester-release` to bump version and build
3. Owner confirms upload to store (Play, Amazon, etc.)

### Triage support issues
1. Run `/support` with issue details (email, review, crash log, etc.)
2. Support triage agent classifies, drafts reply, and picks a fix lane
3. Owner reviews and sends the reply

## Important file locations

```
{{PROJECT_NAME}}/
├── .claude/                        # This folder
│   ├── agents/                     # Agent role definitions
│   ├── skills/                     # Custom workflows (release, support, etc.)
│   ├── hooks/                      # Validation hooks (edit-guard, apk-gate, etc.)
│   ├── settings.json               # Permissions, hooks, tool allow/deny rules
│   └── templates/                  # Generic templates for other projects
├── CLAUDE.md                       # Tech lead manual (you are here)
├── standards/
│   ├── BRAND_KIT.md               # Brand, colours, copy, icons
│   ├── ENGINEERING_STANDARDS.md   # Code style, patterns, performance
│   ├── SECURITY_STANDARDS.md      # Data, network, logging rules
│   ├── AGENT_TEAM.md              # Org chart, autonomy, lanes, release policy
│   └── SUPPORT_PLAYBOOK.md        # Triage templates and rules
├── plan/
│   ├── ARCHITECTURE.md            # System design and where to look first
│   ├── releases/                  # Version plans (v1.0.0-b1.md, etc.)
│   └── [other planning docs]
├── app/src/main/                  # Main application code
├── scripts/
│   ├── quality-gate.ps1           # Fast lint + build check
│   ├── tv-smoke.ps1 (or similar)  # TV/mobile smoke tests
│   ├── change-scope.js            # Determine which reviewers to run
│   └── [other automation]
├── gradlew.bat (or build.gradle)  # Build entry point
└── [other project files]
```

## Branching model

- **main:** stable, all tests passing, ready to release from
- **feature/{{FEATURE_NAME}}:** your work branch (pushed only with owner approval)
- **release/v{{VERSION}}:** release branch with version bump and changelog
- **hotfix/{{HOTFIX_NAME}}:** urgent fix branch (rare)

**Never:** force-push, reset --hard, or delete branches without explicit owner instruction.

## Customization notes

This README is a **template**. When setting up for a new project:
1. Replace all `{{PLACEHOLDER}}` values with project-specific data
2. Add or remove agent/skill rows to match your team structure
3. Update file paths to match your project layout
4. Add any project-specific "do and don't" rules
5. Keep the token protocol and hygiene rules (they're universal)

---

**Next:** Read [PROJECT_BRIEFING_TEMPLATE.md](PROJECT_BRIEFING_TEMPLATE.md) for this session's context.

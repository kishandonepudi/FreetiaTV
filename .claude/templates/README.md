# Templates — Generic AI Configuration for Any Project

This folder contains **generic templates** for the 6 core AI-support documentation files. Use these to set up Claude Code configuration for any project (not just FreetiaTV).

---

## What's in Here

| Template | Purpose | Customize for |
|----------|---------|---|
| `README_TEMPLATE.md` | Agent onboarding guide | Your project's tech stack, agents, skills |
| `PROJECT_BRIEFING_TEMPLATE.md` | Session context (tech, branding, features) | Your app/service and current status |
| `QUICK_REFERENCE_TEMPLATE.md` | 60-second cheat sheet (rules, commands) | Your project conventions and workflow |
| `BRIEF_TEMPLATE_TEMPLATE.md` | Task handoff template (how to delegate) | Your project's lanes and automation |
| `MEMORY_GUIDE_TEMPLATE.md` | Auto-memory guide (track state) | Your decision-making process |
| `INDEX_TEMPLATE.md` | Master index (folder structure, FAQ) | Your .claude/ config and org chart |

---

## How to Use These Templates

### Option 1: For a New Project (Start Here)

1. **Copy the templates** to your new project's `.claude/` folder:
   ```bash
   mkdir my-project/.claude
   cp templates/* my-project/.claude/
   ```

2. **Rename them** (remove `_TEMPLATE` suffix):
   ```bash
   cd my-project/.claude/
   mv README_TEMPLATE.md README.md
   mv PROJECT_BRIEFING_TEMPLATE.md PROJECT_BRIEFING.md
   # ... (rename all 6 files)
   ```

3. **Customize** using the placeholders:
   - Replace `{{PROJECT_NAME}}` with your project name
   - Replace `{{TECH_STACK}}` with your tech (Kotlin, Python, TypeScript, etc.)
   - Replace `{{PACKAGE_NAME}}` with your app identifier
   - Replace `{{AGENT_1_NAME}}`, `{{AGENT_2_NAME}}`, etc. with your roles
   - Fill in all other `{{PLACEHOLDERS}}` specific to your project

4. **Test:** Read the customized files and confirm they make sense for your project

5. **Commit:** Add to git and reference in your tech lead manual (`CLAUDE.md`)

---

### Option 2: For an Existing Project (Upgrade)

1. **Review your current** `.claude/` setup. Do you have similar files?

2. **If you're missing files**, copy relevant templates and customize:
   - Missing PROJECT_BRIEFING? Copy `PROJECT_BRIEFING_TEMPLATE.md` and customize.
   - Missing QUICK_REFERENCE? Copy `QUICK_REFERENCE_TEMPLATE.md` and customize.

3. **If you have files but they're outdated**, compare with templates:
   - Structure matches but content is stale? Update sections
   - Missing sections (like "Who to ask" table)? Add from template

4. **Don't duplicate:** Keep one README, one QUICK_REFERENCE, etc. (not `README_TEMPLATE.md` AND `README.md` in production)

---

## Customization Checklist

Before you deploy these files, go through each one and replace:

### README_TEMPLATE.md
- [ ] `{{PROJECT_NAME}}` → Your project name (e.g., "MyApp", "DataPipeline")
- [ ] `{{PROJECT_SHORT_DESCRIPTION}}` → One sentence about what it does
- [ ] `{{AGENT_1_NAME}}`, `{{AGENT_1_DESCRIPTION}}`, `{{AGENT_1_TRIGGER}}` → Your agents
- [ ] `{{RESTRICTED_SDKS}}` → Things you don't allow (e.g., "analytics, ads, tracking")
- [ ] Update file paths to match your project structure

### PROJECT_BRIEFING_TEMPLATE.md
- [ ] `{{TODAY}}` → Today's date
- [ ] `{{CURRENT_VERSION}}`, `{{PROJECT_STATUS}}` → Real values
- [ ] `{{PROJECT_LONG_DESCRIPTION}}` → Full description (2–3 sentences)
- [ ] `{{FEATURE_LIST_AS_CHECKBOXES}}` → Your actual features with ✅/❌ status
- [ ] `{{UI_FRAMEWORK}}`, `{{BACKEND_FRAMEWORK}}`, `{{DATABASE}}` → Your tech
- [ ] `{{PRIMARY_COLOR_HEX}}`, `{{ACCENT_COLOR_HEX}}` → Your brand colors
- [ ] `{{CURRENT_BRANCH}}` → Where development is happening
- [ ] `{{KNOWN_BLOCKERS}}` → Real problems you're facing

### QUICK_REFERENCE_TEMPLATE.md
- [ ] `{{PROJECT_NAME}}` → Your project name
- [ ] `{{BUILD_COMMAND}}` → Your actual build command
- [ ] `{{TEST_COMMAND}}` → Your test command
- [ ] `{{LINT_COMMAND}}` → Your linting command
- [ ] `{{FAST_GATE_COMMAND}}` → Your quality check command
- [ ] `{{SMOKE_TEST_COMMAND}}` → Your smoke/validation test
- [ ] Update the "Common paths" section with your project structure
- [ ] Update "60-second rules" with your actual conventions

### BRIEF_TEMPLATE_TEMPLATE.md
- [ ] `{{AGENT_NAME}}` → Your agent roles
- [ ] `{{VERB_IMPERATIVE}}` → Update examples to your project
- [ ] `{{PROJECT_PATH}}`, `{{FILE}}` → Real file paths
- [ ] Update "L1 Example" with a real bug from your project
- [ ] Update "L2 Example" with a real feature breakdown

### MEMORY_GUIDE_TEMPLATE.md
- [ ] `{{PROJECT_NAME}}` → Your project name
- [ ] `{{USERNAME}}` → Actual user (or generic "developer")
- [ ] Update "Existing memories" table with what you've actually saved
- [ ] Add project-specific memory examples

### INDEX_TEMPLATE.md
- [ ] `{{PROJECT_NAME}}` → Your project name
- [ ] Update file structure to match your `.claude/` layout
- [ ] Update agent/skill/hook tables with your actual config
- [ ] Add your real external references (docs, GitHub, CI, etc.)
- [ ] Update "Who to ask" with your actual team members

---

## Example: Customization in Action

**Before (generic):**
```markdown
You are working on **{{PROJECT_NAME}}** — {{PROJECT_SHORT_DESCRIPTION}}.

Build command: {{BUILD_COMMAND}}
```

**After (customized for a Python web app):**
```markdown
You are working on **DataDashboard** — A real-time analytics dashboard built in Python + React.

Build command: make build
Test command: pytest tests/
```

---

## Tips for Success

✅ **Do:**
- Keep the structure (sections, headings, format) — it works across projects
- Use markdown consistently
- Link between files (e.g., "See QUICK_REFERENCE.md for commands")
- Keep the token protocol rules (read narrow, work from text, tight briefs)
- Update templates as your project evolves

❌ **Don't:**
- Remove sections just because they're not needed yet (they'll be needed)
- Leave `{{PLACEHOLDERS}}` in the final version (complete the customization)
- Duplicate files (one README, not README.md + README_TEMPLATE.md)
- Ignore the customization checklist (each placeholder matters)
- Copy FreetiaTV-specific details (customize for your project, not theirs)

---

## Special Notes

### For Multi-Project Organizations

If you're setting up Claude Code for multiple projects:

1. **Keep this templates/ folder** at the org level (or in a central repo)
2. **For each project:**
   - Copy the 6 templates to `.claude/`
   - Rename them (remove `_TEMPLATE`)
   - Customize with project-specific values
   - Commit to that project's repo

3. **Update templates** when you discover better patterns
   - e.g., "All our projects use this same quality gate command"
   - Update the template once; next project inherits the fix

### For Existing Projects Integrating Claude Code

**Don't replace** your current docs. Instead:

1. Review what you have (CLAUDE.md, README, standards docs, etc.)
2. Use templates to fill gaps (e.g., "We're missing QUICK_REFERENCE")
3. Migrate gradually (don't disrupt your team mid-project)
4. Test customized files before committing

---

## Questions?

| Question | Answer |
|----------|--------|
| "Do I have to use all 6 files?" | Start with README + PROJECT_BRIEFING. Add others as needed. All 6 work together, so you'll likely use them all eventually. |
| "Can I customize the structure?" | Yes, but keep the main sections. The structure is proven to work across projects. |
| "What if my project doesn't fit a template?" | The templates are intentionally generic. If yours doesn't fit, it's worth asking why — your project might benefit from the structure anyway. |
| "How do I keep these in sync?" | Make changes to `templates/` when you discover better patterns. Next project (or next version) benefits from the update. |
| "Can I share my customized versions?" | Yes! Customize, commit to your repo, share with your team. If you discover a better pattern, contribute back to the templates folder. |

---

**Next:** Pick a template, customize it, and commit it to your project's `.claude/` folder. Start with `README_TEMPLATE.md`.

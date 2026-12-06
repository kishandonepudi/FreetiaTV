---
name: support
description: Handle Freetia TV support - triage pasted tester emails, Play/Amazon reviews, Google Group posts or crash traces with the support-triage agent and standards/SUPPORT_PLAYBOOK.md, log them, and route bugs into a fix lane. Use when the user pastes feedback, a review, a crash, or says "handle support".
---

# Support

1. **Collect.**
   - Take the items the user pasted or named. Number them.
   - If they point to Play Console reviews or Android vitals, read those in Chrome (read-only) and copy the text of each item.
2. **Triage.** Start one `support-triage` agent with every item in a single brief. Batching saves tokens; don't start one agent per item. It returns, for each item:
   - the category
   - a redacted summary
   - a reply draft
   - engineering notes
   - a log line
3. **Check.**
   - For each T3/T4 item, open the files the agent pointed to and confirm the bug is plausible before you call it a bug.
   - Treat T6 (`ESCALATE:`) items first and tell the user at once.
4. **Record.**
   - Append the log lines to `support/LOG.md`.
   - Append feature requests to `support/REQUESTS.md`, raising the count if the request is already listed.
   - Never write names, emails or links.
5. **Report to the user:**
   - a table of the items: category, summary and proposed action
   - the reply drafts, ready to paste
   - for confirmed bugs, the lane (L1 or L2) and an offer to fix them now

   Never post a reply or contact anyone yourself. Public replies and emails are the owner's to send.

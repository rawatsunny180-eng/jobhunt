# Match check

Search: Java developer, Bengaluru, up to 1 year. Date: 21 Dec 2026

## Before the fix

| # | Job and company | Score | Skills right? | Experience right? | Score fair? | What was wrong |
|---|---|---|---|---|---|---|
| 1 | Java Fresher Mail, "Test" | 90 | No | n/a | No, far too high | The agent's own reason says it is a non-technical role, but the score is the highest. Only 1 skill listed, so 1 of 1 gave full skill points. Looks like a fake or spam posting. |
| 2 | Mega Walkin Drive - Java Developer, HCLTech | 60 | Yes | No | Too high | Reason says 6 to 15 years, but the card says "Experience not stated", so it got 15 of 25 experience points instead of 0. |
| 3 | Java Developer, Chevron | 50 | Yes | No | Too high | Reason says 3 to 5 years, card says "Experience not stated". |
| 4 | Java Fullstack Developer, Hitachi | 60 | Mostly | No | Too high | Reason says 5+ years, card says "Experience not stated". |
| 5 | Java Core, MVC Framework, soptech | 60 | Yes | No | Too high | Reason says 2 to 5 years, card says "Experience not stated". |

**Before the fix:** 0 of 5 fully right

Most common mistake: the agent writes the years in its reason but does not fill `min_years`, so every job is scored as "experience not stated" (4 of 5).
Second mistake: a job the agent itself calls not relevant still gets a high score (1 of 5).

## After fix 1: experience years (21 Dec 2026)

Fix: `min_years` is now required (-1 when not stated) and text like "5+" or "2-5" is read.

| # | Job and company | Score | Skills right? | Experience right? | Score fair? | What was wrong |
|---|---|---|---|---|---|---|
| 1 | Software Engineer, Apple | 55 | Looks right | Yes, "Asks for 2+ years" | Yes | Years now reach the card and the score. |
| 2 | Job Opening for Java Profile, TechBliss | 56 | Partly | Yes, no number in the posting | No, too high | Posting has no years, but says "strong experience" and "mentor junior developers", so it is not a fresher role. It also asks for Spring MVC, Spring Security, CI/CD, NoSQL and Kafka, which the card leaves out, so the skill share looks better than it is. |
| 3 | Java Backend with Kotlin, Capgemini | 66 | Not checked | Not checked | Not checked | The job page would not load: the posting has probably closed. |

Result: the years bug is fixed. Two problems remain:
- A senior role with no number of years is scored like an open role.
- The agent lists only some of the required skills, so scores come out too high.

Known limitation: JSearch can list jobs that have already closed.

## After fix 2: job level and full skill list (21 Dec 2026)

Fix: Gemini must send a level (FRESHER, JUNIOR, MID, SENIOR), used only when the posting gives no years, and must list every required skill (up to 12).

| # | Job and company | Score | Skills right? | Experience right? | Score fair? | What was wrong |
|---|---|---|---|---|---|---|
| 1 | Mega Walkin Drive - Java Developer, HCLTech | 45 (was 60) | Yes | Yes, "Asks for 6+ years" | Yes | Nothing. |
| 2 | Junior Full-Stack Engineer, OMS Software | 43 | Yes | Yes, "Asks for 1+ year" | Yes | Nothing. Low because React, REST APIs and Git are not on my DevProfile yet. |
| 3 | NeST Digital | 39 | Yes | Yes, "Asks for 1+ year" | Yes | Nothing. Same profile gap. |
| 4 | Java Core, MVC Framework, soptech | 35 (was 60) | Mostly | Yes, "Asks for 2+ years" | Yes | Lists "Analytical Skills", which is not a technical skill. |

**After fix 2:** 3 of 4 fully right (before: 0 of 5). Experience was right on 4 of 4 (before: 0 of 4).

Still open: the agent can list a soft skill as a technical one; a junk posting ("Java Fresher Mail") scored 90 in the first check.

## Failure tests (step 8, 21 Dec 2026)

- **Find jobs pressed twice, Test A (UI):** passed. A fast double-click started one search; the button showed "Searching…" and no error appeared.
- **Find jobs pressed twice, Test B (API):** passed. Two POST /api/runs calls sent at the same time returned [202, 409]: one search started, the second was refused.
- **Not tested by hand:** a backend restart during a search, no jobs found, the Gemini limit and JSearch being down. They were skipped to save JSearch requests. The code for a restart (`RunStore.failInterruptedRuns`) exists but hasn't been tried.

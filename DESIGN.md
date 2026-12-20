# JobHunt design spec (dark theme)

Read this file only in frontend steps (step 9, and step 5 for its temporary button). Goal: a calm, polished dark UI that looks like DevProfile's sister app. The design below is already built. Keep to it when you change something.

## Colors (CSS variables in `src/index.css`, used as Tailwind classes such as `bg-surface`)
| Token | Value | Use |
|---|---|---|
| --bg | #0A0C12 | page background (never pure black) |
| --surface | #11141C | cards |
| --surface-2 | #171B26 | inputs, secondary buttons, toasts |
| --border | #232838 | 1px borders |
| --text | #E7E9F1 | main text |
| --muted | #8D95AA | secondary text |
| --accent | #8B5CF6 | focus ring, selected filter, skill gap bars |
| --accent-2 | #22D3EE | the agent's current step |
| --good | #22C55E | score 70 or more, skills you have |
| --fair | #F59E0B | score 45 to 69, skills you're missing, setup notices |
| --low | #F43F5E | score below 45, errors |

- Logo gradient: #8B5CF6 to #22D3EE. Gradient text is lighter: #A78BFA to #22D3EE.
- Main button gradient: #7C3AED to #0E7490. It is darker so white text stays readable.
- Use gradients only for the logo, the main button and one highlighted phrase.
- Background: soft violet glow at the top left, cyan at the bottom right, and a very faint grid.

## Typography
- UI: Inter (400 to 700). Scores and counts: JetBrains Mono.
- Page title 28px bold, card title 18px semibold, job title 16px semibold, body 14-15px, small labels 12px muted.

## Shape and spacing
- Radius: 14px cards, 10px inputs and buttons, full for skill chips and filters.
- Cards: `--surface`, 1px border, soft shadow, 20-24px padding. Job cards get a brighter border on hover.
- Maximum content width 1200px. 24px between sections, 16px between job cards.

## Page layout
1. **Welcome** (signed out): centered heading, one short paragraph, Google sign-in button.
2. **Dashboard** (signed in), from top to bottom:
   - Title and the skills loaded from DevProfile
   - Setup notices, only when something is missing
   - Search form: role, city, experience, Find jobs
   - Job list on the left, side column (340px) on the right with agent progress and skills to learn next
   - On phones everything is one column: progress, skills, then jobs

## Components
- **TopBar**: blurred, sticky, logo on the left, user and Sign out on the right. No sidebar.
- **SearchForm**: label above each field. The button says "Searching…" and is disabled during a search.
- **AgentProgress**: while running, a live list of steps with the current one highlighted. Afterwards, the summary, with the steps folded away. Errors appear in a red-bordered box.
- **MatchCard**: score ring, title, company and city, facts (experience, salary, date), one-line reason, two chip groups (You have, You're missing), folded score details, then View job and Not interested.
- **SkillGaps**: up to 8 missing skills, each with a job count and a bar.
- **Toast**: bottom right, 5 seconds. For action errors only.

## States every view needs
- **Loading:** short text or a skeleton, never a blank page.
- **Empty:** one sentence that says what to do next.
- **Error:** what went wrong and how to fix it, with Try again where it helps.
- **Missing data:** leave out a missing salary or date. If the years aren't stated, say "Experience not stated". Never show "null" or 0.

## Wording
- Simple, short sentences, speaking to "you".
- Say "estimate" when a salary is not from the employer.
- Say "Found through JSearch" on JSearch jobs and "From <company>'s careers page" on Greenhouse jobs.
- Never promise a result, such as "perfect job" or "you will get this".

## Motion
- Cards and steps fade in and rise 8px in 250ms. Hover changes take 150ms.
- Turn all animation off for `prefers-reduced-motion`.

## Rules
- Text must pass WCAG AA contrast. Muted text is never darker than #8D95AA.
- Never show meaning by color alone: the score has a number, the chips have a label.
- Everything works with the keyboard and shows a visible focus ring.
- Test at 375px, 768px and 1280px. No sideways scrolling.
- Open job links in a new tab, and only if they start with http or https.
- Avoid emoji as icons, pure black or white backgrounds, heavy shadows, new accent colors and new UI libraries.

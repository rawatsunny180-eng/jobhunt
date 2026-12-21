# JobHunt

**Live app: https://jobhunt-5b5k.onrender.com**

> The first visit can take a minute because the free servers need to wake up.
> Only approved Google test users can sign in.

An AI agent that finds jobs for you. It reads your skills, education and projects from
DevProfile, searches job sites, reads the postings, gives each job a match score
and shows which skills you are missing.

## How it works

```mermaid
flowchart LR
    Browser["Browser (React)"] --> Backend["Spring Boot backend"]
    Backend -->|"profile, skills, login"| DevProfile["DevProfile API"]
    Backend <-->|"agent loop"| Gemini["Gemini API"]
    Backend --> JSearch["JSearch API"]
    Backend --> Greenhouse["Greenhouse job boards"]
    Backend --> DB[("PostgreSQL")]
```

**The agent loop** (`agent/JobAgent.java`): the backend sends Gemini the goal, your profile and four tools.
Gemini replies with a tool call, the backend runs it and sends back the result, and this repeats until
Gemini calls `finish` or 12 steps are used.

| Tool | What it does |
|---|---|
| `search_jobs` | Searches JSearch and Greenhouse |
| `read_jobs` | Opens up to 6 job descriptions |
| `save_matches` | Saves which required skills you have and which you don't |
| `finish` | Ends the search with a short summary |

**The score** (`service/ScoreCalculator.java`) is worked out in Java, not by the AI, so the same facts
always give the same score. Gemini only reads the posting and reports facts: the required skills, the years asked
(`min_years`, or -1 if none) and a level (FRESHER, JUNIOR, MID, SENIOR).

| Part | Points | How |
|---|---|---|
| Skills | 60 | Your share of the required skills. No skills listed gives 30. |
| Experience | 25 | Years asked within your choice: 25, one year over: 10, more: 0. With no years, the level decides: fresher or junior 25, mid 10, senior 0, unknown 15. |
| Location | 15 | Same city or remote: 15, unknown: 7, different city: 0. |

## Match quality

The scores were checked by hand against real postings: [docs/match-check.md](docs/match-check.md).

- Before the fixes, 0 of 5 jobs were scored fully right. The agent wrote the years in its reason but didn't fill
  `min_years`, so most senior jobs counted as "experience not stated".
- Fix 1 made `min_years` required and reads text like "5+" or "2-5". Fix 2 added the job level and asks for every
  required skill (up to 12).
- After the fixes, 3 of 4 jobs were fully right, and experience was right on 4 of 4.
- Failure tests: pressing Find jobs twice starts only one search (the server returns 409 for the second). A search
  stopped by a backend restart is marked as stopped when the app starts again (`RunStore.failInterruptedRuns`),
  but that, and the "no jobs found" case, weren't tested by hand.

**One login for both apps.** DevProfile checks your Google sign-in and creates a JWT. JobHunt checks that
JWT with the same `JWT_SECRET` and uses it to ask DevProfile for your data.

## Tech stack

Java 21, Spring Boot 3, Spring Security + JWT, Spring Data JPA, PostgreSQL, Gemini function calling,
React + Vite + Tailwind CSS, Docker Compose.

## Setup

1. Start DevProfile: in its folder, run `docker compose up`. It must be open at http://localhost:8081.
2. Copy `.env.example` to `.env`.
3. Copy `GOOGLE_CLIENT_ID` and `JWT_SECRET` from DevProfile's `.env`.
4. Create a Gemini key at https://aistudio.google.com/apikey and put it in `GEMINI_API_KEY`.
5. Sign up at https://app.openwebninja.com, subscribe to JSearch and put the key in `JSEARCH_API_KEY`.
6. In [Google Cloud Console](https://console.cloud.google.com/apis/credentials), open the same OAuth client
   and add `http://localhost:8082` under **Authorized JavaScript origins**.
7. Run `docker compose up --build` and open **http://localhost:8082**.

For development, run `docker compose up db`, then `mvn spring-boot:run` in `backend` (set `JWT_SECRET` and the
keys as environment variables) and `npm install && npm run dev` in `frontend` (http://localhost:5174, also
needs adding as an origin).

## Deploy on Render

Live: **https://jobhunt.onrender.com** (add the real link after deploying). It runs on Render's free plan,
so the first visit after a quiet time can take about a minute while the server wakes up.
DevProfile must already be live on Render, because JobHunt reads your data from it.

1. **Database:** create a new free PostgreSQL database for JobHunt. Use its host and database name in
   `DB_URL` (`jdbc:postgresql://<host>/<db>?sslmode=require`), and its user and password in `DB_USER` and `DB_PASSWORD`.
2. **Backend:** a new Web Service from this repository, runtime Docker, root directory `backend`,
   health check path `/api/health`. Environment variables:
   - `DB_URL`, `DB_USER`, `DB_PASSWORD` from step 1
   - `JWT_SECRET`: the SAME value DevProfile uses on Render
   - `DEVPROFILE_URL`: DevProfile's Render backend address, ending in `/api`
   - `GEMINI_API_KEY`, `JSEARCH_API_KEY`
   - `FRONTEND_URL`: the frontend's address from step 3, no trailing slash
3. **Frontend:** a new Static Site, root directory `frontend`, build command `npm ci && npm run build`,
   publish directory `dist`. Add a rewrite rule from `/*` to `/index.html` so page reloads work.
   Environment variables:
   - `VITE_API_URL`: the backend's address ending in `/api`, e.g. `https://jobhunt-api.onrender.com/api`
   - `GOOGLE_CLIENT_ID`: the same client id as DevProfile
4. **Google sign-in:** in [Google Cloud Console](https://console.cloud.google.com/apis/credentials), open the same
   OAuth client and add the frontend's Render address under **Authorized JavaScript origins**.

Keys go only in Render's environment settings, never in the code.

## Tests

`cd backend && mvn test`. The Docker build runs them too. They cover the agent loop with a scripted Gemini,
the score, the senior-job filter and the text cleaning.

## Privacy

Your skills, education, experience, projects, headline, summary and city are sent to Gemini. Your name, email,
phone and photo are not, unless you typed them into your summary or descriptions.

## Known limitations

- JSearch's free plan allows 200 requests a month. Each search makes one request, results are kept for an hour,
  and the agent may search at most 4 times per run.
- JSearch salaries are shown only when the posting clearly states rupees per year.
- Greenhouse covers only the companies listed in `GREENHOUSE_BOARDS`.
- The AI decides which skills a job needs and can make mistakes, for example listing a soft skill as a technical
  one. Read the posting before applying.
- JSearch can list jobs that have already closed, and junk postings can still score high.
- JobHunt finds jobs. It never applies for you.

## License

Copyright (c) 2026 Sunny Rawat. All rights reserved.

This code is shared for viewing only. You may not copy, modify, deploy or use it
without my written permission. See [LICENSE](LICENSE).

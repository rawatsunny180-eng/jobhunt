# JobHunt build plan (v1)

## What the app does
You sign in with Google, enter a role, a city and an experience limit, and press Find jobs. A Gemini agent reads your DevProfile data, searches job sites, reads the postings and saves the ones it checked. Each job gets a score out of 100, the skills you have and the skills you are missing.

- Profile data and login come from DevProfile, through its API. DevProfile must be running.
- Jobs come from JSearch and from company boards on Greenhouse.
- The AI reads the jobs. Java calculates the score.
- Not in this version: tailored resume, cover note, application tracker, daily automatic search.

## Where we are now
All the code for the first version is written. The frontend builds, and the agent loop was tested with fake services. The Spring Boot backend has never been built or started, and nothing has been tried with real keys. So most steps are: run one part for real, fix it, understand it.

## Rules for every step
1. Open `D:\jobhunt` in Claude Code and start a new session (`/clear`).
2. Paste the step's prompt.
3. Approve the plan, then the changes.
4. Run the check yourself.
5. Commit from the project root: `git add .` and then `git commit -m "step N: <name>"`.
6. Stop. Start the next step in a new session.

Never paste `.env` or a key into a chat.

## Schedule (up to 3 hours a day, finish by Jan 15)
| Dates | Steps |
|---|---|
| Dec 19 | 1 |
| Dec 20-21 | 2, 3 |
| Dec 22-23 | 4 |
| Dec 24-25 | 5 |
| Dec 26-28 | 6 |
| Dec 29-31 | 7 |
| Jan 1-2 | 8 |
| Jan 3-4 | 9 |
| Jan 5-6 | 10 |
| Jan 7-15 | 11 (and buffer) |

---

## Step 0: First version of the code (done)
Backend, frontend, Docker files and README are in the project folder.

## Step 1: Git, keys and .env (do this by hand, no Claude Code)
**Do:**
1. In `D:\jobhunt`, run `git init`, then `git add .`, then `git commit -m "step 0: first version"`.
2. Copy `.env.example` to `.env`.
3. Copy `GOOGLE_CLIENT_ID` and `JWT_SECRET` from `D:\devprofile\.env`. They must be exactly the same.
4. Create a Gemini key at https://aistudio.google.com/apikey and put it in `GEMINI_API_KEY`.
5. Sign up at https://app.openwebninja.com, subscribe to JSearch and put the key in `JSEARCH_API_KEY`.
6. In Google Cloud Console, open the same OAuth client and add `http://localhost:8082` under Authorized JavaScript origins.

**Check:** `git status` says the folder is clean and does not list `.env`.

## Step 2: Backend builds and tests pass
**Do:** run `docker compose build backend`. This downloads the libraries, compiles the code and runs the tests. Fix compile errors and failing tests only.
**Don't:** new features, refactoring, skipping or deleting tests to make the build pass.
**Check:** the build finishes without errors.
**Prompt:** "Do step 2 of PLAN.md only. Run the backend Docker build. For each error, tell me the cause in one line before you fix it."

## Step 3: App starts with its database
**Do:** run `docker compose up --build -d`. Fix startup problems in the database, backend or frontend containers.
**Don't:** login, job search.
**Check:**
- `docker compose ps` shows `db` and `backend` as healthy and `frontend` as running.
- `http://localhost:8082/api/health` returns ok.
- `docker compose exec db psql -U jobhunt -d jobhunt -c "\dt"` lists 4 tables: job, job_match, run_step, search_run.

**Prompt:** "Do step 3 of PLAN.md only. Start the app and fix only what stops it from starting."

## Step 4: Connect to DevProfile
**Before:** start DevProfile, so `http://localhost:8081` opens. Make sure your skills are filled in there.
**Do:** make Google sign-in and profile loading work with the real DevProfile. Files: `DevProfileClient`, `JwtService`, `AccountController`.
**Don't:** change DevProfile's code. If it seems necessary, stop and ask.
**Check:**
- Sign in at `http://localhost:8082`. The page shows the number of skills from your DevProfile, and it is right.
- Stop DevProfile and refresh. You see "Can't reach DevProfile", not a blank page. Start it again and Try again works.

**Prompt:** "Do step 4 of PLAN.md only. First explain in 5 lines how JobHunt logs in through DevProfile. Then help me test it and fix what fails."

## Step 5: Real job sources
**Do:** test `JSearchSource` and `GreenhouseSource` with real data, without Gemini. Add a temporary signed-in endpoint `GET /api/dev/search?q=java developer&city=Bengaluru` that calls `JobSearchService`, and a temporary button that shows the result. Fix wrong fields, city names and missing companies. Both temporary parts are removed in step 6.
**Don't:** call Gemini, scrape websites, or print JSearch request headers in the log (they contain the key). JSearch's free plan has 200 requests a month: test with only a few searches.
**Check:**
- Both sources return real jobs, or you know why one returned none.
- Three job links open the right postings.
- No senior, lead or manager jobs appear with the limit at 1 year.

**Prompt:** "Do step 5 of PLAN.md only. Tell me your plan first."

## Step 6: First real agent search
**Do:** remove the temporary parts from step 5. Run one search with the real Gemini key and fix what fails in `GeminiClient`, `JobAgent` or `JobTools`.
**Don't:** raise the 12-step limit, or run many searches in a row. The free tier has limits, shown in Google AI Studio.
**Check:**
- A search for "Java developer" in Bengaluru ends with a summary and scored jobs.
- "What the agent did" shows search, read and score steps.
- With a wrong `GEMINI_API_KEY`, the page shows a clear message. Put the right key back afterwards. After changing `.env`, run `docker compose up -d`.

**Prompt:** "Do step 6 of PLAN.md only. First explain the agent loop in JobAgent.java with one example. Then we run one real search and read the steps together."

## Step 7: Check and improve the match quality
**Before:** open 10 scored jobs. For each, write in `docs/match-check.md`: was the skill list right, was the experience right, was the score fair?
**Do:** use those notes to improve the instructions in `JobAgent`, the tool descriptions in `JobTools`, or the points in `ScoreCalculator`. Change one thing at a time. Update the score tests if the points change.
**Don't:** let the AI choose the score itself.
**Check:** run the same search again and check 10 jobs. More of them are right than before. Write both numbers in `docs/match-check.md`; they are good to mention in an interview.
**Prompt:** "Do step 7 of PLAN.md only. Read docs/match-check.md. Tell me the most common mistake and one change to fix it."

## Step 8: Handle failures and limits
**Do:** check these cases and fix the bad ones:
- The Gemini limit is reached in the middle of a search. Jobs already scored stay saved.
- JSearch is down, its key is missing or the monthly limit is used up. The other source still works.
- The backend restarts during a search. That search is marked as stopped and a new one can start.
- Find jobs is pressed twice. Only one search runs.
- No jobs are found. The page says so clearly.

**Check:** you have tried at least three of these yourself.
**Prompt:** "Do step 8 of PLAN.md only. Go through the cases one by one. For each, show me how to test it before changing any code."

## Step 9: Frontend polish
**Do:** read `DESIGN.md` first. Look at the page with your real jobs at 375px, 768px and 1280px. Fix long titles, missing salary or company, empty views and slow loading.
**Don't:** new pages or new libraries.
**Check:** the full flow works in a phone-sized window, and hidden jobs stay hidden after a refresh.
**Prompt:** "Do step 9 of PLAN.md only. Read DESIGN.md first. I'll describe what looks wrong. Tell me your plan first."

## Step 10: Tests, README and GitHub
**Do:** add one test for each real bug fixed in steps 2 to 8 that has no test yet. Update the README and add two screenshots without personal data. Push to GitHub.
**Check:**
- `docker compose build backend` passes, which includes the tests.
- `git log --all -- .env` prints nothing, so your keys were never committed.
- A friend can follow the README.

**Prompt:** "Do step 10 of PLAN.md only. List the tests you want to add and wait for my OK."

## Step 11: Understand it and add it to your resume
One part per session. Ask Claude Code to explain the real file, then explain it back in 2 minutes:
1. `JobAgent`: the agent loop
2. `JobTools`: the four tools, and how bad input is refused
3. `DevProfileClient` and `JwtService`: one login for two apps
4. `JobSource`: why adding a new job site needs only one new class
5. `ScoreCalculator`: why Java calculates the score and not the AI
6. `RunService` and `RunStore`: background work and live progress

**Prompt:** "Explain <file> simply with one example. Then ask me 5 interview questions about it, one at a time, and correct my answers."

Put only features that work on your resume.

## Step 12: Deploy on Render (after step 10)
**Before:** the code is on GitHub. DevProfile is already live on Render.
**Do (Claude Code):** prepare the code the way DevProfile was deployed (commit d35a76c in D:\devprofile): frontend API address from `VITE_API_URL`, backend CORS for `FRONTEND_URL`, `server.port` from Render's `PORT`, low JVM memory, new variables in `.env.example`, and a "Deploy on Render" section in the README.
**Do (by hand):** a new free database for JobHunt, a backend web service (Docker, folder `backend`, health check `/api/health`), a frontend service, and JobHunt's Render address under Authorized JavaScript origins in Google Cloud Console.
**Backend variables:** `DB_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET` (the SAME value DevProfile uses on Render), `DEVPROFILE_URL` (DevProfile's Render backend address ending in `/api`), `GEMINI_API_KEY`, `JSEARCH_API_KEY`, `FRONTEND_URL`.
**Don't:** change DevProfile, or put keys in the code or the README.
**Check:**
- Sign in on the live JobHunt site with the same Google account as DevProfile, and your skills load.
- One search finishes with scored jobs.
- The README has the live link and says the first visit can be slow.

**Prompt:** "Prepare JobHunt for deployment on Render, the same way DevProfile was deployed (see D:\devprofile, commit d35a76c). Only read DevProfile, don't change it. Tell me your plan first."

## Later ideas (only after step 11)
- Daily automatic search
- Tailored resume and cover note
- More job sources

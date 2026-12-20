# JobHunt

Web app where a Gemini agent finds jobs using the user's DevProfile data, scores them and shows missing skills. Runs locally with Docker Compose. DevProfile is a separate app and must be running on http://localhost:8081.

## Stack
Java 21, Spring Boot 3 (Maven), Spring Security + JWT, Spring Data JPA, PostgreSQL, Gemini function calling over REST, React + Vite + Tailwind CSS (dark theme), Docker Compose.

## Layout
- `backend/` package `com.jobhunt`: agent (Gemini loop and tools), source (job sites), service, model, repo, dto, config, web
- `frontend/` src/pages, src/components, src/lib
- `PLAN.md` the steps. `DESIGN.md` the dark theme spec (frontend steps only).

## How to work (important)
- Do exactly ONE step of PLAN.md per session. Read only that step's section and "Where we are now", not the whole file.
- Before writing code, say in 3-5 lines what you will create or change, then wait for my OK.
- Never start the next step. When finished, stop and summarize in 5 lines.
- Read only the files the step needs. Do not scan the whole project.
- Keep changes small. No extra features, no refactoring files the step does not mention.
- Do not add dependencies the step does not list. Ask first.
- Build once at the end: `docker compose build backend` (runs the tests) or `npm run build` in `frontend/`. Fix only errors from your own change, except in steps 2 and 3.
- Keep replies short. No long explanations unless I ask.
- I am a beginner in Spring Boot and React. Add short comments on non-obvious code, and when I say "explain", explain simply with one example.
- Use Java records for DTOs. Entities use plain getters and setters (no Lombok).

## Never
- Never open, print or commit `.env`. Keep `.env.example` up to date, without real values.
- Never log JSearch request headers or full request details. The x-api-key header holds the key.
- Never change files in DevProfile.
- Never send the user's name, email or phone to Gemini.
- Never let the AI set the score. `ScoreCalculator` does that.
- Never scrape job sites. Use official APIs only.

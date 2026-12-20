# JobHunt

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
always give the same score: skills 60, experience 25, location 15.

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
- The AI decides which skills a job needs and can make mistakes. Read the posting before applying.
- JobHunt finds jobs. It never applies for you.

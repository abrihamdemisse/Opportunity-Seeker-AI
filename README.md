# Opportunity Seeker AI

Platform that helps students, graduates and early-career people discover opportunities, understand
requirements, see an explainable compatibility score, check separate eligibility and track applications.

This repository is the implementation of the *Opportunity Seeker AI — Software Requirements Specification
and Preliminary System Design* (Debre Birhan University, COSC3053 Advanced Programming).

- **Backend:** Java 21, Spring Boot 3.3, Spring Security (session + CSRF), Spring Data JPA, Flyway
- **Database:** PostgreSQL 16
- **Frontend:** server-hosted HTML, CSS and JavaScript (no build step)
- **Search:** approved search API (Exa)
- **AI extraction:** any OpenAI-compatible chat completions endpoint, with a deterministic fallback reader

## 1. Quick start

### Requirements

- Java 21 or newer
- Maven 3.9+
- PostgreSQL 14+

### 1.1 Create the database

```sql
CREATE USER opportunity WITH PASSWORD 'opportunity';
CREATE DATABASE opportunity_seeker OWNER opportunity;
```

Flyway creates all tables on first start. Older versions inserted sample fallback records;
migration `V8__remove_sample_data.sql` removes them, so no sample data remains.

### 1.2 Set environment variables

Copy `.env.example` to `.env` (or export the values in your shell):

| Variable | Purpose |
| --- | --- |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | PostgreSQL connection |
| `SEARCH_PROVIDER` | `exa` or `none` |
| `EXA_API_KEY` | Search provider key |
| `AI_ENABLED` | `true` to use AI extraction |
| `AI_BASE_URL`, `AI_API_KEY`, `AI_MODEL` | OpenAI-compatible AI endpoint |
| `PORT`, `APP_BASE_URL`, `COOKIE_SECURE` | Runtime settings |

Never commit keys. They are read from the environment only (NFR-03).

### 1.3 Run

```bash
mvn spring-boot:run
```

Open <http://localhost:8080>. The server uses the `PORT` environment variable when it is set; run with
`PORT=8080` to force port 8080.

### 1.3.1 Run in VS Code

Use the project-local Java 21, Maven and PostgreSQL in `.tools`:

1. Open the project folder in VS Code.
2. Press `Ctrl+Shift+P`, type **Tasks: Run Task**, and choose **Start Opportunity Seeker (DB + app)**.
   The task starts PostgreSQL when it is not running, then starts the app on port 8080.
3. Open <http://localhost:8080>.

Press `Ctrl+C` in the task terminal to stop the app. PostgreSQL keeps running. To stop it, run the
task **Stop database** (or `scripts/stop-db.ps1`).

The task calls `scripts/start.ps1`. Change the settings in that file to enable live search or AI
(`SEARCH_PROVIDER`, `EXA_API_KEY`, `AI_ENABLED`, and so on).

### 1.3.2 Start and stop the full project

This starts the database and the app together, and stops both.

**Start**

1. Open the project folder in VS Code.
2. Press `Ctrl+Shift+P`, type **Tasks: Run Task**, and choose **Start Opportunity Seeker (DB + app)**.
3. Wait until the log shows the app started, then open <http://localhost:8080>.

Without VS Code, run the same script in PowerShell from the project folder:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File scripts/start.ps1
```

The script starts the local PostgreSQL in `.tools` when it is not running. Then it starts the app on
port 8080.

**Stop**

1. Stop the app: press `Ctrl+C` in the task terminal (or in the PowerShell window).
2. Stop the database: press `Ctrl+Shift+P`, type **Tasks: Run Task**, and choose **Stop database**.
   Without VS Code, run:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File scripts/stop-db.ps1
```

The app and the database are now stopped. When you start the app alone with `mvn spring-boot:run`
(section 1.3), `Ctrl+C` stops only the app. To stop your own PostgreSQL service, use your system tools.

## 2. Configuration notes

### 2.1 Search provider

The backend calls a search API and never scrapes search-engine result HTML (SRS 10.1).

- **Exa:** `SEARCH_PROVIDER=exa`, `EXA_API_KEY=...`
- **None:** `SEARCH_PROVIDER=none`. The search endpoint then returns a controlled
  `SEARCH_PROVIDER_NOT_CONFIGURED` error (HTTP 503) and the stored sample records stay available.

### 2.2 AI extraction

`AI_BASE_URL` must expose `POST {baseUrl}/chat/completions` and accept `response_format: json_object`
(for example OpenAI, Groq, together.ai or a local gateway).

Free providers that need no credit card (sign up, paste the key into `AI_API_KEY`):

| Provider | Base URL | Model | Sign up |
| --- | --- | --- | --- |
| Groq | `https://api.groq.com/openai/v1` | `openai/gpt-oss-20b` (or `openai/gpt-oss-120b`) | https://console.groq.com |
| Google Gemini | `https://generativelanguage.googleapis.com/v1beta/openai/` | `gemini-2.5-flash` | https://aistudio.google.com/apikey |
| OpenRouter | `https://openrouter.ai/api/v1` | `openrouter/free` (or any `:free` model) | https://openrouter.ai/keys |

The project defaults to Groq. Set `AI_ENABLED=false` to use only the deterministic fallback reader.

When the AI is disabled, unavailable or returns unusable JSON, the deterministic fallback reader extracts
what the page states and marks the record `PARTIAL`. All AI output is validated before storage; missing
values stay unknown.

### 2.3 Page retrieval

Page retrieval has a connect timeout of 5 seconds, a read timeout of 10 seconds (`app.fetch`), a size cap
of 600 kB and a descriptive user agent. Pages that block access, time out or return non-HTML are stored
with their snippet and marked `UNREACHABLE` / `PARTIAL` instead of breaking the search.

## 3. How the workflow works

1. The user submits a query and optional filters.
2. The backend validates the input and calls the configured search API.
3. Results are normalized (tracking parameters and fragments removed) and obvious duplicates dropped.
4. Up to `app.fetch.max-pages-per-search` pages are retrieved with a timeout and size limit.
5. The AI (or the fallback reader) extracts structured fields into a fixed schema.
6. The backend validates every value, keeps unknown fields null and stores the source URL, snippet,
   retrieval time, access status and extraction status.
7. The matching engine scores compatibility; the eligibility checker assesses mandatory conditions separately.
8. The interface shows the score with matched, mismatched and unknown criteria, the source link and the
   eligibility result.

## 4. Matching and eligibility rules

Compatibility is deterministic (no AI in the calculation):

```
Compatibility (%) = matched applicable criteria / total applicable criteria × 100
```

Every criterion has equal weight. A criterion is applicable only when both sides state enough information.
Unknown criteria are excluded from the denominator, so missing data never lowers a score. If no criterion
can be compared, the result is **Insufficient information** with no numeric score.

| Criterion | Comparison |
| --- | --- |
| Skills | Profile skills against required (or preferred) opportunity skills. A match occurs when at least one stated required skill is in the profile. |
| Education | Profile education rank against the stated required rank. |
| Experience | Years of experience, or the experience-level ladder, against the stated requirement. |
| Location | Profile location against the opportunity location; not applicable to remote records. |
| Work mode | Preferred mode against the stated mode; hybrid satisfies either preference. |
| Opportunity type | Preferred types against the opportunity category. |
| Interests | Profile interests appearing in the title, description or field of study. |
| Availability | Available hours per week against the stated weekly commitment. |

Levels: 80–100 % High, 50–79 % Medium, 0–49 % Low. Scores are **not** acceptance probabilities.

Eligibility is separate and mandatory-only: **Eligible** (all stated mandatory conditions met),
**Not eligible** (a confirmed condition fails) or **Needs verification** (a condition is unknown, or the
source states none). A high score never overrides a failed mandatory condition.

## 5. REST API

Public: browsing, details, search, vocabulary, authentication endpoints.

| Method | Endpoint | Purpose |
| --- | --- | --- |
| GET | `/api/auth/csrf` | CSRF token for state-changing requests |
| POST | `/api/auth/register` | Create an account (individual or organization) |
| POST | `/api/auth/login` | Sign in |
| POST | `/api/auth/logout` | Sign out |
| GET | `/api/auth/me` | Current session (401 for guests) |
| GET, PUT | `/api/profile` | Individual profile |
| GET, PUT | `/api/organization-profile` | Organization profile |
| POST | `/api/search` | Live opportunity search |
| GET | `/api/for-you` | Today's saved "For you" list (builds it once per day) |
| POST | `/api/for-you/refresh` | Search again today, skipping records already shown today |
| GET | `/api/opportunities` | Browse stored records with a live match for signed-in users (`query`, `type`, `location`, `mode`, `deadlineBefore`, `page`, `size`) |
| GET | `/api/opportunities/{id}` | Opportunity details |
| POST | `/api/opportunities/{id}/match` | Calculate and store match and eligibility |
| POST | `/api/saved-opportunities` | Save an opportunity |
| GET | `/api/saved-opportunities` | List saved opportunities |
| GET, PATCH, DELETE | `/api/saved-opportunities/{id}` | Read, change status, remove |
| POST | `/api/saved-opportunities/{id}/notes` | Add a private note |
| PATCH, DELETE | `/api/saved-opportunities/{id}/notes/{noteId}` | Edit or delete a private note |
| GET | `/api/vocabulary` | Controlled vocabularies |

Authentication is a server session with an HttpOnly cookie. Sign-in and registration also return an
`authToken`. The web client stores it and sends it in the `X-Auth-Token` header. This keeps the user
signed in when the browser blocks the session cookie, for example inside an embedded preview frame.

State-changing requests must send the CSRF token from `/api/auth/csrf` in the header returned by that
endpoint. A request that sends `X-Auth-Token` or `X-Requested-With` needs no CSRF token, because another
site cannot add a custom header without a CORS pre-flight. Authorization is enforced in the backend for
every private record.

Errors use a stable shape:

```json
{"code": "VALIDATION_ERROR", "message": "Some fields are not valid.", "fieldErrors": {"email": "Enter a valid email address."}}
```

## 6. Project structure

```
src/main/java/com/dbu/opportunityseeker
├── config          application properties, HTTP clients
├── domain          entities, enums, Spring Data repositories
├── service         profile, discovery, extraction, matching, eligibility, saved records
├── integration     search providers, page fetcher, AI extraction client
├── security        session security, CSRF, current user, password hashing
├── util            URL normalization, text helpers, education scale
├── web             REST controllers and DTOs
└── error           controlled error handling
src/main/resources
├── db/migration    Flyway schema and sample data
├── static          HTML, CSS, JavaScript interface
└── application.yml
```

## 7. Tests

```bash
mvn test
```

Unit tests cover deterministic matching, eligibility aggregation, extraction validation, deadline rules and
URL normalization / duplicate detection. Tests use an in-memory database; no provider keys are needed.

## 8. Deployment

1. Provision PostgreSQL and set `DB_URL`.
2. Set the provider keys and `AI_*` values as secrets in the hosting environment.
3. Set `APP_BASE_URL` and `COOKIE_SECURE=true` behind HTTPS.
4. Build with `mvn clean package` and run `java -jar target/opportunity-seeker-ai-1.0.0.jar`.
5. Flyway applies the schema automatically. Back up the database on a schedule.

## 9. Assumptions and limitations

- Live discovery depends on the search provider, its quota and indexed-page quality.
- Some pages block automated access; those records are stored with snippet text and marked partial.
- AI extraction can be inaccurate. Source review is required; no listing is guaranteed to stay open.
- No automatic application submission, payments, notifications or recruitment features.
- Sample records were removed; only live search results and records you create are shown.

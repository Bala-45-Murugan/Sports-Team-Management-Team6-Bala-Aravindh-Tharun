# Sports Team Management System  —  *By Bala*

A Spring Boot Java app with **H2 database (file-based, auto-created)**, **HTML frontend**, and **email-based admin approval** for sensitive actions (add/delete player & team).

## Features
- Add / Delete Player and Team (require admin email approval)
- View Players, View Teams
- Match Schedule
- **Match Results** – dedicated tab with a "Record Result" form
- Auto-computed Points Table (3 for win, 1 for draw)
- `pending_requests` table tracks every approval flow
- Robust exception handling – the app never crashes on bad input
- Reads incoming admin replies via **IMAP** and parses Yes/No automatically

## Tech Stack
- Java 17 + Spring Boot 3.3
- H2 (file-based, persisted to `./data/sportsdb`)
- Spring Data JPA
- Spring Boot Mail (SMTP send) + Jakarta Mail (IMAP read)
- Static HTML/JS frontend served from `/`

## Setup

1. **Install** Java 17+ and Maven 3.8+.

2. **Set the email environment variables** before running.

   PowerShell (Windows):
   ```powershell
   $env:MAIL_USERNAME="tribal2006chief@gmail.com"
   $env:MAIL_PASSWORD="uinbjogwarivjgzg"
   $env:MAIL_RECEIVER="bala2006rohit45@gmail.com"
   ```

   Bash (macOS/Linux):
   ```bash
   export MAIL_USERNAME="tribal2006chief@gmail.com"
   export MAIL_PASSWORD="uinbjogwarivjgzg"
   export MAIL_RECEIVER="bala2006rohit45@gmail.com"
   ```

   `MAIL_PASSWORD` must be a **Gmail App Password** (16 chars, no spaces) – generate one at <https://myaccount.google.com/apppasswords>.

   To run without email entirely set `MAIL_ENABLED=false`; you'll still be able to approve/reject from the **Pending Requests** tab.

3. **Run:**
   ```bash
   mvn spring-boot:run
   ```
   or build a jar:
   ```bash
   mvn clean package
   java -jar target/sports-team-manager-1.0.0.jar
   ```

4. Open **<http://localhost:8080/>**
   H2 console: **<http://localhost:8080/h2-console>** (JDBC URL `jdbc:h2:file:./data/sportsdb`, user `sa`, no password)

## Database

H2 is created automatically on first run inside `./data/`. Tables:

| Table | Purpose |
| --- | --- |
| `teams` | team info + W/D/L/Points |
| `players` | players linked to a team |
| `matches` | scheduled & completed matches with scores |
| `pending_requests` | every admin-approval workflow (`request_id`, `action_type`, `entity_type`, `status`, payload, token, timestamps) |

## Approval Flow

1. UI action (Add/Delete) → row inserted in `pending_requests` with status **PENDING**.
2. Email sent to `MAIL_RECEIVER` with subject like:
   `[APPROVAL #42 token:ab12cd34ef] Add team: Lakers`
3. Admin **replies** with `Yes` (approve) or `No` (reject). Keep the subject line intact.
4. Every 30 s the app polls the IMAP inbox, finds the request by token, and:
   - **Yes** → executes the action, marks **APPROVED**, sends a confirmation email.
   - **No**  → marks **REJECTED**, sends a confirmation email.
   - No / unknown reply → stays **PENDING**.
5. The **Pending Requests** tab in the UI shows live status and provides manual Approve/Reject buttons (for testing / fallback).

## Bug Fixes
- **Team delete crash** – matches referencing the deleted team are detached (FK set null) and players are detached, so JPA no longer throws constraint violations.
- **Global exception handler** – every uncaught error is converted to a JSON response; the app never terminates on user input.
- **Validation** on all request DTOs (`@NotBlank`, `@NotNull`).
- **Email failures are non-fatal** – the request still lands in `pending_requests` and can be resolved manually from the UI.

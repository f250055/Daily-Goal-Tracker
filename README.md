# Daily Goal Tracker

Backend REST API for a daily goal-tracking and accountability app built with **Java 17**, **Spring Boot 4**, **PostgreSQL**, **Spring Mail**, and **GitHub Actions**.

It enforces morning planning discipline with a **9:00 AM PKT (`Asia/Karachi`) lock-in cutoff**, tracks active streaks and a 30-day completion wall, unlocks milestone achievements automatically, and sends nightly HTML summary emails via a scheduled GitHub Actions workflow.

---

## Features

- **Time-Windowed Task Planning:** Creating tasks via `POST /tasks` is only allowed before **09:00 AM PKT**, and editing tasks via `PATCH /tasks/{id}/update` is restricted to the current day.
- **Streak & Consistency Wall:** Computes total, completed, pending, completion rate, active streak (up to 365 days), and a multi-day status matrix (`PERFECT`, `PARTIAL`, `MISSED`, `NONE`).
- **Automated Achievement System:** Automatically seeds 13 achievements on startup (`AchievementSeeder`) across four types:
  - **Milestone:** 5, 10, 50, 100, 200, and 500 completed tasks
  - **Streak:** 3, 7, and 30 consecutive perfect days
  - **Category Milestone:** 20 completed tasks in `STUDY`, `ASSIGNMENT`, or `PROJECT`
  - **Priority Milestone:** 15 completed `HIGH` priority tasks
- **Nightly Email Summaries:** Runs on a daily **GitHub Actions cron** (`0 19 * * *` UTC / midnight PKT) using the `github` Spring profile (`DailySummaryRunner`) to generate and email an HTML digest of the previous day's tasks.
- **Protected Manual Trigger:** Admin endpoint (`POST /admin/generate-summary`) protected by an `X-API-Key` header.
- **Automated Tests:** JUnit test coverage for controllers and services (`TaskControllerTest`, `AchievementControllerTest`, `AdminControllerTest`, `EmailServiceTest`, `AchievementSeederTest`).

---

## Tech Stack

- **Language & Framework:** Java 17, Spring Boot 4.1.0 (Web MVC, Data JPA, Mail, DevTools)
- **Database:** PostgreSQL (Neon serverless)
- **Automation:** GitHub Actions (`.github/workflows/daily-email.yml`)
- **Build Tool:** Maven (with Maven Wrapper `mvnw` / `mvnw.cmd`)
- **Testing:** Spring Boot Test (Web MVC & Data JPA)

---

## API Endpoints

### Tasks (`/tasks`)

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/tasks` | Create a new task *(allowed only before 09:00 AM PKT; requires `description`, `priority`, `category`)* |
| `GET` | `/tasks` | List all tasks |
| `GET` | `/tasks/{id}` | Fetch a task by ID |
| `GET` | `/tasks?date=YYYY-MM-DD` | Filter tasks by `taskDate` |
| `PATCH` | `/tasks/{id}` | Toggle a task's completion status |
| `PATCH` | `/tasks/{id}/update` | Update task fields *(current day in PKT only)* |
| `GET` | `/tasks/stats` | Returns `total`, `completed`, `pending`, `completionRate`, and `currentStreak` |
| `GET` | `/tasks/wall?days=30` | Returns a daily status array (`PERFECT`, `PARTIAL`, `MISSED`, `NONE`) |
| `DELETE` | `/tasks/{id}` | Delete a task by ID |

### Achievements (`/achievements`)

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/achievements` | Checks unlock criteria, unlocks any newly earned badges, and returns `{ achievements, newlyUnlocked }` |

### Admin (`/admin`)

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/admin/generate-summary` | Sends yesterday's HTML summary email *(requires `X-API-Key` header matching `ADMIN_API_KEY`)* |

---

## Data Model Enums

- **`Priority`:** `HIGH`, `MEDIUM`, `LOW`
- **`Category`:** `ASSIGNMENT`, `QUIZ`, `PROJECT`, `STUDY`, `PERSONAL`, `OTHER`
- **`AchievementType`:** `STREAK`, `MILESTONE`, `CATEGORY_MILESTONE`, `PRIORITY_MILESTONE`

---

## Configuration & Environment Variables

Set these environment variables locally or as **GitHub Actions secrets**:

| Variable | Purpose |
|---|---|
| `DB_USERNAME` | PostgreSQL database username |
| `DB_PASSWORD` | PostgreSQL database password |
| `MAIL_USERNAME` | Gmail SMTP sender/recipient email address |
| `MAIL_PASSWORD` | Gmail SMTP app password |
| `ADMIN_API_KEY` | Secret key checked against the `X-API-Key` header |
| `PORT` | Optional server port (defaults to `8080`) |

---

## Running Locally

```bash
# 1. Clone the repository
git clone https://github.com/f250055/Daily-Goal-Tracker.git
cd Daily-Goal-Tracker

# 2. Export the required environment variables, then start the API
./mvnw spring-boot:run
```

On Windows PowerShell:

```powershell
.\mvnw.cmd spring-boot:run
```

### Run the Daily Summary Job Manually

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=github
```

### Run Tests

```bash
./mvnw test
```

---

## Project Structure

```text
Daily-Goal-Tracker/
├── .github/workflows/daily-email.yml   # Scheduled nightly email job (cron: 0 19 * * *)
├── pom.xml                             # Maven dependencies & Spring Boot 4.1.0 setup
├── src/main/java/com/aliabullah/dailygoaltracker/
│   ├── DailygoaltrackerApplication.java
│   ├── controller/                     # Task, Achievement & Admin REST controllers
│   ├── model/                          # Task, Achievement & enums (Priority, Category, AchievementType)
│   ├── repos/                          # Spring Data JPA repositories
│   └── service/                        # AchievementSeeder, DailySummaryRunner & EmailService
├── src/main/resources/
│   └── application.properties          # PostgreSQL, SMTP & server config
└── src/test/java/                      # Controller & service test suites
```

---

## Author

**Mohammad Ali Abdullah** (`25F-0055`) — BS Artificial Intelligence, FAST-NUCES (Chiniot-Faisalabad Campus)  
GitHub: [github.com/f250055](https://github.com/f250055)

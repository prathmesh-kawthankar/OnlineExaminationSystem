# OnlineExaminationSystem

A full-stack **Online Examination System** built with Java (JDK 25), Jakarta Servlets (6.0), JSP (3.1), JDBC, MySQL 8.0, and Bootstrap 5 following a strict Model-View-Controller (MVC) architecture.

---

## Project Overview

OnlineExaminationSystem enables institutions and educators to manage MCQ question banks, schedule and publish timed examinations, conduct secure online assessments, automatically evaluate submissions, and analyze student results and performance.

## Features Implemented

### Administrator Portal
- **Secure Authentication & Session Management:** BCrypt password verification (`jBCrypt`), session fixation prevention, `HttpOnly` session cookies, no-cache headers, and `AdminAuthFilter`.
- **One-Time Initial Admin Setup:** Local CLI utility (`InitialAdminSetup`) that safely creates the very first administrator account using masked console input and refuses duplicate initialization.
- **Live Admin Dashboard:** Real-time statistics from MySQL (students, active/total questions, published/draft/closed exams, attempts, completed attempts, pending evaluations).
- **Question Bank Management:** Full CRUD, subject/category & difficulty filters, parameterized search, pagination, safe delete checks, archival/restoration, and copy-on-edit versioning to preserve historical results.
- **Exam Creation & Management:** Schedule windows, positive duration limits, flexible marking (per-question or fixed marks + negative marking), transactional question assignment, `DRAFT`/`PUBLISHED`/`CLOSED` lifecycle enforcement.
- **Results, Analytics & CSV Export:** Search/filter/sort results, participant/average/high/low/pass-rate analytics, question-level accuracy breakdown, read-only attempt inspection, and formula-injection-safe CSV export.
- **Student Directory:** Search registered students and inspect each student's complete exam history without destructive deletion.

### Student Portal
- **Registration & Login:** Server-side validation, duplicate email/username checks, BCrypt password hashing, `StudentAuthFilter`, and session isolation from admin authentication.
- **Available Examinations & Instructions:** Displays `PUBLISHED` exams (including currently open and upcoming scheduled windows) with explicit instruction confirmation before starting.
- **Timed Examination Interface:** Server-authoritative expiry (`expires_at`), visual countdown timer with auto-submission, Previous/Next/Palette navigation, immediate AJAX answer auto-save, and atomic/idempotent submission.
- **Automatic Evaluation & Results:** Server-side transactional scoring (including negative marking and unanswered handling), immutable question/answer snapshots, result summary, answer review (unlocked only after submission), and result history.

---

## Technology Stack

| Layer | Technology |
| --- | --- |
| Language | Java (JDK 25) |
| Build Tool | Apache Maven 3.10.3 |
| Application Server | Apache Tomcat 10.1 (Jakarta EE 10) |
| Backend | Jakarta Servlets (6.0), JSP (3.1), JDBC |
| Security | jBCrypt (BCrypt), `CsrfFilter` synchronizer tokens, `AdminAuthFilter`, `StudentAuthFilter` |
| Database | MySQL 8.0 (`mysql-connector-j:8.4.0`) |
| Frontend | HTML5, CSS3, Bootstrap 5, JavaScript |
| Testing | JUnit Jupiter 6.1.3, Mockito 5.24.0 |
| Packaging | WAR (`target/OnlineExaminationSystem.war`) |

---

## Prerequisites

- **Java Development Kit:** JDK 25 (`java -version`, `javac -version`)
- **Build Tool:** Apache Maven 3.10.3+ (`mvn -version`)
- **Application Server:** Apache Tomcat 10.1.x
- **Database Server:** MySQL 8.0 (`MySQL80` service running on port `3306`)
- **Version Control:** Git (`git --version`)

---

## Database Setup & Migration Order

### Option A — Fresh Database Setup
Run [database/schema.sql](database/schema.sql), which includes the full up-to-date schema for all 7 tables:
```powershell
Get-Content database\schema.sql | & "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p
```

### Option B — Applying Incremental Schema Migrations
If you initialized from an earlier base schema, run the versioned migrations in exact numerical order:
1. [database/migrations/002_add_student_username.sql](database/migrations/002_add_student_username.sql)
2. [database/migrations/003_question_bank_enhancements.sql](database/migrations/003_question_bank_enhancements.sql)
3. [database/migrations/004_exam_management.sql](database/migrations/004_exam_management.sql)
4. [database/migrations/005_student_exam_attempts.sql](database/migrations/005_student_exam_attempts.sql)
5. [database/migrations/006_evaluation_and_results.sql](database/migrations/006_evaluation_and_results.sql)

---

## External Database Configuration

`com.exam.util.DBConnection` never hardcodes passwords. Configure credentials using **either**:

- **Environment variables:**
  ```powershell
  $env:DB_URL = "jdbc:mysql://localhost:3306/online_examination_system?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
  $env:DB_USER = "YOUR_MYSQL_USERNAME"
  $env:DB_PASSWORD = "YOUR_MYSQL_PASSWORD"
  ```
- **External properties file outside Git:**
  Copy [config/db.properties.example](config/db.properties.example) to `%USERPROFILE%\.oes\db.properties` (Windows), `~/.oes/db.properties` (Linux/macOS), `${catalina.base}/conf/oes-db.properties`, or set `OES_DB_CONFIG` / `-Does.db.config=...`, and replace the placeholder credentials.

---

## Build, Initial Admin Setup & Tomcat Deployment

1. **Run all automated tests and package the WAR:**
   ```bash
   mvn clean test
   mvn package
   ```
   Output WAR: `target/OnlineExaminationSystem.war`

2. **Initialize the first administrator account (one-time, local interactive console):**
   ```powershell
   java -cp "target\classes;target\OnlineExaminationSystem\WEB-INF\lib\*" com.exam.util.InitialAdminSetup
   ```

3. **Deploy to Apache Tomcat 10.1:**
   ```powershell
   Copy-Item "target\OnlineExaminationSystem.war" "C:\apache-tomcat-10.1.36\webapps\OnlineExaminationSystem.war" -Force
   & "C:\apache-tomcat-10.1.36\bin\startup.bat"
   ```

4. **Application URL & Default Routes:**
   - Landing Page: `http://localhost:8080/OnlineExaminationSystem/`
   - Admin Login / Dashboard: `/admin/login`, `/admin/dashboard`
   - Admin Modules: `/admin/questions`, `/admin/exams`, `/admin/students`, `/admin/results`
   - Student Register / Login / Dashboard: `/student/register`, `/student/login`, `/student/dashboard`
   - Student Modules: `/student/exams`, `/student/results`

---

## Security & Troubleshooting Notes

- **Security:** All SQL queries use `PreparedStatement`; user-controlled output is escaped via `HtmlEscapeUtil`; passwords use BCrypt (`jBCrypt` work factor `12`); protected JSPs live under `/WEB-INF/views/`; authenticated POST/AJAX actions are guarded by `CsrfFilter` synchronizer tokens; error pages in `web.xml` suppress stack traces and internal SQL details.
- **Database Connection Errors:** Confirm `MySQL80` is running on port `3306`, verify `%USERPROFILE%\.oes\db.properties` uses `db.user=root` (without `@localhost`), and confirm Tomcat runs under the user profile containing `.oes\db.properties` (or place `oes-db.properties` in Tomcat `conf/`).
- **403 CSRF Error:** Refresh the page in the browser so the session CSRF cookie (`OES-CSRF-TOKEN`) is synchronized before submitting a form.

# OnlineExaminationSystem

A web-based **Online Examination System** built with Java (JDK 25), Jakarta Servlets, JSP, JDBC, MySQL 8.0, and Bootstrap 5 following the Model-View-Controller (MVC) architectural pattern.

---

## Project Overview

OnlineExaminationSystem provides a structured platform for educational institutions and training organizations to conduct computer-based examinations over the web. The application cleanly separates presentation (JSP + Bootstrap 5), request handling (Jakarta Servlets), business logic (Services), and persistence (JDBC DAOs).

## Project Objectives

- Build a clean, maintainable Java web application using standard Jakarta EE APIs without heavy frameworks.
- Enforce strict MVC separation across controllers, services, models, DAOs, filters, and protected JSP views.
- Provide secure authentication with BCrypt password hashing and role-based access control.
- Deliver a responsive, accessible user interface using Bootstrap 5.

## Features Planned

- **Authentication & Security:** Student registration, student login, admin login, BCrypt password hashing, and session-based authorization filters.
- **Admin Module:** Manage subjects/courses, create and configure exams, manage question banks, and review student performance.
- **Student Module:** View available exams, attempt timed examinations, submit answers, and view instant results and score history.
- **Result & Reporting:** Automated grading via JDBC transactions and detailed score breakdowns.

## Technology Stack

| Layer | Technology |
| --- | --- |
| Language | Java (JDK 25) |
| Build Tool | Apache Maven 3.10.3 |
| Application Server | Apache Tomcat 10.1 (Jakarta EE 10) |
| Backend | Jakarta Servlets (6.0), JSP (3.1), JDBC |
| Security | jBCrypt (BCrypt password hashing) |
| Database | MySQL 8.0 (MySQL Connector/J) |
| Frontend | HTML5, CSS3, Bootstrap 5, JavaScript |
| Architecture | MVC (Model-View-Controller) |
| Packaging | WAR (`OnlineExaminationSystem.war`) |

## Project Structure

```text
online-examination-system/
├── pom.xml
├── README.md
├── .gitignore
└── src/
    └── main/
        ├── java/
        │   └── com/exam/
        │       ├── controller/   # Jakarta Servlet controllers
        │       ├── model/        # Domain entities / POJOs
        │       ├── dao/          # JDBC Data Access Objects
        │       ├── service/      # Business logic layer
        │       ├── filter/       # Authentication & encoding filters
        │       └── util/         # Database & security utilities
        └── webapp/
            ├── WEB-INF/
            │   ├── web.xml       # Deployment descriptor (Jakarta EE 10)
            │   └── views/        # Protected JSP views (not directly accessible)
            ├── admin/            # Admin portal resources
            ├── student/          # Student portal resources
            ├── assets/
            │   ├── css/          # Custom stylesheets
            │   ├── js/           # Client-side scripts
            │   └── images/       # Static image assets
            └── index.jsp         # Application landing page
```

## Prerequisites

Ensure the following software is installed and available on your system:

- **Java Development Kit:** JDK 25
- **Build Tool:** Apache Maven 3.10.3+
- **Servlet Container:** Apache Tomcat 10.1.x
- **Database Server:** MySQL 8.0
- **Version Control:** Git

## Installation Instructions

1. **Clone the repository**
   ```bash
   git clone <repository-url>
   cd "online examinaton system"
   ```
2. **Verify installed tools**
   ```bash
   java -version
   javac -version
   mvn -version
   git --version
   ```
3. **Configure local database credentials (upcoming milestones)**
   - Keep database connection files (`db.properties`, `.env`, etc.) local and untracked; they are excluded via `.gitignore`.

## How to Build with Maven

Run the following Maven commands from the project root:

```bash
mvn clean
mvn validate
mvn package
```

Upon successful build, the deployable WAR archive is generated at:

```text
target/OnlineExaminationSystem.war
```

## How to Deploy on Apache Tomcat 10.1

1. Build the WAR file using `mvn clean package`.
2. Copy `target/OnlineExaminationSystem.war` into your Tomcat `webapps/` directory (e.g., `C:\apache-tomcat-10.1.36\webapps\`).
3. Start Apache Tomcat:
   - Windows: `C:\apache-tomcat-10.1.36\bin\startup.bat`
   - Linux/macOS: `./bin/startup.sh`
4. Open a browser and navigate to:
   ```text
   http://localhost:8080/OnlineExaminationSystem/
   ```

## License

This project is developed as an academic and portfolio application.

# Student Feedback Portal — DevOps CI/CD Project

A Java web application that collects student feedback and ratings, built and deployed
through a complete CI/CD pipeline: **Git → Maven → JUnit → Jenkins → Apache Tomcat**,
with a health-check verification stage and a tested rollback procedure.

The application itself is deliberately simple — plain Java servlets, no framework — so the
focus stays on the DevOps workflow around it: version control, automated build, automated
tests, artifact archiving, deployment, verification and rollback.

## What the application does

| Page | URL | Description |
|------|-----|-------------|
| Landing | `/` (`index.jsp`) | Welcome page with links to every section |
| Home | `/home` | Overview with total feedback count and average rating |
| Give Feedback | `/feedback` | Form (name, email, rating 1–5, message) with validation |
| View Feedback | `/feedback-list` | Table of all feedback, newest first, with average rating |
| Health | `/health` | Plain-text `OK` plus status details — used by the pipeline verify stage |

Features:

- Server-side validation: name required, email must contain `@` and `.`, rating 1–5,
  message at least 5 characters. Invalid submissions return to the form with error messages.
- All user input is HTML-escaped before rendering (XSS protection).
- Feedback is stored in a thread-safe in-memory store, pre-loaded with 5 sample entries.
- Sample dataset of 30 feedback rows in `data/sample-feedback.csv`.

## Architecture

```
 Developer
    |
    |  git push (feature branch -> pull request -> main)
    v
 +--------+      webhook / poll      +------------------+
 |  Git   | -----------------------> |     Jenkins      |  port 8080
 | (repo) |                          |  declarative     |
 +--------+                          |  pipeline        |
                                     +--------+---------+
                                              |
              +-------------------------------+-------------------------------+
              |        |        |        |        |        |        |        |
           Checkout  Build    Test    Package  Archive  Deploy   Verify
           (git)   (compile) (JUnit)   (WAR)   (artifact)  |     (curl
                                                           |      /health)
                                                           v
                                                  +------------------+
                                                  |  Apache Tomcat   |  port 8081
                                                  |  student-        |
                                                  |  feedback-portal |
                                                  |  .war            |
                                                  +--------+---------+
                                                           |
                                                           v
                                                        Browser
```

Request flow inside the application:

```
Browser -> Tomcat -> @WebServlet mapping
                        /home           -> HomeServlet          -> FeedbackService
                        /feedback       -> FeedbackServlet      -> FeedbackService (validate + store)
                        /feedback-list  -> FeedbackListServlet  -> FeedbackService (list + average)
                        /health         -> HealthServlet        -> FeedbackService (count + average)
```

See [docs/architecture.md](docs/architecture.md) for details.

## Tech stack

| Layer | Technology | Version |
|-------|------------|---------|
| Language | Java | 17 (LTS) |
| Web API | Jakarta Servlet | 6.0.0 |
| Build tool | Maven | 3.9.x |
| Unit tests | JUnit Jupiter | 5.10.2 |
| CI/CD | Jenkins (declarative pipeline) | LTS |
| App server | Apache Tomcat | 10.1.x |
| Version control | Git | — |
| OS | Ubuntu | 22.04 / 24.04 |

## How to build, run and deploy

### Prerequisites

JDK 17, Maven, Git, Jenkins and Tomcat 10. Full installation commands are in
[docs/setup-guide.md](docs/setup-guide.md). Ports used: **Jenkins 8080**, **Tomcat 8081**.

### Build and test with Maven

```bash
mvn clean compile     # compile only
mvn test              # run unit tests (reports in target/surefire-reports/)
mvn package           # build target/student-feedback-portal.war
```

### Run the full pipeline locally (without Jenkins)

```bash
./scripts/run-pipeline.sh
```

This runs the same stages as Jenkins — build, test, package, archive the WAR into
`artifacts/` with a timestamp and git hash, deploy to Tomcat, and verify `/health`.
Tool locations can be overridden with `JAVA_HOME`, `MAVEN_HOME`, `TOMCAT_HOME` and
`TOMCAT_PORT` environment variables.

### Deploy through Jenkins

1. Create a Pipeline job pointing at this repository (see the setup guide).
2. Configure tools named `JDK17` and `Maven3` in Jenkins global tool configuration.
3. Click **Build Now** — the pipeline checks out, builds, tests, packages, archives,
   deploys to Tomcat and verifies the health endpoint automatically.

### Manual deployment

```bash
mvn package -DskipTests
cp target/student-feedback-portal.war "$TOMCAT_HOME/webapps/"
"$TOMCAT_HOME/bin/startup.sh"
curl -f http://localhost:8081/student-feedback-portal/health
```

Then open <http://localhost:8081/student-feedback-portal/> in a browser.

## Branching strategy

- `main` — stable, deployable code. The Jenkins pipeline deploys from `main`.
- `feature/<short-name>` — one branch per feature or fix, e.g. `feature/feedback-form-validation`.
- Changes reach `main` through a pull request after review; direct commits to `main` are avoided.
- Every merge to `main` triggers the pipeline, so `main` is always verified by tests
  and a health check before it is considered deployed.

## Pipeline stages

| # | Stage | What happens | Fails the build when |
|---|-------|--------------|----------------------|
| 1 | Checkout | Source pulled from Git | Repository unreachable |
| 2 | Build | `mvn clean compile` | Compilation error |
| 3 | Test | `mvn test`, JUnit reports published | Any test fails |
| 4 | Package | `mvn package -DskipTests` creates the WAR | Packaging error |
| 5 | Archive | WAR stored as a Jenkins build artifact | — |
| 6 | Deploy to Tomcat | Tomcat stopped, WAR copied to `webapps/`, Tomcat started | Tomcat path wrong / copy fails |
| 7 | Verify | `curl -f /health` retried for up to ~60 seconds | App does not come up healthy |

On failure, the pipeline prints rollback instructions. See
[docs/rollback-runbook.md](docs/rollback-runbook.md).

## Rollback

Every successful run archives its WAR (Jenkins artifacts, and `artifacts/` locally with
timestamp + git hash in the name), so the previous working version is always available.

```bash
./scripts/rollback.sh            # redeploys the previous archived WAR and verifies health
./scripts/rollback.sh artifacts/student-feedback-portal-20261201-103000-a1b2c3d.war
```

## Folder structure

```
devops-ci-cd-project/
├── pom.xml                     Maven build definition (WAR, Java 17)
├── Jenkinsfile                 Declarative CI/CD pipeline
├── README.md
├── data/
│   └── sample-feedback.csv     30 sample feedback rows
├── docs/
│   ├── architecture.md
│   ├── setup-guide.md          Ubuntu install + Jenkins job setup
│   └── rollback-runbook.md     Failure cases and recovery steps
├── scripts/
│   ├── run-pipeline.sh         Local pipeline runner (same stages as Jenkins)
│   └── rollback.sh             Redeploy previous WAR + verify
└── src/
    ├── main/
    │   ├── java/com/sachinyadav/feedback/
    │   │   ├── model/Feedback.java            Data model + validation rules
    │   │   ├── service/FeedbackService.java   In-memory store, average rating
    │   │   ├── servlet/HomeServlet.java       /home
    │   │   ├── servlet/FeedbackServlet.java   /feedback (form + submit)
    │   │   ├── servlet/FeedbackListServlet.java /feedback-list
    │   │   ├── servlet/HealthServlet.java     /health
    │   │   └── util/HtmlUtil.java             HTML escaping + page layout
    │   └── webapp/
    │       ├── index.jsp        Landing page
    │       └── WEB-INF/web.xml
    └── test/java/com/sachinyadav/feedback/
        ├── FeedbackServiceTest.java
        ├── FeedbackValidationTest.java
        └── HtmlUtilTest.java
```

## Author

**Sachin Yadav** — DevOps internship project.

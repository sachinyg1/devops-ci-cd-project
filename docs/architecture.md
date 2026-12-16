# Architecture — Student Feedback Portal

## Overview

The Student Feedback Portal is a small Java web application used to demonstrate a complete
CI/CD workflow. The design keeps the application layer simple (plain servlets, in-memory
storage, no framework, no database) so that the build, test, deploy, verify and rollback
automation around it is the main subject.

## System architecture

```
 +------------------+        git push         +------------------+
 |    Developer     | ----------------------> |   Git repository |
 |  (feature branch |                         |   main = stable  |
 |   -> PR -> main) |                         +--------+---------+
 +------------------+                                  |
                                                       | checkout
                                                       v
                                              +------------------+
                                              |     Jenkins      |
                                              |  port 8080       |
                                              |                  |
                                              |  1 Checkout      |
                                              |  2 Build         |
                                              |  3 Test (JUnit)  |
                                              |  4 Package (WAR) |
                                              |  5 Archive       |
                                              |  6 Deploy        |
                                              |  7 Verify (curl) |
                                              +--------+---------+
                                                       |
                                          copy WAR to webapps/
                                                       v
 +------------------+      HTTP 8081          +------------------+
 |     Browser      | <---------------------> |  Apache Tomcat   |
 |  student / admin |                         |  port 8081       |
 +------------------+                         |                  |
                                              |  /home           |
                                              |  /feedback       |
                                              |  /feedback-list  |
                                              |  /health         |
                                              +------------------+
```

Jenkins and Tomcat run on the same Ubuntu host for this project, on different ports
(8080 and 8081) so they never clash. In a production setup the same pipeline would deploy
to a separate application server; only the `TOMCAT_HOME` parameter and the copy step would
change (for example to `scp`).

## Application architecture

The application follows a simple three-layer structure inside one WAR:

```
  Presentation layer (servlets + JSP)
  -----------------------------------
  index.jsp                 landing page, links to all sections
  HomeServlet        /home           stats + navigation
  FeedbackServlet    /feedback       GET = form, POST = validate + save / error / success
  FeedbackListServlet /feedback-list table of feedback + average rating
  HealthServlet      /health         plain-text OK + status lines for automation
  HtmlUtil                           shared page layout (inline CSS) + XSS escaping
            |
            v
  Service layer
  -------------
  FeedbackService   thread-safe in-memory store (CopyOnWriteArrayList)
                    add / list (newest first) / count / averageRating
                    seeded with 5 sample entries at startup
            |
            v
  Model layer
  -----------
  Feedback          name, email, message, rating, createdAt
                    static validate(...) holding all input rules
```

### Design decisions

- **No framework.** Plain Jakarta Servlet 6.0 annotations (`@WebServlet`) keep the
  dependency list at one provided-scope API jar. What Tomcat runs is exactly what we wrote.
- **Validation in the model.** `Feedback.validate(...)` is the single source of truth for
  input rules; the servlet uses it to redisplay the form with errors, the service uses it
  to reject invalid data with `IllegalArgumentException`, and the unit tests exercise it
  directly without a servlet container.
- **In-memory storage.** A `CopyOnWriteArrayList` is safe for concurrent requests and needs
  no database setup. The trade-off is that data resets on restart; the service layer is the
  only class that would change if a database were added later.
- **HTML rendered by servlets with inline CSS.** No external assets means the WAR is fully
  self-contained and there is nothing extra to deploy or cache-bust. Every piece of user
  input passes through `HtmlUtil.escape(...)` before rendering.
- **Dedicated health endpoint.** `/health` returns HTTP 200 with `OK` as the first line, so
  both the Jenkins verify stage and the rollback script can use a simple
  `curl -f .../health` retry loop. It also reports feedback count and average rating.
- **Context path aware links.** All links are built from `request.getContextPath()`, so the
  app works under any WAR name, not only `student-feedback-portal`.

## Build and deployment flow

1. Code is pushed to Git; feature branches merge into `main` via pull request.
2. Jenkins checks out `main` and compiles with Maven on JDK 17.
3. JUnit 5 tests run; Surefire XML reports are published in the Jenkins UI. A red test
   stops the pipeline before anything is packaged or deployed.
4. Maven packages `target/student-feedback-portal.war`; Jenkins archives it as a build
   artifact (locally, `run-pipeline.sh` copies it to `artifacts/` with timestamp + git hash).
5. Tomcat is stopped, the old exploded directory and WAR are removed, the new WAR is copied
   into `webapps/`, and Tomcat is started.
6. The verify stage polls `/health` until it returns success or the retry budget runs out.
7. If verification fails, the previous archived WAR is redeployed (rollback) and health is
   checked again — see `rollback-runbook.md`.

## Data

`data/sample-feedback.csv` contains 30 realistic feedback rows (name, email, feedback,
rating 3–5, dates across 2026). It documents the shape of the data the portal collects and
can be used to seed a database in a future iteration. The running application seeds itself
with 5 entries from `FeedbackService` so the list and average rating are meaningful on
first launch.

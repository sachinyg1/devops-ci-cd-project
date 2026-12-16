# Rollback Runbook — Student Feedback Portal

Purpose: restore the last known-good version of the application quickly when a deployment
goes wrong. Every pipeline run archives its WAR before deploying, so a previous working
artifact always exists:

- In Jenkins: **Build → Artifacts → `target/student-feedback-portal.war`** on any past build.
- Locally: `artifacts/student-feedback-portal-<timestamp>-<git-hash>.war`, newest last.

General rules:

- Roll back first, debug second. Restore service, then investigate the failed build.
- Always verify `/health` after a rollback before declaring the incident over.
- Note the build number / artifact name you rolled back from and to.

Health check used everywhere below:

```bash
curl -f http://localhost:8081/student-feedback-portal/health
# Expected: first line "OK", then status details. Exit code 0.
```

---

## Case A — Build or test failure (nothing was deployed)

**Symptoms:** Jenkins pipeline stops at the Build or Test stage; the live application is
still the previous version and `/health` responds normally.

**Impact:** None on users. The broken code never reached Tomcat.

**Action:**

1. Confirm the live app is healthy:
   ```bash
   curl -f http://localhost:8081/student-feedback-portal/health
   ```
2. Open the failed build in Jenkins → **Console Output** (compile error) or
   **Test Result** (failing JUnit tests, also in `target/surefire-reports/`).
3. Fix the code on a feature branch, run `mvn test` locally, merge to `main` and let the
   pipeline redeploy.
4. No rollback is needed — do not touch Tomcat for this case.

## Case B — Deployment succeeded but the application is unhealthy

**Symptoms:** Deploy stage passed, Verify stage failed (health check timed out), or users
report errors / blank pages after a deployment. `/health` returns 404/500 or does not respond.

**Action — automated rollback (preferred):**

```bash
cd devops-ci-cd-project
export TOMCAT_HOME=/opt/tomcat        # adjust to your installation
./scripts/rollback.sh
```

The script redeploys the previous archived WAR from `artifacts/`, restarts Tomcat and
verifies `/health`. To roll back to a specific version:

```bash
ls -lt artifacts/
./scripts/rollback.sh artifacts/student-feedback-portal-20261201-103000-a1b2c3d.war
```

**Action — rollback from Jenkins artifacts:**

1. Open the last successful build in Jenkins and download
   `target/student-feedback-portal.war` from its artifacts.
2. Copy it to the server and deploy manually:
   ```bash
   $TOMCAT_HOME/bin/shutdown.sh
   sleep 5
   rm -rf $TOMCAT_HOME/webapps/student-feedback-portal \
          $TOMCAT_HOME/webapps/student-feedback-portal.war
   cp student-feedback-portal.war $TOMCAT_HOME/webapps/
   $TOMCAT_HOME/bin/startup.sh
   ```
3. Verify:
   ```bash
   curl -f http://localhost:8081/student-feedback-portal/health
   ```

**After service is restored:** check `$TOMCAT_HOME/logs/catalina.out` for the deployment
error (common causes: wrong servlet API version, exception during startup, port clash),
fix on a feature branch, and redeploy through the normal pipeline.

## Case C — Tomcat itself will not start

**Symptoms:** `curl` cannot connect at all (connection refused), startup script errors, or
Tomcat exits immediately. Jenkins on port 8080 may still be fine.

**Action:**

1. Check whether Tomcat is running and what owns port 8081:
   ```bash
   ps aux | grep -i tomcat
   sudo ss -tlnp | grep 8081
   ```
2. Read the logs — the real error is almost always here:
   ```bash
   tail -n 100 $TOMCAT_HOME/logs/catalina.out
   ls -lt $TOMCAT_HOME/logs/
   ```
3. Common fixes:
   - **Port already in use:** stop the conflicting process, or confirm `server.xml` still
     uses port 8081 (not 8080, which belongs to Jenkins).
   - **Corrupt/partial WAR:** remove the exploded folder and WAR, redeploy the previous
     archived WAR with `./scripts/rollback.sh`.
   - **Wrong Java version:** Tomcat 10 and this app need Java 17:
     ```bash
     echo $JAVA_HOME
     $JAVA_HOME/bin/java -version
     ```
   - **Permission errors:** the user running Tomcat must own `$TOMCAT_HOME/webapps`,
     `logs`, `temp` and `work`:
     ```bash
     sudo chown -R $USER:$USER $TOMCAT_HOME
     ```
4. Start Tomcat and verify:
   ```bash
   $TOMCAT_HOME/bin/startup.sh
   curl -f http://localhost:8081/student-feedback-portal/health
   ```

If Tomcat still will not start with the previous WAR, the problem is environmental
(Java, ports, permissions, disk space — check `df -h`), not the application. Fix the
environment first; the archived WARs remain valid.

---

## Post-rollback checklist

- [ ] `/health` returns `OK` (HTTP 200)
- [ ] Home, feedback form and feedback list pages load in a browser
- [ ] A test feedback submission succeeds and appears in the list
- [ ] Failed build number / artifact name recorded, with the reason for rollback
- [ ] Fix prepared on a feature branch (never patched directly on the server)
- [ ] Redeployment done through the Jenkins pipeline, not by manual copy

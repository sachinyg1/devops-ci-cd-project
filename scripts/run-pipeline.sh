#!/usr/bin/env bash
#
# run-pipeline.sh - local equivalent of the Jenkins CI/CD pipeline.
#
# Stages: Checkout info -> Build -> Test -> Package -> Archive -> Deploy -> Verify
#
# Environment overrides:
#   JAVA_HOME    JDK 17 home       (default: ~/workspace/devops-project/tools/jdk-17)
#   MAVEN_HOME   Maven home        (default: ~/workspace/devops-project/tools/maven)
#   TOMCAT_HOME  Tomcat 10 home    (default: ~/workspace/devops-project/tools/tomcat)
#   TOMCAT_PORT  Tomcat HTTP port  (default: 8081)
#
set -euo pipefail

APP_NAME="student-feedback-portal"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_DIR="$(cd "${SCRIPT_DIR}/.." && pwd)"
TOOLS_DIR="${HOME}/workspace/devops-project/tools"

export JAVA_HOME="${JAVA_HOME:-${TOOLS_DIR}/jdk-17}"
export MAVEN_HOME="${MAVEN_HOME:-${TOOLS_DIR}/maven}"
export TOMCAT_HOME="${TOMCAT_HOME:-${TOOLS_DIR}/tomcat}"
TOMCAT_PORT="${TOMCAT_PORT:-8081}"
HEALTH_URL="http://localhost:${TOMCAT_PORT}/${APP_NAME}/health"

export PATH="${JAVA_HOME}/bin:${MAVEN_HOME}/bin:${PATH}"

cd "${PROJECT_DIR}"
mkdir -p artifacts logs

stage() {
    echo ""
    echo "============================================================"
    echo "  STAGE: $1"
    echo "============================================================"
}

on_failure() {
    echo ""
    echo "PIPELINE FAILED"
    echo "Check the stage output above and the logs/ directory."
    echo "To roll back to the previous deployment, run: ./scripts/rollback.sh"
}
trap on_failure ERR

stage "Checkout"
if git rev-parse --is-inside-work-tree >/dev/null 2>&1; then
    git log -1 --oneline || true
    GIT_HASH="$(git rev-parse --short HEAD 2>/dev/null || echo nogit)"
else
    echo "Not a git repository - skipping checkout info."
    GIT_HASH="nogit"
fi
echo "Java:   $(java -version 2>&1 | head -n 1)"
echo "Maven:  $(mvn -version 2>&1 | head -n 1)"
echo "Tomcat: ${TOMCAT_HOME} (port ${TOMCAT_PORT})"

stage "Build"
mvn -B clean compile 2>&1 | tee logs/build.log

stage "Test"
mvn -B test 2>&1 | tee logs/test.log
echo "Test reports: target/surefire-reports/"

stage "Package"
mvn -B package -DskipTests 2>&1 | tee logs/package.log
ls -lh "target/${APP_NAME}.war"

stage "Archive"
TIMESTAMP="$(date +%Y%m%d-%H%M%S)"
ARCHIVED_WAR="artifacts/${APP_NAME}-${TIMESTAMP}-${GIT_HASH}.war"
cp "target/${APP_NAME}.war" "${ARCHIVED_WAR}"
echo "Archived artifact: ${ARCHIVED_WAR}"

stage "Deploy to Tomcat"
if [ ! -x "${TOMCAT_HOME}/bin/startup.sh" ]; then
    echo "ERROR: Tomcat not found at ${TOMCAT_HOME}"
    echo "Set TOMCAT_HOME to your Tomcat 10 installation and re-run."
    exit 1
fi
if [ -x "${TOMCAT_HOME}/bin/shutdown.sh" ]; then
    "${TOMCAT_HOME}/bin/shutdown.sh" || true
    sleep 5
fi
rm -rf "${TOMCAT_HOME}/webapps/${APP_NAME}" "${TOMCAT_HOME}/webapps/${APP_NAME}.war"
cp "target/${APP_NAME}.war" "${TOMCAT_HOME}/webapps/${APP_NAME}.war"
"${TOMCAT_HOME}/bin/startup.sh"
echo "WAR copied to ${TOMCAT_HOME}/webapps/${APP_NAME}.war and Tomcat started."

stage "Verify"
echo "Waiting for ${HEALTH_URL} ..."
HEALTH_OK=0
for i in $(seq 1 30); do
    if curl -fs "${HEALTH_URL}"; then
        echo ""
        echo "Health check passed on attempt ${i}"
        HEALTH_OK=1
        break
    fi
    echo "Attempt ${i}: application not up yet, retrying in 2s..."
    sleep 2
done
if [ "${HEALTH_OK}" -ne 1 ]; then
    echo "Health check failed after 30 attempts."
    echo "Check Tomcat logs: ${TOMCAT_HOME}/logs/catalina.out"
    exit 1
fi

trap - ERR
echo ""
echo "============================================================"
echo "  PIPELINE SUCCESS"
echo "  Application: http://localhost:${TOMCAT_PORT}/${APP_NAME}/"
echo "  Health:      ${HEALTH_URL}"
echo "  Artifact:    ${ARCHIVED_WAR}"
echo "============================================================"

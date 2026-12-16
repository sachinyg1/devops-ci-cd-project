#!/usr/bin/env bash
#
# rollback.sh - redeploy the previous archived WAR and verify health.
#
# Picks the second-newest WAR in artifacts/ (the newest is assumed to be the
# broken deployment). Pass a specific WAR path as $1 to roll back to that file.
#
# Environment overrides:
#   TOMCAT_HOME  Tomcat 10 home    (default: ~/workspace/devops-project/tools/tomcat)
#   TOMCAT_PORT  Tomcat HTTP port  (default: 8081)
#
set -euo pipefail

APP_NAME="student-feedback-portal"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_DIR="$(cd "${SCRIPT_DIR}/.." && pwd)"
TOOLS_DIR="${HOME}/workspace/devops-project/tools"

export TOMCAT_HOME="${TOMCAT_HOME:-${TOOLS_DIR}/tomcat}"
TOMCAT_PORT="${TOMCAT_PORT:-8081}"
HEALTH_URL="http://localhost:${TOMCAT_PORT}/${APP_NAME}/health"

cd "${PROJECT_DIR}"

echo "============================================================"
echo "  ROLLBACK: ${APP_NAME}"
echo "============================================================"

if [ $# -ge 1 ] && [ -n "$1" ]; then
    ROLLBACK_WAR="$1"
else
    # Newest first; take the second entry (previous deployment).
    ROLLBACK_WAR="$(ls -t artifacts/${APP_NAME}-*.war 2>/dev/null | sed -n '2p' || true)"
    if [ -z "${ROLLBACK_WAR}" ]; then
        echo "ERROR: no previous archived WAR found in artifacts/."
        echo "Available artifacts:"
        ls -lt artifacts/ 2>/dev/null || echo "  (artifacts/ is empty)"
        echo "Run ./scripts/run-pipeline.sh at least twice, or pass a WAR path:"
        echo "  ./scripts/rollback.sh artifacts/${APP_NAME}-<timestamp>-<hash>.war"
        exit 1
    fi
fi

if [ ! -f "${ROLLBACK_WAR}" ]; then
    echo "ERROR: WAR file not found: ${ROLLBACK_WAR}"
    exit 1
fi

if [ ! -x "${TOMCAT_HOME}/bin/startup.sh" ]; then
    echo "ERROR: Tomcat not found at ${TOMCAT_HOME}"
    echo "Set TOMCAT_HOME to your Tomcat 10 installation and re-run."
    exit 1
fi

echo "Rolling back to: ${ROLLBACK_WAR}"
echo "Tomcat:          ${TOMCAT_HOME} (port ${TOMCAT_PORT})"

if [ -x "${TOMCAT_HOME}/bin/shutdown.sh" ]; then
    "${TOMCAT_HOME}/bin/shutdown.sh" || true
    sleep 5
fi

rm -rf "${TOMCAT_HOME}/webapps/${APP_NAME}" "${TOMCAT_HOME}/webapps/${APP_NAME}.war"
cp "${ROLLBACK_WAR}" "${TOMCAT_HOME}/webapps/${APP_NAME}.war"
"${TOMCAT_HOME}/bin/startup.sh"
echo "Previous WAR deployed, Tomcat started. Verifying health..."

for i in $(seq 1 30); do
    if curl -fs "${HEALTH_URL}"; then
        echo ""
        echo "============================================================"
        echo "  ROLLBACK SUCCESS"
        echo "  Restored:    ${ROLLBACK_WAR}"
        echo "  Application: http://localhost:${TOMCAT_PORT}/${APP_NAME}/"
        echo "  Health:      ${HEALTH_URL}"
        echo "============================================================"
        exit 0
    fi
    echo "Attempt ${i}: application not up yet, retrying in 2s..."
    sleep 2
done

echo "ROLLBACK FAILED: health check did not pass after 30 attempts."
echo "Check Tomcat logs: ${TOMCAT_HOME}/logs/catalina.out"
exit 1

pipeline {
    agent any

    tools {
        jdk 'JDK17'
        maven 'Maven3'
    }

    parameters {
        string(name: 'TOMCAT_HOME', defaultValue: '/opt/tomcat',
               description: 'Path to the Apache Tomcat 10 installation on the Jenkins agent')
        string(name: 'TOMCAT_PORT', defaultValue: '8081',
               description: 'Port Tomcat listens on (Jenkins itself uses 8080)')
    }

    environment {
        APP_NAME = 'student-feedback-portal'
        WAR_FILE = "target/${APP_NAME}.war"
        HEALTH_URL = "http://localhost:${params.TOMCAT_PORT}/${APP_NAME}/health"
    }

    options {
        timestamps()
        buildDiscarder(logRotator(numToKeepStr: '10'))
        disableConcurrentBuilds()
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
                sh 'git log -1 --oneline || true'
            }
        }

        stage('Build') {
            steps {
                sh 'mvn -B clean compile'
            }
        }

        stage('Test') {
            steps {
                sh 'mvn -B test'
            }
            post {
                always {
                    junit testResults: 'target/surefire-reports/*.xml', allowEmptyResults: true
                }
            }
        }

        stage('Package') {
            steps {
                sh 'mvn -B package -DskipTests'
                sh "ls -lh ${WAR_FILE}"
            }
        }

        stage('Archive') {
            steps {
                archiveArtifacts artifacts: 'target/*.war', fingerprint: true
            }
        }

        stage('Deploy to Tomcat') {
            steps {
                sh """
                    set -e
                    echo "Deploying ${WAR_FILE} to ${params.TOMCAT_HOME}/webapps"
                    if [ -x "${params.TOMCAT_HOME}/bin/shutdown.sh" ]; then
                        "${params.TOMCAT_HOME}/bin/shutdown.sh" || true
                        sleep 5
                    fi
                    rm -rf "${params.TOMCAT_HOME}/webapps/${APP_NAME}" \\
                           "${params.TOMCAT_HOME}/webapps/${APP_NAME}.war"
                    cp "${WAR_FILE}" "${params.TOMCAT_HOME}/webapps/${APP_NAME}.war"
                    "${params.TOMCAT_HOME}/bin/startup.sh"
                """
            }
        }

        stage('Verify') {
            steps {
                sh """
                    echo "Waiting for ${HEALTH_URL} ..."
                    for i in \$(seq 1 30); do
                        if curl -fs "${HEALTH_URL}"; then
                            echo ""
                            echo "Health check passed on attempt \$i"
                            exit 0
                        fi
                        echo "Attempt \$i: application not up yet, retrying in 2s..."
                        sleep 2
                    done
                    echo "Health check failed after 30 attempts"
                    exit 1
                """
            }
        }
    }

    post {
        success {
            echo "Pipeline SUCCESS: ${APP_NAME} deployed and health check passed at ${HEALTH_URL}"
        }
        failure {
            echo 'Pipeline FAILED.'
            echo 'Rollback instructions:'
            echo '  1. Open the last successful build in Jenkins and download its archived WAR (target/student-feedback-portal.war).'
            echo '  2. Or run ./scripts/rollback.sh on the server to redeploy the previous archived WAR automatically.'
            echo '  3. Manual rollback: stop Tomcat, replace webapps/student-feedback-portal.war with the previous WAR, start Tomcat.'
            echo '  4. Verify with: curl -f http://localhost:8081/student-feedback-portal/health'
            echo '  See docs/rollback-runbook.md for the full procedure.'
        }
        always {
            archiveArtifacts artifacts: 'target/surefire-reports/*.txt', allowEmptyArchive: true
        }
    }
}

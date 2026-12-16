# Setup Guide — Student Feedback Portal CI/CD

This guide sets up everything needed on a fresh Ubuntu machine (22.04 / 24.04):
JDK 17, Maven, Git, Jenkins (port **8080**) and Apache Tomcat 10 (port **8081**).

## 1. Update the system

```bash
sudo apt update && sudo apt upgrade -y
```

## 2. Install JDK 17

```bash
sudo apt install -y openjdk-17-jdk
java -version        # expect: openjdk version "17.x"
javac -version
echo $JAVA_HOME      # if empty, set it:
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
```

Add the `export JAVA_HOME=...` line to `~/.bashrc` to make it permanent.

## 3. Install Maven and Git

```bash
sudo apt install -y maven git
mvn -version         # Maven 3.x running on Java 17
git --version
```

## 4. Install Jenkins (port 8080)

```bash
# Add the Jenkins apt repository
sudo wget -O /usr/share/keyrings/jenkins-keyring.asc \
  https://pkg.jenkins.io/debian-stable/jenkins.io-2023.key
echo "deb [signed-by=/usr/share/keyrings/jenkins-keyring.asc] \
  https://pkg.jenkins.io/debian-stable binary/" | sudo tee \
  /etc/apt/sources.list.d/jenkins.list > /dev/null

sudo apt update
sudo apt install -y jenkins

sudo systemctl enable jenkins
sudo systemctl start jenkins
sudo systemctl status jenkins
```

Jenkins listens on port 8080 by default. Open <http://localhost:8080> and unlock it with
the initial admin password:

```bash
sudo cat /var/lib/jenkins/secrets/initialAdminPassword
```

Then install the suggested plugins and create the admin user.

## 5. Install Apache Tomcat 10 (port 8081)

Tomcat 10 is required because the application uses the Jakarta Servlet 6.0 API
(`jakarta.servlet` packages). Tomcat 9 and older use `javax.servlet` and will not run it.

```bash
cd /tmp
wget https://dlcdn.apache.org/tomcat/tomcat-10/v10.1.34/bin/apache-tomcat-10.1.34.tar.gz
sudo tar -xzf apache-tomcat-10.1.34.tar.gz -C /opt
sudo mv /opt/apache-tomcat-10.1.34 /opt/tomcat
sudo chown -R $USER:$USER /opt/tomcat
```

Change Tomcat's HTTP port from 8080 to **8081** (8080 belongs to Jenkins) in
`/opt/tomcat/conf/server.xml`:

```xml
<Connector port="8081" protocol="HTTP/1.1"
           connectionTimeout="20000"
           redirectPort="8443" />
```

Also set the shutdown port if it clashes (default 8005 is normally free). Then start Tomcat:

```bash
export TOMCAT_HOME=/opt/tomcat
$TOMCAT_HOME/bin/startup.sh
curl -I http://localhost:8081/     # expect HTTP/1.1 200
$TOMCAT_HOME/bin/shutdown.sh
```

> Permission note: the Jenkins pipeline copies the WAR into `$TOMCAT_HOME/webapps` and runs
> the startup/shutdown scripts as the `jenkins` user. Make sure that user can write there,
> e.g. `sudo chown -R jenkins:jenkins /opt/tomcat` on a dedicated CI machine, or add the
> `jenkins` user to a group with write access to `/opt/tomcat`.

## 6. Get the project and verify the build manually

```bash
git clone <repository-url> devops-ci-cd-project
cd devops-ci-cd-project
mvn clean package
ls -lh target/student-feedback-portal.war
```

## 7. Configure Jenkins tools

The `Jenkinsfile` refers to tools by name, so create them first:

1. **Manage Jenkins → Tools**
2. Under **JDK installations**, add: Name `JDK17`, JAVA_HOME `/usr/lib/jvm/java-17-openjdk-amd64`
   (uncheck "Install automatically" if using the apt-installed JDK).
3. Under **Maven installations**, add: Name `Maven3`, MAVEN_HOME `/usr/share/maven`
   (check with `mvn -version | grep "Maven home"`).

## 8. Create the Jenkins pipeline job

1. **New Item** → name it `student-feedback-portal` → choose **Pipeline** → OK.
2. Under **Build Triggers**, optionally enable **Poll SCM** with schedule `H/5 * * * *`
   (checks Git every 5 minutes), or configure a GitHub webhook.
3. Under **Pipeline**, set Definition to **Pipeline script from SCM**.
4. SCM: **Git**; Repository URL: your repository URL; Branch: `*/main`.
5. Script Path: `Jenkinsfile`.
6. Save, then click **Build Now**.

The first build asks for the pipeline parameters: `TOMCAT_HOME` (default `/opt/tomcat`)
and `TOMCAT_PORT` (default `8081`). Adjust them if your installation differs.

### Credentials note

- If the Git repository is private, add credentials under
  **Manage Jenkins → Credentials** (username + personal access token, or an SSH key) and
  select them in the job's SCM configuration. Never commit passwords or tokens to the
  repository or hard-code them in the `Jenkinsfile`.
- This project needs no deployment credentials because Jenkins and Tomcat are on the same
  host and deployment is a local file copy. If Tomcat later moves to another server, store
  the SSH key in Jenkins credentials and use `sshagent`/`scp` in the deploy stage.

## 9. Verify the deployment

```bash
curl -f http://localhost:8081/student-feedback-portal/health
```

Expected output starts with `OK` and shows the application status, feedback count and
average rating. Then open the portal in a browser:

- <http://localhost:8081/student-feedback-portal/> — landing page
- <http://localhost:8081/student-feedback-portal/home> — home with stats
- <http://localhost:8081/student-feedback-portal/feedback> — feedback form
- <http://localhost:8081/student-feedback-portal/feedback-list> — submitted feedback

## 10. Run the pipeline without Jenkins (local equivalent)

```bash
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
export MAVEN_HOME=/usr/share/maven
export TOMCAT_HOME=/opt/tomcat
./scripts/run-pipeline.sh
```

Without the exports, the script defaults to tool folders under
`~/workspace/devops-project/tools/` (`jdk-17`, `maven`, `tomcat`) and port 8081.

## Port summary

| Service | Port | URL |
|---------|------|-----|
| Jenkins | 8080 | http://localhost:8080 |
| Tomcat / Student Feedback Portal | 8081 | http://localhost:8081/student-feedback-portal/ |
| Tomcat shutdown | 8005 | (internal) |

If a port is already in use, find the process with `sudo ss -tlnp | grep 8081` and stop it
or choose a different port consistently in `server.xml`, the Jenkins job parameters and
the scripts (`TOMCAT_PORT`).

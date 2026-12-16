<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Student Feedback Portal</title>
    <style>
        * { box-sizing: border-box; margin: 0; padding: 0; }
        body { font-family: Arial, Helvetica, sans-serif; background: #eef2f7; color: #1f2937; }
        .site-header { background: #0b2a5b; color: #ffffff; box-shadow: 0 2px 6px rgba(0,0,0,0.25); }
        .header-inner { max-width: 960px; margin: 0 auto; padding: 16px 20px; display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 12px; }
        .brand { color: #ffffff; font-size: 22px; font-weight: bold; text-decoration: none; }
        .site-header nav a { color: #cfe0f5; text-decoration: none; margin-left: 18px; font-size: 15px; }
        .site-header nav a:hover { color: #ffffff; text-decoration: underline; }
        .container { max-width: 960px; margin: 0 auto; padding: 32px 20px; }
        .card { background: #ffffff; border-radius: 10px; padding: 28px; box-shadow: 0 2px 10px rgba(11,42,91,0.10); }
        h1 { color: #0b2a5b; font-size: 28px; margin-bottom: 12px; }
        p { line-height: 1.6; margin-bottom: 14px; }
        .btn { display: inline-block; background: #0b2a5b; color: #ffffff; border-radius: 6px; padding: 12px 22px; font-size: 15px; text-decoration: none; margin-right: 10px; margin-bottom: 10px; }
        .btn:hover { background: #123c7d; }
        .btn-secondary { background: #ffffff; color: #0b2a5b; border: 2px solid #0b2a5b; }
        .site-footer { text-align: center; color: #64748b; font-size: 13px; padding: 18px 20px; }
    </style>
</head>
<body>
<header class="site-header">
    <div class="header-inner">
        <a class="brand" href="<%= request.getContextPath() %>/home">Student Feedback Portal</a>
        <nav>
            <a href="<%= request.getContextPath() %>/home">Home</a>
            <a href="<%= request.getContextPath() %>/feedback">Give Feedback</a>
            <a href="<%= request.getContextPath() %>/feedback-list">View Feedback</a>
            <a href="<%= request.getContextPath() %>/health">Health</a>
        </nav>
    </div>
</header>
<main class="container">
    <section class="card">
        <h1>Student Feedback Portal</h1>
        <p>Welcome. This application collects student feedback and ratings for courses and
           training sessions, and shows the overall average rating.</p>
        <p>It is built with plain Java servlets and deployed to Apache Tomcat through a
           Jenkins CI/CD pipeline as part of a DevOps internship project.</p>
        <a class="btn" href="<%= request.getContextPath() %>/home">Go to Home</a>
        <a class="btn btn-secondary" href="<%= request.getContextPath() %>/feedback">Give Feedback</a>
        <a class="btn btn-secondary" href="<%= request.getContextPath() %>/feedback-list">View Feedback</a>
        <a class="btn btn-secondary" href="<%= request.getContextPath() %>/health">Health Check</a>
    </section>
</main>
<footer class="site-footer">Student Feedback Portal &middot; DevOps CI/CD Project &middot; Sachin Yadav</footer>
</body>
</html>

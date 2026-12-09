<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <title>Login - SMETS</title>
    <link rel="stylesheet" href="css/styles.css">
</head>
<body>

<div class="auth-page">

    <div class="left-panel">

    <div class="logo-big">SMETS</div>

    <div class="project-title">
        Subscription Management &
        Expense Tracking System
    </div>

    <div class="quote">
        Subscription management that keeps your revenue healthy
    </div>

    <div class="quote">
        Track • Trim • Grow
    </div>

    <div class="tagline">
        Manage subscriptions, payments and expenses in one place.
    </div>

</div>

    <div class="auth-card">

<div class="form-box">
<div class="center-logo">
SMETS
</div>
<div class="profile-icon">
👤
</div>

<h2 class="form-title">
Login To Your Account
</h2>
        <%
            String registered = request.getParameter("registered");
            if ("true".equals(registered)) {
        %>
            <div class="success-message">Account created successfully. Please log in.</div>
        <%
            }

            String error = (String) request.getAttribute("error");
            if (error != null) {
        %>
            <div class="error-message"><%= error %></div>
        <%
            }
        %>

        <form action="LoginServlet" method="post">
            <div class="form-group">
                <label for="email">Email</label>
                <input type="email" id="email" name="email" required>
            </div>

            <div class="form-group">
                <label for="password">Password</label>
                <input type="password" id="password" name="password" required>
            </div>

            <button type="submit" class="btn-primary">Login</button>
        </form>

        <p class="auth-switch">Don't have an account? <a href="register.jsp">Sign Up</a></p>
    </div>

</div>

</body>
</html>


<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="en">

<head>
    <meta charset="UTF-8">
    <title>Sign Up - SMETS</title>
    <link rel="stylesheet" href="css/styles.css">
</head>

<body>

<div class="auth-page">

    <!-- LEFT PANEL -->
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

    <!-- RIGHT PANEL -->
    <div class="auth-card">

        <div class="form-box">

            <div class="profile-icon">
                👤
            </div>

            <h2 class="form-title">
                Create Your Account
            </h2>

            <%
                String error = (String) request.getAttribute("error");
                if(error != null){
            %>
                <div class="error-message">
                    <%= error %>
                </div>
            <%
                }
            %>

            <form action="RegisterServlet" method="post">

                <div class="form-group">
                    <label>Full Name</label>
                    <input type="text"
                           name="fullName"
                           required>
                </div>

                <div class="form-group">
                    <label>Email</label>
                    <input type="email"
                           name="email"
                           required>
                </div>

                <div class="form-group">
                    <label>Password</label>
                    <input type="password"
                           name="password"
                           required>
                </div>

                <div class="form-group">
                    <label>Confirm Password</label>
                    <input type="password"
                           name="confirmPassword"
                           required>
                </div>

                <button type="submit"
                        class="btn-primary">
                    Create Account
                </button>

            </form>

            <p class="auth-switch">
                Already have an account?
                <a href="login.jsp">Login</a>
            </p>

        </div>

    </div>

</div>

</body>
</html>
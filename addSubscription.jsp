<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%
    // Protect this page -- only logged-in users can access it
    if (session.getAttribute("userId") == null) {
        response.sendRedirect("login.jsp");
        return;
    }
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <title>Add Subscription - SMETS</title>
    <link rel="stylesheet" href="css/styles.css">
</head>
<body>

<div class="app-page">

    <h2>Add a Subscription</h2>

    <%
        String error = (String) request.getAttribute("error");
        if (error != null) {
    %>
        <div class="error-message"><%= error %></div>
    <%
        }
    %>

    <form action="SubscriptionServlet" method="post" class="form-box">

        <input type="hidden" name="action" value="add">

        <div class="form-group">
            <label for="serviceName">Service Name</label>
            <input type="text" id="serviceName" name="serviceName" placeholder="e.g. Netflix" required>
        </div>

        <div class="form-group">
            <label for="category">Category</label>
            <select id="category" name="category" required>
                <option value="">-- Select Category --</option>
                <option value="Entertainment">Entertainment</option>
                <option value="Education">Education</option>
                <option value="Health">Health</option>
                <option value="Music">Music</option>
                <option value="OTT">OTT</option>
                <option value="Utilities">Utilities</option>
                <option value="Other">Other</option>
            </select>
        </div>

        <div class="form-group">
            <label for="billingCycle">Billing Cycle</label>
            <select id="billingCycle" name="billingCycle" required>
                <option value="">-- Select Billing Cycle --</option>
                <option value="Monthly">Monthly</option>
                <option value="Yearly">Yearly</option>
            </select>
        </div>

        <div class="form-group">
            <label for="monthlyCost">Monthly Cost (leave blank if billing cycle is Yearly)</label>
            <input type="number" step="0.01" id="monthlyCost" name="monthlyCost" placeholder="e.g. 499">
        </div>

        <div class="form-group">
            <label for="yearlyCost">Yearly Cost (leave blank if billing cycle is Monthly)</label>
            <input type="number" step="0.01" id="yearlyCost" name="yearlyCost" placeholder="e.g. 4999">
        </div>

        <div class="form-group">
            <label for="lastRenewalDate">Last Renewal Date</label>
            <input type="date" id="lastRenewalDate" name="lastRenewalDate" required>
        </div>

        <div class="form-group">
            <label for="nextRenewalDate">Next Renewal Date</label>
            <input type="date" id="nextRenewalDate" name="nextRenewalDate" required>
        </div>

        <button type="submit" class="btn-primary">Add Subscription</button>
    </form>

    <p><a href="dashboard.jsp">Back to Dashboard</a></p>

</div>

</body>
</html>
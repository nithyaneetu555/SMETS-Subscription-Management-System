<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="java.math.BigDecimal" %>
<%
    if (session.getAttribute("userId") == null) {
        response.sendRedirect("login.jsp");
        return;
    }

    Integer subscriptionId = (Integer) request.getAttribute("subscriptionId");
    String serviceName = (String) request.getAttribute("serviceName");
    String category = (String) request.getAttribute("category");
    String billingCycle = (String) request.getAttribute("billingCycle");
    BigDecimal monthlyCost = (BigDecimal) request.getAttribute("monthlyCost");
    BigDecimal yearlyCost = (BigDecimal) request.getAttribute("yearlyCost");
    String status = (String) request.getAttribute("status");
    String lastRenewal = (String) request.getAttribute("lastRenewal");
    String nextRenewal = (String) request.getAttribute("nextRenewal");

    // The "Amount" shown at the top should reflect whichever cost actually applies
    String amountDisplay = "Monthly".equals(billingCycle)
            ? (monthlyCost != null ? "\u20B9" + monthlyCost + " / mo" : "-")
            : (yearlyCost != null ? "\u20B9" + yearlyCost + " / yr" : "-");
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <title>Manage Subscription - SMETS</title>
    <link rel="stylesheet" href="css/styles.css">
</head>
<body>

<div class="app-layout">

    <!-- SIDEBAR -->
    <div class="sidebar">
        <div class="sidebar-logo">SMETS</div>
        <nav class="sidebar-nav">
            <a href="DashboardServlet">Dashboard</a>
            <a href="SubscriptionsPageServlet" class="active">Subscriptions</a>
            <a href="payments.jsp">Payments</a>
            <a href="RemindersServlet">Reminders</a>
            <a href="profile.jsp">Profile</a>
        </nav>
        <a href="LogoutServlet" class="sidebar-logout">Logout</a>
    </div>

    <!-- MAIN CONTENT -->
    <div class="main-content">

        <div class="top-bar">
            <div>
                <h2>Manage Subscription</h2>
                <p class="subtext"><a href="SubscriptionsPageServlet">&larr; Back to Subscriptions</a></p>
            </div>
        </div>

        <div class="manage-card">

            <div class="manage-card-header">
                <div class="sub-logo manage-logo">&#128279;</div>
                <div>
                    <h3><%= serviceName %></h3>
                    <span class="status-badge <%= "ACTIVE".equals(status) ? "status-active" : "status-inactive" %>">
                        <%= "ACTIVE".equals(status) ? "Active" : "Expired" %>
                    </span>
                </div>
            </div>

            <div class="manage-detail-grid">
                <div class="manage-detail-item">
                    <span class="detail-label">Status</span>
                    <span class="detail-value"><%= "ACTIVE".equals(status) ? "Active" : "Expired" %></span>
                </div>
                <div class="manage-detail-item">
                    <span class="detail-label">Category</span>
                    <span class="detail-value"><%= category %></span>
                </div>
                <div class="manage-detail-item">
                    <span class="detail-label">Amount</span>
                    <span class="detail-value"><%= amountDisplay %></span>
                </div>
                <div class="manage-detail-item">
                    <span class="detail-label">Billing Cycle</span>
                    <span class="detail-value"><%= billingCycle %></span>
                </div>
                <div class="manage-detail-item">
                    <span class="detail-label">Monthly Cost</span>
                    <span class="detail-value"><%= monthlyCost != null ? "\u20B9" + monthlyCost : "-" %></span>
                </div>
                <div class="manage-detail-item">
                    <span class="detail-label">Yearly Cost</span>
                    <span class="detail-value"><%= yearlyCost != null ? "\u20B9" + yearlyCost : "-" %></span>
                </div>
                <div class="manage-detail-item">
                    <span class="detail-label">Last Renewed</span>
                    <span class="detail-value"><%= lastRenewal %></span>
                </div>
                <div class="manage-detail-item">
                    <span class="detail-label">Next Renewal</span>
                    <span class="detail-value"><%= nextRenewal %></span>
                </div>
            </div>

            <div class="manage-actions">
                <a href="payments.jsp?id=<%= subscriptionId %>" class="btn-primary manage-action-btn">Pay</a>

                <form action="SubscriptionServlet" method="post" class="manage-action-form">
                    <input type="hidden" name="action" value="renew">
                    <input type="hidden" name="subscriptionId" value="<%= subscriptionId %>">
                    <button type="submit" class="manage-action-btn btn-secondary">Renew Subscription</button>
                </form>

                <form action="SubscriptionServlet" method="post" class="manage-action-form"
                      onsubmit="return confirm('This will mark the subscription as inactive. If you have an active UPI/autopay mandate for this, please cancel it manually in your payment app (PhonePe/GPay) under Autopay settings. Continue?');">
                    <input type="hidden" name="action" value="delete">
                    <input type="hidden" name="subscriptionId" value="<%= subscriptionId %>">
                    <button type="submit" class="manage-action-btn btn-danger">Delete Subscription</button>
                </form>
            </div>

            <p class="autopay-note">
                Note: Deleting a subscription here only stops it from being tracked in SMETS.
                If you have an active UPI/autopay mandate for this service, please cancel it
                separately in your payment app (PhonePe, Google Pay, etc.) under Autopay settings.
            </p>

        </div>

    </div>
</div>

</body>
</html>

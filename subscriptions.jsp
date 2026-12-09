<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="java.util.List" %>
<%@ page import="com.smets.model.SubscriptionRow" %>
<%
    if (session.getAttribute("userId") == null) {
        response.sendRedirect("login.jsp");
        return;
    }

    Double totalMonthlySpend = (Double) request.getAttribute("totalMonthlySpend");
    if (totalMonthlySpend == null) totalMonthlySpend = 0.0;

    Double totalYearlySpend = (Double) request.getAttribute("totalYearlySpend");
    if (totalYearlySpend == null) totalYearlySpend = 0.0;

    Integer upcomingRenewals = (Integer) request.getAttribute("upcomingRenewals");
    if (upcomingRenewals == null) upcomingRenewals = 0;

    Integer monthlyCount = (Integer) request.getAttribute("monthlyCount");
    if (monthlyCount == null) monthlyCount = 0;

    Integer yearlyCount = (Integer) request.getAttribute("yearlyCount");
    if (yearlyCount == null) yearlyCount = 0;

    List<SubscriptionRow> monthlyList = (List<SubscriptionRow>) request.getAttribute("monthlyList");
    List<SubscriptionRow> yearlyList = (List<SubscriptionRow>) request.getAttribute("yearlyList");
    List<SubscriptionRow> allList = (List<SubscriptionRow>) request.getAttribute("allList");

    Integer allCount = (Integer) request.getAttribute("allCount");
    if (allCount == null) allCount = 0;

    String selectedCategory = (String) request.getAttribute("selectedCategory");
    if (selectedCategory == null) selectedCategory = "ALL";

    String selectedStatus = (String) request.getAttribute("selectedStatus");
    if (selectedStatus == null) selectedStatus = "ALL";

    // Which tab should be visible after this page load -- carried through the
    // filter/status links so clicking a filter inside "Yearly" reopens "Yearly", not "Monthly".
    // Defaults to "all" so a fresh visit to Subscriptions shows everything immediately.
    String activeTab = request.getParameter("tab");
    if (activeTab == null || activeTab.trim().isEmpty()) {
        activeTab = "all";
    }

    // The full category list, same options used on addSubscription.jsp
    String[] categories = { "Entertainment", "Education", "Health", "Music", "OTT", "Utilities", "Other" };
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <title>My Subscriptions - SMETS</title>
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

        <!-- TOP BAR -->
        <div class="top-bar">
            <div>
                <h2>My Subscriptions</h2>
            </div>
            <div class="top-bar-actions">
                <input type="text" class="search-bar" placeholder="Search subscriptions">
            </div>
        </div>

        <p class="page-tagline">Manage your subs! <span>Track &bull; Trim &bull; Grow</span></p>

        <!-- STATS -->
        <div class="stats-row">
            <div class="stat-card">
                <h3>&#8377;<%= String.format("%.2f", totalMonthlySpend) %></h3>
                <p>Total Monthly Expenditure</p>
            </div>
            <div class="stat-card">
                <h3>&#8377;<%= String.format("%.2f", totalYearlySpend) %></h3>
                <p>Total Yearly Expenditure</p>
            </div>
            <div class="stat-card">
                <h3><%= upcomingRenewals %></h3>
                <p>Upcoming Renewals</p>
            </div>
        </div>

        <!-- TABS -->
        <div class="sub-tabs">
            <button class="tab-btn <%= activeTab.equals("monthly") ? "active" : "" %>" onclick="showTab('monthly')">Monthly Subscriptions (<%= monthlyCount %>)</button>
            <button class="tab-btn <%= activeTab.equals("yearly") ? "active" : "" %>" onclick="showTab('yearly')">Yearly Subscriptions (<%= yearlyCount %>)</button>
            <button class="tab-btn <%= activeTab.equals("all") ? "active" : "" %>" onclick="showTab('all')">All Subscriptions (<%= allCount %>)</button>
        </div>

        <!-- MONTHLY TAB -->
        <div id="monthly-tab" class="tab-content" style="display:<%= activeTab.equals("monthly") ? "block" : "none" %>;">

            <form action="SubscriptionsPageServlet" method="get" class="filter-bar">
                <input type="hidden" name="tab" value="monthly">
                <select name="category" onchange="this.form.submit()">
                    <option value="ALL" <%= selectedCategory.equals("ALL") ? "selected" : "" %>>All Categories</option>
                    <% for (String cat : categories) { %>
                        <option value="<%= cat %>" <%= selectedCategory.equals(cat) ? "selected" : "" %>><%= cat %></option>
                    <% } %>
                </select>

                <span class="sort-label">Sort: Renewal Date</span>

                <div class="status-toggle">
                    <a href="SubscriptionsPageServlet?tab=monthly&category=<%= selectedCategory %>&status=ACTIVE"
                       class="<%= selectedStatus.equals("ACTIVE") ? "active" : "" %>">Active</a>
                    <a href="SubscriptionsPageServlet?tab=monthly&category=<%= selectedCategory %>&status=INACTIVE"
                       class="<%= selectedStatus.equals("INACTIVE") ? "active" : "" %>">Expired</a>
                    <a href="SubscriptionsPageServlet?tab=monthly&category=<%= selectedCategory %>&status=ALL"
                       class="<%= selectedStatus.equals("ALL") ? "active" : "" %>">All</a>
                </div>
            </form>

            <% if (monthlyList == null || monthlyList.isEmpty()) { %>
                <p class="empty-state">No monthly subscriptions found.</p>
            <% } else { %>
                <div class="sub-card-grid">
                    <% for (SubscriptionRow row : monthlyList) { %>
                        <div class="sub-card" onclick="window.location='ManageSubscriptionServlet?id=<%= row.id %>'">
                            <div class="sub-card-top">
                                <div class="sub-logo">&#128279;</div>
                                <span class="status-badge <%= row.status.equals("ACTIVE") ? "status-active" : "status-inactive" %>">
                                    <%= row.status.equals("ACTIVE") ? "Active" : "Expired" %>
                                </span>
                            </div>
                            <h4><%= row.serviceName %></h4>
                            <p class="sub-card-meta">Monthly: <%= row.price %></p>
                            <p class="sub-card-meta">Next Renewal: <%= row.nextRenewal %></p>
                            <div class="sub-card-actions">
                                <a href="ManageSubscriptionServlet?id=<%= row.id %>" class="toggle-btn" onclick="event.stopPropagation();">Manage</a>
                                <a href="payments.jsp?id=<%= row.id %>" class="toggle-btn" onclick="event.stopPropagation();">Pay</a>
                            </div>
                        </div>
                    <% } %>
                </div>
            <% } %>
        </div>

        <!-- YEARLY TAB -->
        <div id="yearly-tab" class="tab-content" style="display:<%= activeTab.equals("yearly") ? "block" : "none" %>;">

            <form action="SubscriptionsPageServlet" method="get" class="filter-bar">
                <input type="hidden" name="tab" value="yearly">
                <select name="category" onchange="this.form.submit()">
                    <option value="ALL" <%= selectedCategory.equals("ALL") ? "selected" : "" %>>All Categories</option>
                    <% for (String cat : categories) { %>
                        <option value="<%= cat %>" <%= selectedCategory.equals(cat) ? "selected" : "" %>><%= cat %></option>
                    <% } %>
                </select>

                <span class="sort-label">Sort: Renewal Date</span>

                <div class="status-toggle">
                    <a href="SubscriptionsPageServlet?tab=yearly&category=<%= selectedCategory %>&status=ACTIVE"
                       class="<%= selectedStatus.equals("ACTIVE") ? "active" : "" %>">Active</a>
                    <a href="SubscriptionsPageServlet?tab=yearly&category=<%= selectedCategory %>&status=INACTIVE"
                       class="<%= selectedStatus.equals("INACTIVE") ? "active" : "" %>">Expired</a>
                    <a href="SubscriptionsPageServlet?tab=yearly&category=<%= selectedCategory %>&status=ALL"
                       class="<%= selectedStatus.equals("ALL") ? "active" : "" %>">All</a>
                </div>
            </form>

            <% if (yearlyList == null || yearlyList.isEmpty()) { %>
                <p class="empty-state">No yearly subscriptions found.</p>
            <% } else { %>
                <div class="sub-card-grid">
                    <% for (SubscriptionRow row : yearlyList) { %>
                        <div class="sub-card" onclick="window.location='ManageSubscriptionServlet?id=<%= row.id %>'">
                            <div class="sub-card-top">
                                <div class="sub-logo">&#128279;</div>
                                <span class="status-badge <%= row.status.equals("ACTIVE") ? "status-active" : "status-inactive" %>">
                                    <%= row.status.equals("ACTIVE") ? "Active" : "Expired" %>
                                </span>
                            </div>
                            <h4><%= row.serviceName %></h4>
                            <p class="sub-card-meta">Yearly: <%= row.price %></p>
                            <p class="sub-card-meta">Next Renewal: <%= row.nextRenewal %></p>
                            <div class="sub-card-actions">
                                <a href="ManageSubscriptionServlet?id=<%= row.id %>" class="toggle-btn" onclick="event.stopPropagation();">Manage</a>
                                <a href="payments.jsp?id=<%= row.id %>" class="toggle-btn" onclick="event.stopPropagation();">Pay</a>
                            </div>
                        </div>
                    <% } %>
                </div>
            <% } %>
        </div>

        <!-- ALL TAB -->
        <div id="all-tab" class="tab-content" style="display:<%= activeTab.equals("all") ? "block" : "none" %>;">

            <form action="SubscriptionsPageServlet" method="get" class="filter-bar">
                <input type="hidden" name="tab" value="all">
                <select name="category" onchange="this.form.submit()">
                    <option value="ALL" <%= selectedCategory.equals("ALL") ? "selected" : "" %>>All Categories</option>
                    <% for (String cat : categories) { %>
                        <option value="<%= cat %>" <%= selectedCategory.equals(cat) ? "selected" : "" %>><%= cat %></option>
                    <% } %>
                </select>

                <span class="sort-label">Sort: Renewal Date</span>

                <div class="status-toggle">
                    <a href="SubscriptionsPageServlet?tab=all&category=<%= selectedCategory %>&status=ACTIVE"
                       class="<%= selectedStatus.equals("ACTIVE") ? "active" : "" %>">Active</a>
                    <a href="SubscriptionsPageServlet?tab=all&category=<%= selectedCategory %>&status=INACTIVE"
                       class="<%= selectedStatus.equals("INACTIVE") ? "active" : "" %>">Expired</a>
                    <a href="SubscriptionsPageServlet?tab=all&category=<%= selectedCategory %>&status=ALL"
                       class="<%= selectedStatus.equals("ALL") ? "active" : "" %>">All</a>
                </div>
            </form>

            <% if (allList == null || allList.isEmpty()) { %>
                <p class="empty-state">No subscriptions found.</p>
            <% } else { %>
                <div class="sub-card-grid">
                    <% for (SubscriptionRow row : allList) { %>
                        <div class="sub-card" onclick="window.location='ManageSubscriptionServlet?id=<%= row.id %>'">
                            <div class="sub-card-top">
                                <div class="sub-logo">&#128279;</div>
                                <span class="status-badge <%= row.status.equals("ACTIVE") ? "status-active" : "status-inactive" %>">
                                    <%= row.status.equals("ACTIVE") ? "Active" : "Expired" %>
                                </span>
                            </div>
                            <h4><%= row.serviceName %></h4>
                            <p class="sub-card-meta"><%= row.category %> &bull; <%= row.price %></p>
                            <p class="sub-card-meta">Next Renewal: <%= row.nextRenewal %></p>
                            <div class="sub-card-actions">
                                <a href="ManageSubscriptionServlet?id=<%= row.id %>" class="toggle-btn" onclick="event.stopPropagation();">Manage</a>
                                <a href="payments.jsp?id=<%= row.id %>" class="toggle-btn" onclick="event.stopPropagation();">Pay</a>
                            </div>
                        </div>
                    <% } %>
                </div>
            <% } %>
        </div>

        <div class="add-sub-button-wrap">
            <a href="addSubscription.jsp" class="btn-primary add-sub-btn">+ Add Subscription</a>
        </div>

    </div>
</div>

<script>
    function showTab(tab) {
        document.getElementById('monthly-tab').style.display = (tab === 'monthly') ? 'block' : 'none';
        document.getElementById('yearly-tab').style.display = (tab === 'yearly') ? 'block' : 'none';
        document.getElementById('all-tab').style.display = (tab === 'all') ? 'block' : 'none';

        document.querySelectorAll('.tab-btn').forEach(btn => btn.classList.remove('active'));
        event.currentTarget.classList.add('active');
    }
</script>

</body>
</html>

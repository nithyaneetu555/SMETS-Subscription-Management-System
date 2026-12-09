<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="java.util.Map" %>
<%@ page import="java.util.List" %>
<%@ page import="java.text.SimpleDateFormat" %>
<%@ page import="java.util.Date" %>
<%@ page import="com.smets.model.SubscriptionRow" %>
<%
    // Protect this page -- only logged-in users can access it
    if (session.getAttribute("userId") == null) {
        response.sendRedirect("login.jsp");
        return;
    }

    String fullName = (String) session.getAttribute("fullName");

    Integer activeCount = (Integer) request.getAttribute("activeCount");
    if (activeCount == null) activeCount = 0;
    Integer totalCount = (Integer) request.getAttribute("totalCount");
    if (totalCount == null) totalCount = 0;
    Integer upcomingRenewals =
        (Integer) request.getAttribute("upcomingRenewals");
    if (upcomingRenewals == null)
        upcomingRenewals = 0;

    

    Map<String, Double> monthlyCategorySpend =
    (Map<String, Double>) request.getAttribute("monthlyCategorySpend");

    Map<String, Double> yearlyCategorySpend =
    (Map<String, Double>) request.getAttribute("yearlyCategorySpend");

    Map<String, Double> monthlyTrend =
    (Map<String, Double>) request.getAttribute("monthlyTrend");


    List<SubscriptionRow> subscriptionList = (List<SubscriptionRow>) request.getAttribute("subscriptionList");
    SimpleDateFormat dateFormat = new SimpleDateFormat("EEEE, dd MMMM yyyy");
    String todayDate = dateFormat.format(new Date());
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <title>Dashboard - SMETS</title>
    <link rel="stylesheet" href="css/styles.css">
    <script src="https://cdnjs.cloudflare.com/ajax/libs/Chart.js/4.4.0/chart.umd.min.js"></script>
</head>
<body>

<div class="app-layout">

    <!-- SIDEBAR -->
    <div class="sidebar">
        <div class="sidebar-logo">SMETS</div>
        <nav class="sidebar-nav">
            <a href="DashboardServlet" class="active">Dashboard</a>
            <a href="SubscriptionsPageServlet">Subscriptions</a>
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
                <p class="top-date"><%= todayDate %></p>
                <h2>Welcome back, <%= fullName %></h2>
                <p class="subtext">Here's what's happening with your subscriptions today</p>
            </div>
            <div class="top-bar-actions">
                <input type="text" class="search-bar" placeholder="Search subscriptions">
                <a href="RemindersServlet" class="icon-link">&#128276;</a> <!-- bell -> reminders -->
                <a href="profile.jsp" class="icon-link">&#128100;</a> <!-- profile -> profile -->
            </div>
        </div>

        <!-- STATS -->

        <div class="stats-row">

            <div class="stat-card">
                <h3><%= activeCount %></h3>
                <p>Active Subscriptions</p>
            </div>

            <div class="stat-card">
                <h3><%= totalCount %></h3>
                <p>Total Subscriptions</p>
            </div>

            <div class="stat-card">
                <h3><%= upcomingRenewals %></h3>
                <p>Renewals in Next 2 Days</p>
            </div>
        </div>

        <!-- CHARTS -->
        <div class="dashboard-grid">

            <div class="chart-card">
                <h3>Monthly Spend by Category</h3>
                <canvas id="monthlyChart"></canvas>
            </div>

            <div class="chart-card">
                <h3>Yearly Spend by Category</h3>
                <canvas id="yearlyChart"></canvas>
            </div>

        </div>

        <div class="chart-card" style="margin-bottom:25px;">
            <h3>Monthly Spending Trend</h3>
            <canvas id="trendChart"></canvas>
        </div>

        <!-- SUBSCRIPTIONS TABLE -->
        <div class="table-card">
            <div class="table-card-header">
                <h3>Your Subscriptions</h3>
                <a href="addSubscription.jsp" class="btn-primary btn-small">+ Add Subscription</a>
            </div>

            <% if (subscriptionList == null || subscriptionList.isEmpty()) { %>
                <p class="empty-state">No subscriptions yet. Add your first one above.</p>
            <% } else { %>
                <table class="sub-table">
                    <thead>
                        <tr>
                            <th>Service</th>
                            <th>Category</th>
                            <th>Price</th>
                            <th>Status</th>
                            <th>Renews</th>
                            <th>Subscribe</th>
                        </tr>
                    </thead>
                    <tbody>
                        <% for (SubscriptionRow row : subscriptionList) { %>
                            <tr>
                                <td><%= row.serviceName %></td>
                                <td><%= row.category %></td>
                                <td><%= row.price %></td>
                                <td>
                                    <span class="status-badge <%= row.status.equals("ACTIVE") ? "status-active" : "status-inactive" %>">
                                        <%= row.status %>
                                    </span>
                                </td>
                                <td><%= row.nextRenewal %></td>
                                <td>
                                    <form action="SubscriptionServlet" method="post" style="display:inline;">
                                        <input type="hidden" name="action" value="toggleStatus">
                                        <input type="hidden" name="subscriptionId" value="<%= row.id %>">
                                        <button type="submit" class="toggle-btn">
                                            <%= row.status.equals("ACTIVE") ? "Unsubscribe" : "Subscribe" %>
                                        </button>
                                    </form>
                                </td>
                            </tr>
                        <% } %>
                    </tbody>
                </table>
            <% } %>
    </div>
</div>

<script>

const monthlyLabels = [
<%
if(monthlyCategorySpend != null){
    boolean first=true;
    for(String c : monthlyCategorySpend.keySet()){
        if(!first){ %>,<% }
        first=false;
%>
"<%=c%>"
<%
    }
}
%>
];

const monthlyValues = [
<%
if(monthlyCategorySpend != null){
    boolean first=true;
    for(Double d : monthlyCategorySpend.values()){
        if(!first){ %>,<% }
        first=false;
%>
<%=d%>
<%
    }
}
%>
];

const yearlyLabels = [
<%
if(yearlyCategorySpend != null){
    boolean first=true;
    for(String c : yearlyCategorySpend.keySet()){
        if(!first){ %>,<% }
        first=false;
%>
"<%=c%>"
<%
    }
}
%>
];

const yearlyValues = [
<%
if(yearlyCategorySpend != null){
    boolean first=true;
    for(Double d : yearlyCategorySpend.values()){
        if(!first){ %>,<% }
        first=false;
%>
<%=d%>
<%
    }
}
%>
];

const trendLabels = [
<%
if(monthlyTrend != null){
    boolean first=true;
    for(String m : monthlyTrend.keySet()){
        if(!first){ %>,<% }
        first=false;
%>
"<%=m%>"
<%
    }
}
%>
];

const trendValues = [
<%
if(monthlyTrend != null){
    boolean first=true;
    for(Double d : monthlyTrend.values()){
        if(!first){ %>,<% }
        first=false;
%>
<%=d%>
<%
    }
}
%>
];

// Monthly Pie

new Chart(document.getElementById("monthlyChart"),{
    type:"pie",
    data:{
        labels:monthlyLabels,
        datasets:[{
            data:monthlyValues,
            backgroundColor:[
                "#6a0dad",
                "#8e24aa",
                "#4b0082",
                "#9b59b6",
                "#c39bd3",
                "#7d3c98"
            ]
        }]
    },
    options:{
        responsive:true,
        plugins:{
            legend:{position:"bottom"}
        }
    }
});


// Yearly Pie

new Chart(document.getElementById("yearlyChart"),{
    type:"pie",
    data:{
        labels:yearlyLabels,
        datasets:[{
            data:yearlyValues,
            backgroundColor:[
                "#ff9800",
                "#ff5722",
                "#ffc107",
                "#ff7043",
                "#ffb74d"
            ]
        }]
    },
    options:{
        responsive:true,
        plugins:{
            legend:{position:"bottom"}
        }
    }
});


// Monthly Trend

new Chart(document.getElementById("trendChart"),{

    type:"bar",

    data:{
        labels:trendLabels,
        datasets:[{
            label:"Monthly Expenditure",
            data:trendValues,
            backgroundColor:"#6a0dad"
        }]
    },

    options:{
        responsive:true,
        scales:{
            y:{
                beginAtZero:true
            }
        }
    }

});

</script>

</body>
</html>

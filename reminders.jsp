<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="java.util.List" %>
<%@ page import="java.util.Calendar" %>
<%@ page import="com.smets.model.SubscriptionRow" %>
<%!
    private String escapeHtml(String value) {
        if (value == null) return "";
        return value
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;");
    }

    private String escapeJs(String value) {
        if (value == null) return "";
        return value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("'", "\\'")
            .replace("\r", "\\r")
            .replace("\n", "\\n")
            .replace("</", "<\\/");
    }
%>
<%
    if (session.getAttribute("userId") == null) {
        response.sendRedirect("login.jsp");
        return;
    }

    Integer expiringIn2DaysCount = (Integer) request.getAttribute("expiringIn2DaysCount");
    if (expiringIn2DaysCount == null) expiringIn2DaysCount = 0;

    Integer overdueCount = (Integer) request.getAttribute("overdueCount");
    if (overdueCount == null) overdueCount = 0;

    Integer expiringTomorrowCount = (Integer) request.getAttribute("expiringTomorrowCount");
    if (expiringTomorrowCount == null) expiringTomorrowCount = 0;

    Integer failedPaymentsCount = (Integer) request.getAttribute("failedPaymentsCount");
    if (failedPaymentsCount == null) failedPaymentsCount = 0;

    List<SubscriptionRow> calendarSubs = (List<SubscriptionRow>) request.getAttribute("calendarSubs");
    List<SubscriptionRow> urgentSubs = (List<SubscriptionRow>) request.getAttribute("urgentSubs");

    Boolean showReminderPopup = (Boolean) request.getAttribute("showReminderPopup");
    if (showReminderPopup == null) showReminderPopup = false;

    // Pass current year/month to JavaScript for initial calendar render
    Calendar cal = Calendar.getInstance();
    int year = cal.get(Calendar.YEAR);
    int month = cal.get(Calendar.MONTH); // 0-based, matches JavaScript's getMonth()
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <title>Reminders - SMETS</title>
    <link rel="stylesheet" href="css/styles.css">
</head>
<body>

<div class="app-layout">

    <!-- SIDEBAR -->
    <div class="sidebar">
        <div class="sidebar-logo">SMETS</div>
        <nav class="sidebar-nav">
            <a href="DashboardServlet">Dashboard</a>
            <a href="SubscriptionsPageServlet">Subscriptions</a>
            <a href="payments.jsp">Payments</a>
            <a href="RemindersServlet" class="active">Reminders</a>
            <a href="profile.jsp">Profile</a>
        </nav>
        <a href="LogoutServlet" class="sidebar-logout">Logout</a>
    </div>

    <!-- MAIN CONTENT -->
    <div class="main-content">

        <div class="top-bar">
            <div>
                <h2>Reminders</h2>
                <p class="subtext">Stay on top of your upcoming and overdue renewals</p>
            </div>
        </div>

        <!-- STATS -->
        <div class="stats-row">
            <div class="stat-card">
                <h3><%= expiringIn2DaysCount %></h3>
                <p>Expiring in 2 Days</p>
            </div>
            <div class="stat-card">
                <h3><%= overdueCount %></h3>
                <p>Overdue</p>
            </div>
            <div class="stat-card">
                <h3><%= expiringTomorrowCount %></h3>
                <p>Expiring Tomorrow</p>
            </div>
            <div class="stat-card">
                <h3><%= failedPaymentsCount %></h3>
                <p>Failed Payments</p>
            </div>
        </div>

        <!-- CALENDAR -->
        <div class="calendar-card">
            <div class="calendar-nav">
                <button onclick="changeMonth(-1)" class="cal-nav-btn">&lt; Prev</button>
                <h3 id="calendarTitle"></h3>
                <button onclick="changeMonth(1)" class="cal-nav-btn">Next &gt;</button>
            </div>

            <div class="calendar-grid calendar-header-row">
                <div>Sun</div><div>Mon</div><div>Tue</div><div>Wed</div>
                <div>Thu</div><div>Fri</div><div>Sat</div>
            </div>

            <div class="calendar-grid" id="calendarBody"></div>
        </div>

        <!-- REMINDER CARDS -->
        <div class="table-card">
            <h3>Action Needed</h3>

            <% if (urgentSubs == null || urgentSubs.isEmpty()) { %>
                <p class="empty-state">Nothing urgent right now. You're all caught up!</p>
            <% } else { %>
                <div class="sub-card-grid">
                    <% for (SubscriptionRow row : urgentSubs) { %>
                        <div class="sub-card reminder-card">
                            <div class="sub-card-top">
                                <div class="sub-logo">&#128279;</div>
                                <span class="status-badge status-inactive"><%= escapeHtml(row.nextRenewal) %></span>
                            </div>
                            <h4><%= escapeHtml(row.serviceName) %></h4>
                            <p class="sub-card-meta"><%= escapeHtml(row.category) %> &bull; <%= escapeHtml(row.price) %></p>

                            <div class="sub-card-actions">
                                <a href="ManageSubscriptionServlet?id=<%= row.id %>" class="toggle-btn">Manage</a>
                                <a href="payments.jsp?id=<%= row.id %>" class="toggle-btn">Pay</a>
                            </div>

                            <div class="snooze-row">
                                <span class="snooze-label">Snooze:</span>
                                <form action="SubscriptionServlet" method="post" class="snooze-form">
                                    <input type="hidden" name="action" value="snooze">
                                    <input type="hidden" name="subscriptionId" value="<%= row.id %>">
                                    <button type="submit" name="snoozeMinutes" value="30" class="snooze-btn">30m</button>
                                    <button type="submit" name="snoozeMinutes" value="60" class="snooze-btn">1h</button>
                                    <button type="submit" name="snoozeMinutes" value="120" class="snooze-btn">2h</button>
                                    <button type="submit" name="snoozeMinutes" value="180" class="snooze-btn">3h</button>
                                </form>
                            </div>
                        </div>
                    <% } %>
                </div>
            <% } %>
        </div>

    </div>
</div>

<!-- LOGIN POPUP -->
<% if (showReminderPopup && urgentSubs != null && !urgentSubs.isEmpty()) { %>
<div id="reminderPopupOverlay" class="popup-overlay">
    <div class="popup-box">
        <div class="popup-header">
            <h3>You have <%= urgentSubs.size() %> subscription<%= urgentSubs.size() > 1 ? "s" : "" %> needing attention</h3>
            <button class="popup-close" onclick="closeReminderPopup()">&times;</button>
        </div>

        <div class="popup-list">
            <% for (SubscriptionRow row : urgentSubs) { %>
                <div class="popup-item">
                    <div class="sub-logo">&#128279;</div>
                    <div class="popup-item-info">
                        <h4><%= escapeHtml(row.serviceName) %></h4>
                        <p><%= escapeHtml(row.category) %> &bull; <%= escapeHtml(row.price) %> &bull; <%= escapeHtml(row.nextRenewal) %></p>
                    </div>
                    <div class="popup-item-actions">
                        <a href="ManageSubscriptionServlet?id=<%= row.id %>" class="toggle-btn">Manage</a>
                        <a href="payments.jsp?id=<%= row.id %>" class="toggle-btn">Pay</a>
                        <form action="SubscriptionServlet" method="post" class="snooze-form">
                            <input type="hidden" name="action" value="snooze">
                            <input type="hidden" name="subscriptionId" value="<%= row.id %>">
                            <select name="snoozeMinutes" class="snooze-select" onchange="this.form.submit()">
                                <option value="">Snooze...</option>
                                <option value="30">30 min</option>
                                <option value="60">1 hour</option>
                                <option value="120">2 hours</option>
                                <option value="180">3 hours</option>
                            </select>
                        </form>
                    </div>
                </div>
            <% } %>
        </div>
    </div>
</div>
<script>
    function closeReminderPopup() {
        document.getElementById('reminderPopupOverlay').style.display = 'none';
    }
</script>
<% } %>

<!-- CALENDAR JAVASCRIPT -->
<script>
    // Pass all subscription renewal dates + names from Java into JS
    // so the calendar can place chips on the right day cells across any month.
    const subRenewals = [
        <%
            if (calendarSubs != null) {
                boolean first = true;
                for (SubscriptionRow row : calendarSubs) {
                    if (!first) { %>,<% }
                    first = false;
        %>
        { date: "<%= escapeJs(row.nextRenewal) %>", name: "<%= escapeJs(row.serviceName) %>" }
        <%
                }
            }
        %>
    ];

    const monthNames = ["January","February","March","April","May","June",
                        "July","August","September","October","November","December"];

    // Start on the current month
    let currentYear = <%= year %>;
    let currentMonth = <%= month %>; // 0-based (Jan=0)

    function escapeHtmlClient(value) {
        return String(value ?? "")
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/"/g, "&quot;")
            .replace(/'/g, "&#39;");
    }

    function renderCalendar(year, month) {
        document.getElementById("calendarTitle").textContent = monthNames[month] + " " + year;

        const firstDay = new Date(year, month, 1).getDay(); // 0=Sun
        const daysInMonth = new Date(year, month + 1, 0).getDate();

        let html = "";

        // Empty cells before the 1st
        for (let i = 0; i < firstDay; i++) {
            html += '<div class="calendar-cell empty"></div>';
        }

        for (let day = 1; day <= daysInMonth; day++) {
            // Format the date as YYYY-MM-DD to match the DB format
            const mm = String(month + 1).padStart(2, "0");
            const dd = String(day).padStart(2, "0");
            const dateStr = year + "-" + mm + "-" + dd;

            // Find any subscriptions renewing on this date
            const matches = subRenewals.filter(s => s.date === dateStr);

            let chips = matches.map(s => {
                const safeName = escapeHtmlClient(s.name);
                return '<div class="cal-sub-chip" title="' + safeName + '">' + safeName + '</div>';
            }).join("");

            html += '<div class="calendar-cell">'
                  + '<span class="cal-day-num">' + day + '</span>'
                  + chips
                  + '</div>';
        }

        document.getElementById("calendarBody").innerHTML = html;
    }

    function changeMonth(direction) {
        currentMonth += direction;
        if (currentMonth > 11) { currentMonth = 0; currentYear++; }
        if (currentMonth < 0)  { currentMonth = 11; currentYear--; }
        renderCalendar(currentYear, currentMonth);
    }

    // Initial render
    renderCalendar(currentYear, currentMonth);
</script>

</body>
</html>

import com.smets.model.SubscriptionRow;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

@WebServlet("/RemindersServlet")
public class RemindersServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession();
        Object userIdObj = session.getAttribute("userId");

        if (userIdObj == null) {
            response.sendRedirect("login.jsp");
            return;
        }

        int userId = (Integer) userIdObj;

        // Optional navigation params -- which month/year to show on the calendar.
        // Defaults to the current month if not specified.
        String monthParam = request.getParameter("month");
        String yearParam = request.getParameter("year");

        int targetMonth;
        int targetYear;

        java.util.Calendar nowCal = java.util.Calendar.getInstance();
        if (monthParam != null && yearParam != null) {
            try {
                targetMonth = Integer.parseInt(monthParam);
                targetYear = Integer.parseInt(yearParam);
            } catch (NumberFormatException e) {
                targetMonth = nowCal.get(java.util.Calendar.MONTH);
                targetYear = nowCal.get(java.util.Calendar.YEAR);
            }
        } else {
            targetMonth = nowCal.get(java.util.Calendar.MONTH);
            targetYear = nowCal.get(java.util.Calendar.YEAR);
        }

        Connection conn = null;

        // Which month/year the calendar should display -- defaults to the current month,
        // but can be navigated via ?calMonth=X&calYear=Y from the Previous/Next links.
        int calMonth, calYear;
        try {
            calMonth = Integer.parseInt(request.getParameter("calMonth"));
            calYear = Integer.parseInt(request.getParameter("calYear"));
        } catch (NumberFormatException | NullPointerException e) {
            calMonth = nowCal.get(java.util.Calendar.MONTH) + 1; // store as 1-based (1=Jan)
            calYear = nowCal.get(java.util.Calendar.YEAR);
        }

        int expiringIn2DaysCount = 0;
        int overdueCount = 0;
        int expiringTomorrowCount = 0;
        int failedPaymentsCount = 0;

        // Subscriptions renewing in the current calendar month, for the calendar grid.
        // Each row carries its renewal date so the JSP can place it on the right day cell.
        List<SubscriptionRow> calendarSubs = new ArrayList<>();

        // All subscriptions that are overdue, expiring tomorrow, or expiring within 2 days --
        // this combined list drives both the on-page reminder cards and the login popup.
        List<SubscriptionRow> urgentSubs = new ArrayList<>();

        try {
            conn = DBConnection.getConnection();

            // 1. Expiring in next 2 days (but not today/tomorrow specifically -- this matches
            //    the "Expiring in 2 Days" stat card as a general near-term window)
            expiringIn2DaysCount = countByCondition(conn, userId,
                "next_renewal_date BETWEEN CURDATE() AND DATE_ADD(CURDATE(), INTERVAL 2 DAY)");

            // 2. Overdue -- renewal date already passed but subscription is still ACTIVE
            overdueCount = countByCondition(conn, userId,
                "next_renewal_date < CURDATE()");

            // 3. Expiring tomorrow specifically
            expiringTomorrowCount = countByCondition(conn, userId,
                "next_renewal_date = DATE_ADD(CURDATE(), INTERVAL 1 DAY)");

            // 4. Failed payments -- count from the payments table, not subscriptions
            String failedSql = "SELECT COUNT(*) AS total FROM payments WHERE user_id = ? AND status = 'FAILED'";
            PreparedStatement failedStmt = conn.prepareStatement(failedSql);
            failedStmt.setInt(1, userId);
            ResultSet failedRs = failedStmt.executeQuery();
            if (failedRs.next()) {
                failedPaymentsCount = failedRs.getInt("total");
            }

            // 5. Calendar data -- all ACTIVE subscriptions with future renewal dates
            //    (not just current month, so the user can navigate forward months too)
            String calendarSql = "SELECT subscription_id, service_name, category, billing_cycle, " +
                                  "monthly_cost, yearly_cost, status, next_renewal_date " +
                                  "FROM subscriptions WHERE user_id = ? AND status = 'ACTIVE' " +
                                  "AND next_renewal_date >= CURDATE() " +
                                  "ORDER BY next_renewal_date ASC";
            PreparedStatement calStmt = conn.prepareStatement(calendarSql);
            calStmt.setInt(1, userId);
            ResultSet calRs = calStmt.executeQuery();
            while (calRs.next()) {
                calendarSubs.add(buildRow(calRs));
            }

            // 6. Urgent list -- overdue OR expiring within 2 days (covers "tomorrow" too)
            String urgentSql = "SELECT subscription_id, service_name, category, billing_cycle, " +
                                "monthly_cost, yearly_cost, status, next_renewal_date " +
                                "FROM subscriptions WHERE user_id = ? AND status = 'ACTIVE' " +
                                "AND (next_renewal_date < CURDATE() " +
                                "OR next_renewal_date BETWEEN CURDATE() AND DATE_ADD(CURDATE(), INTERVAL 2 DAY)) " +
                                "ORDER BY next_renewal_date ASC";
            PreparedStatement urgentStmt = conn.prepareStatement(urgentSql);
            urgentStmt.setInt(1, userId);
            ResultSet urgentRs = urgentStmt.executeQuery();
            while (urgentRs.next()) {
                urgentSubs.add(buildRow(urgentRs));
            }

            // Remove any subscription that's currently snoozed (snooze time hasn't elapsed yet)
            @SuppressWarnings("unchecked")
            java.util.Map<Integer, Long> snoozeMap =
                (java.util.Map<Integer, Long>) session.getAttribute("snoozeMap");

            if (snoozeMap != null) {
                long now = System.currentTimeMillis();
                urgentSubs.removeIf(row -> {
                    Long snoozeUntil = snoozeMap.get(row.id);
                    return snoozeUntil != null && snoozeUntil > now;
                });
            }

            request.setAttribute("expiringIn2DaysCount", expiringIn2DaysCount);
            request.setAttribute("overdueCount", overdueCount);
            request.setAttribute("expiringTomorrowCount", expiringTomorrowCount);
            request.setAttribute("failedPaymentsCount", failedPaymentsCount);
            request.setAttribute("calendarSubs", calendarSubs);
            request.setAttribute("urgentSubs", urgentSubs);

            // Decide whether the login popup should fire on this page view.
            // "reminderPopupShown" is set on the session the first time it's shown,
            // so it won't repeat again until the next fresh login (new session).
            boolean showPopup = !urgentSubs.isEmpty() && session.getAttribute("reminderPopupShown") == null;
            request.setAttribute("showReminderPopup", showPopup);
            if (showPopup) {
                session.setAttribute("reminderPopupShown", true);
            }

            request.getRequestDispatcher("reminders.jsp").forward(request, response);

        } catch (SQLException e) {
            e.printStackTrace();
            request.setAttribute("error", "Could not load reminders.");
            request.setAttribute("calendarSubs", new ArrayList<SubscriptionRow>());
            request.setAttribute("urgentSubs", new ArrayList<SubscriptionRow>());
            request.setAttribute("showReminderPopup", false);
            request.getRequestDispatcher("reminders.jsp").forward(request, response);

        } finally {
            if (conn != null) {
                try {
                    conn.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    private int countByCondition(Connection conn, int userId, String condition) throws SQLException {
        String sql = "SELECT COUNT(*) AS total FROM subscriptions " +
                     "WHERE user_id = ? AND status = 'ACTIVE' AND " + condition;
        PreparedStatement stmt = conn.prepareStatement(sql);
        stmt.setInt(1, userId);
        ResultSet rs = stmt.executeQuery();
        return rs.next() ? rs.getInt("total") : 0;
    }

    private SubscriptionRow buildRow(ResultSet rs) throws SQLException {
        SubscriptionRow row = new SubscriptionRow();
        row.id = rs.getInt("subscription_id");
        row.serviceName = rs.getString("service_name");
        row.category = rs.getString("category");
        row.status = rs.getString("status");

        String billingCycle = rs.getString("billing_cycle");
        if ("Monthly".equals(billingCycle)) {
            row.price = rs.getBigDecimal("monthly_cost") + " / mo";
        } else {
            row.price = rs.getBigDecimal("yearly_cost") + " / yr";
        }

        java.sql.Date nextRenewal = rs.getDate("next_renewal_date");
        row.nextRenewal = (nextRenewal != null) ? nextRenewal.toString() : "-";

        return row;
    }
}
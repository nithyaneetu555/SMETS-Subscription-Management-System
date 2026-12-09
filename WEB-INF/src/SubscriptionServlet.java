import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

@WebServlet("/SubscriptionServlet")
public class SubscriptionServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        // 1. Make sure the user is logged in
        HttpSession session = request.getSession();
        Object userIdObj = session.getAttribute("userId");

        if (userIdObj == null) {
            response.sendRedirect("login.jsp");
            return;
        }

        int userId = (Integer) userIdObj;
        String action = request.getParameter("action");

        if ("add".equals(action)) {
            handleAddSubscription(request, response, userId);
        } else if ("toggleStatus".equals(action)) {
            handleToggleStatus(request, response, userId);
        } else if ("delete".equals(action)) {
            handleDelete(request, response, userId);
        } else if ("renew".equals(action)) {
            handleRenew(request, response, userId);
        } else if ("snooze".equals(action)) {
            handleSnooze(request, response, userId);
        } else {
            response.sendRedirect("DashboardServlet");
        }
    }

    private void handleSnooze(HttpServletRequest request, HttpServletResponse response, int userId)
            throws ServletException, IOException {

        String idParam = request.getParameter("subscriptionId");
        String minutesParam = request.getParameter("snoozeMinutes");

        if (idParam == null || minutesParam == null) {
            response.sendRedirect("RemindersServlet");
            return;
        }

        int subscriptionId = Integer.parseInt(idParam);
        int snoozeMinutes = Integer.parseInt(minutesParam);

        // We don't have a dedicated "snoozed_until" column, so we track snoozes
        // in-session: a map of subscriptionId -> the timestamp it's snoozed until.
        // This is intentionally lightweight (resets on logout) rather than a schema change.
        HttpSession session = request.getSession();

        @SuppressWarnings("unchecked")
        java.util.Map<Integer, Long> snoozeMap =
            (java.util.Map<Integer, Long>) session.getAttribute("snoozeMap");

        if (snoozeMap == null) {
            snoozeMap = new java.util.HashMap<>();
        }

        long snoozeUntil = System.currentTimeMillis() + (snoozeMinutes * 60_000L);

        // Cap the snooze so it can never push past the subscription's actual renewal date --
        // we fetch next_renewal_date and compare, capping snoozeUntil if needed.
        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            String sql = "SELECT next_renewal_date FROM subscriptions WHERE subscription_id = ? AND user_id = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, subscriptionId);
            stmt.setInt(2, userId);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                java.sql.Date renewalDate = rs.getDate("next_renewal_date");
                if (renewalDate != null) {
                    long renewalMillis = renewalDate.getTime();
                    if (snoozeUntil > renewalMillis) {
                        snoozeUntil = renewalMillis;
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            if (conn != null) {
                try { conn.close(); } catch (SQLException e) { e.printStackTrace(); }
            }
        }

        snoozeMap.put(subscriptionId, snoozeUntil);
        session.setAttribute("snoozeMap", snoozeMap);

        response.sendRedirect("RemindersServlet");
    }

    private void handleDelete(HttpServletRequest request, HttpServletResponse response, int userId)
            throws ServletException, IOException {

        String idParam = request.getParameter("subscriptionId");
        if (idParam == null || idParam.trim().isEmpty()) {
            response.sendRedirect("SubscriptionsPageServlet");
            return;
        }

        int subscriptionId = Integer.parseInt(idParam);
        Connection conn = null;

        try {
            conn = DBConnection.getConnection();

            // "Delete" here means mark INACTIVE, not a real row deletion --
            // this preserves payment history and matches the toggle's INACTIVE state.
            // A genuine UPI/autopay mandate (if any) can't be cancelled from here;
            // the JSP shows a message telling the user to cancel that manually.
            String sql = "UPDATE subscriptions SET status = 'INACTIVE' " +
                         "WHERE subscription_id = ? AND user_id = ?";

            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, subscriptionId);
            stmt.setInt(2, userId);
            stmt.executeUpdate();

            response.sendRedirect("SubscriptionsPageServlet");

        } catch (SQLException e) {
            e.printStackTrace();
            response.sendRedirect("SubscriptionsPageServlet");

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

    private void handleRenew(HttpServletRequest request, HttpServletResponse response, int userId)
            throws ServletException, IOException {

        String idParam = request.getParameter("subscriptionId");
        if (idParam == null || idParam.trim().isEmpty()) {
            response.sendRedirect("SubscriptionsPageServlet");
            return;
        }

        int subscriptionId = Integer.parseInt(idParam);
        Connection conn = null;

        try {
            conn = DBConnection.getConnection();

            // 1. Fetch the subscription's current details -- we need the service name,
            //    billing cycle, and the cost to know what payment amount to record
            //    and how far to push next_renewal_date forward.
            String selectSql = "SELECT service_name, billing_cycle, monthly_cost, yearly_cost " +
                                "FROM subscriptions WHERE subscription_id = ? AND user_id = ?";
            PreparedStatement selectStmt = conn.prepareStatement(selectSql);
            selectStmt.setInt(1, subscriptionId);
            selectStmt.setInt(2, userId);
            java.sql.ResultSet rs = selectStmt.executeQuery();

            if (!rs.next()) {
                response.sendRedirect("SubscriptionsPageServlet");
                return;
            }

            String serviceName = rs.getString("service_name");
            String billingCycle = rs.getString("billing_cycle");
            BigDecimal amount = "Monthly".equals(billingCycle)
                    ? rs.getBigDecimal("monthly_cost")
                    : rs.getBigDecimal("yearly_cost");

            // 2. Insert a payment record -- service_name is copied here (not just linked by id)
            //    so payment history survives even if the subscription is later deleted.
            String insertPaymentSql = "INSERT INTO payments " +
                    "(subscription_id, user_id, service_name, amount, status) " +
                    "VALUES (?, ?, ?, ?, 'SUCCESS')";
            PreparedStatement insertStmt = conn.prepareStatement(insertPaymentSql);
            insertStmt.setInt(1, subscriptionId);
            insertStmt.setInt(2, userId);
            insertStmt.setString(3, serviceName);
            insertStmt.setBigDecimal(4, amount);
            insertStmt.executeUpdate();

            // 3. Update last_renewal_date to today, and push next_renewal_date forward
            //    by one billing cycle (+1 month for Monthly, +1 year for Yearly).
            String updateSql;
            if ("Monthly".equals(billingCycle)) {
                updateSql = "UPDATE subscriptions SET last_renewal_date = CURDATE(), " +
                            "next_renewal_date = DATE_ADD(CURDATE(), INTERVAL 1 MONTH) " +
                            "WHERE subscription_id = ? AND user_id = ?";
            } else {
                updateSql = "UPDATE subscriptions SET last_renewal_date = CURDATE(), " +
                            "next_renewal_date = DATE_ADD(CURDATE(), INTERVAL 1 YEAR) " +
                            "WHERE subscription_id = ? AND user_id = ?";
            }
            PreparedStatement updateStmt = conn.prepareStatement(updateSql);
            updateStmt.setInt(1, subscriptionId);
            updateStmt.setInt(2, userId);
            updateStmt.executeUpdate();

            response.sendRedirect("ManageSubscriptionServlet?id=" + subscriptionId);

        } catch (SQLException e) {
            e.printStackTrace();
            response.sendRedirect("SubscriptionsPageServlet");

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

    private void handleToggleStatus(HttpServletRequest request, HttpServletResponse response, int userId)
            throws ServletException, IOException {

        String idParam = request.getParameter("subscriptionId");

        if (idParam == null || idParam.trim().isEmpty()) {
            response.sendRedirect("DashboardServlet");
            return;
        }

        int subscriptionId = Integer.parseInt(idParam);
        Connection conn = null;

        try {
            conn = DBConnection.getConnection();

            // Flip ACTIVE <-> INACTIVE, but only for a subscription owned by this user
            // (the user_id check here is what stops one user from toggling another user's row)
            String sql = "UPDATE subscriptions SET status = " +
                         "CASE WHEN status = 'ACTIVE' THEN 'INACTIVE' ELSE 'ACTIVE' END " +
                         "WHERE subscription_id = ? AND user_id = ?";

            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, subscriptionId);
            stmt.setInt(2, userId);
            stmt.executeUpdate();

            response.sendRedirect("DashboardServlet");

        } catch (SQLException e) {
            e.printStackTrace();
            response.sendRedirect("DashboardServlet");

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

    private void handleAddSubscription(HttpServletRequest request, HttpServletResponse response, int userId)
            throws ServletException, IOException {

        String serviceName = request.getParameter("serviceName");
        String category = request.getParameter("category");
        String billingCycle = request.getParameter("billingCycle");
        String monthlyCostStr = request.getParameter("monthlyCost");
        String yearlyCostStr = request.getParameter("yearlyCost");
        String lastRenewalStr = request.getParameter("lastRenewalDate");
        String nextRenewalStr = request.getParameter("nextRenewalDate");

        // 1. Basic required-field validation
        if (serviceName == null || serviceName.trim().isEmpty() ||
            category == null || category.trim().isEmpty() ||
            billingCycle == null || billingCycle.trim().isEmpty() ||
            lastRenewalStr == null || lastRenewalStr.trim().isEmpty() ||
            nextRenewalStr == null || nextRenewalStr.trim().isEmpty()) {

            request.setAttribute("error", "Please fill in all required fields.");
            request.getRequestDispatcher("addSubscription.jsp").forward(request, response);
            return;
        }

        // 2. Billing-cycle-dependent cost validation
        //    Monthly -> monthlyCost required, yearlyCost optional (left null)
        //    Yearly  -> yearlyCost required, monthlyCost optional (left null)
        BigDecimal monthlyCost = null;
        BigDecimal yearlyCost = null;

        try {
            if ("Monthly".equals(billingCycle)) {
                if (monthlyCostStr == null || monthlyCostStr.trim().isEmpty()) {
                    request.setAttribute("error", "Monthly cost is required for a Monthly billing cycle.");
                    request.getRequestDispatcher("addSubscription.jsp").forward(request, response);
                    return;
                }
                monthlyCost = new BigDecimal(monthlyCostStr);
                if (yearlyCostStr != null && !yearlyCostStr.trim().isEmpty()) {
                    yearlyCost = new BigDecimal(yearlyCostStr);
                }
            } else if ("Yearly".equals(billingCycle)) {
                if (yearlyCostStr == null || yearlyCostStr.trim().isEmpty()) {
                    request.setAttribute("error", "Yearly cost is required for a Yearly billing cycle.");
                    request.getRequestDispatcher("addSubscription.jsp").forward(request, response);
                    return;
                }
                yearlyCost = new BigDecimal(yearlyCostStr);
                if (monthlyCostStr != null && !monthlyCostStr.trim().isEmpty()) {
                    monthlyCost = new BigDecimal(monthlyCostStr);
                }
            }
        } catch (NumberFormatException e) {
            request.setAttribute("error", "Please enter valid numbers for cost fields.");
            request.getRequestDispatcher("addSubscription.jsp").forward(request, response);
            return;
        }

        Connection conn = null;

        try {
            conn = DBConnection.getConnection();

            String sql = "INSERT INTO subscriptions " +
                         "(user_id, service_name, category, billing_cycle, monthly_cost, yearly_cost, " +
                         "status, last_renewal_date, next_renewal_date) " +
                         "VALUES (?, ?, ?, ?, ?, ?, 'ACTIVE', ?, ?)";

            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, userId);
            stmt.setString(2, serviceName.trim());
            stmt.setString(3, category);
            stmt.setString(4, billingCycle);

            if (monthlyCost != null) {
                stmt.setBigDecimal(5, monthlyCost);
            } else {
                stmt.setNull(5, java.sql.Types.DECIMAL);
            }

            if (yearlyCost != null) {
                stmt.setBigDecimal(6, yearlyCost);
            } else {
                stmt.setNull(6, java.sql.Types.DECIMAL);
            }

            stmt.setDate(7, Date.valueOf(lastRenewalStr));
            stmt.setDate(8, Date.valueOf(nextRenewalStr));

            stmt.executeUpdate();

            // Success -> back to dashboard so the user sees it reflected
            response.sendRedirect("DashboardServlet");

        } catch (SQLException e) {
            e.printStackTrace();
            request.setAttribute("error", "Something went wrong while saving. Please try again.");
            request.getRequestDispatcher("addSubscription.jsp").forward(request, response);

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
}
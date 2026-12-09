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

@WebServlet("/SubscriptionsPageServlet")
public class SubscriptionsPageServlet extends HttpServlet {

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
        System.out.println("DEBUG SubscriptionsPage: userId = " + userId);

        // Optional filter/sort params from the page (category dropdown, active/expired toggle)
        // "ALL" is the default when no specific category is chosen.
        String categoryFilter = request.getParameter("category");
        if (categoryFilter == null || categoryFilter.trim().isEmpty()) {
            categoryFilter = "ALL";
        }

        // statusFilter: "ACTIVE", "INACTIVE", or "ALL"
        String statusFilter = request.getParameter("status");
        if (statusFilter == null || statusFilter.trim().isEmpty()) {
            statusFilter = "ALL";
        }

        Connection conn = null;

        double totalMonthlySpend = 0;
        double totalYearlySpend = 0;
        int upcomingRenewals = 0;
        List<SubscriptionRow> monthlyList = new ArrayList<>();
        List<SubscriptionRow> yearlyList = new ArrayList<>();

        try {
            conn = DBConnection.getConnection();

            // 1. Total monthly spend (active monthly subscriptions only)
            String monthlyTotalSql = "SELECT SUM(monthly_cost) AS total FROM subscriptions " +
                                      "WHERE user_id = ? AND status = 'ACTIVE' AND billing_cycle = 'Monthly'";
            PreparedStatement monthlyTotalStmt = conn.prepareStatement(monthlyTotalSql);
            monthlyTotalStmt.setInt(1, userId);
            ResultSet monthlyTotalRs = monthlyTotalStmt.executeQuery();
            if (monthlyTotalRs.next()) {
                totalMonthlySpend = monthlyTotalRs.getDouble("total");
            }

            // 2. Total yearly spend (active yearly subscriptions only)
            String yearlyTotalSql = "SELECT SUM(yearly_cost) AS total FROM subscriptions " +
                                     "WHERE user_id = ? AND status = 'ACTIVE' AND billing_cycle = 'Yearly'";
            PreparedStatement yearlyTotalStmt = conn.prepareStatement(yearlyTotalSql);
            yearlyTotalStmt.setInt(1, userId);
            ResultSet yearlyTotalRs = yearlyTotalStmt.executeQuery();
            if (yearlyTotalRs.next()) {
                totalYearlySpend = yearlyTotalRs.getDouble("total");
            }

            // 3. Upcoming renewals (next 2 days), same logic as dashboard
            String renewalSql = "SELECT COUNT(*) AS total FROM subscriptions " +
                                 "WHERE user_id = ? AND status = 'ACTIVE' " +
                                 "AND next_renewal_date BETWEEN CURDATE() AND DATE_ADD(CURDATE(), INTERVAL 2 DAY)";
            PreparedStatement renewalStmt = conn.prepareStatement(renewalSql);
            renewalStmt.setInt(1, userId);
            ResultSet renewalRs = renewalStmt.executeQuery();
            if (renewalRs.next()) {
                upcomingRenewals = renewalRs.getInt("total");
            }

            // 4. Monthly subscriptions list (filtered + sorted)
            monthlyList = fetchSubscriptionList(conn, userId, "Monthly", categoryFilter, statusFilter);
            System.out.println("DEBUG SubscriptionsPage: monthlyList size = " + monthlyList.size());

            // 5. Yearly subscriptions list (filtered + sorted)
            yearlyList = fetchSubscriptionList(conn, userId, "Yearly", categoryFilter, statusFilter);

            // 6. Combined "All" list -- merge monthly + yearly, then re-sort together
            //    by next renewal date so the All tab shows one unified timeline.
            List<SubscriptionRow> allList = new ArrayList<>();
            allList.addAll(monthlyList);
            allList.addAll(yearlyList);
            allList.sort((a, b) -> a.nextRenewal.compareTo(b.nextRenewal));

            // 7. Pass everything to the JSP
            request.setAttribute("totalMonthlySpend", totalMonthlySpend);
            request.setAttribute("totalYearlySpend", totalYearlySpend);
            request.setAttribute("upcomingRenewals", upcomingRenewals);
            request.setAttribute("monthlyList", monthlyList);
            request.setAttribute("yearlyList", yearlyList);
            request.setAttribute("allList", allList);
            request.setAttribute("monthlyCount", monthlyList.size());
            request.setAttribute("yearlyCount", yearlyList.size());
            request.setAttribute("allCount", allList.size());
            request.setAttribute("selectedCategory", categoryFilter);
            request.setAttribute("selectedStatus", statusFilter);

            request.getRequestDispatcher("subscriptions.jsp").forward(request, response);

        } catch (SQLException e) {
            e.printStackTrace();
            request.setAttribute("error", "Could not load subscriptions.");
            request.setAttribute("monthlyList", new ArrayList<SubscriptionRow>());
            request.setAttribute("yearlyList", new ArrayList<SubscriptionRow>());
            request.setAttribute("allList", new ArrayList<SubscriptionRow>());
            request.getRequestDispatcher("subscriptions.jsp").forward(request, response);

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

    /**
     * Fetches subscriptions for one billing cycle ("Monthly" or "Yearly"),
     * applying the category/status filters and sorting by next_renewal_date.
     */
    private List<SubscriptionRow> fetchSubscriptionList(Connection conn, int userId, String billingCycle,
                                                          String categoryFilter, String statusFilter)
            throws SQLException {

        List<SubscriptionRow> list = new ArrayList<>();

        StringBuilder sql = new StringBuilder(
            "SELECT subscription_id, service_name, category, billing_cycle, " +
            "monthly_cost, yearly_cost, status, last_renewal_date, next_renewal_date " +
            "FROM subscriptions WHERE user_id = ? AND billing_cycle = ?"
        );

        // Build the query conditionally so "ALL" means "don't filter on this column"
        if (!"ALL".equals(categoryFilter)) {
            sql.append(" AND category = ?");
        }
        if (!"ALL".equals(statusFilter)) {
            sql.append(" AND status = ?");
        }
        sql.append(" ORDER BY next_renewal_date ASC");

        PreparedStatement stmt = conn.prepareStatement(sql.toString());

        int paramIndex = 1;
        stmt.setInt(paramIndex++, userId);
        stmt.setString(paramIndex++, billingCycle);
        if (!"ALL".equals(categoryFilter)) {
            stmt.setString(paramIndex++, categoryFilter);
        }
        if (!"ALL".equals(statusFilter)) {
            stmt.setString(paramIndex++, statusFilter);
        }

        ResultSet rs = stmt.executeQuery();

        while (rs.next()) {
            SubscriptionRow row = new SubscriptionRow();
            row.id = rs.getInt("subscription_id");
            row.serviceName = rs.getString("service_name");
            row.category = rs.getString("category");
            row.status = rs.getString("status");

            if ("Monthly".equals(billingCycle)) {
                row.price = rs.getBigDecimal("monthly_cost") + " / mo";
            } else {
                row.price = rs.getBigDecimal("yearly_cost") + " / yr";
            }

            java.sql.Date nextRenewal = rs.getDate("next_renewal_date");
            row.nextRenewal = (nextRenewal != null) ? nextRenewal.toString() : "-";

            list.add(row);
        }

        return list;
    }
}
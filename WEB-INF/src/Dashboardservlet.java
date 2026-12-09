import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import com.smets.model.SubscriptionRow;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@WebServlet("/DashboardServlet")
public class DashboardServlet extends HttpServlet {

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
        Connection conn = null;

        // categorySpend will hold: "Entertainment" -> 499.00, "Education" -> 200.00, etc.
        // Using LinkedHashMap so category order stays consistent for the chart.
        Map<String, Double> monthlyCategorySpend = new LinkedHashMap<>();
        Map<String, Double> yearlyCategorySpend = new LinkedHashMap<>();
        Map<String, Double> monthlyTrend = new LinkedHashMap<>();
        int activeCount = 0;
        int totalCount = 0;
        int upcomingRenewals = 0;

        try {
            conn = DBConnection.getConnection();

            // 1. Count active subscriptions
            String countSql = "SELECT COUNT(*) AS total FROM subscriptions " +
                               "WHERE user_id = ? AND status = 'ACTIVE'";
            PreparedStatement countStmt = conn.prepareStatement(countSql);
            countStmt.setInt(1, userId);
            ResultSet countRs = countStmt.executeQuery();
            if (countRs.next()) {
                activeCount = countRs.getInt("total");
            }
            // Count total subscriptions
            String totalSql = "SELECT COUNT(*) AS total FROM subscriptions WHERE user_id = ?";
            PreparedStatement totalStmt = conn.prepareStatement(totalSql);
            totalStmt.setInt(1, userId);
            ResultSet totalRs = totalStmt.executeQuery();
            if (totalRs.next()) {
                totalCount = totalRs.getInt("total");
            }

            // Count subscriptions renewing within the next 2 days
            String renewalSql =
            "SELECT COUNT(*) AS total FROM subscriptions " +
            "WHERE user_id = ? " +
            "AND status = 'ACTIVE' " +
            "AND next_renewal_date BETWEEN CURDATE() AND DATE_ADD(CURDATE(), INTERVAL 2 DAY)";

            PreparedStatement renewalStmt = conn.prepareStatement(renewalSql);
            renewalStmt.setInt(1, userId);
            ResultSet renewalRs = renewalStmt.executeQuery();

            if (renewalRs.next()) {
                upcomingRenewals = renewalRs.getInt("total");
          }
            // 2. Category-wise monthly spend.
            //    For yearly subscriptions, we divide yearly_cost by 12 so everything
            //    is expressed as an equivalent monthly figure for the chart.
            String monthlySql =
            "SELECT category, SUM(monthly_cost) AS total " +
            "FROM subscriptions " +
            "WHERE user_id=? " +
            "AND status='ACTIVE' " +
            "AND billing_cycle='Monthly' " +
            "GROUP BY category";

            PreparedStatement monthlyStmt = conn.prepareStatement(monthlySql);
            monthlyStmt.setInt(1, userId);

            ResultSet monthlyRs = monthlyStmt.executeQuery();

        while(monthlyRs.next()){

            monthlyCategorySpend.put(
                monthlyRs.getString("category"),
                monthlyRs.getDouble("total")
            );

        }

            String yearlySql =
            "SELECT category, SUM(yearly_cost) AS total " +
            "FROM subscriptions " +
            "WHERE user_id=? " +
            "AND status='ACTIVE' " +
            "AND billing_cycle='Yearly' " +
            "GROUP BY category";

            PreparedStatement yearlyStmt = conn.prepareStatement(yearlySql);
            yearlyStmt.setInt(1, userId);

            ResultSet yearlyRs = yearlyStmt.executeQuery();

        while(yearlyRs.next()){

            yearlyCategorySpend.put(
                yearlyRs.getString("category"),
                yearlyRs.getDouble("total")
            );

        }

            String trendSql =
            "SELECT MONTH(next_renewal_date) AS month_no," +
            "SUM(CASE " +
            "WHEN billing_cycle='Monthly' THEN monthly_cost " +
            "WHEN billing_cycle='Yearly' THEN yearly_cost " +
            "END) AS total " +
            "FROM subscriptions " +
            "WHERE user_id=? AND status='ACTIVE' " +
            "GROUP BY MONTH(next_renewal_date)";

            PreparedStatement trendStmt = conn.prepareStatement(trendSql);
            trendStmt.setInt(1,userId);
            ResultSet trendRs = trendStmt.executeQuery();

            String[] months = {
            "Jan","Feb","Mar","Apr","May","Jun",
            "Jul","Aug","Sep","Oct","Nov","Dec"
            };

            for(String m : months){
            monthlyTrend.put(m,0.0);
            }
            while(trendRs.next()){

                int month = trendRs.getInt("month_no");
                double total = trendRs.getDouble("total");
                monthlyTrend.put(months[month-1],total);
            }

            // 3. Full subscriptions list, for the dashboard table
            //    (includes both ACTIVE and INACTIVE so the user can re-activate ones they paused)
            List<SubscriptionRow> subscriptionList = new ArrayList<>();

            String listSql = "SELECT subscription_id, service_name, category, billing_cycle, " +
                              "monthly_cost, yearly_cost, status, next_renewal_date " +
                              "FROM subscriptions WHERE user_id = ? ORDER BY next_renewal_date ASC";
            PreparedStatement listStmt = conn.prepareStatement(listSql);
            listStmt.setInt(1, userId);
            ResultSet listRs = listStmt.executeQuery();

            while (listRs.next()) {
                SubscriptionRow row = new SubscriptionRow();
                row.id = listRs.getInt("subscription_id");
                row.serviceName = listRs.getString("service_name");
                row.category = listRs.getString("category");
                row.status = listRs.getString("status");

                String billingCycle = listRs.getString("billing_cycle");
                if ("Monthly".equals(billingCycle)) {
                    row.price = listRs.getBigDecimal("monthly_cost") + " / mo";
                } else {
                    row.price = listRs.getBigDecimal("yearly_cost") + " / yr";
                }

                java.sql.Date nextRenewal = listRs.getDate("next_renewal_date");
                row.nextRenewal = (nextRenewal != null) ? nextRenewal.toString() : "-";

                subscriptionList.add(row);
            }

            // 4. Pass data to the JSP via request attributes
            request.setAttribute("activeCount", activeCount);
            request.setAttribute("totalCount", totalCount);
            request.setAttribute("upcomingRenewals", upcomingRenewals);
            request.setAttribute("monthlyCategorySpend", monthlyCategorySpend);
            request.setAttribute("yearlyCategorySpend", yearlyCategorySpend);
            request.setAttribute("monthlyTrend", monthlyTrend);
            request.setAttribute("subscriptionList", subscriptionList);

            request.getRequestDispatcher("dashboard.jsp").forward(request, response);

        } catch (SQLException e) {
            e.printStackTrace();
            request.setAttribute("error", "Could not load dashboard data.");
            request.setAttribute("activeCount", 0);
            request.setAttribute("monthlyCategorySpend", new LinkedHashMap<>());
            request.setAttribute("yearlyCategorySpend", new LinkedHashMap<>());
            request.setAttribute("monthlyTrend", new LinkedHashMap<>());
            request.setAttribute("subscriptionList", new ArrayList<SubscriptionRow>());
            request.getRequestDispatcher("dashboard.jsp").forward(request, response);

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
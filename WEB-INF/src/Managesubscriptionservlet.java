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

@WebServlet("/ManageSubscriptionServlet")
public class ManageSubscriptionServlet extends HttpServlet {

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

        String idParam = request.getParameter("id");
        if (idParam == null || idParam.trim().isEmpty()) {
            response.sendRedirect("SubscriptionsPageServlet");
            return;
        }

        int subscriptionId;
        try {
            subscriptionId = Integer.parseInt(idParam);
        } catch (NumberFormatException e) {
            response.sendRedirect("SubscriptionsPageServlet");
            return;
        }

        Connection conn = null;

        try {
            conn = DBConnection.getConnection();

            // The "AND user_id = ?" here is what stops a user from viewing
            // someone else's subscription just by guessing an id in the URL.
            String sql = "SELECT subscription_id, service_name, category, billing_cycle, " +
                         "monthly_cost, yearly_cost, status, last_renewal_date, next_renewal_date " +
                         "FROM subscriptions WHERE subscription_id = ? AND user_id = ?";

            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, subscriptionId);
            stmt.setInt(2, userId);
            ResultSet rs = stmt.executeQuery();

            if (!rs.next()) {
                // Either it doesn't exist, or it belongs to someone else -- treat both the same way
                response.sendRedirect("SubscriptionsPageServlet");
                return;
            }

            // Pass the raw fields individually (rather than a SubscriptionRow) since this
            // detail page needs more fields -- last renewal date, both cost columns, etc.
            request.setAttribute("subscriptionId", rs.getInt("subscription_id"));
            request.setAttribute("serviceName", rs.getString("service_name"));
            request.setAttribute("category", rs.getString("category"));
            request.setAttribute("billingCycle", rs.getString("billing_cycle"));
            request.setAttribute("monthlyCost", rs.getBigDecimal("monthly_cost"));
            request.setAttribute("yearlyCost", rs.getBigDecimal("yearly_cost"));
            request.setAttribute("status", rs.getString("status"));

            java.sql.Date lastRenewal = rs.getDate("last_renewal_date");
            request.setAttribute("lastRenewal", (lastRenewal != null) ? lastRenewal.toString() : "-");

            java.sql.Date nextRenewal = rs.getDate("next_renewal_date");
            request.setAttribute("nextRenewal", (nextRenewal != null) ? nextRenewal.toString() : "-");

            request.getRequestDispatcher("manageSubscription.jsp").forward(request, response);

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
}
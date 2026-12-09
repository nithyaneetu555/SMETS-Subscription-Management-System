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

import org.mindrot.jbcrypt.BCrypt;

@WebServlet("/LoginServlet")
public class LoginServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String email = request.getParameter("email");
        String password = request.getParameter("password");

        // 1. Basic validation
        if (email == null || email.trim().isEmpty() ||
            password == null || password.isEmpty()) {

            request.setAttribute("error", "Email and password are required.");
            request.getRequestDispatcher("login.jsp").forward(request, response);
            return;
        }

        Connection conn = null;

        try {
            conn = DBConnection.getConnection();

            // 2. Look up the user by email
            String sql = "SELECT user_id, full_name, email, password, role, status " +
                         "FROM users WHERE email = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setString(1, email.trim().toLowerCase());
            ResultSet rs = stmt.executeQuery();

            if (!rs.next()) {
                // No user with that email at all
                request.setAttribute("error", "Invalid email or password.");
                request.getRequestDispatcher("login.jsp").forward(request, response);
                return;
            }

            // 3. Check account status before checking password
            String status = rs.getString("status");
            if ("SUSPENDED".equals(status)) {
                request.setAttribute("error", "Your account has been suspended. Contact admin.");
                request.getRequestDispatcher("login.jsp").forward(request, response);
                return;
            }

            // 4. Verify password using BCrypt
            //    NOTE: we never decrypt the stored hash -- checkpw() hashes the
            //    typed password the same way and compares the two hashes.
            String storedHash = rs.getString("password");
            boolean passwordMatches = BCrypt.checkpw(password, storedHash);

            if (!passwordMatches) {
                request.setAttribute("error", "Invalid email or password.");
                request.getRequestDispatcher("login.jsp").forward(request, response);
                return;
            }

            // 5. Login successful -- create a session and store user details in it.
            //    Every protected page (dashboard, subscriptions, admin pages, etc.)
            //    will check session.getAttribute("userId") to confirm the user is logged in.
            HttpSession session = request.getSession();
            session.setAttribute("userId", rs.getInt("user_id"));
            session.setAttribute("fullName", rs.getString("full_name"));
            session.setAttribute("email", rs.getString("email"));
            session.setAttribute("role", rs.getString("role"));

            // 6. Route based on role
            String role = rs.getString("role");
            if ("ADMIN".equals(role)) {
                response.sendRedirect("admin/adminDashboard.jsp");
            } else {
                response.sendRedirect("DashboardServlet");
            }

        } catch (SQLException e) {
            e.printStackTrace();
            request.setAttribute("error", "Something went wrong. Please try again.");
            request.getRequestDispatcher("login.jsp").forward(request, response);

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
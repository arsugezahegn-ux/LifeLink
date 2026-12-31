package org.lifelink.servlet;

import org.lifelink.config.DBConnection;
import org.json.JSONObject;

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

@WebServlet("/dashboard-stats")
public class DashboardStatsServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response) throws IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        HttpSession session = request.getSession(false);

        if (session == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write(
                    new JSONObject().put("message", "Please log in.").toString()
            );
            return;
        }

        String role = (String) session.getAttribute("role");

        if (!"HOSPITAL".equals(role) && !"ADMIN".equals(role)) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.getWriter().write(
                    new JSONObject().put("message", "Access denied.").toString()
            );
            return;
        }

        try (Connection connection = DBConnection.getConnection()) {

            JSONObject result = new JSONObject();

            result.put("totalDonors",
                    getCount(connection, "SELECT COUNT(*) FROM donors"));

            result.put("availableDonors",
                    getCount(connection,
                            "SELECT COUNT(*) FROM donors WHERE available = 1"));

            result.put("unavailableDonors",
                    getCount(connection,
                            "SELECT COUNT(*) FROM donors WHERE available = 0"));

            result.put("totalRequests",
                    getCount(connection, "SELECT COUNT(*) FROM blood_requests"));

            result.put("scheduledDonations",
                    getCount(connection,
                            "SELECT COUNT(*) FROM donations WHERE status = 'Scheduled'"));

            result.put("completedDonations",
                    getCount(connection,
                            "SELECT COUNT(*) FROM donations WHERE status = 'Completed'"));

            response.setStatus(HttpServletResponse.SC_OK);
            response.getWriter().write(result.toString());

        } catch (SQLException e) {

            e.printStackTrace();

            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);

            response.getWriter().write(
                    new JSONObject()
                            .put("message", "Unable to retrieve dashboard statistics.")
                            .toString()
            );
        }
    }

    private int getCount(Connection connection, String sql)
            throws SQLException {

        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            if (resultSet.next()) {
                return resultSet.getInt(1);
            }

            return 0;
        }
    }
}
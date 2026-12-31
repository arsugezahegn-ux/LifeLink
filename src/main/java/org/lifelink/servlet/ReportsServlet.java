package org.lifelink.servlet;

import org.lifelink.config.DBConnection;
import org.json.JSONArray;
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

@WebServlet("/reports")
public class ReportsServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response) throws IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        HttpSession session = request.getSession(false);

        if (session == null ||
                (!"HOSPITAL".equals(session.getAttribute("role")) &&
                        !"ADMIN".equals(session.getAttribute("role")))) {

            response.setStatus(HttpServletResponse.SC_FORBIDDEN);

            response.getWriter().write(
                    new JSONObject()
                            .put("success", false)
                            .put("message", "Access denied.")
                            .toString()
            );
            return;
        }

        JSONObject result = new JSONObject();

        JSONArray monthlyDonations = new JSONArray();
        JSONArray requestsByBloodGroup = new JSONArray();
        JSONArray donationStatuses = new JSONArray();

        try (Connection conn = DBConnection.getConnection()) {

            // Monthly donation statistics
            String monthlySql =
                    "SELECT YEAR(donation_date) AS year, " +
                            "MONTH(donation_date) AS month, " +
                            "COUNT(*) AS total, " +
                            "SUM(CASE WHEN status = 'Completed' THEN 1 ELSE 0 END) AS completed " +
                            "FROM donations " +
                            "GROUP BY YEAR(donation_date), MONTH(donation_date) " +
                            "ORDER BY year, month";

            try (PreparedStatement ps = conn.prepareStatement(monthlySql);
                 ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    JSONObject item = new JSONObject();

                    item.put("year", rs.getInt("year"));
                    item.put("month", rs.getInt("month"));
                    item.put("total", rs.getInt("total"));
                    item.put("completed", rs.getInt("completed"));

                    monthlyDonations.put(item);
                }
            }

            // Blood requests grouped by blood group
            String bloodGroupSql =
                    "SELECT blood_group, COUNT(*) AS total " +
                            "FROM blood_requests " +
                            "GROUP BY blood_group " +
                            "ORDER BY total DESC";

            try (PreparedStatement ps = conn.prepareStatement(bloodGroupSql);
                 ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    JSONObject item = new JSONObject();

                    item.put("bloodGroup", rs.getString("blood_group"));
                    item.put("total", rs.getInt("total"));

                    requestsByBloodGroup.put(item);
                }
            }

            // Donation status statistics
            String statusSql =
                    "SELECT status, COUNT(*) AS total " +
                            "FROM donations " +
                            "GROUP BY status";

            try (PreparedStatement ps = conn.prepareStatement(statusSql);
                 ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    JSONObject item = new JSONObject();

                    item.put("status", rs.getString("status"));
                    item.put("total", rs.getInt("total"));

                    donationStatuses.put(item);
                }
            }

            result.put("success", true);
            result.put("monthlyDonations", monthlyDonations);
            result.put("requestsByBloodGroup", requestsByBloodGroup);
            result.put("donationStatuses", donationStatuses);

            response.getWriter().write(result.toString());

        } catch (Exception e) {

            e.printStackTrace();

            response.setStatus(
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR
            );

            response.getWriter().write(
                    new JSONObject()
                            .put("success", false)
                            .put("message", "Unable to generate reports.")
                            .toString()
            );
        }
    }
}
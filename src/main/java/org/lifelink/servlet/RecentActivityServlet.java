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

@WebServlet("/recent-activity")
public class RecentActivityServlet extends HttpServlet {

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

        JSONArray activities = new JSONArray();

        String sql =
                "SELECT * FROM (" +

                        "SELECT u.created_at AS activity_date, " +
                        "'Donor Registration' AS activity_type, " +
                        "CONCAT(u.full_name, ' registered as a donor (', " +
                        "d.blood_group, ').') AS description " +
                        "FROM donors d " +
                        "JOIN users u ON d.user_id = u.user_id " +

                        "UNION ALL " +

                        "SELECT br.request_date AS activity_date, " +
                        "'Blood Request' AS activity_type, " +
                        "CONCAT(u.full_name, ' submitted a blood request for ', " +
                        "r.patient_name, ' (', br.blood_group, ', ', " +
                        "br.units_needed, ' units, ', br.urgency, ' urgency).') " +
                        "AS description " +
                        "FROM blood_requests br " +
                        "JOIN recipients r ON br.recipient_id = r.recipient_id " +
                        "JOIN users u ON r.user_id = u.user_id " +

                        "UNION ALL " +

                        "SELECT dn.created_at AS activity_date, " +
                        "CONCAT('Donation ', dn.status) AS activity_type, " +
                        "CONCAT(u.full_name, ' - ', dn.units_donated, " +
                        "' unit(s), donation date: ', dn.donation_date, " +
                        "'. Status: ', dn.status, '.') AS description " +
                        "FROM donations dn " +
                        "JOIN donors d ON dn.donor_id = d.donor_id " +
                        "JOIN users u ON d.user_id = u.user_id " +

                        ") AS recent_activities " +
                        "ORDER BY activity_date DESC " +
                        "LIMIT 10";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                JSONObject activity = new JSONObject();

                activity.put("activityDate",
                        rs.getTimestamp("activity_date").toString());

                activity.put("activityType",
                        rs.getString("activity_type"));

                activity.put("description",
                        rs.getString("description"));

                activities.put(activity);
            }

            JSONObject result = new JSONObject();
            result.put("success", true);
            result.put("activities", activities);

            response.getWriter().write(result.toString());

        } catch (Exception e) {

            e.printStackTrace();

            response.setStatus(
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR
            );

            response.getWriter().write(
                    new JSONObject()
                            .put("success", false)
                            .put("message", "Unable to load recent activity.")
                            .toString()
            );
        }
    }
}
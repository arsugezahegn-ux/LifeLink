package org.lifelink.servlet;

import org.lifelink.config.DBConnection;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

@WebServlet("/staff-notifications")
public class StaffNotificationsServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response) throws IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        HttpSession session = request.getSession(false);

        if (session == null || session.getAttribute("userId") == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write(
                    new JSONObject().put("message", "Please log in first.").toString()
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

        JSONArray notifications = new JSONArray();

        String sql = """
                SELECT n.notification_id, n.message,
                       n.notification_type, n.is_read,
                       n.created_at, u.full_name, u.email, u.role
                FROM notifications n
                JOIN users u ON n.user_id = u.user_id
                ORDER BY n.created_at DESC
                """;

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            int unreadCount = 0;

            while (result.next()) {
                boolean isRead = result.getBoolean("is_read");

                JSONObject notification = new JSONObject();
                notification.put("notificationId",
                        result.getInt("notification_id"));
                notification.put("message",
                        result.getString("message"));
                notification.put("notificationType",
                        result.getString("notification_type"));
                notification.put("isRead", isRead);
                notification.put("createdAt",
                        result.getString("created_at"));
                notification.put("fullName",
                        result.getString("full_name"));
                notification.put("email",
                        result.getString("email"));
                notification.put("role",
                        result.getString("role"));

                notifications.put(notification);

                if (!isRead) {
                    unreadCount++;
                }
            }

            JSONObject resultData = new JSONObject();
            resultData.put("notifications", notifications);
            resultData.put("unreadCount", unreadCount);

            response.getWriter().write(resultData.toString());

        } catch (Exception e) {
            e.printStackTrace();

            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write(
                    new JSONObject()
                            .put("message", "Unable to load staff notifications.")
                            .toString()
            );
        }
    }
}
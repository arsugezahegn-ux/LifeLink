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

@WebServlet("/notifications")
public class NotificationsServlet extends HttpServlet {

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

        int userId = (int) session.getAttribute("userId");

        JSONArray notifications = new JSONArray();
        int unreadCount = 0;

        String sql = """
                SELECT notification_id, message, notification_type,
                       is_read, created_at
                FROM notifications
                WHERE user_id = ?
                ORDER BY created_at DESC
                """;

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, userId);

            try (ResultSet result = statement.executeQuery()) {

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

                    notifications.put(notification);

                    if (!isRead) {
                        unreadCount++;
                    }
                }
            }

            JSONObject result = new JSONObject();
            result.put("notifications", notifications);
            result.put("unreadCount", unreadCount);

            response.getWriter().write(result.toString());

        } catch (Exception e) {

            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);

            response.getWriter().write(
                    new JSONObject()
                            .put("message", "Unable to load notifications.")
                            .toString()
            );

            e.printStackTrace();
        }
    }
}
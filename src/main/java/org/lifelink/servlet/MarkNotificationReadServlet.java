package org.lifelink.servlet;

import org.lifelink.config.DBConnection;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;

@WebServlet("/mark-notification-read")
public class MarkNotificationReadServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request,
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

        StringBuilder body = new StringBuilder();
        String line;

        try (BufferedReader reader = request.getReader()) {
            while ((line = reader.readLine()) != null) {
                body.append(line);
            }
        }

        try {
            JSONObject data = new JSONObject(body.toString());
            int notificationId = data.getInt("notificationId");

            String sql = """
                    UPDATE notifications
                    SET is_read = 1
                    WHERE notification_id = ? AND user_id = ?
                    """;

            try (Connection connection = DBConnection.getConnection();
                 PreparedStatement statement = connection.prepareStatement(sql)) {

                statement.setInt(1, notificationId);
                statement.setInt(2, userId);

                int updated = statement.executeUpdate();

                if (updated == 0) {
                    response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                    response.getWriter().write(
                            new JSONObject()
                                    .put("message", "Notification not found.")
                                    .toString()
                    );
                    return;
                }

                response.getWriter().write(
                        new JSONObject()
                                .put("success", true)
                                .put("message", "Notification marked as read.")
                                .toString()
                );
            }

        } catch (Exception e) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().write(
                    new JSONObject()
                            .put("message", "Unable to update notification.")
                            .toString()
            );
            e.printStackTrace();
        }
    }
}
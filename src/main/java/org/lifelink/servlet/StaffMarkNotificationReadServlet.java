package org.lifelink.servlet;

import org.lifelink.config.DBConnection;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;

@WebServlet("/staff-mark-notification-read")
public class StaffMarkNotificationReadServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request,
                          HttpServletResponse response) throws IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        HttpSession session = request.getSession(false);

        if (session == null || session.getAttribute("role") == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write(
                    "{\"success\":false,\"message\":\"Please log in.\"}"
            );
            return;
        }

        String role = session.getAttribute("role").toString();

        if (!role.equals("HOSPITAL") && !role.equals("ADMIN")) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.getWriter().write(
                    "{\"success\":false,\"message\":\"Access denied.\"}"
            );
            return;
        }

        try {
            int notificationId = Integer.parseInt(
                    request.getParameter("notificationId")
            );

            String sql = "UPDATE notifications SET is_read = 1 WHERE notification_id = ?";

            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {

                stmt.setInt(1, notificationId);

                int updated = stmt.executeUpdate();

                if (updated > 0) {
                    response.getWriter().write(
                            "{\"success\":true,\"message\":\"Notification marked as read.\"}"
                    );
                } else {
                    response.getWriter().write(
                            "{\"success\":false,\"message\":\"Notification not found.\"}"
                    );
                }
            }

        } catch (NumberFormatException e) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().write(
                    "{\"success\":false,\"message\":\"Invalid notification ID.\"}"
            );

        } catch (Exception e) {
            e.printStackTrace();

            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write(
                    "{\"success\":false,\"message\":\"Server error.\"}"
            );
        }
    }
}
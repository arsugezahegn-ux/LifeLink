package org.lifelink.servlet;

import org.lifelink.config.DBConnection;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.json.JSONObject;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;

@WebServlet("/update-request-status")
public class UpdateRequestStatusServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request,
                          HttpServletResponse response) throws IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        HttpSession session = request.getSession(false);

        if (session == null || session.getAttribute("userId") == null
                || !("HOSPITAL".equals(session.getAttribute("role"))
                || "ADMIN".equals(session.getAttribute("role")))) {

            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write(
                    "{\"message\":\"Staff login required.\"}"
            );
            return;
        }

        try {
            JSONObject data = new JSONObject(
                    request.getReader().lines()
                            .reduce("", (a, b) -> a + b)
            );

            int requestId = data.getInt("requestId");
            String status = data.optString("status", "");

            if (requestId <= 0 ||
                    !status.matches("Approved|Rejected|Completed")) {

                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                response.getWriter().write(
                        "{\"message\":\"Invalid request information.\"}"
                );
                return;
            }

            String sql = """
                    UPDATE blood_requests
                    SET status = ?
                    WHERE request_id = ?
                    """;

            try (Connection connection = DBConnection.getConnection();
                 PreparedStatement statement = connection.prepareStatement(sql)) {

                statement.setString(1, status);
                statement.setInt(2, requestId);

                int updated = statement.executeUpdate();

                if (updated == 0) {
                    response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                    response.getWriter().write(
                            "{\"message\":\"Blood request not found.\"}"
                    );
                    return;
                }

                response.getWriter().write(
                        "{\"message\":\"Blood request status updated successfully!\"}"
                );
            }

        } catch (Exception e) {
            e.printStackTrace();
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write(
                    "{\"message\":\"Unable to update blood request status.\"}"
            );
        }
    }
}
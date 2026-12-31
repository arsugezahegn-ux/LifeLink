package org.lifelink.servlet;

import org.lifelink.config.DBConnection;
import org.lifelink.config.PasswordUtil;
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

@WebServlet("/login")
public class LoginServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request,
                          HttpServletResponse response) throws IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        try {
            JSONObject data = new JSONObject(
                    request.getReader().lines()
                            .reduce("", (a, b) -> a + b)
            );

            String email = data.optString("email", "").trim().toLowerCase();
            String password = data.optString("password", "");

            if (email.isBlank() || password.isBlank()) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                response.getWriter().write(
                        "{\"message\":\"Email and password are required\"}"
                );
                return;
            }

            String sql = """
                    SELECT user_id, full_name, email, password, role
                    FROM users
                    WHERE email = ?
                    """;

            try (Connection connection = DBConnection.getConnection();
                 PreparedStatement statement = connection.prepareStatement(sql)) {

                statement.setString(1, email);

                try (ResultSet result = statement.executeQuery()) {

                    if (result.next()) {

                        String storedPassword = result.getString("password");

                        if (PasswordUtil.verifyPassword(password, storedPassword)) {

                            HttpSession session = request.getSession(true);

                            session.setAttribute("userId", result.getInt("user_id"));
                            session.setAttribute("fullName", result.getString("full_name"));
                            session.setAttribute("email", result.getString("email"));
                            session.setAttribute("role", result.getString("role"));

                            JSONObject answer = new JSONObject();
                            answer.put("message", "Login successful");
                            answer.put("role", result.getString("role"));

                            response.getWriter().write(answer.toString());

                        } else {
                            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                            response.getWriter().write(
                                    "{\"message\":\"Invalid email or password\"}"
                            );
                        }

                    } else {
                        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                        response.getWriter().write(
                                "{\"message\":\"Invalid email or password\"}"
                        );
                    }
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write(
                    "{\"message\":\"Login failed\"}"
            );
        }
    }
}
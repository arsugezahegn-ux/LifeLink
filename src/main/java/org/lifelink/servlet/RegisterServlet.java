package org.lifelink.servlet;

import org.lifelink.config.DBConnection;
import org.lifelink.config.PasswordUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.json.JSONObject;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;

@WebServlet("/register")
public class RegisterServlet extends HttpServlet {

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

            String fullName = data.optString("fullName", "").trim();
            String email = data.optString("email", "").trim().toLowerCase();
            String password = data.optString("password", "");
            String phone = data.optString("phone", "").trim();
            String role = data.optString("role", "");

            if (fullName.isBlank() || email.isBlank() ||
                    password.isBlank() || phone.isBlank() || role.isBlank()) {

                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                response.getWriter().write(
                        "{\"message\":\"All fields are required\"}"
                );
                return;
            }

            if (!role.equals("DONOR") && !role.equals("RECIPIENT")) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                response.getWriter().write(
                        "{\"message\":\"Invalid account role\"}"
                );
                return;
            }

            String hashedPassword = PasswordUtil.hashPassword(password);

            String sql = """
                    INSERT INTO users (full_name, email, password, phone, role)
                    VALUES (?, ?, ?, ?, ?)
                    """;

            try (Connection connection = DBConnection.getConnection();
                 PreparedStatement statement = connection.prepareStatement(sql)) {

                statement.setString(1, fullName);
                statement.setString(2, email);
                statement.setString(3, hashedPassword);
                statement.setString(4, phone);
                statement.setString(5, role);

                statement.executeUpdate();

                response.setStatus(HttpServletResponse.SC_CREATED);
                response.getWriter().write(
                        "{\"message\":\"Account created successfully\"}"
                );
            }

        } catch (java.sql.SQLIntegrityConstraintViolationException e) {

            response.setStatus(HttpServletResponse.SC_CONFLICT);
            response.getWriter().write(
                    "{\"message\":\"Email already exists\"}"
            );

        } catch (Exception e) {

            e.printStackTrace();
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write(
                    "{\"message\":\"Registration failed\"}"
            );
        }
    }
}
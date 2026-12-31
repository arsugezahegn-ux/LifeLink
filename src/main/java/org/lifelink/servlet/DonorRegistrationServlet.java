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
import java.sql.SQLException;
import java.sql.Date;
import java.time.LocalDate;

@WebServlet("/donor-registration")
public class DonorRegistrationServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request,
                          HttpServletResponse response) throws IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        HttpSession session = request.getSession(false);

        if (session == null || session.getAttribute("userId") == null
                || !"DONOR".equals(session.getAttribute("role"))) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write(
                    "{\"message\":\"Please log in as a donor first.\"}"
            );
            return;
        }

        try {
            JSONObject data = new JSONObject(
                    request.getReader().lines()
                            .reduce("", (a, b) -> a + b)
            );

            int userId = (int) session.getAttribute("userId");
            String bloodGroup = data.optString("bloodGroup", "");
            int age = data.getInt("age");
            String gender = data.optString("gender", "");
            String address = data.optString("address", "").trim();
            int hospitalId = data.getInt("hospital");
            LocalDate donationDate = LocalDate.parse(
                    data.optString("donationDate", "")
            );

            if (age < 18 || age > 65 || address.isBlank()) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                response.getWriter().write(
                        "{\"message\":\"Please provide valid donor information.\"}"
                );
                return;
            }

            String sql = """
                    INSERT INTO donors
                    (user_id, blood_group, age, gender, address,
                     preferred_hospital_id, preferred_donation_date)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    """;

            try (Connection connection = DBConnection.getConnection();
                 PreparedStatement statement = connection.prepareStatement(sql)) {

                statement.setInt(1, userId);
                statement.setString(2, bloodGroup);
                statement.setInt(3, age);
                statement.setString(4, gender);
                statement.setString(5, address);
                statement.setInt(6, hospitalId);
                statement.setDate(7, Date.valueOf(donationDate));

                statement.executeUpdate();

                response.setStatus(HttpServletResponse.SC_CREATED);
                response.getWriter().write(
                        "{\"message\":\"Donor information submitted successfully!\"}"
                );
            }

        } catch (SQLException e) {
            if (e instanceof java.sql.SQLIntegrityConstraintViolationException) {
                response.setStatus(HttpServletResponse.SC_CONFLICT);
                response.getWriter().write(
                        "{\"message\":\"You have already submitted donor information.\"}"
                );
            } else {
                e.printStackTrace();
                response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                response.getWriter().write(
                        "{\"message\":\"Database error while saving donor information.\"}"
                );
            }
        } catch (Exception e) {
            e.printStackTrace();
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().write(
                    "{\"message\":\"Invalid donor information.\"}"
            );
        }
    }
}
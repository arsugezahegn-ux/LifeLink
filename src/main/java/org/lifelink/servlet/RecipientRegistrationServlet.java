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
import java.sql.ResultSet;
import java.sql.Date;
import java.time.LocalDate;

@WebServlet("/recipient-registration")
public class RecipientRegistrationServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request,
                          HttpServletResponse response) throws IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        HttpSession session = request.getSession(false);

        if (session == null || session.getAttribute("userId") == null
                || !"RECIPIENT".equals(session.getAttribute("role"))) {

            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write(
                    "{\"message\":\"Please log in as a recipient first.\"}"
            );
            return;
        }

        try {
            JSONObject data = new JSONObject(
                    request.getReader().lines()
                            .reduce("", (a, b) -> a + b)
            );

            int userId = (int) session.getAttribute("userId");

            String patientName = data.optString("patientName", "").trim();
            String doctorName = data.optString("doctorName", "").trim();
            int hospitalId = data.getInt("hospital");
            String bloodGroup = data.optString("bloodGroup", "");
            int units = data.getInt("units");
            LocalDate dateNeeded = LocalDate.parse(
                    data.optString("dateNeeded", "")
            );
            String reason = data.optString("reason", "").trim();
            String urgency = data.optString("urgency", "");

            if (patientName.isBlank() || doctorName.isBlank()
                    || reason.isBlank() || units < 1 || units > 20) {

                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                response.getWriter().write(
                        "{\"message\":\"Please provide valid recipient information.\"}"
                );
                return;
            }

            try (Connection connection = DBConnection.getConnection()) {

                connection.setAutoCommit(false);

                try {
                    String recipientSql = """
                            INSERT INTO recipients
                            (user_id, patient_name, doctor_name, hospital_id,
                             blood_group, units_needed, date_needed, reason, urgency)
                            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                            """;

                    int recipientId;

                    try (PreparedStatement statement = connection.prepareStatement(
                            recipientSql, PreparedStatement.RETURN_GENERATED_KEYS)) {

                        statement.setInt(1, userId);
                        statement.setString(2, patientName);
                        statement.setString(3, doctorName);
                        statement.setInt(4, hospitalId);
                        statement.setString(5, bloodGroup);
                        statement.setInt(6, units);
                        statement.setDate(7, Date.valueOf(dateNeeded));
                        statement.setString(8, reason);
                        statement.setString(9, urgency);

                        statement.executeUpdate();

                        try (ResultSet keys = statement.getGeneratedKeys()) {
                            if (!keys.next()) {
                                throw new Exception("Could not create recipient record.");
                            }
                            recipientId = keys.getInt(1);
                        }
                    }

                    String requestSql = """
                            INSERT INTO blood_requests
                            (recipient_id, hospital_id, blood_group,
                             units_needed, date_needed, urgency)
                            VALUES (?, ?, ?, ?, ?, ?)
                            """;

                    try (PreparedStatement statement = connection.prepareStatement(requestSql)) {

                        statement.setInt(1, recipientId);
                        statement.setInt(2, hospitalId);
                        statement.setString(3, bloodGroup);
                        statement.setInt(4, units);
                        statement.setDate(5, Date.valueOf(dateNeeded));
                        statement.setString(6, urgency);

                        statement.executeUpdate();
                    }

                    connection.commit();

                    response.setStatus(HttpServletResponse.SC_CREATED);
                    response.getWriter().write(
                            "{\"message\":\"Your blood request has been submitted successfully! Hospital staff will review it.\"}"
                    );

                } catch (Exception e) {
                    connection.rollback();
                    throw e;
                }
            }

        } catch (java.sql.SQLIntegrityConstraintViolationException e) {
            response.setStatus(HttpServletResponse.SC_CONFLICT);
            response.getWriter().write(
                    "{\"message\":\"You have already submitted recipient information.\"}"
            );

        } catch (Exception e) {
            e.printStackTrace();
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().write(
                    "{\"message\":\"Unable to submit your blood request. Please check your information.\"}"
            );
        }
    }
}
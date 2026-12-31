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

@WebServlet("/manage-requests")
public class ManageRequestsServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request,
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

        String sql = """
                SELECT br.request_id, r.patient_name, r.doctor_name,
                       u.full_name AS requester_name,
                       u.phone, u.email,
                       h.hospital_name, br.blood_group,
                       br.units_needed, br.date_needed,
                       br.urgency, br.status, r.reason
                FROM blood_requests br
                JOIN recipients r ON br.recipient_id = r.recipient_id
                JOIN users u ON r.user_id = u.user_id
                JOIN hospitals h ON br.hospital_id = h.hospital_id
                ORDER BY
                    CASE br.urgency
                        WHEN 'Critical' THEN 1
                        WHEN 'High' THEN 2
                        WHEN 'Moderate' THEN 3
                        WHEN 'Low' THEN 4
                    END,
                    br.request_date DESC
                """;

        JSONArray requests = new JSONArray();

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                JSONObject bloodRequest = new JSONObject();

                bloodRequest.put("requestId", result.getInt("request_id"));
                bloodRequest.put("patientName", result.getString("patient_name"));
                bloodRequest.put("doctorName", result.getString("doctor_name"));
                bloodRequest.put("requesterName", result.getString("requester_name"));
                bloodRequest.put("phone", result.getString("phone"));
                bloodRequest.put("email", result.getString("email"));
                bloodRequest.put("hospital", result.getString("hospital_name"));
                bloodRequest.put("bloodGroup", result.getString("blood_group"));
                bloodRequest.put("units", result.getInt("units_needed"));
                bloodRequest.put("dateNeeded", result.getDate("date_needed").toString());
                bloodRequest.put("urgency", result.getString("urgency"));
                bloodRequest.put("status", result.getString("status"));
                bloodRequest.put("reason", result.getString("reason"));

                requests.put(bloodRequest);
            }

            response.getWriter().write(requests.toString());

        } catch (Exception e) {
            e.printStackTrace();
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write(
                    "{\"message\":\"Unable to load blood requests.\"}"
            );
        }
    }
}
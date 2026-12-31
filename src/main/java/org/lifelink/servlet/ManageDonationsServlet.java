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

@WebServlet("/manage-donations")
public class ManageDonationsServlet extends HttpServlet {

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
                SELECT dn.donation_id, u.full_name, u.phone,
                       d.blood_group, h.hospital_name,
                       dn.donation_date, dn.units_donated,
                       dn.status, dn.staff_notes, dn.request_id
                FROM donations dn
                JOIN donors d ON dn.donor_id = d.donor_id
                JOIN users u ON d.user_id = u.user_id
                JOIN hospitals h ON dn.hospital_id = h.hospital_id
                ORDER BY dn.donation_date DESC
                """;

        JSONArray donations = new JSONArray();

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                JSONObject donation = new JSONObject();

                donation.put("donationId", result.getInt("donation_id"));
                donation.put("donorName", result.getString("full_name"));
                donation.put("phone", result.getString("phone"));
                donation.put("bloodGroup", result.getString("blood_group"));
                donation.put("hospital", result.getString("hospital_name"));
                donation.put("donationDate",
                        result.getDate("donation_date").toString());
                donation.put("units", result.getInt("units_donated"));
                donation.put("status", result.getString("status"));
                donation.put("staffNotes", result.getString("staff_notes"));
                donation.put("requestId", result.getObject("request_id"));

                donations.put(donation);
            }

            response.getWriter().write(donations.toString());

        } catch (Exception e) {
            e.printStackTrace();
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write(
                    "{\"message\":\"Unable to load donation records.\"}"
            );
        }
    }
}
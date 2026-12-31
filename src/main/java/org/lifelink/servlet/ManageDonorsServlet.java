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

@WebServlet("/manage-donors")
public class ManageDonorsServlet extends HttpServlet {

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
                SELECT d.donor_id, u.full_name, u.email, u.phone,
                       d.blood_group, d.age, d.gender, d.address,
                       h.hospital_name, d.preferred_donation_date,
                       d.available
                FROM donors d
                JOIN users u ON d.user_id = u.user_id
                JOIN hospitals h ON d.preferred_hospital_id = h.hospital_id
                ORDER BY d.donor_id DESC
                """;

        JSONArray donors = new JSONArray();

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                JSONObject donor = new JSONObject();

                donor.put("donorId", result.getInt("donor_id"));
                donor.put("fullName", result.getString("full_name"));
                donor.put("email", result.getString("email"));
                donor.put("phone", result.getString("phone"));
                donor.put("bloodGroup", result.getString("blood_group"));
                donor.put("age", result.getInt("age"));
                donor.put("gender", result.getString("gender"));
                donor.put("address", result.getString("address"));
                donor.put("hospital", result.getString("hospital_name"));
                donor.put("donationDate",
                        result.getDate("preferred_donation_date").toString());
                donor.put("available", result.getBoolean("available"));

                donors.put(donor);
            }

            response.getWriter().write(donors.toString());

        } catch (Exception e) {
            e.printStackTrace();
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write(
                    "{\"message\":\"Unable to load donor information.\"}"
            );
        }
    }
}
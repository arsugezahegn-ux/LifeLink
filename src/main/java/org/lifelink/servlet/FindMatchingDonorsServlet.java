package org.lifelink.servlet;

import org.lifelink.config.DBConnection;
import org.json.JSONArray;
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
import java.util.List;
import java.util.Map;

@WebServlet("/find-matching-donors")
public class FindMatchingDonorsServlet extends HttpServlet {

    private static final Map<String, List<String>> COMPATIBLE_GROUPS = Map.of(
            "O-", List.of("O-"),
            "O+", List.of("O-", "O+"),
            "A-", List.of("O-", "A-"),
            "A+", List.of("O-", "O+", "A-", "A+"),
            "B-", List.of("O-", "B-"),
            "B+", List.of("O-", "O+", "B-", "B+"),
            "AB-", List.of("O-", "A-", "B-", "AB-"),
            "AB+", List.of("O-", "O+", "A-", "A+", "B-", "B+", "AB-", "AB+")
    );

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response) throws IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        HttpSession session = request.getSession(false);

        if (session == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write(
                    "{\"message\":\"Please log in first.\"}"
            );
            return;
        }

        String role = (String) session.getAttribute("role");

        if (!"HOSPITAL".equals(role) && !"ADMIN".equals(role)) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.getWriter().write(
                    "{\"message\":\"Access denied.\"}"
            );
            return;
        }

        try {
            int requestId = Integer.parseInt(
                    request.getParameter("requestId")
            );

            try (Connection connection = DBConnection.getConnection()) {

                String requestSql = """
                        SELECT blood_group, hospital_id, status
                        FROM blood_requests
                        WHERE request_id = ?
                        """;

                String bloodGroup;
                int hospitalId;

                try (PreparedStatement statement =
                             connection.prepareStatement(requestSql)) {

                    statement.setInt(1, requestId);

                    try (ResultSet result = statement.executeQuery()) {

                        if (!result.next()) {
                            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                            response.getWriter().write(
                                    "{\"message\":\"Blood request not found.\"}"
                            );
                            return;
                        }

                        if (!"Approved".equals(result.getString("status"))) {
                            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                            response.getWriter().write(
                                    "{\"message\":\"Only approved requests can be matched.\"}"
                            );
                            return;
                        }

                        bloodGroup = result.getString("blood_group");
                        hospitalId = result.getInt("hospital_id");
                    }
                }

                List<String> compatibleGroups =
                        COMPATIBLE_GROUPS.get(bloodGroup);

                String placeholders = String.join(
                        ",",
                        java.util.Collections.nCopies(
                                compatibleGroups.size(), "?"
                        )
                );

                String donorSql = """
                        SELECT
                            d.donor_id,
                            u.full_name,
                            u.phone,
                            u.email,
                            d.blood_group,
                            d.age,
                            d.gender,
                            d.address,
                            h.hospital_name,
                            d.preferred_donation_date,
                            d.preferred_hospital_id
                        FROM donors d
                        JOIN users u ON d.user_id = u.user_id
                        JOIN hospitals h
                            ON d.preferred_hospital_id = h.hospital_id
                        WHERE d.available = TRUE
                        AND d.blood_group IN (
                        """ + placeholders + """
                        )
                        ORDER BY
                            CASE
                                WHEN d.preferred_hospital_id = ? THEN 0
                                ELSE 1
                            END,
                            d.preferred_donation_date ASC
                        """;

                JSONArray donors = new JSONArray();

                try (PreparedStatement statement =
                             connection.prepareStatement(donorSql)) {

                    int parameter = 1;

                    for (String group : compatibleGroups) {
                        statement.setString(parameter++, group);
                    }

                    statement.setInt(parameter, hospitalId);

                    try (ResultSet result = statement.executeQuery()) {

                        while (result.next()) {

                            JSONObject donor = new JSONObject();

                            donor.put("donorId", result.getInt("donor_id"));
                            donor.put("fullName", result.getString("full_name"));
                            donor.put("phone", result.getString("phone"));
                            donor.put("email", result.getString("email"));
                            donor.put("bloodGroup", result.getString("blood_group"));
                            donor.put("age", result.getInt("age"));
                            donor.put("gender", result.getString("gender"));
                            donor.put("address", result.getString("address"));
                            donor.put("hospital", result.getString("hospital_name"));
                            donor.put("donationDate",
                                    result.getDate("preferred_donation_date").toString());

                            donors.put(donor);
                        }
                    }
                }

                JSONObject answer = new JSONObject();
                answer.put("requestId", requestId);
                answer.put("requestedBloodGroup", bloodGroup);
                answer.put("matchingDonors", donors);

                response.getWriter().write(answer.toString());
            }

        } catch (NumberFormatException e) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().write(
                    "{\"message\":\"A valid request ID is required.\"}"
            );

        } catch (Exception e) {
            e.printStackTrace();
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write(
                    "{\"message\":\"Unable to find matching donors.\"}"
            );
        }
    }
}
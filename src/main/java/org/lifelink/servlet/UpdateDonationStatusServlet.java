package org.lifelink.servlet;

import org.lifelink.config.DBConnection;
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

@WebServlet("/update-donation-status")
public class UpdateDonationStatusServlet extends HttpServlet {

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
            int donationId = Integer.parseInt(
                    request.getParameter("donationId")
            );

            String status = request.getParameter("status");

            if (!"Completed".equals(status) &&
                    !"Cancelled".equals(status)) {

                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                response.getWriter().write(
                        "{\"success\":false,\"message\":\"Invalid donation status.\"}"
                );
                return;
            }

            try (Connection conn = DBConnection.getConnection()) {

                conn.setAutoCommit(false);

                try {
                    int requestId;
                    int donorId;
                    String oldStatus;

                    String checkSql =
                            "SELECT donor_id, request_id, status FROM donations " +
                                    "WHERE donation_id = ? FOR UPDATE";

                    try (PreparedStatement checkStmt =
                                 conn.prepareStatement(checkSql)) {

                        checkStmt.setInt(1, donationId);

                        try (ResultSet rs = checkStmt.executeQuery()) {

                            if (!rs.next()) {
                                throw new IllegalArgumentException(
                                        "Donation not found.");
                            }

                            donorId = rs.getInt("donor_id");
                            requestId = rs.getInt("request_id");
                            oldStatus = rs.getString("status");

                            if (!"Scheduled".equals(oldStatus)) {
                                throw new IllegalArgumentException(
                                        "Only scheduled donations can be updated.");
                            }
                        }
                    }

                    String updateSql =
                            "UPDATE donations SET status = ? " +
                                    "WHERE donation_id = ?";

                    try (PreparedStatement updateStmt =
                                 conn.prepareStatement(updateSql)) {

                        updateStmt.setString(1, status);
                        updateStmt.setInt(2, donationId);
                        updateStmt.executeUpdate();
                    }

                    if ("Cancelled".equals(status)) {

                        String availabilitySql =
                                "UPDATE donors SET available = 1 " +
                                        "WHERE donor_id = ? " +
                                        "AND NOT EXISTS (" +
                                        "SELECT 1 FROM donations " +
                                        "WHERE donor_id = ? " +
                                        "AND status = 'Scheduled')";

                        try (PreparedStatement availabilityStmt =
                                     conn.prepareStatement(availabilitySql)) {

                            availabilityStmt.setInt(1, donorId);
                            availabilityStmt.setInt(2, donorId);
                            availabilityStmt.executeUpdate();
                        }
                    }

                    boolean requestCompleted = false;

                    if ("Completed".equals(status) && requestId > 0) {

                        String totalsSql =
                                "SELECT br.units_needed, " +
                                        "COALESCE(SUM(CASE WHEN d.status = 'Completed' " +
                                        "THEN d.units_donated ELSE 0 END), 0) AS completed_units " +
                                        "FROM blood_requests br " +
                                        "LEFT JOIN donations d ON br.request_id = d.request_id " +
                                        "WHERE br.request_id = ? " +
                                        "GROUP BY br.request_id, br.units_needed";

                        try (PreparedStatement totalsStmt =
                                     conn.prepareStatement(totalsSql)) {

                            totalsStmt.setInt(1, requestId);

                            try (ResultSet rs = totalsStmt.executeQuery()) {

                                if (rs.next()) {
                                    int unitsNeeded = rs.getInt("units_needed");
                                    int completedUnits = rs.getInt("completed_units");

                                    if (completedUnits >= unitsNeeded) {

                                        String requestSql =
                                                "UPDATE blood_requests " +
                                                        "SET status = 'Completed' " +
                                                        "WHERE request_id = ? " +
                                                        "AND status = 'Approved'";

                                        try (PreparedStatement requestStmt =
                                                     conn.prepareStatement(requestSql)) {

                                            requestStmt.setInt(1, requestId);
                                            requestCompleted =
                                                    requestStmt.executeUpdate() > 0;
                                        }
                                    }
                                }
                            }
                        }
                    }

                    conn.commit();

                    String message = "Donation status updated successfully.";

                    if ("Cancelled".equals(status)) {
                        message += " Donor availability has been restored.";
                    }

                    if (requestCompleted) {
                        message += " The blood request is now completed.";
                    }

                    response.getWriter().write(
                            new JSONObject()
                                    .put("success", true)
                                    .put("message", message)
                                    .toString()
                    );

                } catch (Exception e) {
                    conn.rollback();
                    throw e;
                }
            }

        } catch (IllegalArgumentException e) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().write(
                    new JSONObject()
                            .put("success", false)
                            .put("message", e.getMessage())
                            .toString()
            );

        } catch (Exception e) {
            e.printStackTrace();

            response.setStatus(
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR
            );

            response.getWriter().write(
                    "{\"success\":false,\"message\":\"Server error.\"}"
            );
        }
    }
}
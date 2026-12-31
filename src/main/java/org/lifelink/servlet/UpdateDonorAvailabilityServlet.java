package org.lifelink.servlet;

import org.lifelink.config.DBConnection;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

@WebServlet("/update-donor-availability")
public class UpdateDonorAvailabilityServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        HttpSession session = request.getSession(false);

        if (session == null ||
                (!"HOSPITAL".equals(session.getAttribute("role")) &&
                        !"ADMIN".equals(session.getAttribute("role")))) {

            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.getWriter().write(
                    "{\"success\":false,\"message\":\"Access denied.\"}");
            return;
        }

        try {
            int donorId = Integer.parseInt(request.getParameter("donorId"));
            int available = Integer.parseInt(request.getParameter("available"));

            if (donorId <= 0 || (available != 0 && available != 1)) {
                throw new IllegalArgumentException("Invalid donor information.");
            }

            try (Connection connection = DBConnection.getConnection()) {

                connection.setAutoCommit(false);

                try {
                    String checkDonor =
                            "SELECT donor_id FROM donors WHERE donor_id = ? FOR UPDATE";

                    try (PreparedStatement ps = connection.prepareStatement(checkDonor)) {
                        ps.setInt(1, donorId);

                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next()) {
                                throw new IllegalArgumentException("Donor not found.");
                            }
                        }
                    }

                    if (available == 1) {
                        String checkDonation =
                                "SELECT donation_id FROM donations " +
                                        "WHERE donor_id = ? AND status = 'Scheduled' LIMIT 1";

                        try (PreparedStatement ps = connection.prepareStatement(checkDonation)) {
                            ps.setInt(1, donorId);

                            try (ResultSet rs = ps.executeQuery()) {
                                if (rs.next()) {
                                    throw new IllegalArgumentException(
                                            "This donor has an active scheduled donation and cannot be marked available.");
                                }
                            }
                        }
                    }

                    String update =
                            "UPDATE donors SET available = ? WHERE donor_id = ?";

                    try (PreparedStatement ps = connection.prepareStatement(update)) {
                        ps.setInt(1, available);
                        ps.setInt(2, donorId);
                        ps.executeUpdate();
                    }

                    connection.commit();

                    response.getWriter().write(
                            "{\"success\":true,\"message\":\"Donor availability updated successfully.\"}");

                } catch (Exception e) {
                    connection.rollback();
                    throw e;
                }
            }

        } catch (IllegalArgumentException e) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().write(
                    "{\"success\":false,\"message\":\"" + e.getMessage() + "\"}");

        } catch (Exception e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write(
                    "{\"success\":false,\"message\":\"Unable to update donor availability.\"}");
            e.printStackTrace();
        }
    }
}
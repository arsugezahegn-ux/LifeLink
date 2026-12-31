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
import java.sql.Date;

@WebServlet("/schedule-donation")
public class ScheduleDonationServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        HttpSession session = request.getSession(false);

        if (session == null ||
                (!"HOSPITAL".equals(session.getAttribute("role")) &&
                        !"ADMIN".equals(session.getAttribute("role")))) {

            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write(
                    new JSONObject()
                            .put("success", false)
                            .put("message", "Staff login required.")
                            .toString());
            return;
        }

        try {
            JSONObject data = new JSONObject(
                    request.getReader().lines().reduce("", (a, b) -> a + b));

            int donorId = data.getInt("donorId");
            int requestId = data.getInt("requestId");
            int unitsDonated = data.getInt("unitsDonated");
            Date donationDate = Date.valueOf(data.getString("donationDate"));
            String staffNotes = data.optString("staffNotes", "");

            if (donorId <= 0 || requestId <= 0 || unitsDonated <= 0) {
                throw new IllegalArgumentException("Invalid scheduling information.");
            }

            try (Connection connection = DBConnection.getConnection()) {

                connection.setAutoCommit(false);

                try {
                    int hospitalId;
                    int unitsNeeded;
                    int recipientUserId;
                    int donorUserId;

                    String requestSql =
                            "SELECT hospital_id, units_needed, recipient_id " +
                                    "FROM blood_requests " +
                                    "WHERE request_id = ? AND status = 'Approved' FOR UPDATE";

                    try (PreparedStatement ps = connection.prepareStatement(requestSql)) {
                        ps.setInt(1, requestId);

                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next()) {
                                throw new IllegalArgumentException(
                                        "Approved blood request not found.");
                            }

                            hospitalId = rs.getInt("hospital_id");
                            unitsNeeded = rs.getInt("units_needed");
                            int recipientId = rs.getInt("recipient_id");

                            String recipientSql =
                                    "SELECT user_id FROM recipients WHERE recipient_id = ?";

                            try (PreparedStatement recipientPs =
                                         connection.prepareStatement(recipientSql)) {

                                recipientPs.setInt(1, recipientId);

                                try (ResultSet recipientRs = recipientPs.executeQuery()) {
                                    if (!recipientRs.next()) {
                                        throw new IllegalArgumentException(
                                                "Recipient account not found.");
                                    }

                                    recipientUserId = recipientRs.getInt("user_id");
                                }
                            }
                        }
                    }

                    String remainingSql =
                            "SELECT COALESCE(SUM(units_donated), 0) AS reserved_units " +
                                    "FROM donations " +
                                    "WHERE request_id = ? " +
                                    "AND status IN ('Scheduled', 'Completed')";

                    int reservedUnits;

                    try (PreparedStatement ps = connection.prepareStatement(remainingSql)) {
                        ps.setInt(1, requestId);

                        try (ResultSet rs = ps.executeQuery()) {
                            rs.next();
                            reservedUnits = rs.getInt("reserved_units");
                        }
                    }

                    int remainingUnits = unitsNeeded - reservedUnits;

                    if (remainingUnits <= 0) {
                        throw new IllegalArgumentException(
                                "This request already has enough scheduled or completed donation units.");
                    }

                    if (unitsDonated > remainingUnits) {
                        throw new IllegalArgumentException(
                                "Only " + remainingUnits +
                                        " unit(s) remain for this request.");
                    }

                    String donorSql =
                            "SELECT user_id FROM donors " +
                                    "WHERE donor_id = ? AND available = 1 FOR UPDATE";

                    try (PreparedStatement ps = connection.prepareStatement(donorSql)) {
                        ps.setInt(1, donorId);

                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next()) {
                                throw new IllegalArgumentException(
                                        "Donor not found or unavailable.");
                            }

                            donorUserId = rs.getInt("user_id");
                        }
                    }

                    String duplicateSql =
                            "SELECT donation_id FROM donations " +
                                    "WHERE donor_id = ? AND status = 'Scheduled'";

                    try (PreparedStatement ps = connection.prepareStatement(duplicateSql)) {
                        ps.setInt(1, donorId);

                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) {
                                throw new IllegalArgumentException(
                                        "This donor already has an active scheduled donation.");
                            }
                        }
                    }

                    String insertDonation =
                            "INSERT INTO donations " +
                                    "(donor_id, hospital_id, request_id, donation_date, " +
                                    "units_donated, status, staff_notes) " +
                                    "VALUES (?, ?, ?, ?, ?, 'Scheduled', ?)";

                    try (PreparedStatement ps =
                                 connection.prepareStatement(insertDonation)) {

                        ps.setInt(1, donorId);
                        ps.setInt(2, hospitalId);
                        ps.setInt(3, requestId);
                        ps.setDate(4, donationDate);
                        ps.setInt(5, unitsDonated);
                        ps.setString(6, staffNotes);
                        ps.executeUpdate();
                    }

                    String updateDonor =
                            "UPDATE donors SET available = 0 WHERE donor_id = ?";

                    try (PreparedStatement ps = connection.prepareStatement(updateDonor)) {
                        ps.setInt(1, donorId);
                        ps.executeUpdate();
                    }

                    String donorMessage =
                            "LifeLink: A blood donation has been scheduled for you " +
                                    "on " + donationDate + " at your coordinating hospital. " +
                                    "Please wait for hospital staff to contact you.";

                    String recipientMessage =
                            "LifeLink: A donor has been scheduled for your blood request. " +
                                    "The donation is planned for " + donationDate +
                                    ". Hospital staff will coordinate the process with you.";

                    String notificationSql =
                            "INSERT INTO notifications " +
                                    "(user_id, message, notification_type) " +
                                    "VALUES (?, ?, ?)";

                    try (PreparedStatement ps =
                                 connection.prepareStatement(notificationSql)) {

                        ps.setInt(1, donorUserId);
                        ps.setString(2, donorMessage);
                        ps.setString(3, "DONOR");
                        ps.executeUpdate();

                        ps.setInt(1, recipientUserId);
                        ps.setString(2, recipientMessage);
                        ps.setString(3, "RECIPIENT");
                        ps.executeUpdate();
                    }

                    connection.commit();

                    response.getWriter().write(
                            new JSONObject()
                                    .put("success", true)
                                    .put("message",
                                            "Donation scheduled successfully. " +
                                                    "Donor and recipient have been notified.")
                                    .toString());

                } catch (Exception e) {
                    connection.rollback();
                    throw e;
                } finally {
                    connection.setAutoCommit(true);
                }
            }

        } catch (IllegalArgumentException e) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().write(
                    new JSONObject()
                            .put("success", false)
                            .put("message", e.getMessage())
                            .toString());

        } catch (Exception e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write(
                    new JSONObject()
                            .put("success", false)
                            .put("message", "Could not schedule donation.")
                            .toString());

            e.printStackTrace();
        }
    }
}
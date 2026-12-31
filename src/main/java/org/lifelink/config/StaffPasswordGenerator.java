package org.lifelink.config;

public class StaffPasswordGenerator {

    public static void main(String[] args) {

        try {
            String password = "staff1234";

            String hashedPassword = PasswordUtil.hashPassword(password);

            System.out.println("Password hashing successful.");

            boolean verified = PasswordUtil.verifyPassword(
                    password,
                    hashedPassword
            );

            System.out.println("Password verification: " + verified);
            System.out.println("Hashed password: " + hashedPassword);

        } catch (Exception e) {
            System.out.println("Error generating password hash.");
            e.printStackTrace();
        }
    }
}
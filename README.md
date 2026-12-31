# 🩸 LifeLink – Blood Donation Management System

LifeLink is a web-based Blood Donation Management System designed to connect blood donors, recipients, and hospital staff through an organized and secure platform.

The system helps hospitals manage blood requests, register donors, coordinate donations, and monitor blood donation activities.

## ✨ Features

### 👤 Donor Module
- Donor registration and login.
- Submit blood group and personal information.
- Select preferred hospital and donation date.
- View notifications.
- Track donation coordination.

### 🏥 Recipient Module
- Recipient registration and login.
- Submit blood requests.
- Select hospital and required blood group.
- Specify required blood units and urgency.
- Receive notifications about requests and donations.

### 👩‍⚕️ Hospital Staff Module
- Staff login and dashboard.
- Manage registered donors.
- Manage and review blood requests.
- Find compatible potential donors.
- Schedule donations.
- Update donation statuses.
- Manage system notifications.
- View dashboard statistics and recent activities.
- Generate reports and download them as PDF.

## 🛠️ Technologies Used

**Frontend**
- HTML5
- CSS3
- JavaScript

**Backend**
- Java
- Jakarta Servlets
- JDBC

**Database**
- MySQL

**Development Tools**
- IntelliJ IDEA
- Apache Tomcat 11
- Maven
- MySQL Workbench
- GitHub

## 🗂️ System Modules

1. Donor Portal
2. Recipient Portal
3. Hospital Staff Portal

Hospital staff coordinate communication and donation scheduling between donors and recipients.

## 🗄️ Database

Database name: `lifelink_db`

Main tables include:
- users
- hospitals
- donors
- recipients
- blood_requests
- donations
- notifications

## ⚙️ Installation and Setup

1. Clone or download this repository.
2. Create a MySQL database named `lifelink_db`.
3. Configure the database connection in `DBConnection.java`.
4. Set the `LIFELINK_DB_PASSWORD` environment variable to your local MySQL password.
5. Import the required database tables.
6. Open the project in IntelliJ IDEA.
7. Build the project using Maven.
8. Deploy the generated WAR file to Apache Tomcat 11.
9. Start Tomcat and open the application in your browser.

## 🔐 Security

- Passwords are stored using PBKDF2 password hashing.
- Session-based authentication is used.
- Role-based access control separates donor, recipient, and hospital staff operations.
- Database credentials should not be committed to the public repository.

## ❤️ Project Goal

To improve the organization of blood donation activities by providing hospitals with a centralized platform for managing donors, blood requests, and donation coordination.

---

**Developed as a Java Web Development Project.**

🩸 LifeLink – Connecting Donors, Supporting Lives.

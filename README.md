# 🏛️ HallBooking – Function Hall Booking Website

A full-stack web application for booking function halls for **weddings, receptions and events**.
Customers can browse halls, view photos, check availability and book online, while the admin manages halls, bookings and reports from a dashboard.

Available in **English, ಕನ್ನಡ (Kannada) and हिन्दी (Hindi)**.

---

## ✨ Features

### 👤 For Customers
- 🔐 Sign up and log in securely (with protection against repeated wrong-password attempts)
- 🏛️ Browse all halls with photo galleries
- 📅 Book a hall for a chosen date
- ⏳ Join a **waitlist** if a date is already booked
- ⭐ Give **reviews and star ratings**
- 🔔 Get **notifications** about booking status
- 🌐 Switch language: English / Kannada / Hindi

### 🛠️ For Admin
- ➕ Add, edit and remove halls and photos
- ✅ Approve or reject bookings
- 📆 Set **special dates** (holidays, blocked days, special pricing)
- 📊 View **reports** of bookings
- ⚙️ Automatic background jobs for booking updates

### 🔌 API
- REST API documented with **Swagger UI** at `/swagger-ui.html`

---

## 🧰 Tech Stack

| Layer      | Technology                         |
|------------|------------------------------------|
| Backend    | Java, Spring Boot, Spring Data JPA |
| Frontend   | Thymeleaf, HTML, CSS, JavaScript   |
| Database   | MySQL                              |
| Build Tool | Maven                              |
| API Docs   | Swagger (springdoc-openapi)        |
| Deployment | Docker                             |

---

## 📁 Project Structure

```
hallbooking/
├── src/
│   ├── main/
│   │   ├── java/com/college/hallbooking/   → Backend (controllers, services, repositories)
│   │   └── resources/
│   │       ├── templates/                  → Frontend HTML pages (Thymeleaf)
│   │       ├── static/                     → CSS, JavaScript, images
│   │       └── application.properties      → App settings
│   └── test/                               → Unit tests
├── pom.xml                                 → Maven dependencies
└── Dockerfile                              → Docker setup
```

---

## 🚀 How to Run Locally

### 1. Requirements
- Java 17 or newer
- MySQL 8

### 2. Create the database
```sql
CREATE DATABASE hallbooking;
```

### 3. Add your passwords
Create a file named `secrets.properties` in the project folder (next to `pom.xml`):
```properties
DB_USERNAME=root
DB_PASSWORD=your_mysql_password
ADMIN_INITIAL_PASSWORD=choose_an_admin_password
```
> ⚠️ This file is private — never upload it to GitHub.

### 4. Start the app
```bash
mvnw.cmd spring-boot:run
```
Then open 👉 **http://localhost:8080**

---

## 📸 Screenshots

_Coming soon_

---

## 👨‍💻 Author

**Veeresh Patil**
GitHub: [@veereshpatil2925-code](https://github.com/veereshpatil2925-code)

---

⭐ If you like this project, give it a star!

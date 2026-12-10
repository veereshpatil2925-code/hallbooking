<div align="center">

# 🏛️ HallBooking

### Function Hall Booking Platform

Book function halls for **weddings, receptions and events**: browse, compare, book and pay online,<br>
while admins manage everything from one dashboard.

<br>

![Java](https://img.shields.io/badge/Java-17-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.1-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)
![Spring Security](https://img.shields.io/badge/Spring_Security-6DB33F?style=for-the-badge&logo=springsecurity&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-8-4479A1?style=for-the-badge&logo=mysql&logoColor=white)
![Thymeleaf](https://img.shields.io/badge/Thymeleaf-005F0F?style=for-the-badge&logo=thymeleaf&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-2496ED?style=for-the-badge&logo=docker&logoColor=white)
![Swagger](https://img.shields.io/badge/Swagger-85EA2D?style=for-the-badge&logo=swagger&logoColor=black)

🌐 **English** · **ಕನ್ನಡ** · **हिन्दी**

[Features](#-features) · [Tech Stack](#-tech-stack) · [Architecture](#-architecture) · [REST API](#-rest-api) · [Getting Started](#-getting-started) · [Project Structure](#-project-structure)

</div>

---

## 📖 About

**HallBooking** is a full-stack Spring Boot web application that brings the whole function-hall booking process online, from finding the right hall to checking guests in on the event day.

Customers get smart hall recommendations, live availability, transparent pricing and a QR-code receipt. Admins get approvals, pricing rules, coupons, reports and CSV exports, plus background jobs that send reminders and clear unpaid bookings automatically.

---

## ✨ Features

### 👤 Customer

| Feature | Description |
|:--|:--|
| 🔐 **Secure accounts** | Sign up, log in and reset your password, with lockout after repeated wrong passwords |
| 🏛️ **Browse halls** | Photo galleries, capacity, location, price and customer reviews |
| 🤖 **Smart recommendations** | Each hall gets a match score out of 100 based on event type, guest count, budget and ratings |
| 📅 **Live availability** | See booked dates, and get weekend and festival pricing for the chosen date |
| 🧾 **Instant quote** | Full price breakdown before booking, with coupon code support |
| 💳 **Online payment** | Pay by UPI or other methods (demo mode, no real money charged) |
| 🎟️ **QR receipt** | A downloadable receipt with a QR code for event-day check-in |
| 🔁 **Manage bookings** | Reschedule or cancel from *My Bookings* |
| ⏳ **Waitlist** | Join the waitlist when a date is already taken |
| ⭐ **Reviews** | Rate and review halls with star ratings |
| 🔔 **Notifications** | Booking updates and reminders 7 days and 1 day before the event |

### 🛠️ Admin

| Feature | Description |
|:--|:--|
| 📊 **Dashboard and reports** | Booking statistics at a glance |
| ✅ **Booking approvals** | Approve or reject requests |
| 🏗️ **Hall management** | Add, edit and remove halls, upload photos and choose a cover image |
| 📆 **Pricing rules** | Close dates, or set festival-day prices (weekends add 10% automatically) |
| 🏷️ **Coupons and offers** | Create, edit, enable or disable discount codes |
| 📲 **QR check-in** | Scan a receipt or type its code to mark guests as arrived |
| 📤 **CSV export** | Download bookings as a spreadsheet that opens directly in Excel |
| ⚙️ **Background jobs** | Hourly tasks send reminders and cancel bookings left unpaid |

---

## 🧰 Tech Stack

| Layer | Technology |
|:--|:--|
| **Backend** | Java 17, Spring Boot 4, Spring MVC, Spring Data JPA (Hibernate) |
| **Security** | Spring Security, BCrypt password hashing, login-attempt limiting |
| **Frontend** | Thymeleaf, HTML5, CSS3, JavaScript |
| **Database** | MySQL 8 |
| **API Docs** | springdoc-openapi (Swagger UI) |
| **Languages** | Spring i18n with English, Kannada and Hindi message files |
| **Testing** | JUnit 5, Spring Boot Test |
| **Build and deploy** | Maven, Docker (multi-stage build) |

---

## 🏗️ Architecture

```mermaid
flowchart LR
    U([👤 Browser]) --> C[Controllers<br/>Thymeleaf pages + REST API]
    C --> S[Services<br/>Booking · User · Reports · Notifications]
    S --> R[Repositories<br/>Spring Data JPA]
    R --> D[(MySQL)]
    J[⏰ Scheduled Jobs] --> S
```

The project follows a clean **Controller → Service → Repository** layered design.

---

## 🔌 REST API

Interactive documentation is available at **`/swagger-ui.html`** while the app is running.

| Method | Endpoint | Description |
|:--:|:--|:--|
| `GET` | `/api/v1/halls` | List all halls |
| `GET` | `/api/v1/halls/{id}` | Get one hall |
| `GET` | `/api/v1/halls/{id}/availability` | Check if a hall is free on a date, with the extra % for that day |
| `GET` | `/api/v1/halls/{id}/booked-dates` | Dates already booked for a hall |
| `GET` | `/api/v1/halls/free` | Up to 3 free halls for a date, cheapest first |
| `GET` | `/api/v1/quote` | Price breakdown for a booking |
| `GET` | `/api/v1/my/bookings` | Your own bookings (log in on the website first) |

---

## 🚀 Getting Started

### Prerequisites

- **Java 17** or newer
- **MySQL 8**

### 1. Clone the repository

```bash
git clone https://github.com/veereshpatil2925-code/hallbooking.git
cd hallbooking
```

### 2. Create the database

```sql
CREATE DATABASE hallbooking;
```

### 3. Add your credentials

Create a `secrets.properties` file next to `pom.xml`:

```properties
DB_USERNAME=root
DB_PASSWORD=your_mysql_password
ADMIN_INITIAL_PASSWORD=choose_an_admin_password
```

> [!WARNING]
> `secrets.properties` holds your passwords. Never commit it to GitHub.

### 4. Run the app

```bash
# Windows
mvnw.cmd spring-boot:run

# macOS / Linux
./mvnw spring-boot:run
```

Then open **http://localhost:8080** 🎉

### 🐳 Run with Docker

```bash
docker build -t hallbooking .
docker run -p 8080:8080 \
  -e DB_USERNAME=root \
  -e DB_PASSWORD=your_mysql_password \
  -e ADMIN_INITIAL_PASSWORD=choose_an_admin_password \
  hallbooking
```

### 🧪 Run the tests

```bash
mvnw.cmd test
```

---

## 📁 Project Structure

```
hallbooking/
├── src/main/java/com/college/hallbooking/
│   ├── api/            # REST API + Swagger config
│   ├── config/         # Security, i18n, uploads, startup data
│   ├── controller/     # Web pages: halls, bookings, payments, admin
│   ├── model/          # Entities: Hall, Booking, User, Review, Coupon...
│   ├── repository/     # Spring Data JPA repositories
│   └── service/        # Business logic + scheduled jobs
├── src/main/resources/
│   ├── templates/      # Thymeleaf pages
│   ├── static/         # CSS, JavaScript, media
│   └── messages*.properties   # English / Kannada / Hindi text
├── src/test/           # Unit tests
├── Dockerfile
└── pom.xml
```

---

## 📸 Screenshots

> Coming soon

---

## 👨‍💻 Author

<div align="center">

**Veeresh Patil**

[![GitHub](https://img.shields.io/badge/GitHub-veereshpatil2925--code-181717?style=for-the-badge&logo=github)](https://github.com/veereshpatil2925-code)

<br>

⭐ **If you found this project useful, consider giving it a star!**

</div>

<div align="center">

# HallBooking

**A full-stack function hall booking platform built with Spring Boot**

Discover, compare, book and pay for function halls online, with a complete admin back office<br>
for approvals, dynamic pricing, coupons, reporting and event-day QR check-in.

<br>

![Java](https://img.shields.io/badge/Java-17-ED8B00?style=flat-square&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1-6DB33F?style=flat-square&logo=springboot&logoColor=white)
![Spring Security](https://img.shields.io/badge/Spring%20Security-6DB33F?style=flat-square&logo=springsecurity&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-8-4479A1?style=flat-square&logo=mysql&logoColor=white)
![Thymeleaf](https://img.shields.io/badge/Thymeleaf-005F0F?style=flat-square&logo=thymeleaf&logoColor=white)
![OpenAPI](https://img.shields.io/badge/OpenAPI-Swagger-85EA2D?style=flat-square&logo=swagger&logoColor=black)
![Docker](https://img.shields.io/badge/Docker-ready-2496ED?style=flat-square&logo=docker&logoColor=white)
![i18n](https://img.shields.io/badge/i18n-EN%20%7C%20KN%20%7C%20HI-blueviolet?style=flat-square)

</div>

---

## Table of Contents

- [Overview](#overview)
- [Key Highlights](#key-highlights)
- [Features](#features)
- [Booking Lifecycle](#booking-lifecycle)
- [Cancellation and Refund Policy](#cancellation-and-refund-policy)
- [Tech Stack](#tech-stack)
- [Architecture](#architecture)
- [Database Design](#database-design)
- [Security](#security)
- [REST API](#rest-api)
- [Getting Started](#getting-started)
- [Testing](#testing)
- [Project Structure](#project-structure)
- [Screenshots](#screenshots)
- [Author](#author)

---

## Overview

**HallBooking** digitises the end-to-end process of reserving a function hall for weddings, receptions and other events. Customers can find a suitable hall, check live availability, see a transparent price breakdown, pay online and receive a QR-coded receipt. Administrators manage halls, approve bookings, configure pricing rules and coupons, and verify guests at the venue.

The application is fully localised in **English, Kannada and Hindi**, and exposes a documented **REST API** for integration.

---

## Key Highlights

- **Recommendation engine**: ranks halls with a 100-point score based on event type, guest count, budget and customer ratings
- **Dynamic pricing**: weekend surcharge plus admin-defined festival pricing and closed dates
- **Policy-based refunds**: refunds are calculated automatically from how many days remain before the event
- **QR-code workflow**: every receipt carries a unique ticket code that can be scanned for check-in
- **Scheduled automation**: hourly jobs send event reminders and release bookings that stay unpaid
- **Multilingual UI**: Spring i18n with English, Kannada and Hindi resource bundles
- **OpenAPI documentation**: interactive Swagger UI for the REST endpoints
- **Containerised**: multi-stage Docker build, ready for cloud hosting

---

## Features

<table>
<tr>
<th width="50%">Customer</th>
<th width="50%">Administrator</th>
</tr>
<tr valign="top">
<td>

- Registration, login and password reset with a one-time code
- Hall listing with photo and panorama galleries
- Personalised hall recommendations
- Live availability and booked-date calendar
- Itemised price quote with coupon codes
- Online payment (UPI and other methods, demo mode)
- Downloadable receipt with QR code
- Reschedule or cancel bookings
- Waitlist for fully booked dates
- Star ratings and reviews from customers who had an event at the hall
- In-app notifications and event reminders
- Profile and password management

</td>
<td>

- Dashboard with booking overview
- Approve or reject booking requests
- Create, edit and delete halls
- Photo management with cover image selection
- Closed dates and festival pricing rules
- Coupon management (discount %, usage limit, expiry)
- QR or ticket-code check-in at the venue
- Booking reports
- CSV export of bookings (Excel-compatible)
- Automated reminders and unpaid-booking cleanup

</td>
</tr>
</table>

---

## Booking Lifecycle

```mermaid
stateDiagram-v2
    direction LR
    [*] --> PENDING: Customer books
    PENDING --> APPROVED: Admin approves
    PENDING --> REJECTED: Admin rejects
    PENDING --> CANCELLED: Customer cancels
    APPROVED --> CANCELLED: Customer cancels / unpaid timeout
    APPROVED --> CheckedIn: QR scanned on event day
    CheckedIn --> [*]
```

Payment status is tracked separately as **UNPAID → PAID → REFUNDED**.

---

## Cancellation and Refund Policy

| Situation | Refund |
|:--|:--:|
| Paid, booking not yet approved | **100%** |
| Paid and approved, 30 or more days before the event | **100%** |
| Paid and approved, 7 to 29 days before the event | **50%** |
| Paid and approved, less than 7 days before the event | **0%** |
| Not paid online | Nothing to refund |

Moving an approved booking to another date never raises the refund.

---

## Tech Stack

| Category | Technologies |
|:--|:--|
| **Language** | Java 17 |
| **Framework** | Spring Boot 4, Spring MVC, Spring Data JPA (Hibernate) |
| **Security** | Spring Security, BCrypt password hashing, rate-limited login |
| **View Layer** | Thymeleaf, HTML5, CSS3, JavaScript |
| **Database** | MySQL 8 |
| **API Documentation** | springdoc-openapi (Swagger UI) |
| **Internationalisation** | Spring MessageSource (EN / KN / HI) |
| **Testing** | JUnit 5, Spring Boot Test |
| **Build and Deployment** | Maven, Docker |

---

## Architecture

The application follows a layered **Controller → Service → Repository** architecture.

```mermaid
flowchart LR
    B([Browser / API client]) --> C

    subgraph App[Spring Boot Application]
        C[Controllers<br/>MVC pages and REST API] --> S[Services<br/>Booking, User, Report, Notification]
        S --> R[Repositories<br/>Spring Data JPA]
        J[Scheduled Jobs] --> S
    end

    R --> D[(MySQL)]
```

| Layer | Responsibility |
|:--|:--|
| `controller` | Handles HTTP requests and renders Thymeleaf views |
| `api` | JSON REST endpoints documented with OpenAPI |
| `service` | Business rules: pricing, refunds, recommendations, scheduled jobs |
| `repository` | Data access through Spring Data JPA |
| `model` | JPA entities mapped to MySQL tables |
| `config` | Security, i18n, file uploads and initial data |

---

## Database Design

```mermaid
erDiagram
    USER ||--o{ BOOKING : makes
    HALL ||--o{ BOOKING : "is booked in"
    HALL ||--o{ HALL_PHOTO : has
    HALL ||--o{ REVIEW : receives
    HALL ||--o{ SPECIAL_DATE : "has pricing rules"
    HALL ||--o{ WAITLIST : "has entries"
    USER ||--o{ WAITLIST : joins
    USER ||--o{ NOTIFICATION : receives

    USER {
        Long id PK
        String name
        String email
        String phone
        String role
    }
    HALL {
        Long id PK
        String name
        String location
        int capacity
        BigDecimal pricePerDay
    }
    BOOKING {
        Long id PK
        LocalDate eventDate
        String eventType
        int guests
        BigDecimal totalAmount
        String status
        String paymentStatus
        String ticketCode
    }
    COUPON {
        Long id PK
        String code
        int percentOff
        Integer maxUses
        LocalDate validUntil
    }
    SPECIAL_DATE {
        Long id PK
        LocalDate specialDate
        String type
        int extraPercent
    }
```

---

## Security

- Passwords are hashed with **BCrypt**; new passwords need 8 or more characters and cannot be a common one
- **Brute-force protection**: a device is blocked for 15 minutes after too many failed logins, reset codes or coupon codes, without locking the real owner out
- **Password reset** needs a one-time code that the administrator reads out on the customer's registered phone number
- Changing a password logs out every other device
- **Role-based access** separates customer pages from admin pages
- Receipts can only be opened by the booking owner or an administrator
- **CSRF protection** on every form, and a Content-Security-Policy against framing
- **No double booking**: bookings, payments and approvals lock their database rows (tested on MySQL and TiDB)
- Credentials are loaded from an untracked `secrets.properties` file or from environment variables

---

## REST API

Base path: `/api/v1`. Interactive documentation: **`/swagger-ui.html`**

| Method | Endpoint | Description |
|:--:|:--|:--|
| `GET` | `/halls` | List all halls |
| `GET` | `/halls/{id}` | Get hall details |
| `GET` | `/halls/{id}/availability` | Check availability and the surcharge for a date |
| `GET` | `/halls/{id}/booked-dates` | Upcoming booked dates for a hall |
| `GET` | `/halls/free` | Up to 3 available halls for a date, cheapest first |
| `GET` | `/quote` | Itemised price breakdown for a booking |
| `GET` | `/my/bookings` | Bookings of the logged-in user |

---

## Getting Started

### Prerequisites

- Java 17 or newer
- MySQL 8

### 1. Clone the repository

```bash
git clone https://github.com/veereshpatil2925-code/hallbooking.git
cd hallbooking
```

### 2. Create the database

```sql
CREATE DATABASE hallbooking;
```

### 3. Configure credentials

Create `secrets.properties` in the project root (next to `pom.xml`):

```properties
DB_USERNAME=root
DB_PASSWORD=your_mysql_password
ADMIN_INITIAL_PASSWORD=choose_an_admin_password
```

| Variable | Description |
|:--|:--|
| `DB_USERNAME` | MySQL username |
| `DB_PASSWORD` | MySQL password |
| `ADMIN_INITIAL_PASSWORD` | Password for the admin account created on first start |
| `ADMIN_EMAIL` | Optional: login email of that admin account (default `admin@hall.com`) |
| `ADMIN_PHONE` | Optional: phone number of that admin account (10 digits) |
| `OFFICE_PHONE` | Optional: phone number shown on the "Forgot password" page |

> [!WARNING]
> `secrets.properties` contains credentials and must never be committed.

### 4. Run the application

```bash
# Windows
mvnw.cmd spring-boot:run

# macOS / Linux
./mvnw spring-boot:run
```

The application starts at **http://localhost:8080**.

### Run with Docker

```bash
docker build -t hallbooking .
docker run -p 8080:8080 \
  -e DB_USERNAME=root \
  -e DB_PASSWORD=your_mysql_password \
  -e ADMIN_INITIAL_PASSWORD=choose_an_admin_password \
  hallbooking
```

---

## Testing

```bash
mvnw.cmd test
```

The test suite covers the booking service, the login-attempt limiter, password rules and reset codes, the refund policy, rescheduling rules, review rules, scheduled reminders, auto-cancellation and reports.

---

## Project Structure

```
hallbooking/
├── src/main/java/com/college/hallbooking/
│   ├── api/                  REST controllers and OpenAPI config
│   ├── config/               Security, i18n, uploads, initial data
│   ├── controller/           MVC controllers (customer and admin)
│   ├── model/                JPA entities
│   ├── repository/           Spring Data JPA repositories
│   └── service/              Business logic and scheduled jobs
├── src/main/resources/
│   ├── templates/            Thymeleaf views
│   ├── static/               CSS, JavaScript and media
│   ├── messages*.properties  EN / KN / HI translations
│   └── application.properties
├── src/test/                 Unit and integration tests
├── Dockerfile
└── pom.xml
```

---

## Screenshots

> Screenshots will be added soon.

---

## Author

**Veeresh Patil**

[![GitHub](https://img.shields.io/badge/GitHub-veereshpatil2925--code-181717?style=flat-square&logo=github)](https://github.com/veereshpatil2925-code)

<div align="center">
<br>

If you find this project useful, please consider giving it a ⭐

</div>

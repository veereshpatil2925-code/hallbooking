# Function Hall Booking

A full-stack website for booking function halls for weddings, receptions and events.

**Built with:** Java 17, Spring Boot 4, Spring Security, Spring Data JPA, Thymeleaf, MySQL 8, Bootstrap 5, JUnit 5 and Mockito

## Features

**For customers**
- Browse, filter and compare halls, with photos and 360° views
- Live calendar showing booked, closed and festival-price days
- Suggests other free halls when a date is taken, and a waitlist
- Clear price bill: event type, weekend and festival extras, add-ons (decoration, catering, DJ, photography) and coupons
- Pay, then get a receipt PDF with a QR entry pass
- Cancel with a refund policy (30+ days 100%, 7–29 days 50%), or change the date once
- Reviews, ratings and notifications
- English, Kannada and Hindi

**For the admin (hall owner)**
- Dashboard with charts, approve or reject bookings
- Manage halls, photos, special dates, offers and coupons
- QR check-in on the event day
- Monthly report and CSV export

**Automatic jobs**
- Reminders 7 days and 1 day before the event
- Unpaid bookings cancelled 3 days after approval

**Safety and quality**
- No double booking: the hall row is locked inside one transaction
- Spring Security roles, CSRF protection, BCrypt passwords, lockout after 5 wrong logins
- REST API (`/api/v1/...`) documented with Swagger at `/swagger-ui.html`
- 33 automated tests

## Run on your computer
1. Create a MySQL database called `hallbooking`.
2. Create a file `secrets.properties` in the project folder with:
   ```
   DB_USERNAME=your_mysql_user
   DB_PASSWORD=your_mysql_password
   ADMIN_INITIAL_PASSWORD=choose_a_strong_password
   ```
3. Run `HallbookingApplication` and open http://localhost:8080

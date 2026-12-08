# TripSplit Friends – Group Trip Expense Management System

## Project Overview
TripSplit Friends is a full-stack group trip expense management web application built in Java 21 and Spring Boot inside IntelliJ IDEA. Friends can create trips, invite registered users, record expenses, split bills equally, unequally, or by percentage, track balances with `BigDecimal` accuracy, and settle dues with minimal transactions.

## Project Objectives
- Provide a unified Spring Boot + Thymeleaf + MySQL full-stack project in IntelliJ IDEA.
- Support secure authentication and authorization with BCrypt password hashing and session-based security.
- Automate fair expense splitting (`EQUAL`, `UNEQUAL`, `PERCENTAGE`), balance tracking, and debt simplification.
- Expose clean REST APIs alongside responsive Bootstrap 5 Thymeleaf pages.

## Technology Stack
- Java 21, Spring Boot 3.4.x, Spring Web, Spring Data JPA, Spring Security, Thymeleaf, Jakarta Validation, Spring Boot DevTools
- MySQL 8+
- HTML5, CSS3, JavaScript, Bootstrap 5
- Maven

## System Architecture
- **Presentation Layer**: Thymeleaf HTML templates, CSS3, JavaScript, Bootstrap 5 (`src/main/resources/templates`, `src/main/resources/static`)
- **Controller Layer**: REST & MVC controllers (`com.tripsplit.controller`)
- **Service Layer**: Business logic & calculation engines (`com.tripsplit.service`)
- **Repository Layer**: Spring Data JPA repositories (`com.tripsplit.repository`)
- **Entity & Database Layer**: JPA entities mapped to MySQL tables (`com.tripsplit.entity`)

## Database ER Diagram
```
users (id, full_name, email, password, phone, role, created_at, updated_at)
  |-- 1:N --> trips (id, trip_name, destination, description, start_date, end_date, created_by, created_at, updated_at)
  |-- 1:N --> trip_members (id, trip_id, user_id, joined_at)
  |-- 1:N --> expenses (id, trip_id, description, amount, category, paid_by, expense_date, split_type, created_at, updated_at)
  |-- 1:N --> expense_splits (id, expense_id, user_id, share_amount, share_percentage)
  |-- 1:N --> settlements (id, trip_id, paid_by, received_by, amount, payment_date, status, created_at)
```

## Package Structure
- `com.tripsplit.config` – `SecurityConfig`, `WebConfig`
- `com.tripsplit.controller` – `AuthController`, `UserController`, `TripController`, `ExpenseController`, `SettlementController`, `DashboardController`
- `com.tripsplit.entity` – `User`, `Trip`, `TripMember`, `Expense`, `ExpenseSplit`, `Settlement`
- `com.tripsplit.repository` – JPA repositories for all entities
- `com.tripsplit.service` – `AuthService`, `UserService`, `TripService`, `ExpenseService`, `ExpenseCalculationService`, `SettlementService`, `DashboardService`
- `com.tripsplit.dto` – Request/response and `ApiResponse` DTOs
- `com.tripsplit.enums` – `UserRole`, `ExpenseCategory`, `SplitType`, `SettlementStatus`
- `com.tripsplit.exception` – `GlobalExceptionHandler`, `ResourceNotFoundException`, `BadRequestException`
- `com.tripsplit.util` – `ExpenseCalculationUtil`

## Module Explanation
- **Authentication**: Registration, BCrypt hashing, unique email checks, session-based login/logout, profile updates.
- **Trip Management**: Create/view/search/update/delete trips, add/remove members, enforce trip membership and ownership.
- **Expenses & Splitting**: Record expenses, filter/search, split via `EQUAL`, `UNEQUAL`, or `PERCENTAGE` using `BigDecimal`.
- **Settlements & Dashboard**: Compute net balances, minimize settlement transfers, record/complete/cancel settlements, and aggregate dashboard metrics.

## API Documentation & Examples
- `POST /api/auth/register` – Register user (`fullName`, `email`, `password`, `phone`)
- `POST /api/auth/login` – Authenticate (`email`, `password`)
- `POST /api/trips` – Create trip (`tripName`, `destination`, `startDate`, `endDate`, `description`)
- `POST /api/trips/{tripId}/expenses` – Add expense (`description`, `amount`, `category`, `paidByUserId`, `expenseDate`, `splitType`, `splits`)
- `GET /api/trips/{tripId}/balances` – Get member balances
- `GET /api/trips/{tripId}/settlements/suggestions` – Get simplified settlements
- `POST /api/trips/{tripId}/settlements` – Record settlement
- `PATCH /api/settlements/{id}/complete` – Mark settlement completed
- `GET /api/dashboard` – Get dashboard summary

## Database Setup
```sql
CREATE DATABASE IF NOT EXISTS tripsplit_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```
Set environment variables:
- `DB_URL=jdbc:mysql://localhost:3306/tripsplit_db`
- `DB_USERNAME=root`
- `DB_PASSWORD=your_password`

## IntelliJ IDEA Setup & Run Instructions
1. Extract `tripsplit-friends.zip` and open the folder in **IntelliJ IDEA** as a Maven project.
2. Ensure **Project SDK** is set to **Java 21**.
3. Configure `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` in your IntelliJ Run Configuration environment variables.
4. Run `mvn test` and `mvn spring-boot:run`, then open `http://localhost:8080/login`.

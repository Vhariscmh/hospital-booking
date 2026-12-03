# Hospital Appointment Booking System

REST API for booking doctor appointments: doctors publish time slots, patients book them,
and a slot can never be double-booked.

**Tech stack:** Java 21+, Spring Boot, Spring Data JPA, MySQL, Maven (Robot Framework tests and CI planned)

## Run locally
1. Install JDK 21+ and MySQL 8.
2. Create the database: `CREATE DATABASE hospital_db;`
3. Set environment variables `DB_USER` (default `root`) and `DB_PASS`.
4. Start the app: `mvn spring-boot:run`
5. Open http://localhost:8080/api/health

## Status
Work in progress. See `db/schema.sql` for the planned database design.

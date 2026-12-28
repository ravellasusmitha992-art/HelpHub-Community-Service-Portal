# HelpHub – Complete Student Project
React + Spring Boot + MySQL with login, registration, BCrypt password hashing, JWT authentication, role-based navigation, help requests, donations and volunteer tasks.

## Requirements
JDK 17+, Maven 3.8+, Node.js 18+, MySQL 8+.

## Run
1. Start MySQL and create database: `CREATE DATABASE helphub;`
2. Configure username/password in `backend/src/main/resources/application.properties`.
3. Terminal 1: `cd backend` then `mvn spring-boot:run`
4. Terminal 2: `cd frontend` then `npm install` then `npm run dev`
5. Open http://localhost:5173 and create an account.

Roles allowed for self-registration: USER, VOLUNTEER, DONOR, NGO. Admin must be provisioned separately.

## Notes
This is a complete academic starter, not production-ready. The JWT key is a development placeholder and must be replaced with a strong environment secret before deployment. Add fine-grained role/ownership authorization, email verification, password reset, audit logging and tests before real-world use. Donation entries record contributions; no payment gateway is connected.

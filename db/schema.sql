-- Run this in MySQL Workbench (Day 2).
CREATE DATABASE IF NOT EXISTS hospital_db;
USE hospital_db;

CREATE TABLE users (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(100) NOT NULL,
  email VARCHAR(120) NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,
  role ENUM('PATIENT','DOCTOR','ADMIN') NOT NULL,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE specializations (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(80) NOT NULL UNIQUE
);

CREATE TABLE doctors (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL UNIQUE,
  specialization_id BIGINT NOT NULL,
  experience_years INT,
  consultation_fee DECIMAL(8,2),
  FOREIGN KEY (user_id) REFERENCES users(id),
  FOREIGN KEY (specialization_id) REFERENCES specializations(id)
);

CREATE TABLE slots (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  doctor_id BIGINT NOT NULL,
  start_time DATETIME NOT NULL,
  end_time DATETIME NOT NULL,
  status ENUM('AVAILABLE','BOOKED') NOT NULL DEFAULT 'AVAILABLE',
  UNIQUE KEY uq_doctor_start (doctor_id, start_time),
  FOREIGN KEY (doctor_id) REFERENCES doctors(id)
);

CREATE TABLE appointments (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  slot_id BIGINT NOT NULL,
  patient_id BIGINT NOT NULL,
  reason VARCHAR(255),
  status ENUM('BOOKED','CANCELLED','COMPLETED') NOT NULL DEFAULT 'BOOKED',
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (slot_id) REFERENCES slots(id),
  FOREIGN KEY (patient_id) REFERENCES users(id)
);
CREATE INDEX idx_appt_patient ON appointments(patient_id);

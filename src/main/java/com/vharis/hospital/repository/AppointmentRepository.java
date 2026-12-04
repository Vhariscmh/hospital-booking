package com.vharis.hospital.repository;

import com.vharis.hospital.entity.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    List<Appointment> findByPatientId(Long patientId);

    List<Appointment> findByPatientEmailOrderBySlotStartTimeDesc(String email);

    List<Appointment> findBySlotDoctorUserEmailOrderBySlotStartTimeAsc(String email);
}

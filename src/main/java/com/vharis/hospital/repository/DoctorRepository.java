package com.vharis.hospital.repository;

import com.vharis.hospital.entity.Doctor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DoctorRepository extends JpaRepository<Doctor, Long> {

    List<Doctor> findBySpecializationName(String name);

    List<Doctor> findBySpecializationNameIgnoreCase(String name);

    Optional<Doctor> findByUserEmail(String email);
}

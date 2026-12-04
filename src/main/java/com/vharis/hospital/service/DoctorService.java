package com.vharis.hospital.service;

import com.vharis.hospital.dto.CreateDoctorRequest;
import com.vharis.hospital.dto.DoctorResponse;
import com.vharis.hospital.entity.Doctor;
import com.vharis.hospital.entity.Role;
import com.vharis.hospital.entity.Specialization;
import com.vharis.hospital.entity.User;
import com.vharis.hospital.exception.ApiException;
import com.vharis.hospital.repository.DoctorRepository;
import com.vharis.hospital.repository.SpecializationRepository;
import com.vharis.hospital.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DoctorService {

    private final DoctorRepository doctors;
    private final UserRepository users;
    private final SpecializationRepository specializations;
    private final PasswordEncoder encoder;

    public DoctorService(DoctorRepository doctors,
                         UserRepository users,
                         SpecializationRepository specializations,
                         PasswordEncoder encoder) {
        this.doctors = doctors;
        this.users = users;
        this.specializations = specializations;
        this.encoder = encoder;
    }

    @Transactional
    public DoctorResponse create(CreateDoctorRequest request) {
        String email = request.email().trim().toLowerCase();
        if (users.findByEmail(email).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "Email already registered");
        }
        Specialization specialization = specializations.findById(request.specializationId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Specialization not found"));

        User user = new User();
        user.setName(request.name().trim());
        user.setEmail(email);
        user.setPasswordHash(encoder.encode(request.password()));
        user.setRole(Role.DOCTOR);
        users.save(user);

        Doctor doctor = new Doctor();
        doctor.setUser(user);
        doctor.setSpecialization(specialization);
        doctor.setExperienceYears(request.experienceYears());
        doctor.setConsultationFee(request.consultationFee());
        doctors.save(doctor);

        return toResponse(doctor);
    }

    @Transactional(readOnly = true)
    public List<DoctorResponse> search(String specialization) {
        List<Doctor> found = (specialization == null || specialization.isBlank())
                ? doctors.findAll()
                : doctors.findBySpecializationNameIgnoreCase(specialization.trim());
        return found.stream().map(this::toResponse).toList();
    }

    private DoctorResponse toResponse(Doctor doctor) {
        return new DoctorResponse(
                doctor.getId(),
                doctor.getUser().getName(),
                doctor.getSpecialization().getName(),
                doctor.getExperienceYears(),
                doctor.getConsultationFee());
    }
}

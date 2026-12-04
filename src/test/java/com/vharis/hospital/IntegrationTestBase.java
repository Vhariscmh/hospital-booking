package com.vharis.hospital;

import com.vharis.hospital.entity.Doctor;
import com.vharis.hospital.entity.Role;
import com.vharis.hospital.entity.Slot;
import com.vharis.hospital.entity.SlotStatus;
import com.vharis.hospital.entity.Specialization;
import com.vharis.hospital.entity.User;
import com.vharis.hospital.exception.ApiException;
import com.vharis.hospital.repository.AppointmentRepository;
import com.vharis.hospital.repository.DoctorRepository;
import com.vharis.hospital.repository.SlotRepository;
import com.vharis.hospital.repository.SpecializationRepository;
import com.vharis.hospital.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Shared setup for tests that use the real database layer (the "test" profile points
 * at the separate hospital_test database). Every test starts from empty tables.
 */
@SpringBootTest
@ActiveProfiles("test")
public abstract class IntegrationTestBase {

    @Autowired protected AppointmentRepository appointmentRepository;
    @Autowired protected SlotRepository slotRepository;
    @Autowired protected DoctorRepository doctorRepository;
    @Autowired protected UserRepository userRepository;
    @Autowired protected SpecializationRepository specializationRepository;

    @BeforeEach
    void cleanDatabase() {
        appointmentRepository.deleteAllInBatch();
        slotRepository.deleteAllInBatch();
        doctorRepository.deleteAllInBatch();
        userRepository.deleteAllInBatch();
        specializationRepository.deleteAllInBatch();
    }

    protected Doctor createDoctor(String email) {
        Specialization specialization = new Specialization();
        specialization.setName("Cardiology");
        specializationRepository.save(specialization);

        User user = new User();
        user.setName("Dr Test");
        user.setEmail(email);
        user.setPasswordHash("not-a-real-hash");
        user.setRole(Role.DOCTOR);
        userRepository.save(user);

        Doctor doctor = new Doctor();
        doctor.setUser(user);
        doctor.setSpecialization(specialization);
        doctor.setExperienceYears(5);
        doctor.setConsultationFee(BigDecimal.valueOf(500));
        return doctorRepository.save(doctor);
    }

    protected User createPatient(String email) {
        User user = new User();
        user.setName("Patient " + email);
        user.setEmail(email);
        user.setPasswordHash("not-a-real-hash");
        user.setRole(Role.PATIENT);
        return userRepository.save(user);
    }

    protected Slot createSlot(Doctor doctor, LocalDateTime start) {
        Slot slot = new Slot();
        slot.setDoctor(doctor);
        slot.setStartTime(start);
        slot.setEndTime(start.plusMinutes(30));
        slot.setStatus(SlotStatus.AVAILABLE);
        return slotRepository.save(slot);
    }

    protected static LocalDateTime tomorrowAt(int hour, int minute) {
        return LocalDateTime.now().plusDays(1).withHour(hour).withMinute(minute).withSecond(0).withNano(0);
    }

    /** Runs the action and returns the HTTP status of the ApiException it throws (null if none). */
    protected static HttpStatus statusOf(Runnable action) {
        try {
            action.run();
            return null;
        } catch (ApiException e) {
            return e.getStatus();
        }
    }
}

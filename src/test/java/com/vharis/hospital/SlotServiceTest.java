package com.vharis.hospital;

import com.vharis.hospital.dto.BookRequest;
import com.vharis.hospital.dto.CreateSlotsRequest;
import com.vharis.hospital.dto.SlotResponse;
import com.vharis.hospital.entity.Doctor;
import com.vharis.hospital.entity.User;
import com.vharis.hospital.service.AppointmentService;
import com.vharis.hospital.service.SlotService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SlotServiceTest extends IntegrationTestBase {

    private static final String DOCTOR_EMAIL = "dr.slots@example.com";

    @Autowired
    private SlotService slotService;
    @Autowired
    private AppointmentService appointmentService;

    private Doctor doctor;
    private LocalDate tomorrow;

    @BeforeEach
    void setUp() {
        doctor = createDoctor(DOCTOR_EMAIL);
        tomorrow = LocalDate.now().plusDays(1);
    }

    private CreateSlotsRequest window(LocalDate date, int startHour, int endHour, int minutes) {
        return new CreateSlotsRequest(date, LocalTime.of(startHour, 0), LocalTime.of(endHour, 0), minutes);
    }

    @Test
    void aTwoHourWindowInHalfHourSlotsCreatesFourSlots() {
        List<SlotResponse> created = slotService.create(DOCTOR_EMAIL, window(tomorrow, 9, 11, 30));

        assertThat(created).hasSize(4);
        assertThat(created.get(0).startTime().toLocalTime()).isEqualTo(LocalTime.of(9, 0));
        assertThat(created.get(3).endTime().toLocalTime()).isEqualTo(LocalTime.of(11, 0));
        assertThat(created).allMatch(s -> s.status().equals("AVAILABLE"));
    }

    @Test
    void overlappingSlotsAreRejectedWithConflict() {
        slotService.create(DOCTOR_EMAIL, window(tomorrow, 9, 11, 30));

        HttpStatus status = statusOf(() -> slotService.create(DOCTOR_EMAIL, window(tomorrow, 10, 12, 30)));

        assertThat(status).isEqualTo(HttpStatus.CONFLICT);
        assertThat(slotRepository.count()).isEqualTo(4);
    }

    @Test
    void slotsInThePastAreRejected() {
        HttpStatus status = statusOf(() ->
                slotService.create(DOCTOR_EMAIL, window(LocalDate.now().minusDays(1), 9, 11, 30)));

        assertThat(status).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void anEndTimeBeforeTheStartTimeIsRejected() {
        HttpStatus status = statusOf(() -> slotService.create(DOCTOR_EMAIL, window(tomorrow, 11, 9, 30)));

        assertThat(status).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void bookedSlotsAreNotListedAsAvailable() {
        List<SlotResponse> created = slotService.create(DOCTOR_EMAIL, window(tomorrow, 9, 11, 30));
        User patient = createPatient("patient.slots@example.com");

        appointmentService.book(patient.getEmail(), new BookRequest(created.get(1).id(), "checkup"));

        List<SlotResponse> available = slotService.available(doctor.getId(), tomorrow);
        assertThat(available).hasSize(3);
        assertThat(available).extracting(SlotResponse::id).doesNotContain(created.get(1).id());
    }

    @Test
    void listingSlotsForAnUnknownDoctorReturnsNotFound() {
        HttpStatus status = statusOf(() -> slotService.available(999_999L, tomorrow));

        assertThat(status).isEqualTo(HttpStatus.NOT_FOUND);
    }
}

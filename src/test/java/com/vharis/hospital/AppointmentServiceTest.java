package com.vharis.hospital;

import com.vharis.hospital.dto.AppointmentResponse;
import com.vharis.hospital.dto.BookRequest;
import com.vharis.hospital.entity.Doctor;
import com.vharis.hospital.entity.Slot;
import com.vharis.hospital.entity.SlotStatus;
import com.vharis.hospital.entity.User;
import com.vharis.hospital.exception.ApiException;
import com.vharis.hospital.service.AppointmentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

class AppointmentServiceTest extends IntegrationTestBase {

    @Autowired
    private AppointmentService appointmentService;

    private Doctor doctor;
    private Slot slot;
    private User patientA;
    private User patientB;

    @BeforeEach
    void setUp() {
        doctor = createDoctor("dr.test@example.com");
        slot = createSlot(doctor, tomorrowAt(10, 0));
        patientA = createPatient("patient.a@example.com");
        patientB = createPatient("patient.b@example.com");
    }

    private AppointmentResponse book(User patient, Long slotId) {
        return appointmentService.book(patient.getEmail(), new BookRequest(slotId, "checkup"));
    }

    private SlotStatus slotStatus(Long slotId) {
        return slotRepository.findById(slotId).orElseThrow().getStatus();
    }

    @Test
    void bookingAFreeSlotSucceedsAndMarksItBooked() {
        AppointmentResponse response = book(patientA, slot.getId());

        assertThat(response.status()).isEqualTo("BOOKED");
        assertThat(response.doctorName()).isEqualTo("Dr Test");
        assertThat(slotStatus(slot.getId())).isEqualTo(SlotStatus.BOOKED);
    }

    @Test
    void bookingTheSameSlotTwiceFailsWithConflict() {
        book(patientA, slot.getId());

        HttpStatus status = statusOf(() -> book(patientB, slot.getId()));

        assertThat(status).isEqualTo(HttpStatus.CONFLICT);
        assertThat(appointmentRepository.count()).isEqualTo(1);
    }

    @Test
    void bookingAPastSlotIsRejected() {
        Slot pastSlot = createSlot(doctor, LocalDateTime.now().minusDays(1));

        HttpStatus status = statusOf(() -> book(patientA, pastSlot.getId()));

        assertThat(status).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(slotStatus(pastSlot.getId())).isEqualTo(SlotStatus.AVAILABLE);
    }

    @Test
    void bookingAnUnknownSlotReturnsNotFound() {
        HttpStatus status = statusOf(() -> book(patientA, 999_999L));

        assertThat(status).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void cancellingFreesTheSlotAgain() {
        AppointmentResponse booked = book(patientA, slot.getId());

        AppointmentResponse cancelled = appointmentService.cancel(booked.id(), patientA.getEmail());

        assertThat(cancelled.status()).isEqualTo("CANCELLED");
        assertThat(slotStatus(slot.getId())).isEqualTo(SlotStatus.AVAILABLE);
    }

    @Test
    void aSlotCanBeBookedAgainAfterItWasCancelled() {
        AppointmentResponse booked = book(patientA, slot.getId());
        appointmentService.cancel(booked.id(), patientA.getEmail());

        AppointmentResponse second = book(patientB, slot.getId());

        assertThat(second.status()).isEqualTo("BOOKED");
    }

    @Test
    void anotherPatientCannotCancelSomeoneElsesAppointment() {
        AppointmentResponse booked = book(patientA, slot.getId());

        HttpStatus status = statusOf(() -> appointmentService.cancel(booked.id(), patientB.getEmail()));

        assertThat(status).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(slotStatus(slot.getId())).isEqualTo(SlotStatus.BOOKED);
    }

    @Test
    void cancellingTwiceFailsWithConflict() {
        AppointmentResponse booked = book(patientA, slot.getId());
        appointmentService.cancel(booked.id(), patientA.getEmail());

        HttpStatus status = statusOf(() -> appointmentService.cancel(booked.id(), patientA.getEmail()));

        assertThat(status).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void theDoctorCanCompleteTheirOwnAppointment() {
        AppointmentResponse booked = book(patientA, slot.getId());

        AppointmentResponse completed = appointmentService.complete(booked.id(), "dr.test@example.com");

        assertThat(completed.status()).isEqualTo("COMPLETED");
    }

    @Test
    void anotherDoctorCannotCompleteTheAppointment() {
        AppointmentResponse booked = book(patientA, slot.getId());

        HttpStatus status = statusOf(() -> appointmentService.complete(booked.id(), "other.doctor@example.com"));

        assertThat(status).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void aCompletedAppointmentCannotBeCancelled() {
        AppointmentResponse booked = book(patientA, slot.getId());
        appointmentService.complete(booked.id(), "dr.test@example.com");

        HttpStatus status = statusOf(() -> appointmentService.cancel(booked.id(), patientA.getEmail()));

        assertThat(status).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void whenManyPatientsBookTheSameSlotAtOnceExactlyOneWins() throws Exception {
        int attempts = 20;
        List<User> patients = new ArrayList<>();
        for (int i = 0; i < attempts; i++) {
            patients.add(createPatient("racer" + i + "@example.com"));
        }

        ExecutorService pool = Executors.newFixedThreadPool(attempts);
        CountDownLatch ready = new CountDownLatch(attempts);
        CountDownLatch go = new CountDownLatch(1);
        Long slotId = slot.getId();

        List<Future<String>> futures = new ArrayList<>();
        for (User patient : patients) {
            futures.add(pool.submit(() -> {
                ready.countDown();
                go.await();                       // all threads start together
                try {
                    book(patient, slotId);
                    return "BOOKED";
                } catch (ApiException e) {
                    return e.getStatus().name();
                } catch (Exception e) {
                    return "ERROR: " + e;
                }
            }));
        }
        ready.await(10, TimeUnit.SECONDS);
        go.countDown();

        List<String> results = new ArrayList<>();
        for (Future<String> future : futures) {
            results.add(future.get(60, TimeUnit.SECONDS));
        }
        pool.shutdown();

        long booked = results.stream().filter("BOOKED"::equals).count();
        long conflicts = results.stream().filter("CONFLICT"::equals).count();

        assertThat(booked).as("successful bookings, results=%s", results).isEqualTo(1);
        assertThat(conflicts).as("rejected bookings, results=%s", results).isEqualTo(attempts - 1);
        assertThat(appointmentRepository.count()).isEqualTo(1);
        assertThat(slotStatus(slotId)).isEqualTo(SlotStatus.BOOKED);
    }
}

package com.vharis.hospital.service;

import com.vharis.hospital.dto.AppointmentResponse;
import com.vharis.hospital.dto.BookRequest;
import com.vharis.hospital.entity.Appointment;
import com.vharis.hospital.entity.AppointmentStatus;
import com.vharis.hospital.entity.Slot;
import com.vharis.hospital.entity.SlotStatus;
import com.vharis.hospital.entity.User;
import com.vharis.hospital.exception.ApiException;
import com.vharis.hospital.repository.AppointmentRepository;
import com.vharis.hospital.repository.SlotRepository;
import com.vharis.hospital.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AppointmentService {

    private final AppointmentRepository appointments;
    private final SlotRepository slots;
    private final UserRepository users;

    public AppointmentService(AppointmentRepository appointments, SlotRepository slots, UserRepository users) {
        this.appointments = appointments;
        this.slots = slots;
        this.users = users;
    }

    @Transactional
    public AppointmentResponse book(String patientEmail, BookRequest request) {
        User patient = users.findByEmail(patientEmail)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User not found"));
        Slot slot = slots.findById(request.slotId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Slot not found"));

        if (slot.getStartTime().isBefore(LocalDateTime.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Cannot book a slot in the past");
        }

        // Atomic claim: only one request can change AVAILABLE to BOOKED.
        // A second patient at the same moment gets 0 rows updated and a 409.
        int claimed = slots.updateStatus(request.slotId(), SlotStatus.AVAILABLE, SlotStatus.BOOKED);
        if (claimed == 0) {
            throw new ApiException(HttpStatus.CONFLICT, "Slot is no longer available");
        }

        Appointment appointment = new Appointment();
        appointment.setSlot(slots.getReferenceById(request.slotId()));
        appointment.setPatient(patient);
        appointment.setReason(request.reason());
        appointment.setStatus(AppointmentStatus.BOOKED);
        appointments.save(appointment);

        return toResponse(appointment);
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> myAppointments(String patientEmail) {
        return appointments.findByPatientEmailOrderBySlotStartTimeDesc(patientEmail)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> doctorAppointments(String doctorEmail) {
        return appointments.findBySlotDoctorUserEmailOrderBySlotStartTimeAsc(doctorEmail)
                .stream().map(this::toResponse).toList();
    }

    @Transactional
    public AppointmentResponse cancel(Long appointmentId, String patientEmail) {
        Appointment appointment = appointments.findById(appointmentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Appointment not found"));
        if (!appointment.getPatient().getEmail().equals(patientEmail)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Not your appointment");
        }
        if (appointment.getStatus() != AppointmentStatus.BOOKED) {
            throw new ApiException(HttpStatus.CONFLICT, "Only booked appointments can be cancelled");
        }
        Slot slot = appointment.getSlot();
        if (slot.getStartTime().isBefore(LocalDateTime.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Cannot cancel an appointment that has already started");
        }
        appointment.setStatus(AppointmentStatus.CANCELLED);
        slot.setStatus(SlotStatus.AVAILABLE);   // the slot can be booked again
        return toResponse(appointment);
    }

    @Transactional
    public AppointmentResponse complete(Long appointmentId, String doctorEmail) {
        Appointment appointment = appointments.findById(appointmentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Appointment not found"));
        String ownerEmail = appointment.getSlot().getDoctor().getUser().getEmail();
        if (!ownerEmail.equals(doctorEmail)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Not your appointment");
        }
        if (appointment.getStatus() != AppointmentStatus.BOOKED) {
            throw new ApiException(HttpStatus.CONFLICT, "Only booked appointments can be completed");
        }
        appointment.setStatus(AppointmentStatus.COMPLETED);
        return toResponse(appointment);
    }

    private AppointmentResponse toResponse(Appointment appointment) {
        Slot slot = appointment.getSlot();
        return new AppointmentResponse(
                appointment.getId(),
                slot.getId(),
                slot.getDoctor().getId(),
                slot.getDoctor().getUser().getName(),
                slot.getDoctor().getSpecialization().getName(),
                slot.getStartTime(),
                slot.getEndTime(),
                appointment.getReason(),
                appointment.getStatus().name());
    }
}

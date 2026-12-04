package com.vharis.hospital.service;

import com.vharis.hospital.dto.CreateSlotsRequest;
import com.vharis.hospital.dto.SlotResponse;
import com.vharis.hospital.entity.Doctor;
import com.vharis.hospital.entity.Slot;
import com.vharis.hospital.entity.SlotStatus;
import com.vharis.hospital.exception.ApiException;
import com.vharis.hospital.repository.DoctorRepository;
import com.vharis.hospital.repository.SlotRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class SlotService {

    private static final int MAX_SLOTS_PER_REQUEST = 100;

    private final SlotRepository slots;
    private final DoctorRepository doctors;

    public SlotService(SlotRepository slots, DoctorRepository doctors) {
        this.slots = slots;
        this.doctors = doctors;
    }

    @Transactional
    public List<SlotResponse> create(String doctorEmail, CreateSlotsRequest request) {
        Doctor doctor = doctors.findByUserEmail(doctorEmail)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Doctor profile not found"));

        if (!request.endTime().isAfter(request.startTime())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "endTime must be after startTime");
        }
        LocalDateTime windowStart = request.date().atTime(request.startTime());
        LocalDateTime windowEnd = request.date().atTime(request.endTime());
        int minutes = request.slotMinutes();

        if (windowStart.isBefore(LocalDateTime.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Cannot create slots in the past");
        }
        long windowMinutes = Duration.between(windowStart, windowEnd).toMinutes();
        if (windowMinutes < minutes) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Time window is shorter than one slot");
        }
        if (windowMinutes / minutes > MAX_SLOTS_PER_REQUEST) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Too many slots in one request (max " + MAX_SLOTS_PER_REQUEST + ")");
        }
        if (slots.existsByDoctorIdAndStartTimeLessThanAndEndTimeGreaterThan(doctor.getId(), windowEnd, windowStart)) {
            throw new ApiException(HttpStatus.CONFLICT, "Overlaps existing slots");
        }

        List<Slot> created = new ArrayList<>();
        LocalDateTime cursor = windowStart;
        while (!cursor.plusMinutes(minutes).isAfter(windowEnd)) {
            Slot slot = new Slot();
            slot.setDoctor(doctor);
            slot.setStartTime(cursor);
            slot.setEndTime(cursor.plusMinutes(minutes));
            slot.setStatus(SlotStatus.AVAILABLE);
            created.add(slot);
            cursor = cursor.plusMinutes(minutes);
        }
        return slots.saveAll(created).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<SlotResponse> available(Long doctorId, LocalDate date) {
        if (!doctors.existsById(doctorId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Doctor not found");
        }
        LocalDateTime from = date.atStartOfDay();
        LocalDateTime now = LocalDateTime.now();
        if (from.isBefore(now)) {
            from = now;
        }
        LocalDateTime to = date.plusDays(1).atStartOfDay();
        return slots
                .findByDoctorIdAndStatusAndStartTimeGreaterThanEqualAndStartTimeLessThanOrderByStartTimeAsc(
                        doctorId, SlotStatus.AVAILABLE, from, to)
                .stream().map(this::toResponse).toList();
    }

    private SlotResponse toResponse(Slot slot) {
        return new SlotResponse(
                slot.getId(),
                slot.getDoctor().getId(),
                slot.getStartTime(),
                slot.getEndTime(),
                slot.getStatus().name());
    }
}

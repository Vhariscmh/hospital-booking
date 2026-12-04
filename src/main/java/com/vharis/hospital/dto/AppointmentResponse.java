package com.vharis.hospital.dto;

import java.time.LocalDateTime;

public record AppointmentResponse(
        Long id,
        Long slotId,
        Long doctorId,
        String doctorName,
        String specialization,
        LocalDateTime startTime,
        LocalDateTime endTime,
        String reason,
        String status) {
}

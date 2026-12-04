package com.vharis.hospital.dto;

import java.time.LocalDateTime;

public record SlotResponse(
        Long id,
        Long doctorId,
        LocalDateTime startTime,
        LocalDateTime endTime,
        String status) {
}

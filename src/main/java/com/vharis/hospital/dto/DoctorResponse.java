package com.vharis.hospital.dto;

import java.math.BigDecimal;

public record DoctorResponse(
        Long id,
        String name,
        String specialization,
        Integer experienceYears,
        BigDecimal consultationFee) {
}

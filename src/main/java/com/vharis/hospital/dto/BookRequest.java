package com.vharis.hospital.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BookRequest(
        @NotNull Long slotId,
        @Size(max = 255) String reason) {
}

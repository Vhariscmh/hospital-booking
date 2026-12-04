package com.vharis.hospital.controller;

import com.vharis.hospital.dto.CreateSlotsRequest;
import com.vharis.hospital.dto.SlotResponse;
import com.vharis.hospital.service.SlotService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/doctor/slots")
public class DoctorSlotController {

    private final SlotService slotService;

    public DoctorSlotController(SlotService slotService) {
        this.slotService = slotService;
    }

    @PostMapping
    public ResponseEntity<List<SlotResponse>> create(@Valid @RequestBody CreateSlotsRequest request,
                                                     Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(slotService.create(authentication.getName(), request));
    }
}

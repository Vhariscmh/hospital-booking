package com.vharis.hospital.controller;

import com.vharis.hospital.dto.DoctorResponse;
import com.vharis.hospital.dto.SlotResponse;
import com.vharis.hospital.service.DoctorService;
import com.vharis.hospital.service.SlotService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/doctors")
public class DoctorController {

    private final DoctorService doctorService;
    private final SlotService slotService;

    public DoctorController(DoctorService doctorService, SlotService slotService) {
        this.doctorService = doctorService;
        this.slotService = slotService;
    }

    @GetMapping
    public List<DoctorResponse> search(@RequestParam(required = false) String specialization) {
        return doctorService.search(specialization);
    }

    @GetMapping("/{id}/slots")
    public List<SlotResponse> availableSlots(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return slotService.available(id, date);
    }
}

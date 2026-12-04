package com.vharis.hospital.controller;

import com.vharis.hospital.dto.AppointmentResponse;
import com.vharis.hospital.dto.BookRequest;
import com.vharis.hospital.service.AppointmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;

    public AppointmentController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @PostMapping
    public ResponseEntity<AppointmentResponse> book(@Valid @RequestBody BookRequest request,
                                                    Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(appointmentService.book(authentication.getName(), request));
    }

    @GetMapping("/my")
    public List<AppointmentResponse> mine(Authentication authentication) {
        return appointmentService.myAppointments(authentication.getName());
    }

    @PutMapping("/{id}/cancel")
    public AppointmentResponse cancel(@PathVariable Long id, Authentication authentication) {
        return appointmentService.cancel(id, authentication.getName());
    }

    @PutMapping("/{id}/complete")
    public AppointmentResponse complete(@PathVariable Long id, Authentication authentication) {
        return appointmentService.complete(id, authentication.getName());
    }
}

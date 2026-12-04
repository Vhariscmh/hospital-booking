package com.vharis.hospital.controller;

import com.vharis.hospital.dto.AppointmentResponse;
import com.vharis.hospital.service.AppointmentService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/doctor/appointments")
public class DoctorAppointmentController {

    private final AppointmentService appointmentService;

    public DoctorAppointmentController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @GetMapping
    public List<AppointmentResponse> mine(Authentication authentication) {
        return appointmentService.doctorAppointments(authentication.getName());
    }
}

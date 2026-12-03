package com.vharis.hospital.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class AdminController {

    @GetMapping("/api/admin/ping")
    public Map<String, String> ping() {
        return Map.of("message", "admin access ok");
    }
}

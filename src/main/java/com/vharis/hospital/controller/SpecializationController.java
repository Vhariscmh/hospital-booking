package com.vharis.hospital.controller;

import com.vharis.hospital.entity.Specialization;
import com.vharis.hospital.repository.SpecializationRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
@RequestMapping("/api/specializations")
public class SpecializationController {

    private final SpecializationRepository repo;

    public SpecializationController(SpecializationRepository repo) {
        this.repo = repo;
    }

    @GetMapping
    public List<Specialization> all() {
        return repo.findAll();
    }
}

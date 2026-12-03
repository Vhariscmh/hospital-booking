package com.vharis.hospital.repository;

import com.vharis.hospital.entity.Slot;
import com.vharis.hospital.entity.SlotStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;

public interface SlotRepository extends JpaRepository<Slot, Long> {
    List<Slot> findByDoctorIdAndStatusAndStartTimeAfter(Long doctorId, SlotStatus status, LocalDateTime after);
}

package com.vharis.hospital.repository;

import com.vharis.hospital.entity.Slot;
import com.vharis.hospital.entity.SlotStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface SlotRepository extends JpaRepository<Slot, Long> {

    List<Slot> findByDoctorIdAndStatusAndStartTimeAfter(Long doctorId, SlotStatus status, LocalDateTime after);

    // true if the doctor already has a slot that overlaps the window [windowStart, windowEnd)
    boolean existsByDoctorIdAndStartTimeLessThanAndEndTimeGreaterThan(Long doctorId,
                                                                      LocalDateTime windowEnd,
                                                                      LocalDateTime windowStart);

    List<Slot> findByDoctorIdAndStatusAndStartTimeGreaterThanEqualAndStartTimeLessThanOrderByStartTimeAsc(
            Long doctorId, SlotStatus status, LocalDateTime from, LocalDateTime to);
}

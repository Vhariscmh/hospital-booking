package com.vharis.hospital.repository;

import com.vharis.hospital.entity.Slot;
import com.vharis.hospital.entity.SlotStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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

    // Atomic compare-and-set: changes the status only if it still has the expected value.
    // Returns 1 when this call won, 0 when someone else got there first.
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Slot s set s.status = :newStatus where s.id = :id and s.status = :expected")
    int updateStatus(@Param("id") Long id,
                     @Param("expected") SlotStatus expected,
                     @Param("newStatus") SlotStatus newStatus);
}

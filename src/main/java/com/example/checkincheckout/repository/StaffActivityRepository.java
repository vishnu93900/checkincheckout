package com.example.checkincheckout.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.example.checkincheckout.model.StaffActivity;

@Repository
public interface StaffActivityRepository extends JpaRepository<StaffActivity, Long> {
    List<StaffActivity> findByStaffNameOrderByCheckInTimeDesc(String staffName);
    StaffActivity findFirstByStaffNameAndCheckOutTimeIsNullOrderByCheckInTimeDesc(String staffName);
    StaffActivity findFirstByStaffNameOrderByCheckInTimeDesc(String staffName);
    List<StaffActivity> findByStaffNameAndCheckInTimeBetweenOrderByCheckInTimeDesc(String staffName, LocalDateTime start, LocalDateTime end);
    List<StaffActivity> findAllByCheckInTimeBetweenOrderByCheckInTimeDesc(LocalDateTime start, LocalDateTime end);
}

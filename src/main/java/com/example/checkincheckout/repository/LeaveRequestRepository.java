package com.example.checkincheckout.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.example.checkincheckout.model.LeaveRequest;

@Repository
public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {
    List<LeaveRequest> findByStaffNameOrderBySubmittedAtDesc(String staffName);
    List<LeaveRequest> findByStatusOrderBySubmittedAtDesc(String status);
}

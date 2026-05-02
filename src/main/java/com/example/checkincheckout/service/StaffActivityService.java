package com.example.checkincheckout.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import com.example.checkincheckout.model.LeaveRequest;
import com.example.checkincheckout.model.StaffActivity;
import com.example.checkincheckout.repository.LeaveRequestRepository;
import com.example.checkincheckout.repository.StaffActivityRepository;

@Service
public class StaffActivityService {
    private final StaffActivityRepository repository;
    private final LeaveRequestRepository leaveRequestRepository;

    public StaffActivityService(StaffActivityRepository repository, LeaveRequestRepository leaveRequestRepository) {
        this.repository = repository;
        this.leaveRequestRepository = leaveRequestRepository;
    }

    public StaffActivity registerActivity(String staffName, String action, Double latitude, Double longitude, String note) {
        if ("Check In".equals(action)) {
            StaffActivity activity = new StaffActivity(staffName, LocalDateTime.now(), latitude, longitude, note);
            return repository.save(activity);
        }
        StaffActivity activeSession = repository.findFirstByStaffNameAndCheckOutTimeIsNullOrderByCheckInTimeDesc(staffName);
        if (activeSession == null) {
            return null;
        }
        activeSession.setCheckOutTime(LocalDateTime.now());
        activeSession.setStatus("COMPLETED");
        return repository.save(activeSession);
    }

    public boolean isCurrentlyCheckedIn(String staffName) {
        var latest = repository.findFirstByStaffNameAndCheckOutTimeIsNullOrderByCheckInTimeDesc(staffName);
        return latest != null;
    }

    public StaffActivity latestActivity(String staffName) {
        return repository.findFirstByStaffNameOrderByCheckInTimeDesc(staffName);
    }

    public List<StaffActivity> allActivities() {
        return repository.findAll(Sort.by(Sort.Direction.DESC, "checkInTime"));
    }

    public List<StaffActivity> activitiesForPeriod(String staffName, Integer year, Integer month, boolean superuser) {
        LocalDateTime start = null;
        LocalDateTime end = null;
        if (year != null && year > 0) {
            if (month != null && month >= 1 && month <= 12) {
                start = LocalDateTime.of(year, month, 1, 0, 0);
                end = start.plusMonths(1);
            } else {
                start = LocalDateTime.of(year, 1, 1, 0, 0);
                end = start.plusYears(1);
            }
        }

        if (superuser) {
            if (staffName != null && !staffName.isBlank()) {
                return start == null
                        ? repository.findByStaffNameOrderByCheckInTimeDesc(staffName)
                        : repository.findByStaffNameAndCheckInTimeBetweenOrderByCheckInTimeDesc(staffName, start, end);
            }
            return start == null ? allActivities() : repository.findAllByCheckInTimeBetweenOrderByCheckInTimeDesc(start, end);
        }

        if (staffName == null || staffName.isBlank()) {
            return List.of();
        }

        return start == null
                ? repository.findByStaffNameOrderByCheckInTimeDesc(staffName)
                : repository.findByStaffNameAndCheckInTimeBetweenOrderByCheckInTimeDesc(staffName, start, end);
    }

    public LeaveRequest requestLeave(String staffName, LocalDate requestDate, String note) {
        LeaveRequest request = new LeaveRequest(staffName, requestDate, LocalDateTime.now(), note, "PENDING");
        return leaveRequestRepository.save(request);
    }

    public List<LeaveRequest> leaveRequestsForStaff(String staffName) {
        return leaveRequestRepository.findByStaffNameOrderBySubmittedAtDesc(staffName);
    }

    public List<LeaveRequest> leaveRequestsByStatus(String status) {
        return leaveRequestRepository.findByStatusOrderBySubmittedAtDesc(status);
    }

    public List<LeaveRequest> allLeaveRequests() {
        return leaveRequestRepository.findAll(Sort.by(Sort.Direction.DESC, "submittedAt"));
    }

    public LeaveRequest approveLeave(Long requestId) {
        return updateLeaveStatus(requestId, "APPROVED");
    }

    public LeaveRequest rejectLeave(Long requestId) {
        return updateLeaveStatus(requestId, "REJECTED");
    }

    private LeaveRequest updateLeaveStatus(Long requestId, String status) {
        return leaveRequestRepository.findById(requestId)
                .map(request -> {
                    request.setStatus(status);
                    return leaveRequestRepository.save(request);
                })
                .orElse(null);
    }
}

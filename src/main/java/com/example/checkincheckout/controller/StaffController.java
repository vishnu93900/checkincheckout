package com.example.checkincheckout.controller;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.example.checkincheckout.model.LeaveRequest;
import com.example.checkincheckout.model.StaffActivity;
import com.example.checkincheckout.service.StaffActivityService;

import jakarta.servlet.http.HttpSession;

@Controller
@RequestMapping("/")
public class StaffController {
    private final StaffActivityService activityService;

    @Value("${app.admin.password:admin123}")
    private String adminPassword;

    private static final String STAFF_SESSION_NAME = "STAFF_NAME";
    private static final Map<String, String> STAFF_CREDENTIALS = Collections.synchronizedMap(new LinkedHashMap<>());
    private static final Set<String> STAFF_ADMIN_USERS = Collections.synchronizedSet(new HashSet<>());

    static {
        STAFF_CREDENTIALS.put("vishnu", "vishnu123");
        STAFF_CREDENTIALS.put("isu", "isu123");
        STAFF_CREDENTIALS.put("rita", "rita123");
    }

    public StaffController(StaffActivityService activityService) {
        this.activityService = activityService;
    }

    @GetMapping
    public String home(Model model) {
        return "index";
    }

    @PostMapping("api/check")
    @ResponseBody
    public Map<String, Object> checkInOut(@RequestBody Map<String, Object> payload, HttpSession session) {
        String staffName = (String) session.getAttribute(STAFF_SESSION_NAME);
        Map<String, Object> response = new HashMap<>();
        if (staffName == null || staffName.isBlank()) {
            response.put("status", "error");
            response.put("message", "Staff login required before checking in or out.");
            return response;
        }

        String action = payload.getOrDefault("action", "Check In").toString();
        Double latitude = payload.containsKey("latitude") ? Double.valueOf(payload.get("latitude").toString()) : null;
        Double longitude = payload.containsKey("longitude") ? Double.valueOf(payload.get("longitude").toString()) : null;
        String note = payload.getOrDefault("note", "").toString();

        boolean isCheckedIn = activityService.isCurrentlyCheckedIn(staffName);
        if ("Check In".equals(action) && isCheckedIn) {
            response.put("status", "error");
            response.put("message", "You are already checked in. Please check out before checking in again.");
            return response;
        }
        if ("Check Out".equals(action) && !isCheckedIn) {
            response.put("status", "error");
            response.put("message", "No active check-in found. Please check in before checking out.");
            return response;
        }

        StaffActivity activity = activityService.registerActivity(staffName, action, latitude, longitude, note);
        if (activity == null) {
            response.put("status", "error");
            response.put("message", "Could not complete the requested check action.");
            return response;
        }

        response.put("status", "success");
        response.put("message", action + " recorded for " + staffName);
        response.put("activity", activity);
        return response;
    }

    @PostMapping("api/staff/login")
    @ResponseBody
    public Map<String, Object> staffLogin(@RequestBody Map<String, Object> payload, HttpSession session) {
        String staffName = payload.getOrDefault("staffName", "").toString().trim();
        String password = payload.getOrDefault("password", "").toString();
        Map<String, Object> response = new HashMap<>();
        if (staffName.isBlank()) {
            response.put("status", "error");
            response.put("message", "Staff username is required.");
            return response;
        }
        if (password.isBlank()) {
            response.put("status", "error");
            response.put("message", "Password is required.");
            return response;
        }
        String expectedPassword = STAFF_CREDENTIALS.get(staffName);
        if (expectedPassword == null || !expectedPassword.equals(password)) {
            response.put("status", "error");
            response.put("message", "Invalid username or password.");
            return response;
        }
        session.setAttribute(STAFF_SESSION_NAME, staffName);
        response.put("status", "success");
        response.put("staffName", staffName);
        response.put("isAdmin", STAFF_ADMIN_USERS.contains(staffName));
        return response;
    }

    @PostMapping("api/staff/logout")
    @ResponseBody
    public Map<String, Object> staffLogout(HttpSession session) {
        session.removeAttribute(STAFF_SESSION_NAME);
        Map<String, Object> response = new HashMap<>();
        response.put("status", "success");
        response.put("message", "Staff logged out.");
        return response;
    }

    @GetMapping("api/staff/status")
    @ResponseBody
    public Map<String, Object> staffStatus(HttpSession session) {
        String staffName = (String) session.getAttribute(STAFF_SESSION_NAME);
        Map<String, Object> response = new HashMap<>();
        if (staffName == null || staffName.isBlank()) {
            response.put("staffName", null);
            response.put("checkedIn", false);
            response.put("checkinTimestamp", null);
            response.put("isAdmin", false);
            return response;
        }

        boolean checkedIn = activityService.isCurrentlyCheckedIn(staffName);
        StaffActivity latest = activityService.latestActivity(staffName);
        response.put("staffName", staffName);
        response.put("checkedIn", checkedIn);
        response.put("checkinTimestamp", latest != null ? latest.getCheckInTime().toString() : null);
        response.put("isAdmin", STAFF_ADMIN_USERS.contains(staffName));
        return response;
    }

    @GetMapping("api/staff/users")
    @ResponseBody
    public Map<String, Object> staffUsers() {
        Map<String, Object> response = new HashMap<>();
        response.put("users", STAFF_CREDENTIALS.keySet());
        response.put("admins", STAFF_ADMIN_USERS);
        return response;
    }

    @PostMapping("api/staff/grant-admin")
    @ResponseBody
    public Map<String, Object> grantAdmin(@RequestBody Map<String, Object> payload, HttpSession session) {
        String loggedOne = (String) session.getAttribute(STAFF_SESSION_NAME);
        boolean superUser = Boolean.TRUE.equals(session.getAttribute("SUPERUSER_AUTHENTICATED"));
        boolean staffAdmin = loggedOne != null && STAFF_ADMIN_USERS.contains(loggedOne);
        Map<String, Object> response = new HashMap<>();
        if (!superUser && !staffAdmin) {
            response.put("status", "error");
            response.put("message", "Only superuser or an existing admin staff can grant admin rights.");
            return response;
        }

        String grantName = payload.getOrDefault("staffName", "").toString().trim();
        if (grantName.isBlank() || !STAFF_CREDENTIALS.containsKey(grantName)) {
            response.put("status", "error");
            response.put("message", "Select a valid staff user to promote.");
            return response;
        }

        STAFF_ADMIN_USERS.add(grantName);
        response.put("status", "success");
        response.put("message", "Admin rights granted to " + grantName + ".");
        response.put("admins", STAFF_ADMIN_USERS);
        response.put("whatsappLink", "https://api.whatsapp.com/send?phone=919390060538&text=" + URLEncoder.encode(
                "Admin rights granted to " + grantName + " by " + loggedOne + ".",
                StandardCharsets.UTF_8));
        return response;
    }

    @PostMapping("api/staff/remove-admin")
    @ResponseBody
    public Map<String, Object> removeAdmin(@RequestBody Map<String, Object> payload, HttpSession session) {
        String loggedOne = (String) session.getAttribute(STAFF_SESSION_NAME);
        boolean superUser = Boolean.TRUE.equals(session.getAttribute("SUPERUSER_AUTHENTICATED"));
        boolean staffAdmin = loggedOne != null && STAFF_ADMIN_USERS.contains(loggedOne);
        Map<String, Object> response = new HashMap<>();
        if (!superUser && !staffAdmin) {
            response.put("status", "error");
            response.put("message", "Only superuser or an existing admin staff can remove admin rights.");
            return response;
        }

        String target = payload.getOrDefault("staffName", "").toString().trim();
        if (target.isBlank() || !STAFF_ADMIN_USERS.contains(target)) {
            response.put("status", "error");
            response.put("message", "Select a valid admin user to remove.");
            return response;
        }

        STAFF_ADMIN_USERS.remove(target);
        response.put("status", "success");
        response.put("message", "Admin rights removed from " + target + ".");
        response.put("admins", STAFF_ADMIN_USERS);
        return response;
    }

    @PostMapping("api/staff/add")
    @ResponseBody
    public Map<String, Object> addStaff(@RequestBody Map<String, Object> payload, HttpSession session) {
        String loggedOne = (String) session.getAttribute(STAFF_SESSION_NAME);
        boolean superUser = Boolean.TRUE.equals(session.getAttribute("SUPERUSER_AUTHENTICATED"));
        boolean staffAdmin = loggedOne != null && STAFF_ADMIN_USERS.contains(loggedOne);
        Map<String, Object> response = new HashMap<>();
        if (!superUser && !staffAdmin) {
            response.put("status", "error");
            response.put("message", "Only admin users can add new staff.");
            return response;
        }

        String newName = payload.getOrDefault("staffName", "").toString().trim();
        String password = payload.getOrDefault("password", "").toString().trim();
        if (newName.isBlank() || password.isBlank()) {
            response.put("status", "error");
            response.put("message", "A staff username and password are required.");
            return response;
        }
        if (STAFF_CREDENTIALS.containsKey(newName)) {
            response.put("status", "error");
            response.put("message", "That staff username already exists.");
            return response;
        }
        STAFF_CREDENTIALS.put(newName, password);
        response.put("status", "success");
        response.put("message", "New staff user " + newName + " created.");
        response.put("users", STAFF_CREDENTIALS.keySet());
        return response;
    }

    @PostMapping("api/admin/login")
    @ResponseBody
    public Map<String, Object> adminLogin(@RequestBody Map<String, Object> payload, HttpSession session) {
        String password = payload.getOrDefault("password", "").toString();
        Map<String, Object> response = new HashMap<>();
        if (adminPassword.equals(password)) {
            session.setAttribute("SUPERUSER_AUTHENTICATED", Boolean.TRUE);
            session.setMaxInactiveInterval(5 * 60);
            response.put("status", "success");
            response.put("message", "Superuser access granted for 5 minutes.");
        } else {
            response.put("status", "error");
            response.put("message", "Invalid admin password.");
        }
        return response;
    }

    @PostMapping("api/admin/logout")
    @ResponseBody
    public Map<String, Object> adminLogout(HttpSession session) {
        session.removeAttribute("SUPERUSER_AUTHENTICATED");
        Map<String, Object> response = new HashMap<>();
        response.put("status", "success");
        response.put("message", "Logged out of superuser mode.");
        return response;
    }

    @GetMapping("api/admin/status")
    @ResponseBody
    public Map<String, Object> adminStatus(HttpSession session) {
        boolean auth = Boolean.TRUE.equals(session.getAttribute("SUPERUSER_AUTHENTICATED"));
        Map<String, Object> response = new HashMap<>();
        response.put("authenticated", auth);
        return response;
    }

    @GetMapping("api/activities")
    @ResponseBody
    public List<StaffActivity> activities(
            @RequestParam(required = false, defaultValue = "false") boolean superuser,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) String staffName,
            HttpSession session) {
        boolean allowedSuperuser = superuser && Boolean.TRUE.equals(session.getAttribute("SUPERUSER_AUTHENTICATED"));
        String currentStaff = (String) session.getAttribute(STAFF_SESSION_NAME);
        boolean allowedAdminStaff = currentStaff != null && STAFF_ADMIN_USERS.contains(currentStaff);
        if (allowedSuperuser || allowedAdminStaff) {
            return activityService.activitiesForPeriod(staffName, year, month, true);
        }
        return activityService.activitiesForPeriod(currentStaff, year, month, false);
    }

    @GetMapping("api/admin/download-csv")
    @ResponseBody
    public ResponseEntity<byte[]> downloadActivitiesCsv(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) String staffName,
            HttpSession session) {
        String currentStaff = (String) session.getAttribute(STAFF_SESSION_NAME);
        boolean superUser = Boolean.TRUE.equals(session.getAttribute("SUPERUSER_AUTHENTICATED"));
        boolean staffAdmin = currentStaff != null && STAFF_ADMIN_USERS.contains(currentStaff);
        if (!superUser && !staffAdmin) {
            return ResponseEntity.status(403).body("Access denied".getBytes(StandardCharsets.UTF_8));
        }

        var activities = activityService.activitiesForPeriod(staffName, year, month, true);
        var csv = new StringBuilder();
        csv.append("Staff,Check In,Check Out,Duration,Latitude,Longitude,Note,Status\n");
        activities.forEach(activity -> {
            String checkIn = activity.getCheckInTime() != null ? activity.getCheckInTime().toString() : "";
            String checkOut = activity.getCheckOutTime() != null ? activity.getCheckOutTime().toString() : "";
            String duration = activity.getDurationSeconds() != null ? String.valueOf(activity.getDurationSeconds()) : "";
            csv.append(escapeCsv(activity.getStaffName())).append(',')
                    .append(escapeCsv(checkIn)).append(',')
                    .append(escapeCsv(checkOut)).append(',')
                    .append(escapeCsv(duration)).append(',')
                    .append(activity.getLatitude() != null ? activity.getLatitude() : "").append(',')
                    .append(activity.getLongitude() != null ? activity.getLongitude() : "").append(',')
                    .append(escapeCsv(activity.getNote())).append(',')
                    .append(escapeCsv(activity.getStatus())).append('\n');
        });

        String fileName = "staff-activities" + (staffName != null && !staffName.isBlank() ? "-" + staffName : "") + ".csv";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
                .contentType(MediaType.TEXT_PLAIN)
                .body(csv.toString().getBytes(StandardCharsets.UTF_8));
    }

    private String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        String escaped = value.replace("\"", "\"\"");
        if (escaped.contains(",") || escaped.contains("\n") || escaped.contains("\r") || escaped.contains("\"")) {
            return "\"" + escaped + "\"";
        }
        return escaped;
    }

    @PostMapping("api/leave/request")
    @ResponseBody
    public Map<String, Object> requestLeave(@RequestBody Map<String, Object> payload, HttpSession session) {
        String staffName = (String) session.getAttribute(STAFF_SESSION_NAME);
        Map<String, Object> response = new HashMap<>();
        if (staffName == null || staffName.isBlank()) {
            response.put("status", "error");
            response.put("message", "Login required to submit a leave request.");
            return response;
        }

        String dateValue = payload.getOrDefault("date", "").toString();
        String note = payload.getOrDefault("note", "").toString();
        if (dateValue.isBlank()) {
            response.put("status", "error");
            response.put("message", "Please select a date for leave.");
            return response;
        }

        LocalDate requestDate;
        try {
            requestDate = LocalDate.parse(dateValue);
        } catch (Exception e) {
            response.put("status", "error");
            response.put("message", "Invalid leave date provided.");
            return response;
        }

        var request = activityService.requestLeave(staffName, requestDate, note);
        response.put("status", "success");
        response.put("message", "Leave request submitted.");
        response.put("request", request);
        response.put("whatsappLink", "https://api.whatsapp.com/send?phone=919390060538&text=" + URLEncoder.encode(
                "Leave request from " + staffName + " for " + requestDate + ". Note: " + note,
                StandardCharsets.UTF_8));
        return response;
    }

    @GetMapping("api/leave/requests")
    @ResponseBody
    public List<LeaveRequest> getLeaveRequests(HttpSession session) {
        boolean superUser = Boolean.TRUE.equals(session.getAttribute("SUPERUSER_AUTHENTICATED"));
        String staffName = (String) session.getAttribute(STAFF_SESSION_NAME);
        boolean staffAdmin = staffName != null && STAFF_ADMIN_USERS.contains(staffName);
        if (superUser || staffAdmin) {
            return activityService.allLeaveRequests();
        }
        if (staffName == null || staffName.isBlank()) {
            return List.of();
        }
        return activityService.leaveRequestsForStaff(staffName);
    }

    @PostMapping("api/leave/approve")
    @ResponseBody
    public Map<String, Object> approveLeave(@RequestBody Map<String, Object> payload, HttpSession session) {
        return changeLeaveStatus(payload, session, true);
    }

    @PostMapping("api/leave/reject")
    @ResponseBody
    public Map<String, Object> rejectLeave(@RequestBody Map<String, Object> payload, HttpSession session) {
        return changeLeaveStatus(payload, session, false);
    }

    private Map<String, Object> changeLeaveStatus(Map<String, Object> payload, HttpSession session, boolean approve) {
        String loggedOne = (String) session.getAttribute(STAFF_SESSION_NAME);
        boolean superUser = Boolean.TRUE.equals(session.getAttribute("SUPERUSER_AUTHENTICATED"));
        boolean staffAdmin = loggedOne != null && STAFF_ADMIN_USERS.contains(loggedOne);
        Map<String, Object> response = new HashMap<>();
        if (!superUser && !staffAdmin) {
            response.put("status", "error");
            response.put("message", "Only admin users can approve or reject leave requests.");
            return response;
        }

        Object idValue = payload.getOrDefault("requestId", payload.get("id"));
        if (idValue == null) {
            response.put("status", "error");
            response.put("message", "Request ID is required.");
            return response;
        }

        Long requestId;
        try {
            requestId = Long.valueOf(idValue.toString());
        } catch (NumberFormatException e) {
            response.put("status", "error");
            response.put("message", "Invalid request ID.");
            return response;
        }

        var updated = approve ? activityService.approveLeave(requestId) : activityService.rejectLeave(requestId);
        if (updated == null) {
            response.put("status", "error");
            response.put("message", "Leave request not found.");
            return response;
        }

        response.put("status", "success");
        response.put("message", approve ? "Leave request approved." : "Leave request rejected.");
        response.put("request", updated);
        return response;
    }
}

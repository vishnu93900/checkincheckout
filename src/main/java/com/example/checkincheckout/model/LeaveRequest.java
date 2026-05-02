package com.example.checkincheckout.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class LeaveRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;
    private String staffName;
    private LocalDate requestDate;
    private LocalDateTime submittedAt;
    private String note;
    private String status;
    private boolean whatsappAlertSent;

    public LeaveRequest() {
    }

    public LeaveRequest(String staffName, LocalDate requestDate, LocalDateTime submittedAt, String note, String status) {
        this.staffName = staffName;
        this.requestDate = requestDate;
        this.submittedAt = submittedAt;
        this.note = note;
        this.status = status;
        this.whatsappAlertSent = false;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getStaffName() {
        return staffName;
    }

    public void setStaffName(String staffName) {
        this.staffName = staffName;
    }

    public LocalDate getRequestDate() {
        return requestDate;
    }

    public void setRequestDate(LocalDate requestDate) {
        this.requestDate = requestDate;
    }

    public LocalDateTime getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(LocalDateTime submittedAt) {
        this.submittedAt = submittedAt;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public boolean isWhatsappAlertSent() {
        return whatsappAlertSent;
    }

    public void setWhatsappAlertSent(boolean whatsappAlertSent) {
        this.whatsappAlertSent = whatsappAlertSent;
    }
}

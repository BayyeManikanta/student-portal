package com.vicky.studentportal.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;


@Entity
@Table(name = "admission_applications")
public class AdmissionApplication {

    public enum Status {
        SUBMITTED, NEEDS_CORRECTION, APPROVED, REJECTED, CANCELLED
    }
    @Column(name = "applicant_state", length = 100)
    private String state;

    @Column(name = "applicant_district", length = 100)
    private String district;

    public void setCorrespondenceLocation(String state, String district) {
        this.state = state;
        this.district = district;
    }
    @Column(name = "account_id")
    private Long accountId;

    public void assignToAccount(Long accountId) {
        this.accountId = accountId;
    }
    @Column(name = "address_line_1", length = 255)
    private String addressLine1;

    @Column(name = "address_line_2", length = 255)
    private String addressLine2;

    @Column(name = "city", length = 100)
    private String city;

    @Column(name = "pin_code", length = 6)
    private String pinCode;

    public void setAddressDetails(
            String addressLine1, String addressLine2, String city, String pinCode) {
        this.addressLine1 = addressLine1;
        this.addressLine2 = addressLine2;
        this.city = city;
        this.pinCode = pinCode;
    }

    public String getDepartment() {
        return department;
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String fullName;

    @Column(nullable = false)
    private String email;

    @Column(nullable = false)
    private String department;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.SUBMITTED;

    protected AdmissionApplication() {
        // JPA uses this constructor.
    }

    public AdmissionApplication(String fullName, String email, String department) {
        this.fullName = fullName;
        this.email = email;
        this.department = department;
    }

    public Long getId() {
        return id;
    }

    public Status getStatus() {
        return status;
    }
    public String getFullName() {
        return fullName;
    }
    @Column(name = "qualifying_exam", length = 20)
    private String qualifyingExam;

    @Column(name = "previous_institution")
    private String previousInstitution;

    @Column(name = "education_board")
    private String educationBoard;

    @Column(name = "intermediate_group")
    private String intermediateGroup;

    @Column(name = "hall_ticket_number")
    private String hallTicketNumber;

    @Column(name = "passing_year")
    private Integer passingYear;

    @Column(name = "grading_type", length = 10)
    private String gradingType;

    @Column(name = "qualifying_percentage", precision = 5, scale = 2)
    private BigDecimal qualifyingPercentage;

    @Column(name = "qualifying_cgpa", precision = 8, scale = 2)
    private BigDecimal qualifyingCgpa;

    @Column(name = "qualifying_cgpa_scale", precision = 8, scale = 2)
    private BigDecimal qualifyingCgpaScale;

    public void setQualifyingDetails(
            String exam, String institution, String board, String group,
            String hallTicket, Integer year, String resultFormat,
            BigDecimal percentage, BigDecimal cgpa, BigDecimal cgpaScale) {
        this.qualifyingExam = exam;
        this.previousInstitution = institution;
        this.educationBoard = board;
        this.intermediateGroup = group;
        this.hallTicketNumber = hallTicket;
        this.passingYear = year;
        this.gradingType = resultFormat;
        this.qualifyingPercentage = percentage;
        this.qualifyingCgpa = cgpa;
        this.qualifyingCgpaScale = cgpaScale;
        
    }
    
    @Column(name = "entry_type", length = 20)
    private String entryType;

    @Column(name = "second_choice_department", length = 20)
    private String secondChoiceDepartment;

    @Column(name = "entrance_exam", length = 20)
    private String entranceExam;

    @Column(name = "other_entrance_exam", length = 255)
    private String otherEntranceExam;

    @Column(name = "entrance_hall_ticket_number", length = 255)
    private String entranceHallTicketNumber;

    @Column(name = "entrance_rank")
    private Integer entranceRank;

    @Column(name = "hostel_required", length = 10)
    private String hostelRequired;

    @Column(name = "transport_required", length = 10)
    private String transportRequired;

    public void setAdmissionPreferences(
            String entryType, String secondChoiceDepartment,
            String entranceExam, String otherEntranceExam,
            String entranceHallTicketNumber, Integer entranceRank,
            String hostelRequired, String transportRequired) {
        this.entryType = entryType;
        this.secondChoiceDepartment = secondChoiceDepartment;
        this.entranceExam = entranceExam;
        this.otherEntranceExam = otherEntranceExam;
        this.entranceHallTicketNumber = entranceHallTicketNumber;
        this.entranceRank = entranceRank;
        this.hostelRequired = hostelRequired;
        this.transportRequired = transportRequired;
    }
    @Column(name = "tenth_school_name")
    private String tenthSchoolName;

    @Column(name = "tenth_board")
    private String tenthBoard;

    @Column(name = "tenth_roll_number")
    private String tenthRollNumber;

    @Column(name = "tenth_passing_year")
    private Integer tenthPassingYear;

    @Column(name = "tenth_grading_type", length = 10)
    private String tenthGradingType;

    @Column(name = "tenth_percentage", precision = 5, scale = 2)
    private java.math.BigDecimal tenthPercentage;

    @Column(name = "tenth_cgpa", precision = 8, scale = 2)
    private java.math.BigDecimal tenthCgpa;

    @Column(name = "tenth_cgpa_scale", precision = 8, scale = 2)
    private java.math.BigDecimal tenthCgpaScale;
    @Column(name = "father_name", length = 255)
    private String fatherName;

    @Column(name = "father_mobile_number", length = 10)
    private String fatherMobileNumber;

    @Column(name = "mother_name", length = 255)
    private String motherName;

    @Column(name = "mother_mobile_number", length = 10)
    private String motherMobileNumber;

    @Column(name = "guardian_name", length = 255)
    private String guardianName;

    @Column(name = "guardian_mobile_number", length = 10)
    private String guardianMobileNumber;
    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Column(name = "gender", length = 30)
    private String gender;

    @Column(name = "mobile_number", length = 20)
    private String mobileNumber;

    @Column(name = "alternate_mobile_number", length = 20)
    private String alternateMobileNumber;
    @Column(name = "declaration_accepted")
    private Boolean declarationAccepted;
    public void setDeclarationAccepted(boolean declarationAccepted) {
        this.declarationAccepted = declarationAccepted;
    }

    public void setApplicantDetails(
            LocalDate dateOfBirth,
            String gender,
            String mobileNumber,
            String alternateMobileNumber) {
        this.dateOfBirth = dateOfBirth;
        this.gender = gender;
        this.mobileNumber = mobileNumber;
        this.alternateMobileNumber = alternateMobileNumber;
    }

    public void setParentDetails(
            String fatherName, String fatherMobileNumber,
            String motherName, String motherMobileNumber,
            String guardianName, String guardianMobileNumber) {
        this.fatherName = fatherName;
        this.fatherMobileNumber = fatherMobileNumber;
        this.motherName = motherName;
        this.motherMobileNumber = motherMobileNumber;
        this.guardianName = guardianName;
        this.guardianMobileNumber = guardianMobileNumber;
    }

    public void setTenthDetails(
            String schoolName, String board, String rollNumber, Integer passingYear,
            String gradingType, java.math.BigDecimal percentage,
            java.math.BigDecimal cgpa, java.math.BigDecimal cgpaScale) {
        this.tenthSchoolName = schoolName;
        this.tenthBoard = board;
        this.tenthRollNumber = rollNumber;
        this.tenthPassingYear = passingYear;
        this.tenthGradingType = gradingType;
        this.tenthPercentage = percentage;
        this.tenthCgpa = cgpa;
        this.tenthCgpaScale = cgpaScale;
    }

    public String getState() { return state; }
    public String getDistrict() { return district; }
    public Long getAccountId() { return accountId; }
    public String getAddressLine1() { return addressLine1; }
    public String getAddressLine2() { return addressLine2; }
    public String getCity() { return city; }
    public String getPinCode() { return pinCode; }
    public String getEmail() { return email; }
    public String getQualifyingExam() { return qualifyingExam; }
    public String getPreviousInstitution() { return previousInstitution; }
    public String getEducationBoard() { return educationBoard; }
    public String getIntermediateGroup() { return intermediateGroup; }
    public String getHallTicketNumber() { return hallTicketNumber; }
    public Integer getPassingYear() { return passingYear; }
    public String getGradingType() { return gradingType; }
    public BigDecimal getQualifyingPercentage() { return qualifyingPercentage; }
    public BigDecimal getQualifyingCgpa() { return qualifyingCgpa; }
    public BigDecimal getQualifyingCgpaScale() { return qualifyingCgpaScale; }
    public String getEntryType() { return entryType; }
    public String getSecondChoiceDepartment() { return secondChoiceDepartment; }
    public String getEntranceExam() { return entranceExam; }
    public String getOtherEntranceExam() { return otherEntranceExam; }
    public String getEntranceHallTicketNumber() { return entranceHallTicketNumber; }
    public Integer getEntranceRank() { return entranceRank; }
    public String getHostelRequired() { return hostelRequired; }
    public String getTransportRequired() { return transportRequired; }
    public String getTenthSchoolName() { return tenthSchoolName; }
    public String getTenthBoard() { return tenthBoard; }
    public String getTenthRollNumber() { return tenthRollNumber; }
    public Integer getTenthPassingYear() { return tenthPassingYear; }
    public String getTenthGradingType() { return tenthGradingType; }
    public java.math.BigDecimal getTenthPercentage() { return tenthPercentage; }
    public java.math.BigDecimal getTenthCgpa() { return tenthCgpa; }
    public java.math.BigDecimal getTenthCgpaScale() { return tenthCgpaScale; }
    public String getFatherName() { return fatherName; }
    public String getFatherMobileNumber() { return fatherMobileNumber; }
    public String getMotherName() { return motherName; }
    public String getMotherMobileNumber() { return motherMobileNumber; }
    public String getGuardianName() { return guardianName; }
    public String getGuardianMobileNumber() { return guardianMobileNumber; }
    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public String getGender() { return gender; }
    public String getMobileNumber() { return mobileNumber; }
    public String getAlternateMobileNumber() { return alternateMobileNumber; }
    public Boolean getDeclarationAccepted() { return declarationAccepted; }
    public void copyDetailsFrom(AdmissionApplication source) {
        this.state = source.state;
        this.district = source.district;
        this.addressLine1 = source.addressLine1;
        this.addressLine2 = source.addressLine2;
        this.city = source.city;
        this.pinCode = source.pinCode;
        this.fullName = source.fullName;
        this.department = source.department;
        this.qualifyingExam = source.qualifyingExam;
        this.previousInstitution = source.previousInstitution;
        this.educationBoard = source.educationBoard;
        this.intermediateGroup = source.intermediateGroup;
        this.hallTicketNumber = source.hallTicketNumber;
        this.passingYear = source.passingYear;
        this.gradingType = source.gradingType;
        this.qualifyingPercentage = source.qualifyingPercentage;
        this.qualifyingCgpa = source.qualifyingCgpa;
        this.qualifyingCgpaScale = source.qualifyingCgpaScale;
        this.entryType = source.entryType;
        this.secondChoiceDepartment = source.secondChoiceDepartment;
        this.entranceExam = source.entranceExam;
        this.otherEntranceExam = source.otherEntranceExam;
        this.entranceHallTicketNumber = source.entranceHallTicketNumber;
        this.entranceRank = source.entranceRank;
        this.hostelRequired = source.hostelRequired;
        this.transportRequired = source.transportRequired;
        this.tenthSchoolName = source.tenthSchoolName;
        this.tenthBoard = source.tenthBoard;
        this.tenthRollNumber = source.tenthRollNumber;
        this.tenthPassingYear = source.tenthPassingYear;
        this.tenthGradingType = source.tenthGradingType;
        this.tenthPercentage = source.tenthPercentage;
        this.tenthCgpa = source.tenthCgpa;
        this.tenthCgpaScale = source.tenthCgpaScale;
        this.fatherName = source.fatherName;
        this.fatherMobileNumber = source.fatherMobileNumber;
        this.motherName = source.motherName;
        this.motherMobileNumber = source.motherMobileNumber;
        this.guardianName = source.guardianName;
        this.guardianMobileNumber = source.guardianMobileNumber;
        this.dateOfBirth = source.dateOfBirth;
        this.gender = source.gender;
        this.mobileNumber = source.mobileNumber;
        this.alternateMobileNumber = source.alternateMobileNumber;
        this.declarationAccepted = source.declarationAccepted;
    }
    @Lob
    @Column(name = "automated_review_json", columnDefinition = "TEXT")
    private String automatedReviewJson;
    @Column(name = "automated_reviewed_at")
    private java.time.LocalDateTime automatedReviewedAt;
    public String getAutomatedReviewJson() { return automatedReviewJson; }
    public java.time.LocalDateTime getAutomatedReviewedAt() { return automatedReviewedAt; }
    public boolean isEditable() { return status == Status.SUBMITTED || status == Status.NEEDS_CORRECTION; }
    public void recordAutomatedReview(String status, String report) {
        if (!isEditable()) throw new IllegalStateException("Application is already decided");
        this.status = Status.valueOf(status);
        automatedReviewJson = report;
        automatedReviewedAt = java.time.LocalDateTime.now(java.time.ZoneOffset.UTC);
    }
}

package com.vicky.studentportal.controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Year;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.transaction.annotation.Transactional;
import com.vicky.studentportal.service.AutomatedAdmissionReview;
import org.springframework.web.server.ResponseStatusException;

import com.vicky.studentportal.model.AdmissionApplication;
import com.vicky.studentportal.model.StudentAccount;
import com.vicky.studentportal.repo.AdmissionApplicationRepo;
import com.vicky.studentportal.repo.StudentAccountRepo;

@RestController
@RequestMapping("/admissions")
@CrossOrigin(origins = "http://localhost:3000", allowCredentials = "true")
public class AdmissionController {

    private static final Set<String> DEPARTMENTS = Set.of(
        "CSE", "ECE", "EEE", "MECH", "CIVIL", "IT", "AIML", "DS"
    );

    private static final Set<String> QUALIFYING_EXAMS = Set.of(
        "INTERMEDIATE", "DIPLOMA", "OTHER"
    );

    private static final BigDecimal MAX_CGPA_SCALE =
        new BigDecimal("999999.99");

    private final AdmissionApplicationRepo repository;
    private final StudentAccountRepo accounts;
    private final AutomatedAdmissionReview autoReview;

    public AdmissionController(
            AdmissionApplicationRepo repository,
            StudentAccountRepo accounts, AutomatedAdmissionReview autoReview) {
        this.repository = repository;
        this.accounts = accounts;
        this.autoReview = autoReview;
    }

    public record ApplicationRequest(
        String fullName,
        String department,
        String state,
        String district,
        String addressLine1,
        String addressLine2,
        String city,
        String pinCode,
        String tenthSchoolName,
        String tenthBoard,
        String tenthRollNumber,
        Integer tenthPassingYear,
        String tenthGradingType,
        BigDecimal tenthPercentage,
        BigDecimal tenthCgpa,
        BigDecimal tenthCgpaScale,
        String qualifyingExam,
        String previousInstitution,
        String educationBoard,
        String intermediateGroup,
        String hallTicketNumber,
        Integer passingYear,
        String gradingType,
        BigDecimal qualifyingPercentage,
        BigDecimal qualifyingCgpa,
        BigDecimal qualifyingCgpaScale,
        String entryType,
        String secondChoiceDepartment,
        String entranceExam,
        String otherEntranceExam,
        String entranceHallTicketNumber,
        Integer entranceRank,
        String hostelRequired,
        String transportRequired,
        String fatherName,
        String fatherMobileNumber,
        String motherName,
        String motherMobileNumber,
        String guardianName,
        String guardianMobileNumber,
        LocalDate dateOfBirth,
        String gender,
        String mobileNumber,
        String alternateMobileNumber,
        Boolean declarationAccepted
    ) {}

    public record ApplicationResponse(
        Long applicationId,
        AdmissionApplication.Status status
    ) {}

    public record ApplicationSummary(
        Long applicationId,
        String department,
        AdmissionApplication.Status status
    ) {}

    private record Grades(
        String type,
        BigDecimal percentage,
        BigDecimal cgpa,
        BigDecimal cgpaScale
    ) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApplicationResponse apply(
            @RequestBody ApplicationRequest request,
            Authentication authentication) {
        StudentAccount account = getCurrentAccount(authentication);
        AdmissionApplication saved = repository.saveAndFlush(validatedApplication(request, account));
        if (autoReview.enabled()) autoReview.review(saved.getId(), account.getId());
        return new ApplicationResponse(saved.getId(), repository.findById(saved.getId()).orElseThrow().getStatus());
    }

    private AdmissionApplication validatedApplication(ApplicationRequest request, StudentAccount account) {
        String fullName = requiredText(request.fullName(), "full name", 255);
        String department = requiredText(request.department(), "department", 20)
            .toUpperCase(Locale.ROOT);

        if (!DEPARTMENTS.contains(department)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Select a valid department"
            );
        }

        String state = requiredText(request.state(), "state", 100);
        String district = requiredText(request.district(), "district", 100);
        String addressLine1 = requiredText(
            request.addressLine1(), "street address", 255
        );
        String addressLine2 = request.addressLine2() == null
            ? "" : request.addressLine2().strip();
        String city = requiredText(request.city(), "city", 100);
        String pinCode = requiredText(request.pinCode(), "PIN code", 6);

        if (addressLine2.length() > 255) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Locality or landmark must be at most 255 characters"
            );
        }

        if (!pinCode.matches("[0-9]{6}")) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Enter a six-digit PIN code"
            );
        }

        AdmissionApplication application = new AdmissionApplication(
            fullName, account.getEmail(), department
        );

        application.assignToAccount(account.getId());
        application.setCorrespondenceLocation(state, district);
        application.setAddressDetails(addressLine1, addressLine2, city, pinCode);

        applyTenthDetails(application, request);
        applyQualifyingDetails(application, request);
        applyAdmissionPreferences(application, request, department);

        application.setParentDetails(
            optionalText(request.fatherName(), "father's full name"),
            optionalMobile(request.fatherMobileNumber(), "father's mobile number"),
            optionalText(request.motherName(), "mother's full name"),
            optionalMobile(request.motherMobileNumber(), "mother's mobile number"),
            optionalText(request.guardianName(), "guardian's full name"),
            optionalMobile(request.guardianMobileNumber(), "guardian's mobile number")
        );

        LocalDate dateOfBirth = request.dateOfBirth();
        if (dateOfBirth == null || dateOfBirth.isAfter(LocalDate.now())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Enter a valid date of birth"
            );
        }

        String mobileNumber = optionalMobile(request.mobileNumber(), "mobile number");
        if (mobileNumber == null) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Enter your mobile number"
            );
        }

        String gender = request.gender() == null || request.gender().isBlank()
            ? null
            : requiredText(request.gender(), "gender", 30);

        application.setApplicantDetails(
            dateOfBirth,
            gender,
            mobileNumber,
            optionalMobile(request.alternateMobileNumber(), "alternate mobile number")
        );

        if (!Boolean.TRUE.equals(request.declarationAccepted())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Accept the declaration before submitting"
            );
        }

        application.setDeclarationAccepted(true);

        return application;
    }

    @GetMapping("/mine")
    public List<ApplicationSummary> myApplications(Authentication authentication) {
        StudentAccount account = getCurrentAccount(authentication);

        return repository.findByAccountIdOrderByIdDesc(account.getId())
            .stream()
            .map(application -> new ApplicationSummary(
                application.getId(),
                application.getDepartment(),
                application.getStatus()
            ))
            .toList();
    }

    @GetMapping("/mine/{id}/details")
    public ApplicationRequest details(@PathVariable Long id, Authentication authentication) {
        StudentAccount account = getCurrentAccount(authentication);
        AdmissionApplication application = autoReview.owned(id, account.getId());
        return new ApplicationRequest(
                application.getFullName(),
                application.getDepartment(),
                application.getState(),
                application.getDistrict(),
                application.getAddressLine1(),
                application.getAddressLine2(),
                application.getCity(),
                application.getPinCode(),
                application.getTenthSchoolName(),
                application.getTenthBoard(),
                application.getTenthRollNumber(),
                application.getTenthPassingYear(),
                application.getTenthGradingType(),
                application.getTenthPercentage(),
                application.getTenthCgpa(),
                application.getTenthCgpaScale(),
                application.getQualifyingExam(),
                application.getPreviousInstitution(),
                application.getEducationBoard(),
                application.getIntermediateGroup(),
                application.getHallTicketNumber(),
                application.getPassingYear(),
                application.getGradingType(),
                application.getQualifyingPercentage(),
                application.getQualifyingCgpa(),
                application.getQualifyingCgpaScale(),
                application.getEntryType(),
                application.getSecondChoiceDepartment(),
                application.getEntranceExam(),
                application.getOtherEntranceExam(),
                application.getEntranceHallTicketNumber(),
                application.getEntranceRank(),
                application.getHostelRequired(),
                application.getTransportRequired(),
                application.getFatherName(),
                application.getFatherMobileNumber(),
                application.getMotherName(),
                application.getMotherMobileNumber(),
                application.getGuardianName(),
                application.getGuardianMobileNumber(),
                application.getDateOfBirth(),
                application.getGender(),
                application.getMobileNumber(),
                application.getAlternateMobileNumber(),
                application.getDeclarationAccepted());
    }

    @PostMapping("/mine/{id}/resubmit")
    @Transactional
    public ApplicationResponse resubmit(@PathVariable Long id, @RequestBody ApplicationRequest input,
            Authentication authentication) {
        StudentAccount account = getCurrentAccount(authentication);
        AdmissionApplication candidate = validatedApplication(input, account);
        AdmissionApplication current = repository.findForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found"));
        if (!java.util.Objects.equals(current.getAccountId(), account.getId()))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found");
        if (!current.isEditable()) throw new ResponseStatusException(HttpStatus.CONFLICT, "Application already decided");
        current.copyDetailsFrom(candidate);
        if (autoReview.enabled()) current.recordAutomatedReview("NEEDS_CORRECTION",
                "{\"status\":\"NEEDS_CORRECTION\",\"reasons\":[\"Application details updated. Finish any memo replacements, then resubmit checks.\"],\"policyVersion\":null,\"reviewedAt\":null,\"documents\":[]}");
        repository.saveAndFlush(current);
        return new ApplicationResponse(current.getId(), current.getStatus());
    }

    private void applyTenthDetails(
            AdmissionApplication application, ApplicationRequest request) {
        String schoolName = requiredText(
            request.tenthSchoolName(), "Class 10 school name", 255
        );
        String board = requiredText(request.tenthBoard(), "Class 10 board", 255);
        String rollNumber = requiredText(
            request.tenthRollNumber(), "Class 10 roll number", 255
        );

        Integer year = request.tenthPassingYear();
        if (year == null || year < 1900 || year > Year.now().getValue()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Enter a valid Class 10 passing year"
            );
        }

        Grades grades = validateGrades(
            "Class 10", request.tenthGradingType(), request.tenthPercentage(),
            request.tenthCgpa(), request.tenthCgpaScale()
        );

        application.setTenthDetails(
            schoolName, board, rollNumber, year,
            grades.type(), grades.percentage(), grades.cgpa(), grades.cgpaScale()
        );
    }

    private void applyQualifyingDetails(
            AdmissionApplication application, ApplicationRequest request) {
        String exam = requiredText(
            request.qualifyingExam(), "qualifying examination", 20
        );

        if (!QUALIFYING_EXAMS.contains(exam)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Select a valid qualifying examination"
            );
        }

        String institution = requiredText(
            request.previousInstitution(), "institution", 255
        );
        String board = requiredText(
            request.educationBoard(), "board or university", 255
        );
        String hallTicket = requiredText(
            request.hallTicketNumber(), "hall ticket number", 255
        );
        String group = "INTERMEDIATE".equals(exam)
            ? requiredText(request.intermediateGroup(), "Intermediate group", 255)
            : null;

        Integer year = request.passingYear();
        if (year == null || year < request.tenthPassingYear()
                || year > Year.now().getValue()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Enter a qualifying passing year from the Class 10 passing year to the current year"
            );
        }

        Grades grades = validateGrades(
            "qualifying examination", request.gradingType(),
            request.qualifyingPercentage(), request.qualifyingCgpa(),
            request.qualifyingCgpaScale()
        );

        application.setQualifyingDetails(
            exam, institution, board, group, hallTicket, year,
            grades.type(), grades.percentage(), grades.cgpa(), grades.cgpaScale()
        );
    }

    private Grades validateGrades(
            String section, String type, BigDecimal percentage,
            BigDecimal cgpa, BigDecimal cgpaScale) {
        if ("PERCENTAGE".equals(type)) {
            if (percentage == null || percentage.signum() < 0
                    || percentage.compareTo(BigDecimal.valueOf(100)) > 0
                    || percentage.stripTrailingZeros().scale() > 2) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Enter a " + section
                        + " percentage from 0 to 100 with up to two decimal places"
                );
            }

            return new Grades(type, percentage, null, null);
        }

        if ("CGPA".equals(type)) {
            if (cgpa == null || cgpaScale == null || cgpa.signum() < 0
                    || cgpaScale.signum() <= 0 || cgpa.compareTo(cgpaScale) > 0
                    || cgpaScale.compareTo(MAX_CGPA_SCALE) > 0
                    || cgpa.stripTrailingZeros().scale() > 2
                    || cgpaScale.stripTrailingZeros().scale() > 2) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Enter a valid " + section + " CGPA and maximum"
                );
            }

            return new Grades(type, null, cgpa, cgpaScale);
        }

        throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST, "Select Percentage or CGPA for " + section
        );
    }

    private void applyAdmissionPreferences(
            AdmissionApplication application,
            ApplicationRequest request,
            String department) {
        String entryType = requiredText(request.entryType(), "entry type", 20);

        if (!Set.of("FIRST_YEAR", "LATERAL_ENTRY").contains(entryType)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Select a valid entry type"
            );
        }

        String secondChoice = optionalChoice(
            request.secondChoiceDepartment(), DEPARTMENTS, "second-choice department"
        );

        if (department.equals(secondChoice)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Choose a different second department"
            );
        }

        String exam = optionalChoice(
            request.entranceExam(),
            Set.of("AP_EAPCET", "AP_ECET", "OTHER", "NOT_APPLICABLE"),
            "entrance examination"
        );

        String otherExam = null;
        String hallTicket = null;
        Integer rank = null;

        if (exam != null && !"NOT_APPLICABLE".equals(exam)) {
            hallTicket = requiredText(
                request.entranceHallTicketNumber(), "entrance hall ticket number", 255
            );
            rank = request.entranceRank();

            if (rank == null || rank < 1) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Enter a positive entrance exam rank"
                );
            }

            if ("OTHER".equals(exam)) {
                otherExam = requiredText(
                    request.otherEntranceExam(), "entrance examination name", 255
                );
            }
        }

        Set<String> preferences = Set.of("YES", "NO", "UNDECIDED");
        String hostel = optionalChoice(
            request.hostelRequired(), preferences, "hostel preference"
        );
        String transport = optionalChoice(
            request.transportRequired(), preferences, "transport preference"
        );

        application.setAdmissionPreferences(
            entryType, secondChoice, exam, otherExam,
            hallTicket, rank, hostel, transport
        );
    }

    private String optionalChoice(
            String value, Set<String> allowedValues, String fieldName) {
        if (value == null || value.isBlank()) {
            return null;
        }

        String cleaned = value.strip();

        if (!allowedValues.contains(cleaned)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Select a valid " + fieldName
            );
        }

        return cleaned;
    }

    private String optionalText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return requiredText(value, fieldName, 255);
    }

    private String optionalMobile(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            return null;
        }

        String number = value.strip();

        if (!number.matches("[0-9]{10}")) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Enter exactly 10 digits for " + fieldName
            );
        }

        return number;
    }

    private String requiredText(String value, String fieldName, int maxLength) {
        String cleaned = value == null ? "" : value.strip();

        if (cleaned.isEmpty() || cleaned.length() > maxLength) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Enter a valid " + fieldName
            );
        }

        return cleaned;
    }

    private StudentAccount getCurrentAccount(Authentication authentication) {
        if (authentication == null) {
            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED, "Sign in as a student"
            );
        }

        return accounts.findByEmail(authentication.getName())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.UNAUTHORIZED, "Student account not found"
            ));
    }
}

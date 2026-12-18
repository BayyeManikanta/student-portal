import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { departments } from "./Departments";
import { submitAdmission, uploadAdmissionDocument, replaceAdmissionDocument, getApplicationDetails, getAutomatedReview, resubmitApplication, getReviewConfiguration, requestAutomatedReview } from "./AdmissionService";
import AutomatedReview from "./AutomatedReview";

const MAX_MEMO_SIZE = 5 * 1024 * 1024;
const MEMO_ACCEPT = ".pdf,.jpg,.jpeg,.png";

const memoDocuments = [
    {
        type: "CLASS_10_MARKS_MEMO",
        label: "Class 10 marks memo",
        section: "Class 10 Details",
    },
    {
        type: "QUALIFYING_MARKS_MEMO",
        label: "Intermediate / Diploma marks memo",
        section: "Intermediate / Diploma Details",
    },
];

const departmentOptions = departments.map(({ id, name }) => [id.toUpperCase(), name]);

const districtsByState = {
    "Andhra Pradesh": [
        "East Godavari",
        "Eluru",
        "Guntur",
        "Krishna",
        "Visakhapatnam",
        "West Godavari",
    ],
    Telangana: ["Hyderabad", "Karimnagar", "Khammam", "Nizamabad", "Warangal"],
};

const stateOptions = Object.keys(districtsByState).map((state) => [state, state]);

const examOptions = [
    ["INTERMEDIATE", "Intermediate"],
    ["DIPLOMA", "Diploma"],
    ["OTHER", "Other equivalent qualification"],
];

const gradingOptions = [
    ["PERCENTAGE", "Percentage"],
    ["CGPA", "CGPA"],
];

const preferenceOptions = [
    ["YES", "Yes"],
    ["NO", "No"],
    ["UNDECIDED", "Undecided"],
];

const passingYearInput = {
    type: "number",
    min: 1900,
    max: new Date().getFullYear(),
    step: 1,
    required: true,
};

const mobileInput = {
    type: "tel",
    inputMode: "numeric",
    pattern: "[0-9]{10}",
    maxLength: 10,
    title: "Enter a 10-digit mobile number",
};

const basicFields = [
    { name: "fullName", label: "Full Name", required: true },
    { name: "dateOfBirth", label: "Date of birth", type: "date", required: true },
    {
        name: "gender",
        label: "Gender",
        options: [
            ["FEMALE", "Female"],
            ["MALE", "Male"],
            ["NON_BINARY", "Non-binary"],
            ["OTHER", "Another gender identity"],
            ["PREFER_NOT_TO_SAY", "Prefer not to say"],
        ],
    },
    { name: "mobileNumber", label: "Mobile number", ...mobileInput, required: true },
    { name: "alternateMobileNumber", label: "Alternate mobile number", ...mobileInput },
];

const addressFields = [
    { name: "addressLine1", label: "House number and street", required: true },
    { name: "addressLine2", label: "Locality or landmark" },
    { name: "city", label: "Village, town, or city", required: true },
    {
        name: "state",
        label: "State",
        options: stateOptions,
        placeholder: "Select state",
        required: true,
    },
    { name: "district", label: "District", required: true },
    {
        name: "pinCode",
        label: "PIN code",
        inputMode: "numeric",
        pattern: "[0-9]{6}",
        maxLength: 6,
        title: "Enter a six-digit PIN code",
        required: true,
    },
];

const tenthFields = [
    { name: "tenthSchoolName", label: "School name", required: true },
    { name: "tenthBoard", label: "Class 10 board", required: true },
    { name: "tenthRollNumber", label: "Class 10 hall ticket or roll number", required: true },
    { name: "tenthPassingYear", label: "Class 10 passing year", ...passingYearInput },
    {
        name: "tenthGradingType",
        label: "Class 10 result format",
        options: gradingOptions,
        required: true,
    },
];

const qualifyingFields = [
    {
        name: "previousInstitution",
        label: "Intermediate College or Diploma Institution",
        required: true,
    },
    { name: "educationBoard", label: "Board or University", required: true },
    {
        name: "qualifyingExam",
        label: "Qualifying Examination",
        options: examOptions,
        required: true,
    },
    { name: "hallTicketNumber", label: "Qualifying Hall Ticket or Roll Number", required: true },
    { name: "passingYear", label: "Passing Year", ...passingYearInput },
    { name: "gradingType", label: "Result Format", options: gradingOptions, required: true },
];

const guardianFields = [
    { name: "fatherName", label: "Father's Full Name" },
    { name: "fatherMobileNumber", label: "Father's Mobile Number", ...mobileInput },
    { name: "motherName", label: "Mother's Full Name" },
    { name: "motherMobileNumber", label: "Mother's Mobile Number", ...mobileInput },
    { name: "guardianName", label: "Guardian's Full Name" },
    { name: "guardianMobileNumber", label: "Guardian's Mobile Number", ...mobileInput },
];

function resultFields(gradingType, percentageName, cgpaName, scaleName) {
    if (gradingType === "PERCENTAGE") {
        return [{
            name: percentageName,
            label: "Overall percentage",
            type: "number",
            min: 0,
            max: 100,
            step: 0.01,
            required: true,
        }];
    }

    if (gradingType === "CGPA") {
        return [
            { name: cgpaName, label: "CGPA", type: "number", min: 0, step: 0.01, required: true },
            {
                name: scaleName,
                label: "Maximum CGPA",
                type: "number",
                min: 0.01,
                step: 0.01,
                required: true,
            },
        ];
    }

    return [];
}

function FormField({ field, value, onChange }) {
    const { label, options, placeholder, ...attributes } = field;
    const id = `admission-${field.name}`;

    return (
        <div className="col-12 col-md-6">
            <label className="form-label" htmlFor={id}>
                {label}{field.required ? " *" : ""}
            </label>
            {options ? (
                <select
                    {...attributes}
                    id={id}
                    className="form-select"
                    value={value}
                    onChange={onChange}
                >
                    <option value="">{placeholder ?? "Select an option"}</option>
                    {options.map(([optionValue, optionLabel]) => (
                        <option key={optionValue} value={optionValue}>
                            {optionLabel}
                        </option>
                    ))}
                </select>
            ) : (
                <input
                    type="text"
                    maxLength={255}
                    {...attributes}
                    id={id}
                    className="form-control"
                    placeholder={placeholder}
                    value={value}
                    onChange={onChange}
                />
            )}
        </div>
    );
}

function reviewValue(field, value) {
    return field.options?.find(([optionValue]) => optionValue === value)?.[1] ?? value;
}

export default function AdmissionForm({ embedded = false }) {
    const { applicationId: correctionId } = useParams();
    const [loadingDetails, setLoadingDetails] = useState(Boolean(correctionId));
    const [detailsReady, setDetailsReady] = useState(false);
    const [correctionStatus, setCorrectionStatus] = useState(null);
    const [form, setForm] = useState({ declarationAccepted: false });
    const [reviewing, setReviewing] = useState(false);
    const [application, setApplication] = useState(null);
    const [submitting, setSubmitting] = useState(false);
    const [error, setError] = useState("");
    const [needsLogin, setNeedsLogin] = useState(false);

    const [memoFiles, setMemoFiles] = useState({});
    const [uploadingMemo, setUploadingMemo] = useState(false);
    const [memoErrors, setMemoErrors] = useState({});
    const [uploadedMemos, setUploadedMemos] = useState({});

    const Page = embedded ? "section" : "main";
    const Heading = embedded ? "h2" : "h1";
    const Subheading = embedded ? "h3" : "h2";

    const today = new Date();
    const localDate = [
        today.getFullYear(),
        String(today.getMonth() + 1).padStart(2, "0"),
        String(today.getDate()).padStart(2, "0"),
    ].join("-");

    const districtOptions = (districtsByState[form.state] ?? []).map(
        (district) => [district, district]
    );

    const hasEntranceExam = Boolean(
        form.entranceExam && form.entranceExam !== "NOT_APPLICABLE"
    );

    const groups = [
        {
            title: "Applicant Details",
            fields: basicFields.map((field) =>
                field.name === "dateOfBirth" ? { ...field, max: localDate } : field
            ),
        },
        {
            title: "Correspondence Address",
            fields: addressFields.map((field) =>
                field.name === "district"
                    ? {
                        ...field,
                        options: districtOptions,
                        disabled: !form.state,
                        placeholder: form.state ? "Select district" : "Select a state first",
                    }
                    : field
            ),
        },
        {
            title: "Class 10 Details",
            fields: [
                ...tenthFields,
                ...resultFields(
                    form.tenthGradingType, "tenthPercentage", "tenthCgpa", "tenthCgpaScale"
                ),
            ],
        },
        {
            title: "Intermediate / Diploma Details",
            fields: [
                ...qualifyingFields,
                ...(form.qualifyingExam === "INTERMEDIATE"
                    ? [{
                        name: "intermediateGroup",
                        label: "Intermediate group, e.g. MPC",
                        required: true,
                    }]
                    : []),
                ...resultFields(
                    form.gradingType, "qualifyingPercentage", "qualifyingCgpa", "qualifyingCgpaScale"
                ),
            ],
        },
        {
            title: "Admission Preferences",
            fields: [
                {
                    name: "entryType",
                    label: "Entry type",
                    options: [
                        ["FIRST_YEAR", "First-year"],
                        ["LATERAL_ENTRY", "Lateral entry"],
                    ],
                    required: true,
                },
                {
                    name: "department",
                    label: "First-choice department",
                    options: departmentOptions,
                    required: true,
                },
                {
                    name: "secondChoiceDepartment",
                    label: "Second-choice department",
                    options: departmentOptions.filter(([code]) => code !== form.department),
                },
                {
                    name: "entranceExam",
                    label: "Entrance examination",
                    options: [
                        ["AP_EAPCET", "AP EAPCET"],
                        ["AP_ECET", "AP ECET"],
                        ["OTHER", "Other"],
                        ["NOT_APPLICABLE", "Not applicable"],
                    ],
                },
                ...(form.entranceExam === "OTHER"
                    ? [{
                        name: "otherEntranceExam",
                        label: "Entrance examination name",
                        required: true,
                    }]
                    : []),
                ...(hasEntranceExam
                    ? [
                        {
                            name: "entranceHallTicketNumber",
                            label: "Entrance hall ticket number",
                            required: true,
                        },
                        {
                            name: "entranceRank",
                            label: "Entrance rank",
                            type: "number",
                            min: 1,
                            step: 1,
                            required: true,
                        },
                    ]
                    : []),
                { name: "hostelRequired", label: "Hostel accommodation", options: preferenceOptions },
                { name: "transportRequired", label: "College transport", options: preferenceOptions },
            ],
        },
        { title: "Parent Details", fields: guardianFields },
    ];

    function handleChange(event) {
        const { name, value, type, checked } = event.target;

        setForm((previous) => ({
            ...previous,
            [name]: type === "checkbox" ? checked : value,
            ...(name === "state" ? { district: "" } : {}),
            ...(name === "department" && value === previous.secondChoiceDepartment
                ? { secondChoiceDepartment: "" }
                : {}),
        }));
    }

    function handleMemoSelection(event, type) {
        const file = event.target.files?.[0] ?? null;
        const invalid = file && (
            file.size === 0 || file.size > MAX_MEMO_SIZE
            || !/\.(pdf|jpe?g|png)$/i.test(file.name)
        );

        if (invalid) {
            event.target.value = "";
        }

        setMemoFiles((previous) => ({ ...previous, [type]: invalid ? null : file }));
        setMemoErrors((previous) => ({
            ...previous,
            [type]: invalid ? "Choose a nonempty PDF, JPEG, or PNG file up to 5 MB." : "",
        }));
    }

    function handleReview(event) {
        event.preventDefault();
        setError("");
        setNeedsLogin(false);

        const missingMemo = memoDocuments.find(({ type }) => !memoFiles[type]);
        if (missingMemo && !correctionId) {
            setError(`Attach your ${missingMemo.label} before reviewing.`);
            return;
        }

        const missingField = groups.flatMap(({ fields }) => fields).find(
            (field) => field.required && !form[field.name]?.trim()
        );

        if (missingField) {
            setError(`Complete the ${missingField.label} field.`);
            return;
        }

        if (!districtOptions.some(([district]) => district === form.district)) {
            setError("Select a district from the list for your state.");
            return;
        }

        if (Number(form.passingYear) < Number(form.tenthPassingYear)) {
            setError(
                "The qualifying examination year must be the same as or later than the Class 10 passing year."
            );
            return;
        }

        const invalidTenthCgpa = form.tenthGradingType === "CGPA"
            && Number(form.tenthCgpa) > Number(form.tenthCgpaScale);
        const invalidQualifyingCgpa = form.gradingType === "CGPA"
            && Number(form.qualifyingCgpa) > Number(form.qualifyingCgpaScale);

        if (invalidTenthCgpa || invalidQualifyingCgpa) {
            setError("CGPA must be less than or equal to the maximum CGPA.");
            return;
        }

        if (!form.declarationAccepted) {
            setError("Accept the declaration before reviewing your application.");
            return;
        }

        setReviewing(true);
    }

    async function uploadMemos(applicationId, documents) {
        setUploadingMemo(true);
        let complete = true;

        try {
            for (const { type } of documents) {
                setMemoErrors((previous) => ({ ...previous, [type]: "" }));

                try {
                    const { data } = correctionId
                        ? await replaceAdmissionDocument(applicationId, type, memoFiles[type])
                        : await uploadAdmissionDocument(applicationId, memoFiles[type], type);
                    setUploadedMemos((previous) => ({ ...previous, [type]: data }));
                } catch (exception) {
                    const status = exception.response?.status;

                    if (status === 409 && !correctionId) {
                        setUploadedMemos((previous) => ({ ...previous, [type]: {} }));
                        continue;
                    }
                    complete = false;

                    const messages = {
                        401: "Sign in with the student account that owns this application.",
                        403: "Sign in with the student account that owns this application.",
                        413: "Choose a file up to 5 MB.",
                        415: "Choose a PDF, JPEG, or PNG file.",
                    };

                    setMemoErrors((previous) => ({
                        ...previous,
                        [type]: exception.response?.data?.message ?? messages[status] ?? "The upload failed. Try again.",
                    }));
                }
            }
            if (complete) {
                try {
                    const { data: config } = await getReviewConfiguration();
                    if (config.automatedReview) await requestAutomatedReview(applicationId);
                } catch {
                    setError("Your application is saved. Open My Applications and use Review / resubmit checks to confirm the latest result.");
                }
            }
        } finally {
            setUploadingMemo(false);
        }
    }

    async function handleSubmit(event) {
        event.preventDefault();
        setError("");
        setNeedsLogin(false);

        const missingMemo = memoDocuments.find(({ type }) => !memoFiles[type]);
        if (missingMemo && !correctionId) {
            setError(`Attach your ${missingMemo.label} before submitting.`);
            return;
        }

        setSubmitting(true);

        const payload = { declarationAccepted: form.declarationAccepted };

        for (const { fields } of groups) {
            for (const field of fields) {
                const value = form[field.name]?.trim();

                if (value) {
                    payload[field.name] = field.type === "number" ? Number(value) : value;
                }
            }
        }

        try {
            const { data } = correctionId
                ? await resubmitApplication(correctionId, payload)
                : await submitAdmission(payload);
            await uploadMemos(data.applicationId, memoDocuments.filter(({ type }) => memoFiles[type]));
            setApplication(data);
        } catch (exception) {
            const status = exception.response?.status;

            if (status === 401) {
                setNeedsLogin(true);
                setError("Sign in with your student account before applying.");
            } else if (status === 403) {
                setError("Could not authorize the submission. Sign in with a student account and retry.");
            } else if (status === 400) {
                setError("The server rejected the application. Review your details and try again.");
            } else if (status === 409 && correctionId) {
                setCorrectionStatus("DECIDED");
                setError("This application has already been decided and cannot be edited.");
            } else {
                setError("Could not submit your application. Please try again.");
            }
        } finally {
            setSubmitting(false);
        }
    }

    useEffect(() => {
        if (!correctionId) return;
        let active = true;
        setLoadingDetails(true);
        setDetailsReady(false);
        setCorrectionStatus(null);
        setError("");
        setApplication(null);
        setReviewing(false);
        Promise.all([getApplicationDetails(correctionId), getAutomatedReview(correctionId)]).then(([{ data }, { data: report }]) => {
            if (!active) return;
            setCorrectionStatus(report.status);
            setDetailsReady(true);
            setForm(Object.fromEntries(Object.entries(data).map(([key, value]) =>
                [key, key === "declarationAccepted" ? false : value == null ? "" : String(value)])));
        }).catch(() => { if (active) setError("Could not load this application. Sign in as its owner and retry."); })
          .finally(() => { if (active) setLoadingDetails(false); });
        return () => { active = false; };
    }, [correctionId]);

    const pendingMemos = memoDocuments.filter(({ type }) => !uploadedMemos[type]);

    function renderMemoPicker({ type, label }, retry = false) {
        const file = memoFiles[type];
        const id = `admission-memo-${type}`;

        return (
            <div className="mt-3" key={type}>
                {file && <p className="mb-2">{label}: <strong>{file.name}</strong></p>}
                {retry || !file ? (
                    <>
                        <label className="form-label" htmlFor={id}>
                            {retry ? `Choose another file for ${label}` : `${label} *`}
                        </label>
                        <input
                            id={id}
                            className="form-control"
                            type="file"
                            accept={MEMO_ACCEPT}
                            onChange={(event) => handleMemoSelection(event, type)}
                            disabled={uploadingMemo}
                            required={!retry && !correctionId}
                            aria-describedby={`${id}-help`}
                        />
                        <small id={`${id}-help`}>PDF, JPEG, or PNG up to 5 MB.</small>
                    </>
                ) : (
                    <button
                        type="button"
                        className="btn btn-outline-secondary"
                        onClick={() => setMemoFiles((previous) => ({ ...previous, [type]: null }))}
                    >
                        Remove file
                    </button>
                )}
                {memoErrors[type] && (
                    <p className="text-danger" role="alert">{memoErrors[type]}</p>
                )}
            </div>
        );
    }

    return (
        <Page className="admission-page">
            <Heading className="mb-4">Apply for Admission</Heading>

            {error && (
                <div className="alert alert-danger" role="alert">
                    {error}
                    {needsLogin && <>{" "}<Link to="/login">Go to Login</Link></>}
                </div>
            )}

            {loadingDetails ? <p role="status">Loading application.</p>
            : correctionId && !detailsReady ? (
                <Link to="/my-applications">Back to My Applications</Link>
            ) : correctionId && correctionStatus && !["SUBMITTED", "NEEDS_CORRECTION"].includes(correctionStatus) ? (
                <section className="admission-card">
                    <Subheading className="h4">Application closed for changes</Subheading>
                    <p>This application has already been decided or cancelled. Its details and documents cannot be edited.</p>
                    <AutomatedReview applicationId={correctionId} />
                    <Link to="/my-applications">View My Applications</Link>
                </section>
            ) : application ? (
                <section className="alert alert-success admission-result">
                    <Subheading className="h4">
                        {pendingMemos.length === 0 ? "Application submitted" : "Application saved"}
                    </Subheading>
                    <p role="status">
                        Application ID <strong>{application.applicationId}</strong>
                    </p>
                    <p>The latest status and reasons are shown below.</p>
                    <AutomatedReview applicationId={application.applicationId} />

                    {memoDocuments.filter(({ type }) => uploadedMemos[type]).map(({ type, label }) => (
                        <p role="status" key={type}>
                            {label} saved.
                            {uploadedMemos[type].documentId && (
                                <> Document ID <strong>{uploadedMemos[type].documentId}</strong></>
                            )}
                        </p>
                    ))}

                    {pendingMemos.length > 0 && !correctionId && (
                        <form
                            className="mb-3"
                            onSubmit={(event) => {
                                event.preventDefault();
                                return uploadMemos(application.applicationId, pendingMemos);
                            }}
                        >
                            {!correctionId && pendingMemos.map((document) => renderMemoPicker(document, true))}
                            <button
                                className="btn btn-accent mt-2"
                                type="submit"
                                disabled={uploadingMemo || pendingMemos.some(({ type }) => !memoFiles[type])}
                            >
                                {uploadingMemo ? "Uploadingâ€¦" : "Retry upload"}
                            </button>
                        </form>
                    )}

                    <Link to="/my-applications">View My Applications</Link>
                </section>
            ) : reviewing ? (
                <form className="admission-card" onSubmit={handleSubmit}>
                    <Subheading className="h4 mb-3">Review your application</Subheading>

                    {groups.map(({ title, fields }) => (
                        <fieldset key={title} className="mb-3">
                            <legend className="h5">{title}</legend>
                            <dl className="row mb-0">
                                {fields.filter(({ name }) => form[name]?.trim()).map((field) => (
                                    <div className="col-12 col-md-6 mb-2" key={field.name}>
                                        <dt>{field.label}</dt>
                                        <dd className="mb-0">
                                            {reviewValue(field, form[field.name])}
                                        </dd>
                                    </div>
                                ))}
                            </dl>
                        </fieldset>
                    ))}

                    {memoDocuments.map(({ type, label }) => (
                        <p key={type}>{label}: <strong>{memoFiles[type]?.name ?? "Keep the existing memo"}</strong></p>
                    ))}

                    <div className="d-flex flex-wrap gap-2">
                        <button
                            type="button"
                            className="btn btn-outline-secondary"
                            onClick={() => {
                                setError("");
                                setNeedsLogin(false);
                                setReviewing(false);
                            }}
                            disabled={submitting}
                        >
                            Edit details
                        </button>

                        <button type="submit" className="btn btn-accent" disabled={submitting}>
                            {uploadingMemo
                                ? "Uploading marks memosâ€¦"
                                : submitting ? "Submittingâ€¦" : "Submit application"}
                        </button>
                    </div>
                </form>
            ) : (
                <form className="admission-card" onSubmit={handleReview}>
                    <p>
                        Your application uses the email from your signed-in account.
                        Fields marked * are required.
                    </p>
                    <p className="small">
    Before entering your details, read our{" "}
    <Link to="/privacy" target="_blank" rel="noopener noreferrer">
        Privacy Notice
    </Link>{" "}
    to understand how your information is used.
</p>

                    {groups.map(({ title, fields }) => (
                        <fieldset key={title} className="mb-4">
                            <legend className="h5 mb-3">{title}</legend>
                            <div className="row g-3">
                                {fields.map((field) => (
                                    <FormField
                                        key={field.name}
                                        field={field}
                                        value={form[field.name] ?? ""}
                                        onChange={handleChange}
                                    />
                                ))}
                            </div>
                            {memoDocuments.filter(({ section }) => section === title).map(
                                (document) => renderMemoPicker(document)
                            )}
                        </fieldset>
                    ))}

                    <fieldset className="mb-4">
                        <legend className="h5">Documents and Declaration</legend>
                        <p>Keep these documents ready for verification.</p>
                        <ul>
                            <li>Class 10 marks memo</li>
                            <li>Intermediate or Diploma marks memo</li>
                            {hasEntranceExam && <li>Entrance exam rank card</li>}
                            <li>Transfer certificate, if requested</li>
                        </ul>

                        <div className="form-check">
                            <input
                                id="admission-declaration"
                                name="declarationAccepted"
                                type="checkbox"
                                className="form-check-input"
                                checked={form.declarationAccepted}
                                onChange={handleChange}
                                required
                            />
                            <label className="form-check-label" htmlFor="admission-declaration">
                                I confirm that the information in this application is accurate. *
                            </label>
                        </div>
                    </fieldset>

                    <button type="submit" className="btn btn-accent">
                        Review application
                    </button>
                </form>
            )}
        </Page>
    );
}

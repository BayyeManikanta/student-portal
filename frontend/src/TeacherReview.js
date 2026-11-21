import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import ApplicationRemarks from "./ApplicationRemarks";
import {
    getReviewApplications,
    getReviewDocuments,
    downloadReviewDocument,
    decideAdmission,
} from "./AdmissionService";

const documentLabels = {
    CLASS_10_MARKS_MEMO: "Class 10 marks memo",
    QUALIFYING_MARKS_MEMO: "Intermediate / Diploma marks memo",
};

function ApplicationDocuments({ applicationId }) {
    const [documents, setDocuments] = useState(null);
    const [loading, setLoading] = useState(false);
    const [downloading, setDownloading] = useState(null);
    const [error, setError] = useState("");

    async function loadDocuments() {
        setError("");
        setLoading(true);

        try {
            const { data } = await getReviewDocuments(applicationId);
            setDocuments(data);
        } catch (exception) {
            const status = exception.response?.status;

            setError(
                status === 401 || status === 403
                    ? "Sign in with a teacher account to view documents."
                    : "Could not load documents. Try again."
            );
        } finally {
            setLoading(false);
        }
    }

    async function handleDownload(document) {
        setError("");
        setDownloading(document.id);

        try {
            const { data } = await downloadReviewDocument(
                applicationId,
                document.id
            );

            const url = URL.createObjectURL(data);
            const link = window.document.createElement("a");

            link.href = url;
            link.download = document.originalFilename;
            window.document.body.appendChild(link);
            link.click();
            link.remove();

            window.setTimeout(() => URL.revokeObjectURL(url), 60000);
        } catch {
            setError("Could not download the document. Try again.");
        } finally {
            setDownloading(null);
        }
    }

    return (
        <div className="mt-3">
            {error && (
                <p className="alert alert-warning" role="alert">
                    {error}
                </p>
            )}

            {documents === null && (
                <button
                    type="button"
                    className="btn btn-outline-success"
                    onClick={loadDocuments}
                    disabled={loading}
                >
                    {loading ? "Loading documents..." : "View documents"}
                </button>
            )}

            {documents?.length === 0 && (
                <p>No documents have been uploaded for this application.</p>
            )}

            {documents?.map((document) => (
                <div className="border rounded p-3 mb-2" key={document.id}>
                    <h3 className="h6">
                        {documentLabels[document.documentType] ??
                            document.documentType}
                    </h3>

                    <p className="mb-2 text-break">
                        {document.originalFilename}
                        {" · "}
                        {(document.fileSizeBytes / 1024).toFixed(1)} KB
                    </p>

                    <button
                        type="button"
                        className="btn btn-outline-success"
                        onClick={() => handleDownload(document)}
                        disabled={downloading !== null}
                    >
                        {downloading === document.id
                            ? "Downloading..."
                            : "Download"}
                    </button>
                </div>
            ))}
        </div>
    );
}

function ApplicationReview({ application, onDecided, onConflict }) {
    const [pendingDecision, setPendingDecision] = useState(null);
    const [busy, setBusy] = useState(false);
    const [error, setError] = useState("");

    async function confirmDecision() {
        if (busy || !pendingDecision) {
            return;
        }

        setError("");
        setBusy(true);

        try {
            const { data } = await decideAdmission(
                application.applicationId,
                pendingDecision
            );

            onDecided(data);
        } catch (exception) {
            const status = exception.response?.status;

            if (status === 409) {
                setPendingDecision(null);
                onConflict(application.applicationId);
            } else if (status === 401 || status === 403) {
                setError("Sign in with your teacher account and try again.");
            } else {
                setError(
                    "Could not confirm the decision. Refresh the page to check the application's current status."
                );
            }
        } finally {
            setBusy(false);
        }
    }

    function chooseDecision(status) {
        setError("");
        setPendingDecision(status);
    }

    return (
        <article className="card portal-card p-3 p-md-4 mb-3">
            <h2 className="h4">
                Application #{application.applicationId}
            </h2>

            <p className="mb-1">
                Name: <strong>{application.fullName}</strong>
            </p>

            <p className="mb-0">
                Department: <strong>{application.department}</strong>
            </p>

            <ApplicationDocuments
                applicationId={application.applicationId}
            />

            <ApplicationRemarks
                applicationId={application.applicationId}
                teacher
                disabled={busy || pendingDecision !== null}
            />

            {error && (
                <p className="alert alert-danger mt-3" role="alert">
                    {error}
                </p>
            )}

            {pendingDecision ? (
                <div className="border rounded p-3 mt-3">
                    <p>
                        {pendingDecision === "APPROVED" ? "Approve" : "Reject"}
                        {" "}application #{application.applicationId}
                        {" "}for <strong>{application.fullName}</strong>?
                    </p>

                    <div className="d-flex flex-wrap gap-2">
                        <button
                            type="button"
                            className={
                                pendingDecision === "APPROVED"
                                    ? "btn btn-success"
                                    : "btn btn-danger"
                            }
                            disabled={busy}
                            onClick={confirmDecision}
                        >
                            {busy ? "Saving..." : "Confirm decision"}
                        </button>

                        <button
                            type="button"
                            className="btn btn-outline-secondary"
                            disabled={busy}
                            onClick={() => setPendingDecision(null)}
                        >
                            Cancel
                        </button>
                    </div>
                </div>
            ) : (
                <div className="d-flex flex-wrap gap-2 mt-3">
                    <button
                        type="button"
                        className="btn btn-success"
                        onClick={() => chooseDecision("APPROVED")}
                    >
                        Approve
                    </button>

                    <button
                        type="button"
                        className="btn btn-outline-danger"
                        onClick={() => chooseDecision("REJECTED")}
                    >
                        Reject
                    </button>
                </div>
            )}
        </article>
    );
}

export default function TeacherReview() {
    const [applications, setApplications] = useState(null);
    const [error, setError] = useState("");
    const [message, setMessage] = useState("");
    const [needsLogin, setNeedsLogin] = useState(false);

    useEffect(() => {
        let active = true;

        async function loadApplications() {
            try {
                const { data } = await getReviewApplications();

                if (active) {
                    setApplications(data);
                }
            } catch (exception) {
                if (!active) {
                    return;
                }

                const status = exception.response?.status;
                setNeedsLogin(status === 401 || status === 403);

                if (status === 401) {
                    setError("Sign in with your teacher account.");
                } else if (status === 403) {
                    setError("Teacher access is required to review applications.");
                } else {
                    setError("Could not load applications. Refresh to try again.");
                }
            }
        }

        loadApplications();

        return () => {
            active = false;
        };
    }, []);

    function handleDecided(result) {
        setApplications((previous) =>
            previous.filter(
                (application) =>
                    application.applicationId !== result.applicationId
            )
        );

        setError("");
        setMessage(
            `Application #${result.applicationId} ${result.status.toLowerCase()} successfully.`
        );
    }

    function handleConflict(applicationId) {
        setApplications((previous) =>
            previous.filter(
                (application) => application.applicationId !== applicationId
            )
        );

        setMessage("");
        setError(
            `Application #${applicationId} has already been decided or cancelled. It was removed from the pending list.`
        );
    }

    return (
        <main className="container section-space">
            <h1 className="mb-4">Teacher Review</h1>

            {message && (
                <p className="alert alert-success" role="status">
                    {message}
                </p>
            )}

            {error && (
                <p className="alert alert-warning" role="alert">
                    {error}
                </p>
            )}

            {needsLogin && (
                <Link className="btn btn-accent" to="/login">
                    Go to Login
                </Link>
            )}

            {applications === null && !error && (
                <p role="status">Loading applications...</p>
            )}

            {applications?.length === 0 && (
                <p>No applications are waiting for review.</p>
            )}

            {applications?.map((application) => (
                <ApplicationReview
                    key={application.applicationId}
                    application={application}
                    onDecided={handleDecided}
                    onConflict={handleConflict}
                />
            ))}
        </main>
    );
}
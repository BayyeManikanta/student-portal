import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { getAutomatedReview, requestAutomatedReview } from "./AdmissionService";

export default function AutomatedReview({ applicationId, onStatus }) {
    const [report, setReport] = useState(null);
    const [error, setError] = useState("");
    const [busy, setBusy] = useState(false);
    useEffect(() => {
        let active = true;
        getAutomatedReview(applicationId).then(({ data }) => {
            if (active) setReport(data);
        }).catch(() => { if (active) setError("Could not load automated review. Refresh to retry."); });
        return () => { active = false; };
    }, [applicationId]);
    async function review() {
        setBusy(true); setError("");
        try {
            const { data } = await requestAutomatedReview(applicationId);
            setReport(data); onStatus?.(data.status);
        } catch (err) {
            setError(err.response?.status === 409 ? "Automated review is not enabled." : "Review could not be completed. Refresh before retrying.");
        } finally { setBusy(false); }
    }
    const editable = !report || ["SUBMITTED", "NEEDS_CORRECTION"].includes(report.status);
    return (
        <section className="border rounded p-3 mt-3">
            <h3 className="h5">Automated document review</h3>
            <p className="small">Content and application checks do not prove issuer authenticity. Unsupported or unreadable formats need correction.</p>
            {error && <p role="alert" className="text-danger">{error}</p>}
            {report && <>
                <p>Status: <strong>{report.status.replaceAll("_", " ")}</strong></p>
                <ul>{report.reasons.map((reason, i) => <li key={i}>{reason}</li>)}</ul>
                {report.policyVersion && <p className="small">Policy: {report.policyVersion}</p>}
                {report.reviewedAt && <p className="small">Reviewed (UTC): {report.reviewedAt.replace("T", " ")}</p>}
                {report.documents.map(({ documentType, assessment, reviewedAt }) => (
                    <details key={documentType} className="mb-3">
                        <summary>{documentType === "CLASS_10_MARKS_MEMO" ? "Class 10" : "Qualifying memo"}: {assessment.verdict}</summary>
                        <ul>{assessment.reasons.map((reason, i) => <li key={i}>{reason}</li>)}</ul>
                        <dl>
                            {[["Name", assessment.name], ["Board", assessment.board], ["Roll number", assessment.rollNumber],
                              ["Qualification", assessment.qualification], ["Passing year", assessment.passingYear],
                              ["Percentage", assessment.percentage], ["CGPA", assessment.cgpa], ["Result", assessment.result]]
                                .filter(([, value]) => value !== null && value !== undefined)
                                .map(([label, value]) => <div key={label}><dt>{label}</dt><dd>{value}</dd></div>)}
                        </dl>
                        <p className="small">Checked (UTC): {reviewedAt?.replace("T", " ")} · {assessment.engineVersion}</p>
                    </details>
                ))}
            </>}
            {editable && <div className="d-flex flex-wrap gap-2">
                <button type="button" className="btn btn-outline-success" onClick={review} disabled={busy}>
                    {busy ? "Reviewing…" : "Review / resubmit checks"}
                </button>
                <Link className="btn btn-outline-secondary" to={`/admission/edit/${applicationId}`}>Correct application details</Link>
            </div>}
            {report?.status === "REJECTED" && <p>Review the stated eligibility rule. If you believe the extracted result is wrong, raise a correction request in the <Link to="/privacy-centre">Privacy Centre</Link>.</p>}
        </section>
    );
}

import { useEffect, useState } from "react";
import {
    getStudentRemarks,
    getTeacherRemarks,
    addTeacherRemark,
} from "./AdmissionService";

export default function ApplicationRemarks({
    applicationId,
    teacher = false,
    disabled = false,
}) {
    const [remarks, setRemarks] = useState([]);
    const [comment, setComment] = useState("");
    const [loading, setLoading] = useState(true);
    const [saving, setSaving] = useState(false);
    const [error, setError] = useState("");
    const [message, setMessage] = useState("");

    useEffect(() => {
        let active = true;

        setLoading(true);
        setError("");
        setRemarks([]);

        async function loadRemarks() {
            try {
                const request = teacher
                    ? getTeacherRemarks(applicationId)
                    : getStudentRemarks(applicationId);

                const { data } = await request;

                if (active) {
                    setRemarks(data);
                }
            } catch {
                if (active) {
                    setError(
                        "Could not load remarks. Refresh the page to try again."
                    );
                }
            } finally {
                if (active) {
                    setLoading(false);
                }
            }
        }

        loadRemarks();

        return () => {
            active = false;
        };
    }, [applicationId, teacher]);

    async function handleSubmit(event) {
        event.preventDefault();

        const text = comment.trim();

        if (!text || text.length > 1000 || saving || disabled) {
            return;
        }

        setSaving(true);
        setError("");
        setMessage("");

        try {
            const { data } = await addTeacherRemark(applicationId, text);

            setRemarks((previous) => [data, ...previous]);
            setComment("");
            setMessage("Remark sent successfully.");
        } catch (exception) {
            const status = exception.response?.status;

            if (status === 409) {
                setError(
                    "Remarks can only be added while the application is pending. Refresh the page."
                );
            } else if (status === 401 || status === 403) {
                setError("Sign in with your teacher account and try again.");
            } else {
                setError(
                    "Could not confirm that the remark was saved. Refresh the page before sending it again."
                );
            }
        } finally {
            setSaving(false);
        }
    }

    return (
        <section className="border rounded p-3 mt-3">
            <h3 className="h5">Teacher Remarks</h3>

            {loading && <p role="status">Loading remarks...</p>}

            {error && (
                <p className="alert alert-warning" role="alert">
                    {error}
                </p>
            )}

            {message && (
                <p className="alert alert-success" role="status">
                    {message}
                </p>
            )}

            {!loading && !error && remarks.length === 0 && (
                <p>No remarks yet.</p>
            )}

            {remarks.map((remark) => (
                <div className="border-bottom py-2" key={remark.id}>
                    <p
                        className="mb-1 text-break"
                        style={{ whiteSpace: "pre-wrap" }}
                    >
                        {remark.comment}
                    </p>

                    <small className="text-muted">
                        {new Date(remark.createdAt).toLocaleString()}
                    </small>
                </div>
            ))}

            {teacher && (
                <form className="mt-3" onSubmit={handleSubmit}>
                    <label
                        className="form-label"
                        htmlFor={`remark-${applicationId}`}
                    >
                        Add a remark
                    </label>

                    <textarea
                        id={`remark-${applicationId}`}
                        className="form-control"
                        rows={3}
                        maxLength={1000}
                        required
                        value={comment}
                        onChange={(event) => setComment(event.target.value)}
                        disabled={saving || disabled}
                        placeholder="Explain what the student needs to correct."
                    />

                    <div className="text-muted small mt-1">
                        {comment.length}/1000 characters
                    </div>

                    <button
                        type="submit"
                        className="btn btn-outline-success mt-2"
                        disabled={
                            loading ||
                            saving ||
                            disabled ||
                            !comment.trim()
                        }
                    >
                        {saving ? "Sending..." : "Send remark"}
                    </button>

                    <p className="small text-muted mt-2 mb-0">
                        Send any remarks before approving or rejecting the
                        application.
                    </p>
                </form>
            )}
        </section>
    );
}
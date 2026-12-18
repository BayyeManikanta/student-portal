import { useRef, useState } from "react";
import { replaceAdmissionDocument } from "./AdmissionService";

const MAX_FILE_SIZE = 5 * 1024 * 1024;

export default function ReplaceDocument({ applicationId }) {
    const [documentType, setDocumentType] = useState(
        "QUALIFYING_MARKS_MEMO"
    );
    const [file, setFile] = useState(null);
    const [saving, setSaving] = useState(false);
    const [error, setError] = useState("");
    const [message, setMessage] = useState("");

    const fileInput = useRef(null);

    async function handleSubmit(event) {
        event.preventDefault();

        if (saving) return;

        setError("");
        setMessage("");

        if (!file) {
            setError("Select a replacement file.");
            return;
        }

        if (file.size === 0) {
            setError("The selected file is empty.");
            return;
        }

        if (file.size > MAX_FILE_SIZE) {
            setError("Choose a file that is 5 MB or smaller.");
            return;
        }

        if (!/\.(pdf|jpe?g|png)$/i.test(file.name)) {
            setError("Choose a PDF, JPEG, or PNG file.");
            return;
        }

        setSaving(true);

        try {
            await replaceAdmissionDocument(
                applicationId,
                documentType,
                file
            );

            setMessage(
                `${file.name} uploaded successfully as the replacement document.`
            );
            setFile(null);

            if (fileInput.current) {
                fileInput.current.value = "";
            }
        } catch (exception) {
            const status = exception.response?.status;

            if (status === 401 || status === 403) {
                setError("Sign in with your student account and try again.");
            } else if (status === 404) {
                setError("This application is unavailable for your account.");
            } else if (status === 409) {
                setError(
                    "Documents can only be changed while the application is pending or needs correction. Refresh to check its status."
                );
            } else if (status === 413) {
                setError("Choose a file that is 5 MB or smaller.");
            } else if (status === 415) {
                setError("The file must contain a PDF, JPEG, or PNG document.");
            } else if (status === 422 || status === 503) {
                setError(exception.response?.data?.message ?? "The memo could not be verified. Upload a clearer correct memo or retry later.");
            } else if (status === 400) {
                setError("Check the selected file and try again.");
            } else {
                setError(
                    "Could not confirm the replacement. Refresh the application review before trying again."
                );
            }
        } finally {
            setSaving(false);
        }
    }

    return (
        <section className="border rounded p-3 mt-3">
            <h3 className="h5">Upload or replace a memo</h3>

            <p className="small text-muted">
                Upload a missing memo or a clearer copy. A replacement is checked before it replaces an existing file.
                Refresh after uploading to see the latest review and application status.
            </p>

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

            <form onSubmit={handleSubmit}>
                <div className="mb-3">
                    <label
                        className="form-label"
                        htmlFor={`document-type-${applicationId}`}
                    >
                        Document type
                    </label>

                    <select
                        id={`document-type-${applicationId}`}
                        className="form-select"
                        value={documentType}
                        onChange={(event) => {
                            setDocumentType(event.target.value);
                            setError("");
                            setMessage("");
                        }}
                        disabled={saving}
                    >
                        <option value="CLASS_10_MARKS_MEMO">
                            Class 10 marks memo
                        </option>

                        <option value="QUALIFYING_MARKS_MEMO">
                            Intermediate / Diploma marks memo
                        </option>
                    </select>
                </div>

                <div className="mb-3">
                    <label
                        className="form-label"
                        htmlFor={`replacement-file-${applicationId}`}
                    >
                        Replacement file
                    </label>

                    <input
                        ref={fileInput}
                        id={`replacement-file-${applicationId}`}
                        className="form-control"
                        type="file"
                        accept=".pdf,.jpg,.jpeg,.png"
                        required
                        disabled={saving}
                        onChange={(event) => {
                            setFile(event.target.files?.[0] ?? null);
                            setError("");
                            setMessage("");
                        }}
                        aria-describedby={`file-help-${applicationId}`}
                    />

                    <p
                        id={`file-help-${applicationId}`}
                        className="small text-muted mt-1 mb-0"
                    >
                        PDF, JPEG, or PNG. Maximum size: 5 MB.
                    </p>
                </div>

                <button
                    type="submit"
                    className="btn btn-outline-success"
                    disabled={saving || !file}
                >
                    {saving ? "Uploading..." : "Replace document"}
                </button>
            </form>
        </section>
    );
}

import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import {
    getPrivacyAdminRequests,
    reviewPrivacyRequest,
} from "./PrivacyService";

function ReviewCard({ request, onUpdated }) {
    const [status, setStatus] = useState("IN_PROGRESS");
    const [response, setResponse] = useState(
        request.responseMessage ?? ""
    );
    const [saving, setSaving] = useState(false);
    const [error, setError] = useState("");

    const closed =
        request.status === "COMPLETED" ||
        request.status === "DECLINED";

    async function handleSubmit(event) {
        event.preventDefault();
        setError("");

        const message = response.trim();

        if (!message || message.length > 1000) {
            setError("Enter a response between 1 and 1000 characters.");
            return;
        }

        if (
            status === "COMPLETED" &&
            !window.confirm(
                "Have you fulfilled this request? Changing its status " +
                "does not access, correct, or erase student records."
            )
        ) {
            return;
        }

        setSaving(true);

        try {
            const { data } = await reviewPrivacyRequest(
                request.id,
                status,
                message
            );

            onUpdated(data);
        } catch (err) {
            const code = err.response?.status;

            if (code === 401) {
                setError("Your session expired. Please sign in again.");
            } else if (code === 403) {
                setError("Privacy administrator access is required.");
            } else if (code === 409) {
                setError(
                    "This request is already closed. Reload the list."
                );
            } else if (code === 400) {
                setError("Check the selected status and response.");
            } else {
                setError(
                    "Could not confirm the update. Reload the list " +
                    "before trying again."
                );
            }
        } finally {
            setSaving(false);
        }
    }

    return (
        <article className="card p-4 mb-4">
            <h2 className="h4">Request #{request.id}</h2>

            <p>
                <strong>Student account ID:</strong>{" "}
                {request.accountId}
            </p>

            <p>
                <strong>Type:</strong> {request.requestType}
            </p>

            <p>
                <strong>Status:</strong> {request.status}
            </p>

            <p style={{ whiteSpace: "pre-wrap" }}>
                {request.details}
            </p>

            <p>
                <strong>Submitted (UTC):</strong>{" "}
                {request.createdAt?.replace("T", " ")}
            </p>

            {request.responseMessage && (
                <p style={{ whiteSpace: "pre-wrap" }}>
                    <strong>Current response:</strong>{" "}
                    {request.responseMessage}
                </p>
            )}

            {request.resolvedAt && (
                <p>
                    <strong>Resolved (UTC):</strong>{" "}
                    {request.resolvedAt.replace("T", " ")}
                </p>
            )}

            {closed ? (
                <p>This request is closed and cannot be edited.</p>
            ) : (
                <form onSubmit={handleSubmit}>
                    {error && (
                        <p className="alert alert-danger" role="alert">
                            {error}
                        </p>
                    )}

                    <label htmlFor={`status-${request.id}`}>
                        Update status
                    </label>

                    <select
                        id={`status-${request.id}`}
                        className="form-select mb-3"
                        value={status}
                        onChange={(event) =>
                            setStatus(event.target.value)
                        }
                        disabled={saving}
                    >
                        <option value="IN_PROGRESS">In progress</option>
                        <option value="COMPLETED">Completed</option>
                        <option value="DECLINED">Declined</option>
                    </select>

                    <label htmlFor={`response-${request.id}`}>
                        Response to student
                    </label>

                    <textarea
                        id={`response-${request.id}`}
                        className="form-control mb-2"
                        rows={4}
                        maxLength={1000}
                        required
                        value={response}
                        onChange={(event) =>
                            setResponse(event.target.value)
                        }
                        disabled={saving}
                    />

                    <p className="small text-muted">
                        {response.length}/1000 characters.
                        Explain the action taken or the reason for declining.
                    </p>

                    <button
                        type="submit"
                        className="btn btn-accent"
                        disabled={saving || !response.trim()}
                    >
                        {saving ? "Saving…" : "Save response"}
                    </button>
                </form>
            )}
        </article>
    );
}

export default function PrivacyAdmin() {
    const [requests, setRequests] = useState([]);
    const [page, setPage] = useState(0);
    const [reload, setReload] = useState(0);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");
    const [accessDenied, setAccessDenied] = useState(false);

    useEffect(() => {
        let active = true;

        setLoading(true);
        setError("");
        setAccessDenied(false);
        setRequests([]);

        getPrivacyAdminRequests(page)
            .then(({ data }) => {
                if (active) setRequests(data);
            })
            .catch((err) => {
                if (!active) return;

                const code = err.response?.status;

                if (code === 401 || code === 403) {
                    setAccessDenied(true);
                    setError(
                        "Sign in with a privacy administrator account."
                    );
                } else {
                    setError("Could not load requests. Try reloading.");
                }
            })
            .finally(() => {
                if (active) setLoading(false);
            });

        return () => {
            active = false;
        };
    }, [page, reload]);

    function handleUpdated(updated) {
        setRequests((previous) =>
            previous.map((request) =>
                request.id === updated.id ? updated : request
            )
        );
    }

    return (
        <main className="container py-5">
            <h1>Privacy Request Review</h1>

            <p className="alert alert-info">
                Demonstration reviewer screen. Updating a status records
                your response; it does not automatically fulfil an access,
                correction, or deletion request. Mark a request completed
                only after fulfilling it.
            </p>

            {error && (
                <p className="alert alert-danger" role="alert">
                    {error}
                </p>
            )}

            {accessDenied ? (
                <Link to="/login">Go to login</Link>
            ) : (
                <>
                    <button
                        type="button"
                        className="btn btn-outline-secondary mb-3"
                        onClick={() => setReload((value) => value + 1)}
                        disabled={loading}
                    >
                        Reload list
                    </button>

                    {loading ? (
                        <p role="status">Loading requests…</p>
                    ) : (
                        <>
                            {!error && requests.length === 0 && (
                                <p>No requests on this page.</p>
                            )}

                            {requests.map((request) => (
                                <ReviewCard
                                    key={`${request.id}-${reload}`}
                                    request={request}
                                    onUpdated={handleUpdated}
                                />
                            ))}
                        </>
                    )}

                    <div className="d-flex align-items-center gap-3">
                        <button
                            type="button"
                            className="btn btn-outline-secondary"
                            disabled={loading || page === 0}
                            onClick={() => setPage((value) => value - 1)}
                        >
                            Previous
                        </button>

                        <span>Page {page + 1}</span>

                        <button
                            type="button"
                            className="btn btn-outline-secondary"
                            disabled={
                                loading || Boolean(error) ||
                                requests.length < 20
                            }
                            onClick={() => setPage((value) => value + 1)}
                        >
                            Next
                        </button>
                    </div>
                </>
            )}
        </main>
    );
}
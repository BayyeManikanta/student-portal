import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import {
    getMyPrivacyRequests,
    submitPrivacyRequest,
} from "./PrivacyService";

const requestLabels = {
    ACCESS: "Access my information",
    CORRECTION: "Correct my information",
    ERASURE: "Request deletion of my information",
};

export default function PrivacyCentre() {
    const [requests, setRequests] = useState([]);
    const [requestType, setRequestType] = useState("ACCESS");
    const [details, setDetails] = useState("");
    const [loading, setLoading] = useState(true);
    const [submitting, setSubmitting] = useState(false);
    const [error, setError] = useState("");
    const [success, setSuccess] = useState("");
    const [accessDenied, setAccessDenied] = useState(false);

    useEffect(() => {
        let active = true;

        getMyPrivacyRequests()
            .then(({ data }) => {
                if (active) {
                    setRequests(data);
                }
            })
            .catch((err) => {
                if (!active) return;

                const status = err.response?.status;

                if (status === 401 || status === 403) {
                    setAccessDenied(true);
                    setError(
                        "Please sign in with a student account to use the Privacy Centre."
                    );
                } else {
                    setError(
                        "Could not load your requests. Refresh to try again."
                    );
                }
            })
            .finally(() => {
                if (active) setLoading(false);
            });

        return () => {
            active = false;
        };
    }, []);

    async function handleSubmit(event) {
        event.preventDefault();
        setError("");
        setSuccess("");

        const trimmedDetails = details.trim();

        if (!trimmedDetails || trimmedDetails.length > 1000) {
            setError("Enter between 1 and 1000 characters.");
            return;
        }

        setSubmitting(true);

        try {
            const { data } = await submitPrivacyRequest(
                requestType,
                trimmedDetails
            );

            setRequests((previous) => [data, ...previous]);
            setDetails("");
            setSuccess(
                `Request #${data.id} submitted. Its current status is OPEN.`
            );
        } catch (err) {
            const status = err.response?.status;

            if (status === 401) {
                setAccessDenied(true);
                setError("Your session has expired. Please sign in again.");
            } else if (status === 403) {
                setError(
                    "The request was not authorised. Refresh and sign in with a student account."
                );
            } else if (status === 400) {
                setError(
                    "Check the request type and enter between 1 and 1000 characters."
                );
            } else {
                setError(
                    "Could not confirm submission. Refresh and check your request list before retrying."
                );
            }
        } finally {
            setSubmitting(false);
        }
    }

    if (loading) {
        return (
            <main className="container py-5" role="status">
                Loading your privacy requests…
            </main>
        );
    }

    return (
        <main className="container py-5">
            <h1>Privacy Centre</h1>

            <p>
                Submit and track requests about your personal information.
                Read our{" "}
                <Link to="/privacy">Privacy Notice</Link>.
            </p>

            <p className="alert alert-info">
                This is a demonstration. Use fictional information.
                Submitting a correction or deletion request does not
                automatically change or delete your records.
            </p>

            {error && (
                <p className="alert alert-danger" role="alert">
                    {error}
                </p>
            )}

            {success && (
                <p className="alert alert-success" role="status">
                    {success}
                </p>
            )}

            {accessDenied ? (
                <Link to="/login">Go to login</Link>
            ) : (
                <>
                    <form
                        className="card p-4 mb-4"
                        onSubmit={handleSubmit}
                    >
                        <h2>Submit a request</h2>

                        <label htmlFor="privacy-request-type">
                            Request type
                        </label>

                        <select
                            id="privacy-request-type"
                            className="form-select mb-3"
                            value={requestType}
                            onChange={(event) =>
                                setRequestType(event.target.value)
                            }
                            disabled={submitting}
                        >
                            {Object.entries(requestLabels).map(
                                ([value, label]) => (
                                    <option key={value} value={value}>
                                        {label}
                                    </option>
                                )
                            )}
                        </select>

                        <label htmlFor="privacy-request-details">
                            Explain your request
                        </label>

                        <textarea
                            id="privacy-request-details"
                            className="form-control"
                            rows={4}
                            maxLength={1000}
                            required
                            value={details}
                            onChange={(event) =>
                                setDetails(event.target.value)
                            }
                            disabled={submitting}
                            aria-describedby="privacy-details-help"
                        />

                        <p
                            id="privacy-details-help"
                            className="small text-muted mt-2"
                        >
                            {details.length}/1000 characters.
                            Do not include passwords or identity documents.
                        </p>

                        <button
                            className="btn btn-accent"
                            type="submit"
                            disabled={
                                submitting || !details.trim()
                            }
                        >
                            {submitting
                                ? "Submitting…"
                                : "Submit request"}
                        </button>
                    </form>

                    <h2>My privacy requests</h2>

                    {requests.length === 0 ? (
                        <p>No privacy requests to display.</p>
                    ) : (
                        requests.map((request) => (
                            <article
                                key={request.id}
                                className="card p-4 mb-3"
                            >
                                <h3 className="h5">
                                    Request #{request.id}
                                </h3>

                                <p>
                                    <strong>Type:</strong>{" "}
                                    {requestLabels[request.requestType]
                                        ?? request.requestType}
                                </p>

                                <p>
                                    <strong>Status:</strong>{" "}
                                    {request.status}
                                </p>

                                <p style={{ whiteSpace: "pre-wrap" }}>
                                    {request.details}
                                </p>

                                <p>
                                    <strong>Submitted (UTC):</strong>{" "}
                                    {request.createdAt?.replace("T", " ")}
                                </p>

                                {request.responseMessage && (
                                    <p>
                                        <strong>Response:</strong>{" "}
                                        {request.responseMessage}
                                    </p>
                                )}

                                {request.resolvedAt && (
                                    <p>
                                        <strong>Resolved (UTC):</strong>{" "}
                                        {request.resolvedAt.replace("T", " ")}
                                    </p>
                                )}
                            </article>
                        ))
                    )}
                </>
            )}
        </main>
    );
}
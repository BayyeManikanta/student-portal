import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { getMyApplications } from "./AdmissionService";
import ApplicationRemarks from "./ApplicationRemarks";
import ReplaceDocument from "./ReplaceDocument";
import AutomatedReview from "./AutomatedReview";

export default function MyApplications({ embedded = false }) {
    const [applications, setApplications] = useState(null);
    const [error, setError] = useState("");
    const [needsLogin, setNeedsLogin] = useState(false);

    const Page = embedded ? "section" : "main";
    const Heading = embedded ? "h2" : "h1";
    const ApplicationHeading = embedded ? "h3" : "h2";

    useEffect(() => {
        let active = true;

        async function loadApplications() {
            try {
                const { data } = await getMyApplications();

                if (active) {
                    setApplications(data);
                }
            } catch (exception) {
                if (!active) {
                    return;
                }

                const status = exception.response?.status;
                setNeedsLogin(status === 401);

                if (status === 401) {
                    setError("Sign in to view your applications.");
                } else if (status === 403) {
                    setError("Use a student account to view applications.");
                } else {
                    setError(
                        "Could not load your applications. Refresh to try again."
                    );
                }
            }
        }

        loadApplications();

        return () => {
            active = false;
        };
    }, []);

    return (
        <Page className={embedded ? undefined : "container section-space"}>
            <Heading className="mb-3">My Applications</Heading>

            {error && (
                <p className="alert alert-warning" role="alert">
                    {error}
                </p>
            )}

            {needsLogin && (
                <Link className="btn btn-accent" to="/login">
                    Sign in
                </Link>
            )}

            {applications === null && !error && (
                <p role="status">Loading applications...</p>
            )}

            {applications?.length === 0 && (
                <p>
                    You haven't submitted an application yet.{" "}
                    <Link to="/#admission">Apply for admission</Link>
                </p>
            )}

            {applications?.map((application) => (
                <article
                    className="card portal-card p-3 mb-3"
                    key={application.applicationId}
                >
                    <ApplicationHeading className="h5">
                        Application #{application.applicationId}
                    </ApplicationHeading>

                    <p>Department: {application.department}</p>

                    <p className="mb-0">
                        Status: <strong>{application.status}</strong>
                    </p>

                    <ApplicationRemarks
                        applicationId={application.applicationId}
                    />

                    <AutomatedReview applicationId={application.applicationId}
                        onStatus={(status) => setApplications((previous) => previous.map((item) =>
                            item.applicationId === application.applicationId ? { ...item, status } : item))} />

                    {["SUBMITTED", "NEEDS_CORRECTION"].includes(application.status) && (
                        <ReplaceDocument
                            applicationId={application.applicationId}
                        />
                    )}
                </article>
            ))}
        </Page>
    );
}

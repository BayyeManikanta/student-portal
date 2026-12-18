import { useEffect, useState } from "react";
import { getStudentRemarks } from "./AdmissionService";

// Existing notes stay available to their owner; no new manual remarks can be created.
export default function ApplicationRemarks({ applicationId }) {
    const [remarks, setRemarks] = useState([]);
    const [error, setError] = useState("");
    useEffect(() => {
        let active = true;
        setRemarks([]);
        setError("");
        getStudentRemarks(applicationId).then(({ data }) => {
            if (active) setRemarks(data);
        }).catch(() => {
            if (active) setError("Could not load previous review notes. Refresh to retry.");
        });
        return () => { active = false; };
    }, [applicationId]);
    if (!error && remarks.length === 0) return null;
    return (
        <section className="border rounded p-3 mt-3">
            <h3 className="h5">Previous review notes</h3>
            {error && <p role="alert" className="text-danger">{error}</p>}
            {remarks.map((remark) => (
                <div className="border-bottom py-2" key={remark.id}>
                    <p className="mb-1 text-break" style={{ whiteSpace: "pre-wrap" }}>{remark.comment}</p>
                    <small className="text-muted">{new Date(remark.createdAt).toLocaleString()}</small>
                </div>
            ))}
        </section>
    );
}

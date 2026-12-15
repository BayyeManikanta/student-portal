import React from "react";

export default function PrivacyNotice() {
    return (
        <main className="container py-5">
            <h1>Privacy Notice</h1>

            <p>
                Draft for this demonstration project. This notice is
                being reviewed before use for real admissions.
            </p>

            <h2>Information collected</h2>
            <p>
                The portal collects an email address for your account,
                applicant and contact details, address, academic results,
                admission preferences, relevant parent or guardian details,
                and uploaded marks memos.
            </p>

            <h2>Why information is collected</h2>
            <p>
                Information is used to create your account, process your
                admission application, verify academic qualifications,
                communicate about your application, and support its review.
            </p>

            <h2>Password protection</h2>
            <p>
                Account passwords are stored as BCrypt hashes.
                Your original password is not stored in the account table.
            </p>

            <h2>Details still being finalised</h2>
            <p>
                The operator's identity and privacy contact, authorised
                access, service providers, retention periods, applicable
                processing basis, and privacy request procedures must be
                confirmed before this notice is final.
            </p>

            <p>
                Please use dummy information while testing this project.
            </p>
        </main>
    );
}
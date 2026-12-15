import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { registerStudent } from "./AuthService";

export default function Register() {
    const navigate = useNavigate();
    const [submitting, setSubmitting] = useState(false);
    const [error, setError] = useState("");

    async function handleSubmit(event) {
        event.preventDefault();

        const fields = new FormData(event.currentTarget);
        const email = fields.get("email").trim();
        const password = fields.get("password");

        setError("");

        if (password !== fields.get("confirmPassword")) {
            setError("The passwords do not match.");
            return;
        }

        if (new TextEncoder().encode(password).length > 72) {
            setError("Use a password that fits within 72 UTF-8 bytes.");
            return;
        }

        setSubmitting(true);

        try {
            await registerStudent(email, password);
            navigate("/login", { replace: true });
        } catch (exception) {
            const status = exception.response?.status;

            if (status === 409) {
                setError("This email is already registered.");
            } else if (status === 400) {
                setError("Enter a valid email and a password of at least 12 characters.");
            } else {
                setError("Could not create your account. Please try again.");
            }
        } finally {
            setSubmitting(false);
        }
    }

    return (
        <section className="container section-space register-page">
            <div className="card portal-card form-panel p-4 p-md-5">
                <h1>Student registration</h1>

                {error && (
                    <p className="alert alert-danger" role="alert">{error}</p>
                )}

                <form className="d-grid gap-3" onSubmit={handleSubmit}>
                    <div>
                        <label className="form-label" htmlFor="register-email">
                            Email
                        </label>
                        <input
                            className="form-control"
                            id="register-email"
                            name="email"
                            type="email"
                            autoComplete="email"
                            maxLength={255}
                            required
                        />
                    </div>

                    <div>
                        <label className="form-label" htmlFor="register-password">
                            Password
                        </label>
                        <input
                            className="form-control"
                            id="register-password"
                            name="password"
                            type="password"
                            autoComplete="new-password"
                            aria-describedby="password-help"
                            minLength={12}
                            required
                        />
                        <div className="form-text" id="password-help">
                            Use at least 12 characters.
                        </div>
                    </div>

                    <div>
                        <label className="form-label" htmlFor="confirm-password">
                            Confirm password
                        </label>
                        <input
                            className="form-control"
                            id="confirm-password"
                            name="confirmPassword"
                            type="password"
                            autoComplete="new-password"
                            minLength={12}
                            required
                        />
                    </div>
                     <p className="small">
    Before creating an account, read our{" "}
    <Link to="/privacy" target="_blank" rel="noopener noreferrer">
        Privacy Notice
    </Link>{" "}
    to understand how your information is used.
</p>
                    <button className="btn btn-accent" type="submit" disabled={submitting}>
                        {submitting ? "Creating account…" : "Create account"}
                    </button>
                </form>
            </div>
        </section>
    );
}
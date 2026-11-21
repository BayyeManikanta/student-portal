import { useState } from "react";
import { Link } from "react-router-dom";
import { loginStudent } from "./AuthService";

export default function Login({ student, checking, refreshAccount, onLogout }) {
    const [busy, setBusy] = useState(false);
    const [error, setError] = useState("");

    async function handleLogin(event) {
        event.preventDefault();

        const fields = new FormData(event.currentTarget);
        const email = fields.get("email").trim();
        const password = fields.get("password");

        setError("");
        setBusy(true);

        try {
            await loginStudent(email, password);

            try {
                await refreshAccount();
            } catch {
                setError("Could not confirm your session. Refresh the page to check.");
            }
        } catch (error) {
            setError(
                error.response?.status === 401
                    ? "The email or password is incorrect."
                    : "Could not sign in. Check that Spring Boot is running and try again."
            );
        } finally {
            setBusy(false);
        }
    }

    async function handleLogout() {
        setError("");
        setBusy(true);

        try {
            await onLogout();
        } catch {
            setError("Could not sign out. Try again.");
        } finally {
            setBusy(false);
        }
    }

    return (
        <main className="container section-space register-page">
            <div className="card portal-card form-panel p-4 p-md-5">
                <h1>Student Login</h1>

                {error && (
                    <p className="alert alert-danger" role="alert">
                        {error}
                    </p>
                )}

                {checking ? (
                    <p role="status">Checking your session…</p>
                ) : student ? (
                    <div className="d-grid gap-3">
                        <p className="mb-0" role="status">
                            Signed in as <strong>{student.email}</strong>
                        </p>

                        <Link to="/profile">My Profile</Link>
                        

                        <button
                            className="btn btn-accent"
                            type="button"
                            disabled={busy}
                            onClick={handleLogout}
                        >
                            {busy ? "Signing out…" : "Sign out"}
                        </button>
                    </div>
                ) : (
                    <form className="d-grid gap-3" onSubmit={handleLogin}>
                        <div>
                            <label className="form-label" htmlFor="login-email">
                                Email
                            </label>
                            <input
                                className="form-control"
                                id="login-email"
                                name="email"
                                type="email"
                                autoComplete="username"
                                required
                            />
                        </div>

                        <div>
                            <label className="form-label" htmlFor="login-password">
                                Password
                            </label>
                            <input
                                className="form-control"
                                id="login-password"
                                name="password"
                                type="password"
                                autoComplete="current-password"
                                required
                            />
                        </div>

                        <button
                            className="btn btn-accent"
                            type="submit"
                            disabled={busy}
                        >
                            {busy ? "Signing in…" : "Sign in"}
                        </button>

                        <Link to="/register">Create a student account</Link>
                    </form>
                )}
            </div>
        </main>
    );
}
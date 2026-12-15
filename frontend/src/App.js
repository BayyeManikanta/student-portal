import { useEffect, useRef, useState } from "react";
import {
    BrowserRouter as Router,
    Link,
    Navigate,
    Route,
    Routes,
    useLocation,
    useNavigate,
} from "react-router-dom";

import "./App.css";
import collegeLogo from "./college-logo.png";

import Footer from "./Footer";
import Home from "./Home";
import CreateStudent from "./createStudent";
import GetStudents from "./getStudents";
import UpdateStudent from "./updateStudent";
import Departments from "./Departments";
import Staff from "./Staff";
import AdmissionForm from "./AdmissionForm";
import Register from "./Register";
import Login from "./Login";
import MyApplications from "./MyApplications";
import TeacherReview from "./TeacherReview";
import PrivacyNotice from "./PrivacyNotice";
import PrivacyCentre from "./PrivacyCentre";
import PrivacyAdmin from "./PrivacyAdmin";

import { getCurrentStudent, logoutStudent } from "./AuthService";

const sections = [
    ["home", "Home"],
    ["departments", "Departments"],
    ["staff", "Staff"],
    ["admission", "Get Admission"],
];

function Profile({
    account,
    checking,
    sessionError,
    displayName,
    showApplications,
    onLogout,
    signingOut,
    logoutError,
}) {
    if (checking) {
        return (
            <p className="container section-space" role="status">
                Checking your session…
            </p>
        );
    }

    if (sessionError) {
        return (
            <p className="container section-space" role="alert">
                {sessionError}
            </p>
        );
    }

    if (!account) {
        return <Navigate to="/login" replace />;
    }

    return (
        <main className="container section-space">
            <div className="card portal-card form-panel p-4 p-md-5">
                <h1>My Profile</h1>
                <p className="h4">{displayName}</p>
                <p className="mb-0">{account.email}</p>

                {account.role && (
                    <p className="mt-2 mb-0">Role: {account.role}</p>
                )}
            </div>

            {showApplications && (
                <div id="my-applications" className="profile-applications">
                    <MyApplications embedded />
                </div>
            )}

            <div className="form-panel mt-4">
                {logoutError && (
                    <p className="alert alert-danger" role="alert">
                        {logoutError}
                    </p>
                )}

                <button
                    type="button"
                    className="btn btn-outline-danger"
                    onClick={onLogout}
                    disabled={signingOut}
                >
                    {signingOut ? "Signing out…" : "Logout"}
                </button>
            </div>
        </main>
    );
}

function Portal() {
    const [account, setAccount] = useState(null);
    const [checking, setChecking] = useState(true);
    const [sessionError, setSessionError] = useState("");
    const [logoutError, setLogoutError] = useState("");
    const [signingOut, setSigningOut] = useState(false);

    const headerRef = useRef(null);
    const menuRef = useRef(null);
    const location = useLocation();
    const navigate = useNavigate();

    const emailName = account?.email?.split("@")[0] || "";

    const displayName =
        account?.name?.trim() ||
        account?.fullName?.trim() ||
        (emailName.charAt(0).toUpperCase() + emailName.slice(1)) ||
        "My account";

    const avatarText = displayName.charAt(0).toUpperCase();
    const role = account?.role;

    const showApplications =
        role === "STUDENT" || role === "ROLE_STUDENT";

    const isTeacher =
        role === "TEACHER" || role === "ROLE_TEACHER";
        const isPrivacyAdmin =
    role === "PRIVACY_ADMIN" || role === "ROLE_PRIVACY_ADMIN";

    useEffect(() => {
        let active = true;

        getCurrentStudent()
            .then(({ data }) => {
                if (active) {
                    setAccount(data);
                }
            })
            .catch((error) => {
                if (active && error.response?.status !== 401) {
                    setSessionError(
                        "Could not check your session. Refresh to try again."
                    );
                }
            })
            .finally(() => {
                if (active) {
                    setChecking(false);
                }
            });

        return () => {
            active = false;
        };
    }, []);

    useEffect(() => {
        const header = headerRef.current;

        function updateHeaderHeight() {
            document.documentElement.style.setProperty(
                "--portal-header-height",
                `${header.offsetHeight}px`
            );
        }

        const observer = new ResizeObserver(updateHeaderHeight);
        observer.observe(header);
        updateHeaderHeight();

        return () => {
            observer.disconnect();
            document.documentElement.style.removeProperty(
                "--portal-header-height"
            );
        };
    }, []);

    useEffect(() => {
        if (menuRef.current) {
            menuRef.current.open = false;
        }
    }, [location]);

    useEffect(() => {
        const canScrollToSection =
            location.pathname === "/" ||
            location.pathname === "/profile";

        if (canScrollToSection && location.hash) {
            const section = document.getElementById(
                location.hash.slice(1)
            );

            const reduceMotion = window.matchMedia(
                "(prefers-reduced-motion: reduce)"
            ).matches;

            section?.scrollIntoView({
                behavior: reduceMotion ? "instant" : "smooth",
                block: "start",
            });
        } else {
            window.scrollTo(0, 0);
        }
    }, [location, checking]);

    async function refreshAccount() {
        const { data } = await getCurrentStudent();
        setAccount(data);
        setSessionError("");
    }

    async function signOut() {
        await logoutStudent();
        setAccount(null);
        setSessionError("");
        navigate("/login");
    }

    async function handleMenuLogout() {
        setSigningOut(true);
        setLogoutError("");

        try {
            await signOut();
        } catch {
            setLogoutError("Could not sign out. Try again.");
        } finally {
            setSigningOut(false);
        }
    }

    return (
        <>
            <header
                className="portal-header portal-sticky"
                ref={headerRef}
            >
                <nav
                    className="container navbar portal-nav"
                    aria-label="Main navigation"
                >
                    <div className="nav portal-links">
                        <Link
                            className="portal-college-brand"
                            to="/#home"
                            aria-label="Manikanta Engineering College homepage"
                        >
                            <img
                                className="portal-college-logo"
                                src={collegeLogo}
                                alt=""
                            />
                        </Link>

                        {sections.map(([id, label]) => (
                            <Link
                                key={id}
                                className="nav-link"
                                to={`/#${id}`}
                            >
                                {label}
                            </Link>
                        ))}
                    </div>

                    {!checking && (
                        <div className="portal-account">
                            {account ? (
                                <div className="profile-account-row">
                                    <details
                                        className="profile-menu"
                                        ref={menuRef}
                                        onKeyDown={(event) => {
                                            if (event.key === "Escape") {
                                                event.currentTarget.open = false;
                                                event.currentTarget
                                                    .querySelector("summary")
                                                    .focus();
                                            }
                                        }}
                                    >
                                        <summary
                                            className="profile-trigger"
                                            aria-label="Open account menu"
                                        >
                                            <span
                                                className="profile-avatar"
                                                aria-hidden="true"
                                            >
                                                {avatarText}
                                            </span>
                                        </summary>

                                        <div className="profile-dropdown">
                                            <Link to="/profile">
                                                <svg
                                                    viewBox="0 0 24 24"
                                                    aria-hidden="true"
                                                >
                                                    <circle
                                                        cx="12"
                                                        cy="7"
                                                        r="4"
                                                    />
                                                    <path d="M4 22v-2a8 8 0 0 1 16 0v2" />
                                                </svg>
                                                <span>My Profile</span>
                                            </Link>

                                            {isTeacher && (
                                                <Link to="/teacher-review">
                                                    <svg
                                                        viewBox="0 0 24 24"
                                                        aria-hidden="true"
                                                    >
                                                        <rect
                                                            x="5"
                                                            y="3"
                                                            width="14"
                                                            height="18"
                                                            rx="2"
                                                        />
                                                        <path d="M9 8h6M9 12h6M9 16h4" />
                                                    </svg>
                                                    <span>
                                                        Review Applications
                                                    </span>
                                                </Link>
                                            )}

                                            {showApplications && (
                                                <Link to="/profile#my-applications">
                                                    <svg
                                                        viewBox="0 0 24 24"
                                                        aria-hidden="true"
                                                    >
                                                        <rect
                                                            x="5"
                                                            y="3"
                                                            width="14"
                                                            height="18"
                                                            rx="2"
                                                        />
                                                        <path d="M9 8h6M9 12h6M9 16h4" />
                                                    </svg>
                                                    <span>My Applications</span>
                                                </Link>
                                            )}
                                            {showApplications && (
    <Link to="/privacy-centre">
        <svg viewBox="0 0 24 24" aria-hidden="true">
            <path d="M12 3 4 6v6c0 5 8 9 8 9s8-4 8-9V6l-8-3Z" />
        </svg>
        <span>Privacy Centre</span>
    </Link>
)}

        {isPrivacyAdmin && (
    <Link to="/privacy-admin">
        <svg viewBox="0 0 24 24" aria-hidden="true">
            <path d="M12 3 4 6v6c0 5 8 9 8 9s8-4 8-9V6l-8-3Z" />
        </svg>
        <span>Review Privacy Requests</span>
    </Link>
)}                                    <button
                                                type="button"
                                                onClick={handleMenuLogout}
                                                disabled={signingOut}
                                            >
                                                <svg
                                                    viewBox="0 0 24 24"
                                                    aria-hidden="true"
                                                >
                                                    <path d="M10 4H5v16h5M9 12h12m-4-4 4 4-4 4" />
                                                </svg>
                                                <span>
                                                    {signingOut
                                                        ? "Signing out…"
                                                        : "Logout"}
                                                </span>
                                            </button>

                                            {logoutError && (
                                                <p role="alert">
                                                    {logoutError}
                                                </p>
                                            )}
                                        </div>
                                    </details>

                                    <Link
                                        className="profile-name"
                                        to="/profile"
                                        title={displayName}
                                    >
                                        {displayName}
                                    </Link>
                                </div>
                            ) : (
                                <>
                                    <div className="account-actions">
                                        <Link
                                            className="account-button account-register"
                                            to="/register"
                                        >
                                            Register
                                        </Link>

                                        <Link
                                            className="account-button account-login"
                                            to="/login"
                                        >
                                            Login
                                        </Link>
                                    </div>

                                    <Link
                                        className="profile-avatar"
                                        to="/login"
                                        aria-label="Sign in to your profile"
                                    >
                                        <span
                                            className="profile-person"
                                            aria-hidden="true"
                                        />
                                    </Link>
                                </>
                            )}
                        </div>
                    )}
                </nav>
            </header>

            <Routes>
                <Route path="/" element={<Home />} />
                <Route path="/add-student" element={<CreateStudent />} />
                <Route path="/get" element={<GetStudents />} />
                <Route path="/edit/:sid" element={<UpdateStudent />} />
                <Route path="/departments" element={<Departments />} />
                <Route path="/staff" element={<Staff />} />
                <Route path="/admission" element={<AdmissionForm />} />
                <Route path="/register" element={<Register />} />
                <Route path="/privacy" element={<PrivacyNotice />} />
                <Route path="/privacy-centre" element={<PrivacyCentre />} />
                <Route path="/privacy-admin" element={<PrivacyAdmin />} />
                <Route path="/teacher-review" element={<TeacherReview />} />

                <Route
                    path="/login"
                    element={
                        <Login
                            student={account}
                            checking={checking}
                            refreshAccount={refreshAccount}
                            onLogout={signOut}
                        />
                    }
                />

                <Route
                    path="/my-applications"
                    element={<MyApplications />}
                />

                <Route
                    path="/profile"
                    element={
                        <Profile
                            account={account}
                            checking={checking}
                            sessionError={sessionError}
                            displayName={displayName}
                            showApplications={showApplications}
                            onLogout={handleMenuLogout}
                            signingOut={signingOut}
                            logoutError={logoutError}
                        />
                    }
                />
            </Routes>

            <Footer />
        </>
    );
}

export default function App() {
    return (
        <Router>
            <Portal />
        </Router>
    );
}
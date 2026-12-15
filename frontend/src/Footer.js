import { Link } from "react-router-dom";

export default function Footer() {
    return (
        <footer className="college-footer">
            <div className="container-fluid px-3 px-md-4">
                <div className="row g-4">
                    <div className="col-12 col-md-6 col-xl-3">
                        <Link className="footer-brand" to="/#home">
                            <span className="footer-logo" aria-hidden="true">
                                MK
                            </span>
                            <span>
                                <strong>Manikanta</strong>
                                <span className="footer-brand-subtitle">
                                    Engineering College
                                </span>
                            </span>
                        </Link>

                        <p className="mt-3 mb-0">
                            Explore our engineering departments, meet our faculty,
                            and apply for admission at Sri Vasavi Engineering College.
                        </p>
                    </div>

                    <nav
                        className="col-6 col-md-6 col-xl-3"
                        aria-label="College links"
                    >
                        <h2 className="footer-heading">Quick Links</h2>
                        <ul className="footer-links">
                            <li><Link to="/#home">Home</Link></li>
                            <li><Link to="/#departments">Departments</Link></li>
                            <li><Link to="/#staff">Staff</Link></li>
                            <li><Link to="/privacy">Privacy Notice</Link></li>
                        </ul>
                    </nav>

                    <nav
                        className="col-6 col-md-6 col-xl-3"
                        aria-label="Admission links"
                    >
                        <h2 className="footer-heading">Admissions</h2>
                        <ul className="footer-links">
                            <li><Link to="/#admission">Apply for Admission</Link></li>
                            <li><Link to="/my-applications">My Applications</Link></li>
                            <li><Link to="/register">Register</Link></li>
                            <li><Link to="/login">Login</Link></li>
                        </ul>
                    </nav>

                    <div className="col-12 col-md-6 col-xl-3">
                        <h2 className="footer-heading">Contact Info</h2>

                        <address className="footer-contact mb-0">
                            <p>
                                Pedatadepalli, Tadepalligudem, West Godavari
                                District, Andhra Pradesh 534101
                            </p>
                            <p>
                                <a href="tel:+8309577179">8309577179</a>
                            </p>
                            <p className="mb-0">
                                <a href="mailto:principal@manikantaengg.ac.in">
                                    principal@manikantaengg.ac.in
                                </a>
                            </p>
                        </address>
                    </div>
                </div>

                <div className="footer-bottom">
                    © {new Date().getFullYear()} Manikanta Engineering College.
                    All rights reserved.
                </div>
            </div>
        </footer>
    );
}
import { Link } from "react-router-dom";

import Departments from "./Departments";
import Staff from "./Staff";
import AdmissionForm from "./AdmissionForm";

export default function Home() {
    return (
        <main>
            <section id="home" className="hero">
                <div className="container">
                    <h1>Manikanta Engineering College</h1>

                    <p className="hero-copy">
                        Explore our departments, meet our faculty, and apply for admission.
                    </p>

                    <Link className="btn btn-accent" to="/#admission">
                        Apply for Admission
                    </Link>
                </div>
            </section>

            <div id="departments">
                <Departments embedded />
            </div>

            <div id="staff">
                <Staff embedded />
            </div>

            <div id="admission">
                <AdmissionForm embedded />
            </div>
        </main>
    );
}
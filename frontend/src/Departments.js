import { Link } from "react-router-dom";

export const departments = [
    {
        id: "cse",
        name: "Computer Science and Engineering",
        description: "Programming, databases, and software development.",
    },
    {
        id: "ece",
        name: "Electronics and Communication Engineering",
        description: "Electronics, embedded systems, and communication networks.",
    },
    {
        id: "eee",
        name: "Electrical and Electronics Engineering",
        description: "Electrical machines, power systems, and control systems.",
    },
    {
        id: "mech",
        name: "Mechanical Engineering",
        description: "Machine design, manufacturing, and thermal engineering.",
    },
    {
        id: "civil",
        name: "Civil Engineering",
        description: "Structures, construction, and transportation engineering.",
    },
    {
        id: "it",
        name: "Information Technology",
        description: "Web applications, computer networks, and information systems.",
    },
    {
        id: "aiml",
        name: "Artificial Intelligence and Machine Learning",
        description: "Machine learning, computer vision, and natural language processing.",
    },
    {
        id: "ds",
        name: "Data Science",
        description: "Statistics, data analysis, and predictive modelling.",
    },
];

export default function Departments({ embedded = false }) {
    const Page = embedded ? "section" : "main";
    const PageHeading = embedded ? "h2" : "h1";
    const CardHeading = embedded ? "h3" : "h2";

    return (
        <Page className="departments-page">
            <PageHeading className={embedded ? "mb-4" : undefined}>
                Departments
            </PageHeading>

            <div className="department-grid">
                {departments.map((department) => (
                    <section className="department-card" key={department.id}>
                        <div className="program-code">
                            {department.id.toUpperCase()}
                        </div>

                        <CardHeading className={embedded ? "h5" : undefined}>
                            {department.name}
                        </CardHeading>

                        <p>{department.description}</p>

                        <Link
                            className="btn btn-outline-success mt-3"
                            to={`/?department=${department.id}#staff`}
                            aria-label={`View faculty for ${department.name}`}
                        >
                            View faculty
                        </Link>
                    </section>
                ))}
            </div>

            <Link className="btn btn-accent" to="/#admission">
                Apply for Admission
            </Link>
        </Page>
    );
}
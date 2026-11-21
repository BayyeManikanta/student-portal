import { Link, useLocation, useNavigate, useSearchParams } from "react-router-dom";
import { departments } from "./Departments";

const staffMembers = [
    { id: 1, name: "Dr. Ananya Rao", departmentId: "cse", role: "Professor", qualification: "Ph.D. in Computer Science and Engineering" },
    { id: 2, name: "Kiran Varma", departmentId: "cse", role: "Assistant Professor", qualification: "M.Tech. in Computer Science and Engineering" },
    { id: 3, name: "Dr. Sravani Reddy", departmentId: "ece", role: "Professor", qualification: "Ph.D. in Electronics and Communication Engineering" },
    { id: 4, name: "Naveen Kumar", departmentId: "eee", role: "Assistant Professor", qualification: "M.Tech. in Power Systems" },
    { id: 5, name: "Dr. Ravi Prasad", departmentId: "mech", role: "Professor", qualification: "Ph.D. in Mechanical Engineering" },
    { id: 6, name: "Lakshmi Devi", departmentId: "civil", role: "Assistant Professor", qualification: "M.Tech. in Structural Engineering" },
    { id: 7, name: "Dr. Arjun Raju", departmentId: "it", role: "Professor", qualification: "Ph.D. in Information Technology" },
    { id: 8, name: "Priya Krishna", departmentId: "aiml", role: "Assistant Professor", qualification: "M.Tech. in Artificial Intelligence and Machine Learning" },
    { id: 9, name: "Divya Sharma", departmentId: "ds", role: "Assistant Professor", qualification: "M.Tech. in Data Science" },
    { id: 10, name: "Meghana Reddy", departmentId: "ece", role: "Assistant Professor", qualification: "M.Tech. in VLSI Design" },
    { id: 11, name: "Dr. Suresh Babu", departmentId: "eee", role: "Professor", qualification: "Ph.D. in Electrical Engineering" },
    { id: 12, name: "Vikram Naidu", departmentId: "mech", role: "Assistant Professor", qualification: "M.Tech. in Thermal Engineering" },
    { id: 13, name: "Dr. Kavitha Rao", departmentId: "civil", role: "Professor", qualification: "Ph.D. in Civil Engineering" },
    { id: 14, name: "Sneha Varma", departmentId: "it", role: "Assistant Professor", qualification: "M.Tech. in Information Technology" },
    { id: 15, name: "Dr. Aditya Reddy", departmentId: "aiml", role: "Professor", qualification: "Ph.D. in Computer Science, specializing in Machine Learning" },
    { id: 16, name: "Dr. Nandini Sharma", departmentId: "ds", role: "Professor", qualification: "Ph.D. in Statistics" },
];
export default function Staff({ embedded = false }) {
    const [searchParams] = useSearchParams();
    const { pathname, hash } = useLocation();
    const navigate = useNavigate();

    const Page = embedded ? "section" : "main";
    const PageHeading = embedded ? "h2" : "h1";
    const DepartmentHeading = embedded ? "h3" : "h2";

    const selectedDepartment = departments.find(
        (department) => department.id === searchParams.get("department")
    );

    const visibleDepartments = selectedDepartment
        ? [selectedDepartment]
        : departments;

    function handleDepartmentChange(event) {
        const departmentId = event.target.value;
        const nextParams = new URLSearchParams(searchParams);

        if (departmentId) {
            nextParams.set("department", departmentId);
        } else {
            nextParams.delete("department");
        }

        navigate({
            pathname,
            search: nextParams.toString(),
            hash: embedded ? "#staff" : hash,
        });
    }

    return (
        <Page className="staff-page">
            <PageHeading className={embedded ? "mb-4" : undefined}>
                Faculty Directory
            </PageHeading>

            <label className="form-label" htmlFor="staff-department">
                Filter by department
            </label>
            <select
                id="staff-department"
                className="form-select staff-filter"
                value={selectedDepartment?.id ?? ""}
                onChange={handleDepartmentChange}
            >
                <option value="">All departments</option>
                {departments.map((department) => (
                    <option key={department.id} value={department.id}>
                        {department.id.toUpperCase()} · {department.name}
                    </option>
                ))}
            </select>

            {visibleDepartments.map((department) => {
                const roleOrder = {
    Professor: 0,
    "Assistant Professor": 1,
};

const faculty = staffMembers
    .filter((member) => member.departmentId === department.id)
    .sort((first, second) =>
        (roleOrder[first.role] ?? 2) - (roleOrder[second.role] ?? 2)
    );

                return (
                    <section className="department-card mb-3" key={department.id}>
                        <div className="program-code">
                            {department.id.toUpperCase()}
                        </div>

                        <DepartmentHeading className={embedded ? "h5" : undefined}>
                            {department.name}
                        </DepartmentHeading>

                        <p>{department.description}</p>

                        {faculty.length > 0 ? (
                            <ul className="staff-grid mt-3">
                                {faculty.map((member) => (
                                    <li className="staff-card" key={member.id}>
                                     <strong>{member.name}</strong>
                                      <p>{member.role}</p>
                                     <p className="mt-2">
                                     <b>Qualification:</b> {member.qualification}
                                     </p>
                                    </li>
                                ))}
                            </ul>
                        ) : (
                            <p className="mt-3">No faculty profiles listed yet.</p>
                        )}
                    </section>
                );
            })}

            <Link className="btn btn-outline-success" to="/#departments">
                Back to Departments
            </Link>
        </Page>
    );
}
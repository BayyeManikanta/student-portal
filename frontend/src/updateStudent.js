import { useEffect, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { getstudentById, updateStudentById } from "./StudentService";

export default function UpdateStudent() {
    const { sid } = useParams();
    const navigate = useNavigate();

    const [student, setStudent] = useState(null);
    const [error, setError] = useState("");
    const [saving, setSaving] = useState(false);

    useEffect(() => {
        let active = true;
        setStudent(null);
        setError("");

        async function loadStudent() {
            try {
                const { data } = await getstudentById(sid);
                if (active) {
                    setStudent(data);
                }
            } catch (error) {
                if (active) {
                    setError("Could not load the student details.");
                    console.error(error);
                }
            }
        }

        loadStudent();

        return () => {
            active = false;
        };
    }, [sid]);

    function handleChange(event) {
        const { name, value } = event.target;

        setStudent((previousStudent) => ({
            ...previousStudent,
            [name]: value,
        }));
    }

    async function handleUpdate(event) {
        event.preventDefault();
        setSaving(true);
        setError("");

        try {
            await updateStudentById(sid, {
                sid: Number(sid),
                fname: student.fname,
                lname: student.lname,
                age: Number(student.age),
                total_marks: Number(student.total_marks),
            });

            navigate("/get");
        } catch (error) {
            setError("Could not save the changes. Please try again.");
            console.error(error);
        } finally {
            setSaving(false);
        }
    }

    return (
        <div>
            <h1>Update Student</h1>

            {error && <p role="alert">{error}</p>}
            {!student && !error && <p>Loading student detailsâ€¦</p>}

            {student && (
                <form onSubmit={handleUpdate}>
                    <div>
                        <label htmlFor="sid">Student ID</label>
                        <input id="sid" value={sid} readOnly />
                    </div>

                    <div>
                        <label htmlFor="fname">First name</label>
                        <input
                            id="fname"
                            name="fname"
                            value={student.fname ?? ""}
                            onChange={handleChange}
                            required
                        />
                    </div>

                    <div>
                        <label htmlFor="lname">Last name</label>
                        <input
                            id="lname"
                            name="lname"
                            value={student.lname ?? ""}
                            onChange={handleChange}
                            required
                        />
                    </div>

                    <div>
                        <label htmlFor="age">Age</label>
                        <input
                            id="age"
                            name="age"
                            type="number"
                            value={student.age ?? ""}
                            onChange={handleChange}
                            required
                        />
                    </div>

                    <div>
                        <label htmlFor="total_marks">Total marks</label>
                        <input
                            id="total_marks"
                            name="total_marks"
                            type="number"
                            step="any"
                            value={student.total_marks ?? ""}
                            onChange={handleChange}
                            required
                        />
                    </div>

                    <button type="submit" disabled={saving}>
                        {saving ? "Savingâ€¦" : "Update"}
                    </button>
                </form>
            )}
        </div>
    );
}
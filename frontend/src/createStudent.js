import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { insertStudent } from "./StudentService";

function CreateStudent() {
    const navigate = useNavigate();
    const [student, setStudent] = useState({
        fname: "",
        lname: "",
        age: "",
        total_marks: "",
    });
    const [saving, setSaving] = useState(false);
    const [error, setError] = useState("");

    function handleChange(event) {
        const { name, value } = event.target;
        setStudent((previous) => ({ ...previous, [name]: value }));
    }

    async function handleSubmit(event) {
        event.preventDefault();
        setError("");
        setSaving(true);
        try {
            await insertStudent({
                ...student,
                age: Number(student.age),
                total_marks: Number(student.total_marks),
            });
            navigate("/get");
        } catch (error) {
            console.error(error);
            setError("Could not create the student.");
        } finally {
            setSaving(false);
        }
    }

    return (
        <div>
            <h1>Add Student</h1>
            <Link to="/get">View students</Link>
            {error && <p role="alert">{error}</p>}
            <form onSubmit={handleSubmit}>
                <p><label>First name <input name="fname" value={student.fname} onChange={handleChange} required /></label></p>
                <p><label>Last name <input name="lname" value={student.lname} onChange={handleChange} required /></label></p>
                <p><label>Age <input name="age" type="number" value={student.age} onChange={handleChange} required /></label></p>
                <p><label>Total marks <input name="total_marks" type="number" step="any" value={student.total_marks} onChange={handleChange} required /></label></p>
                <button type="submit" disabled={saving}>{saving ? "Saving…" : "Submit"}</button>
            </form>
        </div>
    );
}

export default CreateStudent;

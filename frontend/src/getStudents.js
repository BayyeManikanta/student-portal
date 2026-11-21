import { useEffect, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { deleteStudentById, getstudents } from "./StudentService";


function GetStudents() {
    const [students, setStudents] = useState([]);
    const [error, setError] = useState("");
    const navigate = useNavigate();

    useEffect(() => {
        async function loadData() {
            try {
                const { data } = await getstudents();
                setStudents(data);
            } catch (error) {
                console.error("Could not load students", error);
                setError("Could not load students.");
            }
        }

        loadData();
    }, []);

    async function deleteStudent(sid) {
        setError("");

        try {
            await deleteStudentById(sid);

            setStudents((previousStudents) =>
                previousStudents.filter((student) => student.sid !== sid)
            );
        } catch (error) {
            console.error("Could not delete student", error);
            setError("Could not delete the student.");
        }
    }

    return (
        <div>
            <h1>Students</h1>
            <Link to="/admission">Add student</Link>

            {error && <p role="alert">{error}</p>}

            <table border="1">
                <thead>
                    <tr>
                        <th>SID</th>
                        <th>FNAME</th>
                        <th>LNAME</th>
                        <th>AGE</th>
                        <th>MARKS</th>
                        <th colSpan={2}>Action</th>
                    </tr>
                </thead>

                <tbody>
                    {students.map((student) => (
                        <tr key={student.sid}>
                            <td>{student.sid}</td>
                            <td>{student.fname}</td>
                            <td>{student.lname}</td>
                            <td>{student.age}</td>
                            <td>{student.total_marks}</td>
                            <td>
                                <button
                                    type="button"
                                    onClick={() => navigate(`/edit/${student.sid}`)}
                                >
                                    EDIT
                                </button>
                            </td>
                            <td>
                                <button
                                    type="button"
                                    onClick={() => deleteStudent(student.sid)}
                                >
                                    DELETE
                                </button>
                            </td>
                        </tr>
                    ))}
                </tbody>
            </table>
        </div>
    );
}

export default GetStudents;
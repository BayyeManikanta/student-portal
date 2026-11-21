import axios from "axios";
import { API_BASE_URL } from "./ApiConfig";

const API_URL = `${API_BASE_URL}/student`;

export const insertStudent = (student) => axios.post(API_URL, student);
export const getstudents = () => axios.get(`${API_URL}/getAllStudents`);
export const getstudentById = (sid) => axios.get(`${API_URL}/getStudent/${sid}`);
export const updateStudentById = (sid, student) =>
    axios.put(`${API_URL}/update/${sid}`, student);
export const deleteStudentById = (sid) => axios.delete(`${API_URL}/delete/${sid}`);
